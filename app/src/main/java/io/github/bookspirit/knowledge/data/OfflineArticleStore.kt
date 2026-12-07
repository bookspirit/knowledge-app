/*
 * Copyright 2026 bookspirit
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.bookspirit.knowledge.data

import android.content.Context
import android.net.Uri
import android.system.Os
import com.squareup.moshi.Moshi
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import java.security.MessageDigest

data class OfflineArticleEntry(
    val id: String,
    val title: String,
    val authorId: String,
    val authorName: String,
    val createdAt: String,
    val savedAt: Long,
    val sizeBytes: Long,
    val imageCount: Int = 0,
)

data class OfflineArticlePayload(
    val item: QiitaItem,
    val savedAt: Long = 0,
    val images: List<OfflineCachedImage> = emptyList(),
)

data class OfflineImageDownload(
    val bytes: ByteArray,
    val extension: String,
)

enum class OfflineSaveResult {
    Saved,
    SavedWithMissingImages,
    AlreadySaved,
    PrivateArticle,
    UnsupportedArticle,
    MissingBody,
    ItemTooLarge,
    LimitReached,
    Failed,
}

/**
 * Explicit, device-local public article copies. Article Markdown and fetched images are stored
 * under the app's private files directory. Nothing is backed up, synced, or account-scoped.
 */

class OfflineArticleStore(
    context: Context,
    moshi: Moshi,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val maxBytes: Long = DEFAULT_MAX_BYTES,
    private val maxItemBytes: Long = DEFAULT_MAX_ITEM_BYTES,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val imageDownloader: suspend (String, Long) -> OfflineImageDownload? =
        ::downloadOfflineImage,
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

    /** Returns a copy whose cached image links point to this device's local files. */
    suspend fun get(id: String): QiitaItem? = withContext(io) {
        if (id.isBlank()) return@withContext null
        mutex.withLock {
            val file = cacheFile(id)
            val payload = readPayload(file)
            if (payload == null || payload.item.id != id || payload.item.private ||
                payload.item.body.isNullOrBlank() || !isPublicQiitaArticle(payload.item)
            ) {
                file.delete()
                imageDirectory(id).deleteRecursively()
                refreshIndexLocked()
                return@withLock null
            }
            file.setLastModified(System.currentTimeMillis())
            refreshIndexLocked()
            val imagesDir = imageDirectory(id).canonicalFile
            val validImages = payload.images.mapNotNull { image ->
                val localFile = File(imagesDir, image.relativePath).canonicalFile
                if (localFile.parentFile == imagesDir && localFile.isFile && localFile.length() == image.sizeBytes) {
                    image.copy(relativePath = Uri.fromFile(localFile).toString())
                } else {
                    null
                }
            }
            payload.item.copy(
                body = OfflineImageMarkdown.replaceWithLocalFiles(payload.item.body.orEmpty(), validImages),
            )
        }
    }

    suspend fun save(item: QiitaItem, savedAt: Long = System.currentTimeMillis()): OfflineSaveResult =
        withContext(io) {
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
                refreshIndexLocked()
                if (target.exists()) return@withLock OfflineSaveResult.AlreadySaved
                if (_entries.value.size >= maxEntries) return@withLock OfflineSaveResult.LimitReached

                val basePayload = OfflineArticlePayload(item, savedAt)
                val baseBytes = adapter.toJson(basePayload).toByteArray(Charsets.UTF_8)
                if (baseBytes.size.toLong() > maxItemBytes || baseBytes.size.toLong() > maxBytes) {
                    return@withLock OfflineSaveResult.ItemTooLarge
                }

                val imageUrls = OfflineImageMarkdown.urls(item.body.orEmpty())
                val batch = imageUrls.take(MAX_IMAGES_PER_ARTICLE)
                val existingBytes = cacheFilesAndImagesSize()
                if (existingBytes + baseBytes.size > maxBytes) return@withLock OfflineSaveResult.LimitReached
                val metadataReserve = batch.sumOf { it.toByteArray(Charsets.UTF_8).size.toLong() * 6 + IMAGE_METADATA_OVERHEAD }
                var remainingBytes = minOf(
                    maxItemBytes - baseBytes.size - metadataReserve,
                    maxBytes - existingBytes - baseBytes.size - metadataReserve,
                ).coerceAtLeast(0)
                val images = mutableListOf<OfflineCachedImage>()
                var imagesDirectoryCreated = false
                val started = System.nanoTime()

                try {
                    for (remoteUrl in batch) {
                        currentCoroutineContext().ensureActive()
                        if (TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - started) >= 45) break
                        val requestLimit = minOf(MAX_IMAGE_BYTES, remainingBytes)
                        if (requestLimit <= 0) continue
                        val downloaded = try {
                            imageDownloader(remoteUrl, requestLimit)
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (_: Throwable) {
                            null
                        }
                        if (downloaded == null || downloaded.bytes.isEmpty() ||
                            downloaded.bytes.size.toLong() > requestLimit ||
                            downloaded.extension !in SAFE_IMAGE_EXTENSIONS
                        ) {
                            continue
                        }
                        val imagesDirectory = imageDirectory(item.id)
                        if (!imagesDirectory.exists() && !imagesDirectory.mkdirs()) continue
                        imagesDirectoryCreated = true
                        val fileName = OfflineImageMarkdown.fileNameFor(remoteUrl, downloaded.extension)
                        val imageFile = File(imagesDirectory, fileName)
                        if (!writeAtomically(imageFile, downloaded.bytes)) continue
                        images += OfflineCachedImage(
                            remoteUrl = remoteUrl,
                            relativePath = fileName,
                            sizeBytes = downloaded.bytes.size.toLong(),
                        )
                        remainingBytes -= downloaded.bytes.size
                    }

                    val payload = OfflineArticlePayload(item, savedAt, images)
                    val bytes = adapter.toJson(payload).toByteArray(Charsets.UTF_8)
                    val imageBytes = images.sumOf { it.sizeBytes }
                    val totalForItem = bytes.size + imageBytes
                    if (totalForItem > maxItemBytes || totalForItem > maxBytes ||
                        cacheFilesAndImagesSize() - imageBytes + totalForItem > maxBytes
                    ) {
                        imageDirectory(item.id).deleteRecursively()
                        return@withLock if (baseBytes.size.toLong() > maxItemBytes) {
                            OfflineSaveResult.ItemTooLarge
                        } else {
                            OfflineSaveResult.LimitReached
                        }
                    }

                    val written = writeAtomically(target, bytes)
                    if (!written) {
                        if (imagesDirectoryCreated) imageDirectory(item.id).deleteRecursively()
                        return@withLock OfflineSaveResult.Failed
                    }
                    target.setLastModified(savedAt)
                    refreshIndexLocked()
                    if (!target.exists()) {
                        imageDirectory(item.id).deleteRecursively()
                        OfflineSaveResult.Failed
                    } else if (images.size < imageUrls.size) {
                        OfflineSaveResult.SavedWithMissingImages
                    } else {
                        OfflineSaveResult.Saved
                    }
                } catch (cancellation: CancellationException) {
                    target.delete()
                    imageDirectory(item.id).deleteRecursively()
                    throw cancellation
                } catch (_: Throwable) {
                    target.delete()
                    imageDirectory(item.id).deleteRecursively()
                    refreshIndexLocked()
                    OfflineSaveResult.Failed
                }
            }
        }

    suspend fun remove(id: String) = withContext(io) {
        if (id.isBlank()) return@withContext
        mutex.withLock {
            cacheFile(id).delete()
            imageDirectory(id).deleteRecursively()
            refreshIndexLocked()
        }
    }

    suspend fun clear() = withContext(io) {
        mutex.withLock {
            directory.deleteRecursively()
            _entries.value = emptyList()
        }
    }

    private fun refreshIndexLocked() {
        val validEntries = cacheFiles()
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
                    val imageDirectory = imageDirectory(item.id)
                    val validImageCount = payload.images.count { image ->
                        val imageFile = File(imageDirectory, image.relativePath).canonicalFile
                        imageFile.parentFile == imageDirectory.canonicalFile &&
                            imageFile.isFile && imageFile.length() == image.sizeBytes
                    }
                    OfflineArticleEntry(
                        id = item.id,
                        title = item.title,
                        authorId = item.user?.id.orEmpty(),
                        authorName = item.user?.name.orEmpty(),
                        createdAt = item.createdAt.orEmpty(),
                        savedAt = payload.savedAt,
                        sizeBytes = file.length() + directorySize(imageDirectory),
                        imageCount = validImageCount,
                    )
                }
            }
        _entries.value = validEntries

        directory.listFiles()?.filter { it.isDirectory && it.name.endsWith(IMAGE_DIRECTORY_SUFFIX) }
            ?.forEach { imageDir ->
                val idHash = imageDir.name.removeSuffix(IMAGE_DIRECTORY_SUFFIX)
                if (validEntries.none { fileName(it.id).removeSuffix(".json") == idHash }) {
                    imageDir.deleteRecursively()
                }
            }
    }

    private fun cacheFiles(): List<File> =
        directory.listFiles()?.filter { it.isFile && it.extension == "json" }.orEmpty()

    private fun cacheFilesAndImagesSize(): Long =
        directory.listFiles()?.sumOf { file -> if (file.isDirectory) directorySize(file) else file.length() } ?: 0L

    private fun directorySize(file: File): Long =
        if (!file.isDirectory) file.length() else file.listFiles()?.sumOf(::directorySize) ?: 0L

    private fun readPayload(file: File): OfflineArticlePayload? =
        if (!file.isFile) null else runCatching { adapter.fromJson(file.readText(Charsets.UTF_8)) }.getOrNull()

    private fun cacheFile(id: String) = File(directory, fileName(id))

    private fun imageDirectory(id: String) =
        File(directory, fileName(id).removeSuffix(".json") + IMAGE_DIRECTORY_SUFFIX)

    private fun writeAtomically(target: File, bytes: ByteArray): Boolean {
        val temp = File.createTempFile("${target.name}.", ".tmp", target.parentFile)
        return try {
            FileOutputStream(temp).use { stream ->
                stream.write(bytes)
                stream.fd.sync()
            }
            Os.rename(temp.absolutePath, target.absolutePath)
            true
        } catch (_: Throwable) {
            temp.delete()
            false
        }
    }

    private fun isPublicQiitaArticle(item: QiitaItem): Boolean = runCatching {
        val uri = Uri.parse(item.url)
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
        const val MAX_IMAGES_PER_ARTICLE = 20
        const val MAX_IMAGE_BYTES = 2L * 1024 * 1024
        private const val IMAGE_DIRECTORY_SUFFIX = ".images"
        private const val IMAGE_METADATA_OVERHEAD = 256L
        private val SAFE_IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "avif", "bmp")
    }
}

private suspend fun downloadOfflineImage(url: String, maxBytes: Long): OfflineImageDownload? {
    if (!OfflineImageMarkdown.isSafeHttpsUrl(url) || maxBytes <= 0) return null
    var current = url
    repeat(MAX_IMAGE_REDIRECTS + 1) { redirect ->
        currentCoroutineContext().ensureActive()
        if (!OfflineImageMarkdown.isSafeHttpsUrl(current)) return null
        val request = Request.Builder().url(current)
            .header("Accept", "image/avif,image/webp,image/png,image/jpeg,image/gif,image/*;q=0.8").build()
        offlineImageClient.newCall(request).execute().use { response ->
            val status = response.code
            if (status in 300..399 && redirect < MAX_IMAGE_REDIRECTS) {
                val location = response.header("Location") ?: return null
                current = response.request.url.resolve(location)?.toString() ?: return null
                return@repeat
            }
            if (status != 200) return null
            val contentType = response.header("Content-Type")?.substringBefore(';')?.trim()?.lowercase() ?: return null
            val extension = when (contentType) {
                "image/png" -> "png"
                "image/jpeg", "image/jpg" -> "jpg"
                "image/gif" -> "gif"
                "image/webp" -> "webp"
                "image/avif" -> "avif"
                "image/bmp" -> "bmp"
                else -> return null
            }
            val body = response.body ?: return null
            if (body.contentLength() > maxBytes) return null
            val output = ByteArrayOutputStream()
            body.byteStream().use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (output.size().toLong() + count > maxBytes) return null
                    output.write(buffer, 0, count)
                }
            }
            return OfflineImageDownload(output.toByteArray(), extension)
        }
    }
    return null
}

private const val MAX_IMAGE_REDIRECTS = 3

/** No Qiita authorization or cookie interceptor is attached to third-party image downloads. */
private val offlineImageClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .followRedirects(false)
        .cookieJar(CookieJar.NO_COOKIES)
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> =
                Dns.SYSTEM.lookup(hostname).also { addresses ->
                    if (addresses.isEmpty() || addresses.any { !isPublicImageAddress(it) }) {
                        throw UnknownHostException("Image destination is not public")
                    }
                }
        })
        .build()
}

internal fun isPublicImageAddress(address: InetAddress): Boolean {
    if (address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
        address.isSiteLocalAddress || address.isMulticastAddress
    ) return false
    val bytes = address.address
    if (bytes.size == 16 && (bytes[0].toInt() and 0xfe) == 0xfc) return false
    if (bytes.size == 4) {
        val first = bytes[0].toInt() and 0xff
        val second = bytes[1].toInt() and 0xff
        if (first == 0 || first >= 224 || (first == 100 && second in 64..127)) return false
    }
    return true
}
