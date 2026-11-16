package io.github.bookspirit.knowledge.data

import android.content.Context
import android.system.Os
import com.squareup.moshi.Moshi
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class OfflineArticleEntry(
    val id: String,
    val title: String,
    val authorId: String,
    val authorName: String,
    val createdAt: String,
    val savedAt: Long,
    val sizeBytes: Long,
)

data class OfflineArticlePayload(
    val item: QiitaItem,
    val savedAt: Long = 0,
)

enum class OfflineSaveResult { Saved, AlreadySaved, PrivateArticle, UnsupportedArticle, MissingBody, ItemTooLarge, LimitReached, Failed }

/**
 * Explicit, device-local public article copies. Cache files are never backed up,
 * synced, exported, or associated with a logged-in account.
 */
class OfflineArticleStore(
    context: Context,
    moshi: Moshi,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val maxBytes: Long = DEFAULT_MAX_BYTES,
    private val maxItemBytes: Long = DEFAULT_MAX_ITEM_BYTES,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    init {
        require(maxEntries > 0)
        require(maxBytes > 0)
        require(maxItemBytes in 1..maxBytes)
    }

    private val directory = File(context.applicationContext.filesDir, DIRECTORY_NAME)
    private val adapter = moshi.adapter(OfflineArticlePayload::class.java)
    private val mutex = Mutex()
    private val _entries = MutableStateFlow<List<OfflineArticleEntry>>(emptyList())
    val entries: StateFlow<List<OfflineArticleEntry>> = _entries.asStateFlow()

    suspend fun refreshIndex() = withContext(io) { mutex.withLock { refreshIndexLocked() } }

    suspend fun get(id: String): QiitaItem? = withContext(io) {
        if (id.isBlank()) return@withContext null
        mutex.withLock {
            val file = cacheFile(id)
            val payload = readPayload(file)
            if (payload == null || payload.item.id != id || payload.item.private ||
                payload.item.body.isNullOrBlank() || !isPublicQiitaArticle(payload.item)
            ) {
                file.delete()
                refreshIndexLocked()
                return@withLock null
            }
            file.setLastModified(System.currentTimeMillis())
            refreshIndexLocked()
            payload.item
        }
    }

    suspend fun save(item: QiitaItem, savedAt: Long = System.currentTimeMillis()): OfflineSaveResult = withContext(io) {
        when {
            item.private -> return@withContext OfflineSaveResult.PrivateArticle
            item.id.isBlank() -> return@withContext OfflineSaveResult.Failed
            !isPublicQiitaArticle(item) -> return@withContext OfflineSaveResult.UnsupportedArticle
            item.body.isNullOrBlank() -> return@withContext OfflineSaveResult.MissingBody
            savedAt < 0 -> return@withContext OfflineSaveResult.Failed
        }
        mutex.withLock {
            if (!directory.exists() && !directory.mkdirs()) return@withLock OfflineSaveResult.Failed
            val target = cacheFile(item.id)
            val payload = OfflineArticlePayload(item, savedAt)
            val bytes = adapter.toJson(payload).toByteArray(Charsets.UTF_8)
            if (bytes.size.toLong() > maxItemBytes || bytes.size.toLong() > maxBytes) {
                return@withLock OfflineSaveResult.ItemTooLarge
            }
            val existed = target.exists()
            if (existed) return@withLock OfflineSaveResult.AlreadySaved
            refreshIndexLocked()
            if (_entries.value.size >= maxEntries || cacheFiles().sumOf(File::length) + bytes.size > maxBytes) {
                return@withLock OfflineSaveResult.LimitReached
            }
            val temp = File.createTempFile("${target.name}.", ".tmp", directory)
            try {
                FileOutputStream(temp).use { stream ->
                    stream.write(bytes)
                    stream.fd.sync()
                }
                Os.rename(temp.absolutePath, target.absolutePath)
                target.setLastModified(savedAt)
                refreshIndexLocked()
                if (target.exists()) OfflineSaveResult.Saved else OfflineSaveResult.Failed
            } catch (cancellation: CancellationException) {
                temp.delete()
                throw cancellation
            } catch (_: Throwable) {
                temp.delete()
                target.delete()
                refreshIndexLocked()
                OfflineSaveResult.Failed
            }
        }
    }

    suspend fun remove(id: String) = withContext(io) {
        if (id.isBlank()) return@withContext
        mutex.withLock {
            cacheFile(id).delete()
            refreshIndexLocked()
        }
    }

    suspend fun clear() = withContext(io) {
        mutex.withLock {
            directory.listFiles()?.forEach { file -> if (file.isFile) file.delete() }
            directory.delete()
            _entries.value = emptyList()
        }
    }

    private fun refreshIndexLocked() {
        _entries.value = cacheFiles()
            .sortedByDescending(File::lastModified)
            .mapNotNull { file ->
                val payload = readPayload(file)
                val item = payload?.item
                if (item == null || item.private || item.id.isBlank() || item.body.isNullOrBlank() ||
                    !isPublicQiitaArticle(item) || file.name != fileName(item.id)
                ) {
                    file.delete()
                    null
                } else {
                    OfflineArticleEntry(
                        id = item.id,
                        title = item.title,
                        authorId = item.user?.id.orEmpty(),
                        authorName = item.user?.name.orEmpty(),
                        createdAt = item.createdAt.orEmpty(),
                        savedAt = payload.savedAt,
                        sizeBytes = file.length(),
                    )
                }
            }
            .take(maxEntries)
    }

    private fun cacheFiles(): List<File> =
        directory.listFiles()?.filter { it.isFile && it.extension == "json" }.orEmpty()

    private fun readPayload(file: File): OfflineArticlePayload? =
        if (!file.isFile) null else runCatching { adapter.fromJson(file.readText(Charsets.UTF_8)) }.getOrNull()

    private fun cacheFile(id: String) = File(directory, fileName(id))

    private fun isPublicQiitaArticle(item: QiitaItem): Boolean = runCatching {
        val uri = android.net.Uri.parse(item.url)
        uri.scheme == "https" &&
            uri.host == "qiita.com" &&
            uri.pathSegments.size == 3 &&
            uri.pathSegments[1] == "items" &&
            uri.lastPathSegment == item.id
    }.getOrDefault(false)

    private fun fileName(id: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(id.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) } + ".json"
    }

    companion object {
        const val DIRECTORY_NAME = "offline_articles"
        const val DEFAULT_MAX_ENTRIES = 20
        const val DEFAULT_MAX_BYTES = 50L * 1024 * 1024
        const val DEFAULT_MAX_ITEM_BYTES = 8L * 1024 * 1024
    }
}
