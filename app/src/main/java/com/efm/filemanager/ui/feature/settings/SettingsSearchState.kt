package com.efm.filemanager.ui.feature.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.efm.filemanager.R

/** Bundled so [SettingsBody] stays under detekt's `LongParameterList` threshold. */
internal data class SettingsSearchState(
    val query: String,
    val onQueryChange: (String) -> Unit,
)

@Composable
internal fun SettingsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text(stringResource(R.string.settings_search_placeholder)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
    )
}

/** Hides [content] (and the divider after it) once [query] is non-blank and doesn't match [title] -- Settings' own search box. */
@Composable
internal fun FilterableSection(
    title: String,
    query: String,
    showDividerAfter: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (query.isNotBlank() && !title.contains(query, ignoreCase = true)) return
    content()
    if (showDividerAfter) HorizontalDivider()
}
