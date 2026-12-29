package com.efm.filemanager.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val ILLUSTRATION_SIZE = 160.dp

/**
 * [EmptyState]'s hero visual: either a plain Material [Icon], or an [Illustration] -- a FilOS
 * brand-kit illustration, recolored for dark theme as [Illustration.dark] (the kit's illustrations
 * are pre-recolored per theme rather than designed to be recolored at runtime).
 */
sealed interface EmptyStateVisual {
    data class Icon(
        val icon: ImageVector,
    ) : EmptyStateVisual

    data class Illustration(
        @DrawableRes val light: Int,
        @DrawableRes val dark: Int,
    ) : EmptyStateVisual
}

/**
 * A consistent, centered "nothing here yet" state: a hero visual, a title, an optional body line,
 * and an optional call-to-action button. Always fills the available space itself (unlike a bare
 * centered [Text] inside a non-filling container, which only centers within its own tight
 * bounds), so a caller can't accidentally end up with the content pinned to a corner.
 */
@Composable
fun EmptyState(
    visual: EmptyStateVisual,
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
        when (visual) {
            is EmptyStateVisual.Icon ->
                Icon(imageVector = visual.icon, contentDescription = null, modifier = Modifier.padding(bottom = 16.dp))
            is EmptyStateVisual.Illustration -> {
                val res = if (isSystemInDarkTheme()) visual.dark else visual.light
                Image(
                    painter = painterResource(res),
                    contentDescription = null,
                    modifier = Modifier.size(ILLUSTRATION_SIZE).padding(bottom = 16.dp),
                )
            }
        }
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

/** Convenience overload for the common case of a plain Material icon, no brand illustration. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    action: EmptyStateAction? = null,
) = EmptyState(EmptyStateVisual.Icon(icon), title, modifier, body, action)
