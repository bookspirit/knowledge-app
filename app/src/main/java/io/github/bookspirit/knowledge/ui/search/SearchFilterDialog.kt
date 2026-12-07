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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

internal val SearchFiltersSaver = listSaver<SearchFilters, String>(
    save = { listOf(it.tag, it.author, it.createdFrom, it.createdThrough, it.minStocks) },
    restore = { SearchFilters(it[0], it[1], it[2], it[3], it[4]) },
)

@Composable
internal fun SearchFilterDialog(
    baseQuery: String,
    initialFilters: SearchFilters,
    onApply: (SearchFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by rememberSaveable(initialFilters, stateSaver = SearchFiltersSaver) { mutableStateOf(initialFilters) }
    val preview = SearchQueryBuilder.build(baseQuery, draft)
    val errors = preview.issues.map { it.error }.distinct()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.search_filters)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.search_query_preview),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = when {
                                    !preview.valid -> stringResource(R.string.search_filters_invalid_preview)
                                    preview.query.isBlank() -> stringResource(R.string.search_no_conditions)
                                    else -> preview.query
                                },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("search_filter_preview"),
                            )
                        }
                        TextButton(
                            onClick = { draft = SearchFilters() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Text(stringResource(R.string.search_filters_reset))
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchFilterInput(
                        value = draft.tag,
                        onValueChange = { draft = draft.copy(tag = it) },
                        label = stringResource(R.string.search_filter_tag),
                        tag = "filter_tag",
                        modifier = Modifier.weight(1f),
                        error = preview.issues.firstOrNull { it.field == SearchFilterField.Tag }?.error,
                        placeholder = stringResource(R.string.search_filter_tag_hint),
                    )
                    SearchFilterInput(
                        value = draft.author,
                        onValueChange = { draft = draft.copy(author = it) },
                        label = stringResource(R.string.search_filter_author),
                        tag = "filter_author",
                        modifier = Modifier.weight(1f),
                        error = preview.issues.firstOrNull { it.field == SearchFilterField.Author }?.error,
                        placeholder = stringResource(R.string.search_filter_author_hint),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchFilterInput(
                        value = draft.createdFrom,
                        onValueChange = { draft = draft.copy(createdFrom = it) },
                        label = stringResource(R.string.search_filter_from),
                        tag = "filter_from",
                        modifier = Modifier.weight(1f),
                        error = preview.issues.firstOrNull { it.field == SearchFilterField.CreatedFrom }?.error,
                        placeholder = stringResource(R.string.search_filter_date_hint),
                    )
                    SearchFilterInput(
                        value = draft.createdThrough,
                        onValueChange = { draft = draft.copy(createdThrough = it) },
                        label = stringResource(R.string.search_filter_through),
                        tag = "filter_through",
                        modifier = Modifier.weight(1f),
                        error = preview.issues.firstOrNull { it.field == SearchFilterField.CreatedThrough }?.error,
                        placeholder = stringResource(R.string.search_filter_date_hint),
                    )
                }
                SearchFilterInput(
                    value = draft.minStocks,
                    onValueChange = { draft = draft.copy(minStocks = it) },
                    label = stringResource(R.string.search_filter_stocks),
                    tag = "filter_stocks",
                    modifier = Modifier.fillMaxWidth(),
                    error = preview.issues.firstOrNull { it.field == SearchFilterField.MinStocks }?.error,
                    placeholder = stringResource(R.string.search_filter_stocks_hint),
                    keyboardType = KeyboardType.Number,
                )

                if (errors.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        errors.forEach { error ->
                            Text(
                                text = searchFilterErrorText(error),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(draft) }, enabled = preview.valid) {
                Text(stringResource(R.string.search_filters_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun SearchFilterInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String,
    error: SearchFilterError?,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { hint -> { Text(hint) } },
        modifier = modifier.testTag(tag),
        singleLine = true,
        isError = error != null,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Next,
        ),
    )
}

@Composable
internal fun searchFilterErrorText(error: SearchFilterError): String = stringResource(when (error) {
    SearchFilterError.InvalidTag -> R.string.search_filter_invalid_tag
    SearchFilterError.InvalidAuthor -> R.string.search_filter_invalid_author
    SearchFilterError.InvalidDate -> R.string.search_filter_invalid_date
    SearchFilterError.ReversedDates -> R.string.search_filter_reversed_dates
    SearchFilterError.InvalidStocks -> R.string.search_filter_invalid_stocks
    SearchFilterError.ConflictingField -> R.string.search_filter_conflict
    SearchFilterError.LogicalOr -> R.string.search_filter_or
    SearchFilterError.UnclosedQuote -> R.string.search_filter_unclosed_quote
})

@Preview(showBackground = true)
@Composable
private fun FiltersPreview() {
    KnowledgeTheme { SearchFilterDialog("Compose", SearchFilters(tag = "Kotlin"), {}, {}) }
}
