package com.efm.filemanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DuplicateFileDao {
    @Query("SELECT * FROM duplicate_files ORDER BY hash")
    fun observeAll(): Flow<List<DuplicateFileEntity>>

    @Query("SELECT * FROM duplicate_files WHERE uri = :uri")
    suspend fun getByUri(uri: String): DuplicateFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DuplicateFileEntity>)

    @Query("DELETE FROM duplicate_files WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM duplicate_files WHERE uri IN (:uris)")
    suspend fun deleteByUris(uris: List<String>)

    /**
     * A scoped scan only ever re-examines [scannedUris], so it must only ever replace rows for
     * those files -- wiping the whole table would also discard results a previous, wider scan
     * already found for folders this scan didn't touch. An unscoped (full) scan's [scannedUris]
     * is every file under every granted folder, so this still clears the whole table in that case.
     */
    @Transaction
    suspend fun replaceWithinScope(
        scannedUris: List<String>,
        entries: List<DuplicateFileEntity>,
    ) {
        deleteByUris(scannedUris)
        insertAll(entries)
    }
}
