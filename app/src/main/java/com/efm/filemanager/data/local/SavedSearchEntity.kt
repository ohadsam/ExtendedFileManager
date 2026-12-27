package com.efm.filemanager.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A user-named shortcut back to one free-text search -- Search screen's own save/apply/delete list. */
@Entity(tableName = "saved_searches")
data class SavedSearchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val freeText: String,
    val createdAt: Long,
)
