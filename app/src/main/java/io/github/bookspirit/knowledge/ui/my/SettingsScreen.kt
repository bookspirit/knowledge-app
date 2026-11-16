package io.github.bookspirit.knowledge.ui.my

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.ThemeMode
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun SettingsScreen(navController: NavHostController) {
    val preferences = (LocalContext.current.applicationContext as KnowledgeApplication).container.preferences
    val themeMode by preferences.themeMode.collectAsStateWithLifecycle()
    val textScale by preferences.textScale.collectAsStateWithLifecycle()
    SettingsContent(
        themeMode = themeMode,
        textScale = textScale,
        onThemeModeChange = preferences::setThemeMode,
        onTextScaleChange = preferences::setTextScale,
        onBack = { navController.popBackStack() },
    )
}

@Composable
internal fun SettingsContent(
    themeMode: ThemeMode,
    textScale: Float,
    onThemeModeChange: (ThemeMode) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        KnowledgeTopBar(title = stringResource(R.string.my_tab_settings), onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
            Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        label = { Text(stringResource(when (mode) {
                            ThemeMode.System -> R.string.theme_system
                            ThemeMode.Light -> R.string.theme_light
                            ThemeMode.Dark -> R.string.theme_dark
                        })) },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.settings_text_size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                FilterChip(selected = textScale < 0.95f, onClick = { onTextScaleChange(0.9f) }, label = { Text(stringResource(R.string.font_small)) })
                FilterChip(selected = textScale in 0.95f..1.05f, onClick = { onTextScaleChange(1f) }, label = { Text(stringResource(R.string.font_standard)) })
                FilterChip(selected = textScale > 1.05f, onClick = { onTextScaleChange(1.15f) }, label = { Text(stringResource(R.string.font_large)) })
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    KnowledgeTheme { SettingsContent(ThemeMode.System, 1f, {}, {}, {}) }
}
