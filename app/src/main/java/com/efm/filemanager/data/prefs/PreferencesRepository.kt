package com.efm.filemanager.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.efm.filemanager.domain.model.AppearanceMode
import com.efm.filemanager.domain.model.ViewMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private val Context.dataStore by preferencesDataStore(name = "efm_preferences")

private const val DEFAULT_ADVISOR_MIN_SIZE_MB = 100
private const val DEFAULT_ADVISOR_UNUSED_MONTHS = 6
private const val DEFAULT_STAGED_REVIEW_DAYS = 30
private const val DEFAULT_LOW_STORAGE_THRESHOLD_MB = 1_000
private const val DEFAULT_VAULT_AUTO_LOCK_MINUTES = 5
private const val DEFAULT_APP_LOCK_DELAY_MINUTES = 0
private const val RECENT_SEARCH_LIMIT = 8

/** A control character no on-screen keyboard can type, so it's safe to join/split free-text search queries on. */
private const val RECENT_SEARCH_SEPARATOR = "\u001F"

/**
 * Shared DataStore-backed preferences store -- later phases (per-folder settings, ...)
 * extend this instead of each adding their own DataStore.
 */
class PreferencesRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        val appearanceMode: Flow<AppearanceMode> =
            context.dataStore.data.map { prefs -> appearanceModeFromStoredValue(prefs[APPEARANCE_MODE_KEY]) }

        val dynamicColorEnabled: Flow<Boolean> =
            context.dataStore.data.map { prefs -> prefs[DYNAMIC_COLOR_KEY] ?: true }

        val viewMode: Flow<ViewMode> =
            context.dataStore.data.map { prefs -> viewModeFromStoredValue(prefs[VIEW_MODE_KEY]) }

        /** Phase 10's "large and unused" thresholds, in the user-facing units Settings shows (MB, months). */
        val advisorMinSizeMb: Flow<Int> =
            context.dataStore.data.map { prefs -> prefs[ADVISOR_MIN_SIZE_MB_KEY] ?: DEFAULT_ADVISOR_MIN_SIZE_MB }

        val advisorUnusedMonths: Flow<Int> =
            context.dataStore.data.map { prefs -> prefs[ADVISOR_UNUSED_MONTHS_KEY] ?: DEFAULT_ADVISOR_UNUSED_MONTHS }

        /** Null means "never recorded" (a fresh install), distinct from any real version code, all of which are >= 1. */
        val lastSeenWhatsNewVersion: Flow<Int?> =
            context.dataStore.data.map { prefs -> prefs[LAST_SEEN_WHATS_NEW_VERSION_KEY] }

        /**
         * Phase 17's cheap "has the file index changed since I last looked" signal: bumped by
         * [bumpChangeVersion] every time [com.efm.filemanager.data.documenttree.DocumentTreeRepository]
         * re-caches a folder's contents, so a feature can compare a stored value against this one
         * instead of re-scanning just to find out whether anything moved.
         */
        val changeVersion: Flow<Long> =
            context.dataStore.data.map { prefs -> prefs[CHANGE_VERSION_KEY] ?: 0L }

        /** Phase 17's "Run daily insights" Settings toggle -- off stops the daily insights worker from scanning at all. */
        val runDailyInsights: Flow<Boolean> =
            context.dataStore.data.map { prefs -> prefs[RUN_DAILY_INSIGHTS_KEY] ?: true }

        /** Phase 17's "Notify me" Settings toggle -- off keeps the daily scan running but suppresses its summary notification. */
        val notifyMeEnabled: Flow<Boolean> =
            context.dataStore.data.map { prefs -> prefs[NOTIFY_ME_KEY] ?: true }

        /** Phase 10's staged-for-deletion review window, in days -- how long a staged item sits before counting as overdue for review. */
        val stagedReviewDays: Flow<Int> =
            context.dataStore.data.map { prefs -> prefs[STAGED_REVIEW_DAYS_KEY] ?: DEFAULT_STAGED_REVIEW_DAYS }

        /** [changeVersion] as of the last duplicate scan that actually ran -- null means never. */
        val lastDuplicateScanChangeVersion: Flow<Long?> =
            context.dataStore.data.map { prefs -> prefs[LAST_DUPLICATE_SCAN_CHANGE_VERSION_KEY] }

        /** Phase 19's low-storage Dashboard widget surfaces itself once free space drops below this. */
        val lowStorageThresholdMb: Flow<Int> =
            context.dataStore.data.map { prefs -> prefs[LOW_STORAGE_THRESHOLD_MB_KEY] ?: DEFAULT_LOW_STORAGE_THRESHOLD_MB }

        /** Settings' "Automatic duplicate scan" toggle -- off (the default) keeps the weekly worker a no-op. */
        val autoDuplicateScanEnabled: Flow<Boolean> =
            context.dataStore.data.map { prefs -> prefs[AUTO_DUPLICATE_SCAN_ENABLED_KEY] ?: false }

        /** Search screen's own "recent searches" list -- most-recent-first, deduped case-insensitively, capped at [RECENT_SEARCH_LIMIT]. */
        val recentSearches: Flow<List<String>> =
            context.dataStore.data.map { prefs -> prefs[RECENT_SEARCHES_KEY]?.toRecentSearchList() ?: emptyList() }

        /** Vault's own idle auto-lock timer, in minutes -- 0 means "Never" (off). */
        val vaultAutoLockMinutes: Flow<Int> =
            context.dataStore.data.map { prefs -> prefs[VAULT_AUTO_LOCK_MINUTES_KEY] ?: DEFAULT_VAULT_AUTO_LOCK_MINUTES }

        /** How long the whole-app lock stays unlocked after backgrounding -- 0 means "Lock immediately" (the original, only behavior). */
        val appLockDelayMinutes: Flow<Int> =
            context.dataStore.data.map { prefs -> prefs[APP_LOCK_DELAY_MINUTES_KEY] ?: DEFAULT_APP_LOCK_DELAY_MINUTES }

        /** Whether the first-launch onboarding carousel has already been shown (and dismissed or skipped) once. */
        val hasCompletedOnboarding: Flow<Boolean> =
            context.dataStore.data.map { prefs -> prefs[HAS_COMPLETED_ONBOARDING_KEY] ?: false }

        suspend fun setAppearanceMode(mode: AppearanceMode) {
            context.dataStore.edit { prefs -> prefs[APPEARANCE_MODE_KEY] = mode.name }
        }

        suspend fun setDynamicColorEnabled(enabled: Boolean) {
            context.dataStore.edit { prefs -> prefs[DYNAMIC_COLOR_KEY] = enabled }
        }

        suspend fun setViewMode(mode: ViewMode) {
            context.dataStore.edit { prefs -> prefs[VIEW_MODE_KEY] = mode.name }
        }

        suspend fun setAdvisorMinSizeMb(mb: Int) {
            context.dataStore.edit { prefs -> prefs[ADVISOR_MIN_SIZE_MB_KEY] = mb }
        }

        suspend fun setAdvisorUnusedMonths(months: Int) {
            context.dataStore.edit { prefs -> prefs[ADVISOR_UNUSED_MONTHS_KEY] = months }
        }

        suspend fun setLastSeenWhatsNewVersion(versionCode: Int) {
            context.dataStore.edit { prefs -> prefs[LAST_SEEN_WHATS_NEW_VERSION_KEY] = versionCode }
        }

        suspend fun bumpChangeVersion() {
            context.dataStore.edit { prefs -> prefs[CHANGE_VERSION_KEY] = (prefs[CHANGE_VERSION_KEY] ?: 0L) + 1L }
        }

        suspend fun setRunDailyInsights(enabled: Boolean) {
            context.dataStore.edit { prefs -> prefs[RUN_DAILY_INSIGHTS_KEY] = enabled }
        }

        suspend fun setNotifyMeEnabled(enabled: Boolean) {
            context.dataStore.edit { prefs -> prefs[NOTIFY_ME_KEY] = enabled }
        }

        suspend fun setStagedReviewDays(days: Int) {
            context.dataStore.edit { prefs -> prefs[STAGED_REVIEW_DAYS_KEY] = days }
        }

        suspend fun setLastDuplicateScanChangeVersion(version: Long) {
            context.dataStore.edit { prefs -> prefs[LAST_DUPLICATE_SCAN_CHANGE_VERSION_KEY] = version }
        }

        suspend fun setLowStorageThresholdMb(mb: Int) {
            context.dataStore.edit { prefs -> prefs[LOW_STORAGE_THRESHOLD_MB_KEY] = mb }
        }

        suspend fun setAutoDuplicateScanEnabled(enabled: Boolean) {
            context.dataStore.edit { prefs -> prefs[AUTO_DUPLICATE_SCAN_ENABLED_KEY] = enabled }
        }

        /** Records [query] as the newest recent search, moving it to the front if it was already present. */
        suspend fun addRecentSearch(query: String) {
            if (query.isBlank()) return
            context.dataStore.edit { prefs ->
                val existing = prefs[RECENT_SEARCHES_KEY]?.toRecentSearchList() ?: emptyList()
                val updated = (listOf(query) + existing.filterNot { it.equals(query, ignoreCase = true) }).take(RECENT_SEARCH_LIMIT)
                prefs[RECENT_SEARCHES_KEY] = updated.joinToString(RECENT_SEARCH_SEPARATOR)
            }
        }

        suspend fun clearRecentSearches() {
            context.dataStore.edit { prefs -> prefs.remove(RECENT_SEARCHES_KEY) }
        }

        suspend fun setVaultAutoLockMinutes(minutes: Int) {
            context.dataStore.edit { prefs -> prefs[VAULT_AUTO_LOCK_MINUTES_KEY] = minutes }
        }

        suspend fun setAppLockDelayMinutes(minutes: Int) {
            context.dataStore.edit { prefs -> prefs[APP_LOCK_DELAY_MINUTES_KEY] = minutes }
        }

        suspend fun setHasCompletedOnboarding(completed: Boolean) {
            context.dataStore.edit { prefs -> prefs[HAS_COMPLETED_ONBOARDING_KEY] = completed }
        }

        /** A point-in-time snapshot of every [SettingsBackup] field, for Settings' own export action. */
        suspend fun exportSnapshot(): SettingsBackup =
            SettingsBackup(
                appearanceMode = appearanceMode.first(),
                dynamicColorEnabled = dynamicColorEnabled.first(),
                viewMode = viewMode.first(),
                advisorMinSizeMb = advisorMinSizeMb.first(),
                advisorUnusedMonths = advisorUnusedMonths.first(),
                stagedReviewDays = stagedReviewDays.first(),
                runDailyInsights = runDailyInsights.first(),
                notifyMeEnabled = notifyMeEnabled.first(),
                lowStorageThresholdMb = lowStorageThresholdMb.first(),
                autoDuplicateScanEnabled = autoDuplicateScanEnabled.first(),
                vaultAutoLockMinutes = vaultAutoLockMinutes.first(),
                appLockDelayMinutes = appLockDelayMinutes.first(),
            )

        /** The exact inverse of [exportSnapshot] -- Settings' own import action. */
        suspend fun restoreSnapshot(backup: SettingsBackup) {
            setAppearanceMode(backup.appearanceMode)
            setDynamicColorEnabled(backup.dynamicColorEnabled)
            setViewMode(backup.viewMode)
            setAdvisorMinSizeMb(backup.advisorMinSizeMb)
            setAdvisorUnusedMonths(backup.advisorUnusedMonths)
            setStagedReviewDays(backup.stagedReviewDays)
            setRunDailyInsights(backup.runDailyInsights)
            setNotifyMeEnabled(backup.notifyMeEnabled)
            setLowStorageThresholdMb(backup.lowStorageThresholdMb)
            setAutoDuplicateScanEnabled(backup.autoDuplicateScanEnabled)
            setVaultAutoLockMinutes(backup.vaultAutoLockMinutes)
            setAppLockDelayMinutes(backup.appLockDelayMinutes)
        }

        private companion object {
            val APPEARANCE_MODE_KEY: Preferences.Key<String> = stringPreferencesKey("appearance_mode")
            val DYNAMIC_COLOR_KEY: Preferences.Key<Boolean> = booleanPreferencesKey("dynamic_color_enabled")
            val VIEW_MODE_KEY: Preferences.Key<String> = stringPreferencesKey("view_mode")
            val ADVISOR_MIN_SIZE_MB_KEY: Preferences.Key<Int> = intPreferencesKey("advisor_min_size_mb")
            val ADVISOR_UNUSED_MONTHS_KEY: Preferences.Key<Int> = intPreferencesKey("advisor_unused_months")
            val LAST_SEEN_WHATS_NEW_VERSION_KEY: Preferences.Key<Int> = intPreferencesKey("last_seen_whats_new_version")
            val CHANGE_VERSION_KEY: Preferences.Key<Long> = longPreferencesKey("file_index_change_version")
            val RUN_DAILY_INSIGHTS_KEY: Preferences.Key<Boolean> = booleanPreferencesKey("run_daily_insights")
            val NOTIFY_ME_KEY: Preferences.Key<Boolean> = booleanPreferencesKey("notify_me_enabled")
            val STAGED_REVIEW_DAYS_KEY: Preferences.Key<Int> = intPreferencesKey("staged_review_days")
            val LAST_DUPLICATE_SCAN_CHANGE_VERSION_KEY: Preferences.Key<Long> = longPreferencesKey("last_duplicate_scan_change_version")
            val LOW_STORAGE_THRESHOLD_MB_KEY: Preferences.Key<Int> = intPreferencesKey("low_storage_threshold_mb")
            val AUTO_DUPLICATE_SCAN_ENABLED_KEY: Preferences.Key<Boolean> = booleanPreferencesKey("auto_duplicate_scan_enabled")
            val RECENT_SEARCHES_KEY: Preferences.Key<String> = stringPreferencesKey("recent_searches")
            val VAULT_AUTO_LOCK_MINUTES_KEY: Preferences.Key<Int> = intPreferencesKey("vault_auto_lock_minutes")
            val APP_LOCK_DELAY_MINUTES_KEY: Preferences.Key<Int> = intPreferencesKey("app_lock_delay_minutes")
            val HAS_COMPLETED_ONBOARDING_KEY: Preferences.Key<Boolean> = booleanPreferencesKey("has_completed_onboarding")
        }
    }

internal fun appearanceModeFromStoredValue(value: String?): AppearanceMode =
    value?.let { runCatching { AppearanceMode.valueOf(it) }.getOrNull() } ?: AppearanceMode.SYSTEM

internal fun viewModeFromStoredValue(value: String?): ViewMode =
    value?.let { runCatching { ViewMode.valueOf(it) }.getOrNull() } ?: ViewMode.LIST

private fun String.toRecentSearchList(): List<String> = split(RECENT_SEARCH_SEPARATOR).filter { it.isNotBlank() }
