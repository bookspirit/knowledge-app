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

import java.net.URI
import java.security.MessageDigest
import com.mikepenz.markdown.model.ReferenceLinkHandlerImpl
import com.mikepenz.markdown.utils.getUnescapedTextInNode
import com.mikepenz.markdown.utils.resolveImageAlt
import com.mikepenz.markdown.utils.resolveImageLink
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.MarkdownParser
import org.intellij.markdown.parser.CancellationToken

data class OfflineCachedImage(
    val remoteUrl: String,
    val relativePath: String,
    val sizeBytes: Long,
)

/** Markdown image URL extraction and substitution for explicitly saved offline articles. */

internal object OfflineImageMarkdown {
    fun urls(markdown: String): List<String> =
        imageTargets(markdown).map { it.url }.filter(::isSafeHttpsUrl).distinct()

    fun replaceWithLocalFiles(markdown: String, images: List<OfflineCachedImage>): String {
        val localByUrl = images.associate { it.remoteUrl to it.relativePath }
        if (localByUrl.isEmpty()) return markdown
        val result = StringBuilder(markdown)
        imageTargets(markdown).asReversed().forEach { target ->
            val local = localByUrl[target.url] ?: return@forEach
            val fileUri = URI.create(local).toASCIIString()
            val replacement = if (target.alt == null) fileUri else "![${target.alt}](<$fileUri>)"
            result.replace(target.start, target.end, replacement)
        }
        return result.toString()
    }

    private data class ImageTarget(val url: String, val start: Int, val end: Int, val alt: String? = null)

    private fun imageTargets(markdown: String): List<ImageTarget> {
        val root = MarkdownParser(GFMFlavourDescriptor(), cancellationToken = CancellationToken.NonCancellable)
            .buildMarkdownTreeFromString(markdown as CharSequence)
        val nodes = mutableListOf<ASTNode>()
        fun collect(node: ASTNode) {
            nodes += node
            node.children.forEach(::collect)
        }
        collect(root)
        val references = ReferenceLinkHandlerImpl()
        nodes.filter { it.type == MarkdownElementTypes.LINK_DEFINITION }.forEach { definition ->
            val label = definition.children.firstOrNull { it.type == MarkdownElementTypes.LINK_LABEL }
            val destination = definition.children.firstOrNull { it.type == MarkdownElementTypes.LINK_DESTINATION }
            if (label != null && destination != null) {
                references.store(label.getUnescapedTextInNode(markdown), destination.getUnescapedTextInNode(markdown))
            }
        }
        return nodes.filter { it.type == MarkdownElementTypes.IMAGE }.mapNotNull { image ->
            val url = image.resolveImageLink(markdown, references)?.removeSurrounding("<", ">")
                ?: return@mapNotNull null
            val destination = image.children.flatMap { it.children }
                .firstOrNull { it.type == MarkdownElementTypes.LINK_DESTINATION }
            if (destination != null) {
                val angle = markdown[destination.startOffset] == '<'
                ImageTarget(url, destination.startOffset + if (angle) 1 else 0, destination.endOffset - if (angle) 1 else 0)
            } else {
                val alt = image.resolveImageAlt(markdown).orEmpty().replace("\\", "\\\\").replace("]", "\\]")
                ImageTarget(url, image.startOffset, image.endOffset, alt)
            }
        }
    }

    fun fileNameFor(url: String, extension: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        val name = digest.joinToString("") { byte -> "%02x".format(byte) }
        return "$name.$extension"
    }

    fun isSafeHttpsUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return@runCatching false
        uri.scheme.equals("https", ignoreCase = true) &&
            uri.userInfo == null &&
            uri.port in setOf(-1, 443) &&
            host != "localhost" &&
            !host.endsWith(".localhost") &&
            !host.endsWith(".local") &&
            !host.contains(':') &&
            !host.matches(Regex("""\d{1,3}(\.\d{1,3}){3}"""))
    }.getOrDefault(false)
}
