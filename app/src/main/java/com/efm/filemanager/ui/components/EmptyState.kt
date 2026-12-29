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

/** A FilOS brand-kit illustration for [EmptyState], recolored for dark theme as [dark]. */
data class EmptyStateIllustration(
    @DrawableRes val light: Int,
    @DrawableRes val dark: Int,
)

/**
 * A consistent, centered "nothing here yet" state: a hero visual, a title, an optional body line,
 * and an optional call-to-action button. Always fills the available space itself (unlike a bare
 * centered [Text] inside a non-filling container, which only centers within its own tight
 * bounds), so a caller can't accidentally end up with the content pinned to a corner.
 *
 * The hero visual is [illustration] (a FilOS brand-kit illustration) when the caller supplies one
 * -- its [EmptyStateIllustration.dark] swapped in for dark theme, since the kit's illustrations
 * are pre-recolored per theme rather than designed to be recolored at runtime -- falling back to
 * the plain Material [icon] for screens the brand kit doesn't have matching artwork for yet.
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    action: EmptyStateAction? = null,
    illustration: EmptyStateIllustration? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (illustration != null) {
            val res = if (isSystemInDarkTheme()) illustration.dark else illustration.light
            Image(
                painter = painterResource(res),
                contentDescription = null,
                modifier = Modifier.size(ILLUSTRATION_SIZE).padding(bottom = 16.dp),
            )
        } else {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.padding(bottom = 16.dp))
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
