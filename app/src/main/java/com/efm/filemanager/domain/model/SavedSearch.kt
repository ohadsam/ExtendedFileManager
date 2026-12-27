package com.efm.filemanager.domain.model

/** A user-named shortcut back to one free-text search -- Search screen's own save/apply/delete list. */
data class SavedSearch(
    val id: Long,
    val name: String,
    val freeText: String,
)
