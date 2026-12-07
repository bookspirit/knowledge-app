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

package io.github.bookspirit.knowledge.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SearchFiltersUiTest {
    @get:Rule val compose = createDeviceComposeRule()
    private val requests = mutableListOf<String>()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    private fun queryLabel(query: String) = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.search_query_label, query)

    @Composable
    private fun Page(initialQuery: String = "Compose") {
        val scope = rememberCoroutineScope()
        val controller = remember(scope) {
            SearchController(scope, { _, query -> requests += query; ApiResult.Success(emptyList()) }, {})
        }
        val state by controller.state.collectAsState()
        val query by controller.query.collectAsState()
        val issues by controller.issues.collectAsState()
        SearchPage(initialQuery, state, query, issues, controller::start, controller::clearIssues, {}, controller::loadMore, controller::retry, {})
    }

    private fun openFilters() { compose.onNodeWithTag("search_filters_entry").performClick() }
    private fun input(tag: String, value: String) { compose.onNodeWithTag(tag).performScrollTo().performTextReplacement(value) }
    private fun apply() { compose.onNodeWithText(text(R.string.search_filters_apply)).performClick() }
    private fun setTag() { openFilters(); input("filter_tag", "Kotlin"); apply() }

    @Test
    fun applyAndClearFiltersPreservesTheRawQuery() {
        compose.setContent { KnowledgeTheme { Page() } }
        setTag()
        compose.onNodeWithText(queryLabel("Compose tag:Kotlin")).assertIsDisplayed()
        compose.onNodeWithText(InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.search_filters_active, 1)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.search_filters_clear)).performClick()
        compose.onNodeWithText(queryLabel("Compose")).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("Compose", "Compose tag:Kotlin", "Compose"), requests) }
    }

    @Test
    fun cancelDiscardsTheDraftWithoutIssuingARequest() {
        compose.setContent { KnowledgeTheme { Page() } }
        openFilters()
        input("filter_tag", "Kotlin")
        compose.onNodeWithText(text(R.string.cancel)).performClick()
        openFilters()
        compose.onNodeWithTag("search_filter_preview").assertTextEquals("Compose")
        compose.runOnIdle { assertEquals(listOf("Compose"), requests) }
    }

    @Test
    fun resetOnlyChangesDraftUntilApplied() {
        compose.setContent { KnowledgeTheme { Page() } }
        setTag()
        openFilters()
        compose.onNodeWithText(text(R.string.search_filters_reset)).performScrollTo().performClick()
        compose.onNodeWithTag("search_filter_preview").assertTextEquals("Compose")
        compose.onNodeWithText(text(R.string.cancel)).performClick()
        compose.onNodeWithText(queryLabel("Compose tag:Kotlin")).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("Compose", "Compose tag:Kotlin"), requests) }
    }

    @Test
    fun invalidTagDisablesApplyAndDoesNotSearch() {
        compose.setContent { KnowledgeTheme { Page() } }
        openFilters()
        input("filter_tag", "Kotlin user:other")
        compose.onNodeWithText(text(R.string.search_filters_apply)).assertIsNotEnabled()
        compose.runOnIdle { assertEquals(listOf("Compose"), requests) }
    }

    @Test
    fun orQueryCannotBeSilentlyMerged() {
        compose.setContent { KnowledgeTheme { Page("Ruby OR Rails") } }
        openFilters()
        input("filter_tag", "Kotlin")
        compose.onNodeWithText(text(R.string.search_filter_or)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.search_filters_apply)).assertIsNotEnabled()
        compose.runOnIdle { assertEquals(listOf("Ruby OR Rails"), requests) }
    }

    @Test
    fun reversedDatesDisableApply() {
        compose.setContent { KnowledgeTheme { Page() } }
        openFilters()
        input("filter_from", "2026-02-02")
        input("filter_through", "2026-02-01")
        compose.onNodeWithText(text(R.string.search_filter_reversed_dates)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.search_filters_apply)).assertIsNotEnabled()
    }

    @Test
    fun stockThresholdPreviewUsesInclusiveMinimum() {
        compose.setContent { KnowledgeTheme { Page() } }
        openFilters()
        input("filter_stocks", "10")
        compose.onNodeWithTag("search_filter_preview").performScrollTo().assertTextEquals("Compose stocks:>9")
        apply()
        compose.runOnIdle { assertEquals("Compose stocks:>9", requests.last()) }
    }

    @Test
    fun conflictingEditedQueryKeepsPreviousResultsUntilCleared() {
        compose.setContent { KnowledgeTheme { Page() } }
        setTag()
        compose.onNode(hasSetTextAction()).performTextReplacement("tag:Java")
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.onNodeWithText(text(R.string.search_filter_conflict)).assertIsDisplayed()
        compose.onNodeWithText(queryLabel("Compose tag:Kotlin")).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("Compose", "Compose tag:Kotlin"), requests) }
        compose.onNodeWithText(text(R.string.search_filters_clear)).performClick()
        compose.onNodeWithText(queryLabel("tag:Java")).assertIsDisplayed()
        compose.runOnIdle { assertEquals("tag:Java", requests.last()) }
    }

    @Test
    fun restorationKeepsUnsubmittedTextSeparateFromAppliedQuery() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { KnowledgeTheme { Page() } }
        setTag()
        compose.onNode(hasSetTextAction()).performTextReplacement("unsubmitted")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNode(hasSetTextAction()).assertTextContains("unsubmitted")
        compose.onNodeWithText(queryLabel("Compose tag:Kotlin")).assertIsDisplayed()
        compose.runOnIdle { assertEquals("Compose tag:Kotlin", requests.last()) }
    }

    @Test
    fun restorationPreservesOpenDialogDraftWithoutApplyingIt() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { KnowledgeTheme { Page() } }
        openFilters()
        input("filter_tag", "Kotlin")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("filter_tag").assertTextContains("Kotlin")
        compose.runOnIdle { assertEquals("Compose", requests.last()) }
        apply()
        compose.runOnIdle { assertEquals("Compose tag:Kotlin", requests.last()) }
    }

    @Test
    fun filtersCanSearchWithoutKeywordsAndClearToAnEmptyQueryWithoutGlobalFetch() {
        compose.setContent { KnowledgeTheme { Page("") } }
        setTag()
        compose.runOnIdle { assertEquals(listOf("tag:Kotlin"), requests) }
        compose.onNodeWithText(text(R.string.search_filters_clear)).performClick()
        compose.onNodeWithText(text(R.string.search_empty_query)).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("tag:Kotlin"), requests) }
    }
}
