package com.efm.filemanager.data.prefs

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Settings' own backup/restore -- writes/reads a [SettingsBackup] through a SAF-picked file, the pattern every export here uses. */
class SettingsBackupRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val preferencesRepository: PreferencesRepository,
    ) {
        suspend fun exportTo(uri: Uri) =
            withContext(Dispatchers.IO) {
                val text = preferencesRepository.exportSnapshot().serialize()
                context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
            }

        /** False on a missing/unreadable/unrecognizable file -- nothing is changed in that case. */
        suspend fun importFrom(uri: Uri): Boolean =
            withContext(Dispatchers.IO) {
                val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                val backup = text?.let { parseSettingsBackup(it) } ?: return@withContext false
                preferencesRepository.restoreSnapshot(backup)
                true
            }
    }
