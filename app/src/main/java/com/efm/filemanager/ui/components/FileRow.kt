package com.efm.filemanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.efm.filemanager.R
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.ui.feature.browse.formatDate
import com.efm.filemanager.ui.feature.browse.formatFileSize

/**
 * Search provides this above its own [GroupedFileList] call so [FileRow] can highlight its
 * free-text query in each result's name, without a parameter only one of [FileRow]'s several
 * screens ever sets threading through every composable in between.
 */
val LocalFileRowHighlightQuery = compositionLocalOf<String?> { null }

/** A single file/folder row -- shared by any screen that lists [FileEntry]s (browse, search, ...). */
@Composable
fun FileRow(
    entry: FileEntry,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    density: FileRowDensity = FileRowDensity.NORMAL,
) {
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val (thumbnailSize, verticalPadding) = rowMetrics(density)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(backgroundColor)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.padding(end = 16.dp)) {
            FileThumbnail(entry, size = thumbnailSize)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlightedFileName(entry.name, LocalFileRowHighlightQuery.current),
                style = density.nameStyle(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = fileMetaLabel(entry),
                style = density.metaStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (density == FileRowDensity.DETAILED) {
                Text(
                    text = entry.sourceApp?.packageName ?: stringResource(R.string.source_app_unknown),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (entry.tags.isNotEmpty()) {
                    LazyRow(modifier = Modifier.padding(top = 4.dp)) {
                        items(entry.tags, key = { it.id }) { tag ->
                            Box(modifier = Modifier.padding(end = 4.dp)) { TagChip(tag) }
                        }
                    }
                }
            }
        }
        if (entry.isLocked) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = stringResource(R.string.file_details_lock),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

private fun rowMetrics(density: FileRowDensity): Pair<Dp, Dp> =
    when (density) {
        FileRowDensity.COMPACT -> COMPACT_THUMBNAIL_SIZE to COMPACT_VERTICAL_PADDING
        FileRowDensity.NORMAL -> NORMAL_THUMBNAIL_SIZE to NORMAL_VERTICAL_PADDING
        FileRowDensity.DETAILED -> DETAILED_THUMBNAIL_SIZE to DETAILED_VERTICAL_PADDING
    }

@Composable
private fun FileRowDensity.nameStyle() =
    if (this == FileRowDensity.COMPACT) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge

@Composable
private fun FileRowDensity.metaStyle() =
    if (this == FileRowDensity.COMPACT) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall

private val COMPACT_THUMBNAIL_SIZE = 28.dp
private val NORMAL_THUMBNAIL_SIZE = 40.dp
private val DETAILED_THUMBNAIL_SIZE = 52.dp
private val COMPACT_VERTICAL_PADDING = 6.dp
private val NORMAL_VERTICAL_PADDING = 12.dp
private val DETAILED_VERTICAL_PADDING = 16.dp

/** Bolds [query]'s first case-insensitive match in [name] -- Search's own free-text query, highlighted in its results. */
@Composable
private fun highlightedFileName(
    name: String,
    query: String?,
): AnnotatedString {
    val safeQuery = query?.takeIf { it.isNotBlank() }
    val matchStart = safeQuery?.let { name.indexOf(it, ignoreCase = true) } ?: -1
    if (matchStart < 0 || safeQuery == null) return AnnotatedString(name)
    val matchEnd = matchStart + safeQuery.length
    return buildAnnotatedString {
        append(name.substring(0, matchStart))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)) {
            append(name.substring(matchStart, matchEnd))
        }
        append(name.substring(matchEnd))
    }
}

private fun fileMetaLabel(entry: FileEntry): String {
    val dateLabel = formatDate(entry.lastModified)
    if (entry.isDirectory) return dateLabel
    return "${formatFileSize(entry.size)} • $dateLabel"
}
