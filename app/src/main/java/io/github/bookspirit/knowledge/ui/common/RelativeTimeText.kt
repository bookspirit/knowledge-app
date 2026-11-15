package io.github.bookspirit.knowledge.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.util.RelativeTime
import io.github.bookspirit.knowledge.util.TimeFormat

@Composable
fun RelativeTimeText(
    iso: String?,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val relative = remember(iso) { TimeFormat.relative(iso) } ?: return
    val text = when (relative) {
        RelativeTime.JustNow -> stringResource(R.string.just_now)
        is RelativeTime.Minutes -> stringResource(R.string.minutes_ago, relative.value)
        is RelativeTime.Hours -> stringResource(R.string.hours_ago, relative.value)
        is RelativeTime.Days -> stringResource(R.string.days_ago, relative.value)
        is RelativeTime.Date -> relative.text
    }
    Text(text = text, modifier = modifier, style = style, color = color)
}
