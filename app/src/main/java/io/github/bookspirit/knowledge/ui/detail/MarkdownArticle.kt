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

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.coil3.Coil3ImageTransformerImpl
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownBulletList
import com.mikepenz.markdown.compose.elements.MarkdownCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownOrderedList
import com.mikepenz.markdown.compose.elements.MarkdownParagraph
import com.mikepenz.markdown.compose.elements.MarkdownText
import com.mikepenz.markdown.compose.elements.listDepth
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.model.rememberMarkdownState
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxThemes
import io.github.bookspirit.knowledge.util.QiitaMarkdownPreprocessor
import kotlinx.coroutines.launch
import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownTokenTypes

/**
 * Compose-native Markdown reader tuned for long Qiita articles:
 * syntax-highlighted fences with a copy header, GFM tables, images via Coil and
 * reader-sized typography controlled by the in-app text size setting.
 */

@Composable
fun QiitaMarkdown(
    markdown: String,
    textScale: Float,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onOpenLink: (String) -> Unit,
) {
    val bodySize = (if (compact) 14.sp else 16.sp) * textScale
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = bodySize,
        lineHeight = bodySize * 1.65f,
    )
    val codeSize = (if (compact) 12.sp else 13.sp) * textScale
    val typography = markdownTypography(
        h1 = MaterialTheme.typography.headlineMedium.copy(
            fontSize = 27.sp * textScale,
            lineHeight = 34.sp * textScale,
            fontWeight = FontWeight.Bold,
        ),
        h2 = MaterialTheme.typography.headlineSmall.copy(
            fontSize = 23.sp * textScale,
            lineHeight = 30.sp * textScale,
            fontWeight = FontWeight.Bold,
        ),
        h3 = MaterialTheme.typography.titleLarge.copy(
            fontSize = 19.sp * textScale,
            lineHeight = 26.sp * textScale,
            fontWeight = FontWeight.SemiBold,
        ),
        h4 = MaterialTheme.typography.titleMedium.copy(
            fontSize = 17.sp * textScale,
            lineHeight = 24.sp * textScale,
        ),
        h5 = MaterialTheme.typography.titleSmall.copy(
            fontSize = 16.sp * textScale,
            lineHeight = 22.sp * textScale,
        ),
        h6 = MaterialTheme.typography.labelLarge.copy(
            fontSize = 15.sp * textScale,
            lineHeight = 21.sp * textScale,
        ),
        text = bodyStyle,
        paragraph = bodyStyle,
        ordered = bodyStyle,
        bullet = bodyStyle,
        list = bodyStyle,
        code = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = codeSize,
            lineHeight = codeSize * 1.5f,
        ),
        inlineCode = bodyStyle.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = bodySize * 0.92f,
        ),
        quote = bodyStyle.copy(
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        table = bodyStyle.copy(fontSize = bodySize * 0.94f),
        textLink = TextLinkStyles(
            style = SpanStyle(
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
            ),
        ),
    )

    val colors = markdownColor(
        text = MaterialTheme.colorScheme.onSurface,
        codeBackground = MaterialTheme.colorScheme.surfaceVariant,
        inlineCodeBackground = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        dividerColor = MaterialTheme.colorScheme.outlineVariant,
        tableBackground = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        highlightText = MaterialTheme.colorScheme.onPrimaryContainer,
        highlightBackground = MaterialTheme.colorScheme.primaryContainer,
    )

    val processed = remember(markdown) { QiitaMarkdownPreprocessor.preprocess(markdown) }
    val markdownState = rememberMarkdownState(processed, retainState = true)
    val headings = remember(processed) { MarkdownAnchors.headings(processed) }
    val headingsByOffset = remember(headings) { headings.associateBy { it.offset } }
    val headingRequesters = remember { mutableMapOf<String, BringIntoViewRequester>() }
    val scope = rememberCoroutineScope()
    // Qiita renders a single source newline as a hard line break (breaks: true),
    // unlike plain GFM. This matters for manually written anchor tables of contents.
    val annotator = remember {
        markdownAnnotator(markdownAnnotatorConfig(eolAsNewLine = true))
    }
    // The renderer's default highlighter follows the system theme; follow the
    // in-app theme instead so forced dark/light mode keeps readable code.
    val codeDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val highlightsBuilder = remember(codeDark) {
        Highlights.Builder().theme(SyntaxThemes.default(darkMode = codeDark))
    }
    val components = remember(highlightsBuilder, textScale, headingsByOffset) {
        markdownComponents(
            paragraph = { model ->
                MarkdownParagraph(
                    content = model.content,
                    node = model.node,
                    modifier = Modifier.fillMaxWidth(),
                    style = model.typography.paragraph,
                )
            },
            heading1 = { model -> AnchoredHeading(model, typography.h1, MarkdownTokenTypes.ATX_CONTENT, headingsByOffset, headingRequesters) },
            heading2 = { model -> AnchoredHeading(model, typography.h2, MarkdownTokenTypes.ATX_CONTENT, headingsByOffset, headingRequesters) },
            heading3 = { model -> AnchoredHeading(model, typography.h3, MarkdownTokenTypes.ATX_CONTENT, headingsByOffset, headingRequesters) },
            heading4 = { model -> AnchoredHeading(model, typography.h4, MarkdownTokenTypes.ATX_CONTENT, headingsByOffset, headingRequesters) },
            heading5 = { model -> AnchoredHeading(model, typography.h5, MarkdownTokenTypes.ATX_CONTENT, headingsByOffset, headingRequesters) },
            heading6 = { model -> AnchoredHeading(model, typography.h6, MarkdownTokenTypes.ATX_CONTENT, headingsByOffset, headingRequesters) },
            setextHeading1 = { model -> AnchoredHeading(model, typography.h1, MarkdownTokenTypes.SETEXT_CONTENT, headingsByOffset, headingRequesters) },
            setextHeading2 = { model -> AnchoredHeading(model, typography.h2, MarkdownTokenTypes.SETEXT_CONTENT, headingsByOffset, headingRequesters) },
            orderedList = { model ->
                MarkdownOrderedList(
                    content = model.content,
                    node = model.node,
                    style = model.typography.ordered,
                    depth = model.listDepth,
                    listModifier = { Modifier.weight(1f) },
                )
            },
            unorderedList = { model ->
                MarkdownBulletList(
                    content = model.content,
                    node = model.node,
                    style = model.typography.bullet,
                    depth = model.listDepth,
                    listModifier = { Modifier.weight(1f) },
                )
            },
            codeFence = { model ->
                MarkdownCodeFence(
                    content = model.content,
                    node = model.node,
                    style = model.typography.code,
                ) { code, language, _ ->
                    val kind = MarkdownWebBlockKind.fromLanguage(language)
                    if (kind != null && code.length <= MAX_WEB_BLOCK_SOURCE_CHARS) {
                        MarkdownWebBlock(
                            kind = kind,
                            source = code,
                            textScale = textScale,
                            testTag = "markdown_${kind.name.lowercase()}_block",
                        )
                    } else {
                        MarkdownHighlightedCodeFence(
                            content = model.content,
                            node = model.node,
                            style = model.typography.code,
                            highlightsBuilder = highlightsBuilder,
                            showHeader = true,
                        )
                    }
                }
            },
            codeBlock = { model ->
                MarkdownCodeBlock(
                    content = model.content,
                    node = model.node,
                    style = model.typography.code,
                ) { code, language, _ ->
                    val kind = MarkdownWebBlockKind.fromLanguage(language)
                    if (kind != null && code.length <= MAX_WEB_BLOCK_SOURCE_CHARS) {
                        MarkdownWebBlock(
                            kind = kind,
                            source = code,
                            textScale = textScale,
                            testTag = "markdown_${kind.name.lowercase()}_block",
                        )
                    } else {
                        MarkdownHighlightedCodeBlock(
                            content = model.content,
                            node = model.node,
                            style = model.typography.code,
                            highlightsBuilder = highlightsBuilder,
                            showHeader = true,
                        )
                    }
                }
            },
        )
    }

    val linkHandler = remember(onOpenLink, headings) {
        object : UriHandler {
            override fun openUri(uri: String) {
                if (uri.startsWith("#")) {
                    val fragment = Uri.decode(uri.removePrefix("#"))
                    val heading = headings.firstOrNull { MarkdownAnchors.matches(fragment, it) }
                    val requester = heading?.let { headingRequesters[it.slug] }
                    if (requester != null) {
                        scope.launch { requester.bringIntoView() }
                    }
                    return
                }
                onOpenLink(uri)
            }
        }
    }

    CompositionLocalProvider(LocalUriHandler provides linkHandler) {
        Markdown(
            markdownState = markdownState,
            colors = colors,
            typography = typography,
            components = components,
            imageTransformer = Coil3ImageTransformerImpl,
            annotator = annotator,
            modifier = modifier.fillMaxWidth(),
            loading = { loadingModifier ->
                Box(
                    modifier = loadingModifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                    )
                }
            },
        )
    }
}

@Composable
private fun AnchoredHeading(
    model: MarkdownComponentModel,
    style: TextStyle,
    contentChildType: IElementType,
    headingsByOffset: Map<Int, MarkdownHeading>,
    requesters: MutableMap<String, BringIntoViewRequester>,
) {
    val heading = headingsByOffset[model.node.startOffset]
    val requester = remember(model.node.startOffset) { BringIntoViewRequester() }
    DisposableEffect(heading?.slug) {
        if (heading != null) requesters[heading.slug] = requester
        onDispose {
            if (heading != null && requesters[heading.slug] === requester) {
                requesters.remove(heading.slug)
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester),
    ) {
        MarkdownText(
            content = model.content,
            node = model.node,
            style = style,
            modifier = Modifier.semantics { heading() },
            contentChildType = contentChildType,
        )
    }
}
