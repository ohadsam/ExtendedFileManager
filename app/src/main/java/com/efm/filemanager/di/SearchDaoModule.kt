package com.efm.filemanager.di

import com.efm.filemanager.data.local.EfmDatabase
import com.efm.filemanager.data.local.SavedSearchDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** DAO provider for Search's saved-searches list -- split out of [DatabaseModule] to keep it small. */
@Module
@InstallIn(SingletonComponent::class)
object SearchDaoModule {
    @Provides
    fun provideSavedSearchDao(database: EfmDatabase): SavedSearchDao = database.savedSearchDao()
}
