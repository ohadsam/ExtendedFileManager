package com.efm.filemanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** A call-to-action button for [EmptyState], bundled so the composable itself stays under the parameter limit. */
data class EmptyStateAction(val label: String, val onClick: () -> Unit)

/**
 * A consistent, centered "nothing here yet" state: an icon, a title, an optional body line, and
 * an optional call-to-action button. Always fills the available space itself (unlike a bare
 * centered [Text] inside a non-filling container, which only centers within its own tight
 * bounds), so a caller can't accidentally end up with the content pinned to a corner.
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    action: EmptyStateAction? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.padding(bottom = 16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = if (action != null) 16.dp else 0.dp),
            )
        }
        if (action != null) {
            Button(onClick = action.onClick) { Text(action.label) }
        }
    }
}
