package com.efm.filemanager.data.trash

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One soft-deleted file/folder. Tracked so an Undo snackbar (Phase 3) can move it back
 * to where it came from, and surfaced app-wide by the Trash screen (`ui/feature/trash`)
 * for restore or permanent delete at any later point, not just right after deletion.
 */
@Entity(tableName = "trashed_files")
data class TrashedFileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val trashUri: String,
    val originalParentUri: String,
    val originalName: String,
    val trashedAt: Long,
)
