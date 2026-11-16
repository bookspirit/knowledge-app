package io.github.bookspirit.knowledge.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.search_filters)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.search_filters_help), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.search_query_preview), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (preview.valid) preview.query.ifBlank { stringResource(R.string.search_no_conditions) }
                        else stringResource(R.string.search_filters_invalid_preview),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("search_filter_preview"),
                )
                preview.issues.filter { it.field == SearchFilterField.Query }.forEach { issue ->
                    Text(searchFilterErrorText(issue.error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { draft = SearchFilters() }) { Text(stringResource(R.string.search_filters_reset)) }
                SearchFilterInput(
                    value = draft.tag, onValueChange = { draft = draft.copy(tag = it) },
                    label = stringResource(R.string.search_filter_tag), tag = "filter_tag",
                    error = preview.issues.firstOrNull { it.field == SearchFilterField.Tag }?.error,
                )
                SearchFilterInput(
                    value = draft.author, onValueChange = { draft = draft.copy(author = it) },
                    label = stringResource(R.string.search_filter_author), tag = "filter_author",
                    error = preview.issues.firstOrNull { it.field == SearchFilterField.Author }?.error,
                )
                SearchFilterInput(
                    value = draft.createdFrom, onValueChange = { draft = draft.copy(createdFrom = it) },
                    label = stringResource(R.string.search_filter_from), tag = "filter_from",
                    error = preview.issues.firstOrNull { it.field == SearchFilterField.CreatedFrom }?.error,
                    hint = stringResource(R.string.search_filter_date_hint),
                )
                SearchFilterInput(
                    value = draft.createdThrough, onValueChange = { draft = draft.copy(createdThrough = it) },
                    label = stringResource(R.string.search_filter_through), tag = "filter_through",
                    error = preview.issues.firstOrNull { it.field == SearchFilterField.CreatedThrough }?.error,
                    hint = stringResource(R.string.search_filter_date_hint),
                )
                SearchFilterInput(
                    value = draft.minStocks, onValueChange = { draft = draft.copy(minStocks = it) },
                    label = stringResource(R.string.search_filter_stocks), tag = "filter_stocks",
                    error = preview.issues.firstOrNull { it.field == SearchFilterField.MinStocks }?.error,
                    keyboardType = KeyboardType.Number,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(draft) }, enabled = preview.valid) { Text(stringResource(R.string.search_filters_apply)) }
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
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().testTag(tag),
        singleLine = true,
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        supportingText = if (error != null || hint != null) {
            { Text(if (error != null) searchFilterErrorText(error) else hint.orEmpty()) }
        } else null,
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
