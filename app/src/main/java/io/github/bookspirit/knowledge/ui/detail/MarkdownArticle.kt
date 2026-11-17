package io.github.bookspirit.knowledge.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.coil3.Coil3ImageTransformerImpl
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.rememberMarkdownState
import dev.snipme.highlights.Highlights
import io.github.bookspirit.knowledge.util.QiitaMarkdownPreprocessor
import dev.snipme.highlights.model.SyntaxThemes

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
    // The renderer's default highlighter follows the system theme; follow the
    // in-app theme instead so forced dark/light mode keeps readable code.
    val codeDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val highlightsBuilder = remember(codeDark) {
        Highlights.Builder().theme(SyntaxThemes.default(darkMode = codeDark))
    }
    val components = remember(highlightsBuilder, textScale) {
        markdownComponents(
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

    val linkHandler = remember(onOpenLink) {
        object : UriHandler {
            override fun openUri(uri: String) = onOpenLink(uri)
        }
    }

    CompositionLocalProvider(LocalUriHandler provides linkHandler) {
        Markdown(
            markdownState = markdownState,
            colors = colors,
            typography = typography,
            components = components,
            imageTransformer = Coil3ImageTransformerImpl,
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
