package com.efm.filemanager.data.search

import com.efm.filemanager.data.local.SavedSearchDao
import com.efm.filemanager.data.local.SavedSearchEntity
import com.efm.filemanager.domain.model.SavedSearch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** User-named shortcuts back to a free-text search -- Search screen's own save/apply/delete list. */
class SavedSearchRepository
    @Inject
    constructor(
        private val savedSearchDao: SavedSearchDao,
    ) {
        val savedSearches: Flow<List<SavedSearch>> =
            savedSearchDao.observeAll().map { entities -> entities.map { it.toDomain() } }

        suspend fun save(
            name: String,
            freeText: String,
        ) {
            savedSearchDao.insert(SavedSearchEntity(name = name, freeText = freeText, createdAt = System.currentTimeMillis()))
        }

        suspend fun delete(id: Long) = savedSearchDao.delete(id)
    }

private fun SavedSearchEntity.toDomain(): SavedSearch = SavedSearch(id = id, name = name, freeText = freeText)
