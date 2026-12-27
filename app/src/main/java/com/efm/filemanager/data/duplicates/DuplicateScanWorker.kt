package com.efm.filemanager.data.duplicates

import android.content.Context
import android.net.Uri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.efm.filemanager.data.prefs.PreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import timber.log.Timber

@HiltWorker
class DuplicateScanWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val repository: DuplicateScanRepository,
        private val preferencesRepository: PreferencesRepository,
    ) : CoroutineWorker(context, params) {
        /**
         * Shared by both the user-triggered one-shot scan and the weekly [AUTO_SCAN_WORK_NAME]
         * scan -- the latter is tagged so it alone respects Settings' "Automatic duplicate scan"
         * toggle.
         */
        override suspend fun doWork(): Result {
            if (tags.contains(AUTO_SCAN_TAG) && !preferencesRepository.autoDuplicateScanEnabled.first()) {
                Timber.i("DuplicateScanWorker: automatic scan disabled via Settings, skipping")
                return Result.success()
            }
            val scopeUri = inputData.getString(KEY_SCOPE_URI)?.let { Uri.parse(it) }
            val foundCount = repository.scan(scopeUri) { progress -> setProgressAsync(progress.toWorkData()) }
            return Result.success(workDataOf(KEY_RESULT_COUNT to foundCount))
        }
    }
