package com.efm.filemanager.ui.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.efm.filemanager.R
import com.efm.filemanager.domain.model.SavedSearch

/** Shown in place of the plain "type to search" prompt once there's a saved or recent search to offer. */
@Composable
internal fun SearchSuggestionsBody(
    modifier: Modifier = Modifier,
    savedSearches: List<SavedSearch>,
    recentSearches: List<String>,
    onApply: (String) -> Unit,
    onDeleteSavedSearch: (Long) -> Unit,
) {
    if (savedSearches.isEmpty() && recentSearches.isEmpty()) {
        SearchMessageState(modifier, R.string.search_empty_prompt)
        return
    }
    LazyColumn(modifier = modifier.fillMaxSize()) {
        if (savedSearches.isNotEmpty()) {
            item { SearchSuggestionsSectionHeader(R.string.search_saved_searches) }
            items(savedSearches, key = { "saved_${it.id}" }) { saved ->
                SavedSearchRow(saved = saved, onApply = { onApply(saved.freeText) }, onDelete = { onDeleteSavedSearch(saved.id) })
            }
        }
        if (recentSearches.isNotEmpty()) {
            item { SearchSuggestionsSectionHeader(R.string.search_recent_searches) }
            items(recentSearches, key = { "recent_$it" }) { recent ->
                RecentSearchRow(text = recent, onApply = { onApply(recent) })
            }
        }
    }
}

@Composable
private fun SearchSuggestionsSectionHeader(titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun SavedSearchRow(
    saved: SavedSearch,
    onApply: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onApply).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.padding(end = 16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(saved.name, style = MaterialTheme.typography.bodyLarge)
            Text(saved.freeText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_delete))
        }
    }
}

@Composable
private fun RecentSearchRow(
    text: String,
    onApply: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onApply).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.padding(end = 16.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
