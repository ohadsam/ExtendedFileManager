package com.efm.filemanager.data.trash

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrashedFileDao {
    @Insert
    suspend fun insert(entity: TrashedFileEntity): Long

    @Query("SELECT * FROM trashed_files WHERE id = :id")
    suspend fun getById(id: Long): TrashedFileEntity?

    /** Newest-first, for a Trash screen -- every other query above only ever needed one row. */
    @Query("SELECT * FROM trashed_files ORDER BY trashedAt DESC")
    fun observeAll(): Flow<List<TrashedFileEntity>>

    @Delete
    suspend fun delete(entity: TrashedFileEntity)
}
