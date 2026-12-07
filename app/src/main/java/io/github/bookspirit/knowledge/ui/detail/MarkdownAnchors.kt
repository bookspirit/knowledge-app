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

package io.github.bookspirit.knowledge.ui.detail

import com.mikepenz.markdown.utils.getUnescapedTextInNode
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.findChildOfType
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.MarkdownParser

data class MarkdownHeading(
    val offset: Int,
    val level: Int,
    val text: String,
    val slug: String,
)

/**
 * Builds stable heading anchors from the same Markdown AST the renderer uses.
 * Qiita's manual tables of contents link to `#...` fragments, so slugs follow the
 * GitHub/Qiita conventions: lowercase, punctuation removed, spaces become hyphens,
 * and duplicate headings get `-1`, `-2` suffixes.
 */

internal object MarkdownAnchors {
    private val headingTypes = mapOf(
        MarkdownElementTypes.ATX_1 to (1 to MarkdownTokenTypes.ATX_CONTENT),
        MarkdownElementTypes.ATX_2 to (2 to MarkdownTokenTypes.ATX_CONTENT),
        MarkdownElementTypes.ATX_3 to (3 to MarkdownTokenTypes.ATX_CONTENT),
        MarkdownElementTypes.ATX_4 to (4 to MarkdownTokenTypes.ATX_CONTENT),
        MarkdownElementTypes.ATX_5 to (5 to MarkdownTokenTypes.ATX_CONTENT),
        MarkdownElementTypes.ATX_6 to (6 to MarkdownTokenTypes.ATX_CONTENT),
        MarkdownElementTypes.SETEXT_1 to (1 to MarkdownTokenTypes.SETEXT_CONTENT),
        MarkdownElementTypes.SETEXT_2 to (2 to MarkdownTokenTypes.SETEXT_CONTENT),
    )

    fun headings(markdown: String): List<MarkdownHeading> {
        if (markdown.isBlank()) return emptyList()
        val root = MarkdownParser(
            GFMFlavourDescriptor(),
            cancellationToken = CancellationToken.NonCancellable,
        ).buildMarkdownTreeFromString(markdown as CharSequence)
        val result = mutableListOf<MarkdownHeading>()
        val usedSlugs = mutableMapOf<String, Int>()

        fun visit(node: ASTNode) {
            val heading = headingTypes[node.type]
            if (heading != null) {
                val text = headingText(node, markdown, heading.second)
                if (text.isNotBlank()) {
                    val base = slugify(text).ifBlank { "section" }
                    val seen = usedSlugs.getOrDefault(base, 0)
                    usedSlugs[base] = seen + 1
                    result += MarkdownHeading(
                        offset = node.startOffset,
                        level = heading.first,
                        text = text,
                        slug = if (seen == 0) base else "$base-$seen",
                    )
                }
            }
            node.children.forEach(::visit)
        }
        visit(root)
        return result
    }

    fun slugify(value: String): String {
        val plain = plainHeadingText(value)
        val out = StringBuilder(plain.length)
        var lastWasHyphen = false
        plain.lowercase().forEach { character ->
            when {
                character.isLetterOrDigit() || character == '_' -> {
                    out.append(character)
                    lastWasHyphen = false
                }
                character == '-' || character.isWhitespace() -> {
                    if (!lastWasHyphen && out.isNotEmpty()) out.append('-')
                    lastWasHyphen = true
                }
            }
        }
        return out.toString().trim('-')
    }

    fun matches(fragment: String, heading: MarkdownHeading): Boolean {
        val raw = fragment.removePrefix("#").trim()
        val candidate = runCatching {
            java.net.URLDecoder.decode(raw, Charsets.UTF_8.name())
        }.getOrDefault(raw)
        return candidate == heading.slug ||
            slugify(candidate) == heading.slug ||
            normalizeText(candidate) == normalizeText(heading.text)
    }

    private fun headingText(node: ASTNode, markdown: String, contentType: org.intellij.markdown.IElementType): String {
        val content = node.findChildOfType(contentType)?.getUnescapedTextInNode(markdown)
            ?: node.getUnescapedTextInNode(markdown)
        return plainHeadingText(content)
            .removePrefix("#")
            .trim()
            .trimEnd('#')
            .trim()
    }

    private fun plainHeadingText(value: String): String =
        value
            .replace(Regex("""!?\[([^\]]*)]\([^)]*\)"""), "$1")
            .replace(Regex("""[*_`~]"""), "")
            .trim()

    private fun normalizeText(value: String): String =
        value.lowercase().filter { it.isLetterOrDigit() }
}
