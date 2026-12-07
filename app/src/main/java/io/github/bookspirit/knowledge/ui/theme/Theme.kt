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

package io.github.bookspirit.knowledge.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.bookspirit.knowledge.data.ThemeMode

private val QiitaGreen = Color(0xFF2E7D32)
private val QiitaGreenLight = Color(0xFF9CD67D)
private val QiitaDeepGreen = Color(0xFF1B5E20)

private val LightColors = lightColorScheme(
    primary = QiitaGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF092100),
    secondary = Color(0xFF00695C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB2DFDB),
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = Color(0xFF55C500),
    onTertiary = Color(0xFF0A2A00),
    background = Color(0xFFFBFDF7),
    onBackground = Color(0xFF1A1C19),
    surface = Color(0xFFFBFDF7),
    onSurface = Color(0xFF1A1C19),
    surfaceVariant = Color(0xFFE1E4DA),
    onSurfaceVariant = Color(0xFF44483F),
    outline = Color(0xFF74796E),
    outlineVariant = Color(0xFFC4C8BD),
    error = Color(0xFFBA1A1A),
)

private val DarkColors = darkColorScheme(
    primary = QiitaGreenLight,
    onPrimary = Color(0xFF0B3900),
    primaryContainer = Color(0xFF1F5B12),
    onPrimaryContainer = Color(0xFFB7F397),
    secondary = Color(0xFF80CBC4),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF005048),
    onSecondaryContainer = Color(0xFFA7F2E9),
    tertiary = Color(0xFF8BD65E),
    onTertiary = Color(0xFF103800),
    background = Color(0xFF11140E),
    onBackground = Color(0xFFE2E3DC),
    surface = Color(0xFF11140E),
    onSurface = Color(0xFFE2E3DC),
    surfaceVariant = Color(0xFF42493E),
    onSurfaceVariant = Color(0xFFC2C9BB),
    outline = Color(0xFF8C9386),
    outlineVariant = Color(0xFF42493E),
    error = Color(0xFFFFB4AB),
)

@Composable
fun KnowledgeTheme(
    themeMode: ThemeMode = ThemeMode.System,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MaterialTheme.typography,
        content = content,
    )
}
