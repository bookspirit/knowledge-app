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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { System, Light, Dark }

/**
 * Small preference store for reader-facing settings. Values are exposed as
 * StateFlows so Compose observes changes without a lifecycle dependency.
 */

class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("knowledge_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _textScale = MutableStateFlow(prefs.getFloat(KEY_TEXT_SCALE, 1f))
    val textScale: StateFlow<Float> = _textScale.asStateFlow()

    private val _recentSearches = MutableStateFlow(readSearches())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun setTextScale(scale: Float) {
        val safe = scale.coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE)
        prefs.edit().putFloat(KEY_TEXT_SCALE, safe).apply()
        _textScale.value = safe
    }

    fun addSearch(query: String) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        val next = buildList {
            add(normalized)
            addAll(_recentSearches.value.filterNot { it.equals(normalized, ignoreCase = true) })
        }.take(MAX_SEARCHES)
        prefs.edit().putString(KEY_SEARCHES, next.joinToString(SEARCH_SEPARATOR)).apply()
        _recentSearches.value = next
    }

    fun clearSearches() {
        prefs.edit().remove(KEY_SEARCHES).apply()
        _recentSearches.value = emptyList()
    }

    private fun readThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, null) ?: return ThemeMode.System
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.System)
    }

    private fun readSearches(): List<String> {
        val raw = prefs.getString(KEY_SEARCHES, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split(SEARCH_SEPARATOR).filter { it.isNotBlank() }.take(MAX_SEARCHES)
    }

    companion object {
        const val MIN_TEXT_SCALE = 0.85f
        const val MAX_TEXT_SCALE = 1.3f
        private const val KEY_THEME = "theme_mode"
        private const val KEY_TEXT_SCALE = "text_scale"
        private const val KEY_SEARCHES = "recent_searches"
        private const val MAX_SEARCHES = 8
        private const val SEARCH_SEPARATOR = "\u0000"
    }
}
