package com.efm.filemanager.ui.feature.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.R
import com.efm.filemanager.domain.model.AppearanceMode
import com.efm.filemanager.domain.model.ViewMode
import com.efm.filemanager.ui.components.InfoButton
import com.efm.filemanager.ui.components.SegmentedOption
import com.efm.filemanager.ui.components.SegmentedOptionRow
import com.efm.filemanager.ui.components.labelRes
import com.efm.filemanager.ui.feature.update.UpdateCheckActions
import com.efm.filemanager.ui.feature.update.UpdateCheckDialog
import com.efm.filemanager.ui.feature.update.UpdateViewModel

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    navActions: SettingsNavActions,
    viewModel: SettingsViewModel = hiltViewModel(),
    updateViewModel: UpdateViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var searchQuery by remember { mutableStateOf("") }
    val installPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (canInstallPackages(context)) updateViewModel.startDownload()
        }
    val backupLaunchers = rememberBackupLaunchers(viewModel)

    LaunchedEffect(Unit) { viewModel.refreshPermissionsStatus() }
    SettingsSnackbarEffect(viewModel, snackbarHostState)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        SettingsBody(
            modifier = Modifier.padding(innerPadding),
            uiState = uiState,
            viewModel = viewModel,
            actions =
                SettingsBodyActions(
                    navActions = navActions,
                    onCheckForUpdates = updateViewModel::checkForUpdate,
                    snackbarHostState = snackbarHostState,
                    onExportBackup = backupLaunchers.onExport,
                    onImportBackup = backupLaunchers.onImport,
                ),
            search = SettingsSearchState(query = searchQuery, onQueryChange = { searchQuery = it }),
        )
    }
    UpdateCheckDialog(
        state = updateState,
        actions =
            UpdateCheckActions(
                onDownloadClick = {
                    if (canInstallPackages(context)) updateViewModel.startDownload() else updateViewModel.needsInstallPermission()
                },
                onRequestInstallPermission = { installPermissionLauncher.launch(unknownAppSourcesIntent(context)) },
                onInstallClick = {
                    updateViewModel.installIntent()?.let { context.startActivity(it) }
                    updateViewModel.dismiss()
                },
                onDismiss = updateViewModel::dismiss,
            ),
    )
}

/** Bundled so [SettingsBody] stays under detekt's `LongParameterList` threshold. */
private data class SettingsBodyActions(
    val navActions: SettingsNavActions,
    val onCheckForUpdates: () -> Unit,
    val snackbarHostState: SnackbarHostState,
    val onExportBackup: () -> Unit,
    val onImportBackup: () -> Unit,
)

@Composable
private fun SettingsBody(
    modifier: Modifier,
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    actions: SettingsBodyActions,
    search: SettingsSearchState,
) {
    val context = LocalContext.current
    val searchQuery = search.query
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        SettingsSearchField(query = searchQuery, onQueryChange = search.onQueryChange)
        FilterableSection(stringResource(R.string.appearance_section), searchQuery) {
            AppearanceSection(
                uiState = uiState,
                onAppearanceModeChange = viewModel::setAppearanceMode,
                onDynamicColorChange = viewModel::setDynamicColorEnabled,
            )
        }
        FilterableSection(stringResource(R.string.language_section), searchQuery) {
            LanguageSection(languageOption = viewModel.currentLanguageOption(), onLanguageChange = viewModel::setLanguage)
        }
        FilterableSection(stringResource(R.string.permissions_section), searchQuery) {
            PermissionsSection(
                grantedFolderCount = uiState.grantedFolderCount,
                onOpenSystemSettings = { openAppSystemSettings(context) },
            )
        }
        FilterableSection(stringResource(R.string.display_section), searchQuery) {
            DisplaySection(viewMode = uiState.viewMode, onViewModeChange = viewModel::setViewMode)
        }
        FilterableSection(stringResource(R.string.storage_advisor_settings_section), searchQuery) {
            StorageAdvisorSettingsSection(
                settings = uiState.advisorSettings,
                callbacks =
                    AdvisorSettingsCallbacks(
                        onMinSizeChange = viewModel::setAdvisorMinSizeMb,
                        onUnusedMonthsChange = viewModel::setAdvisorUnusedMonths,
                        onStagedReviewDaysChange = viewModel::setStagedReviewDays,
                    ),
            )
        }
        FilterableSection(stringResource(R.string.dashboard_settings_section), searchQuery) {
            DashboardSettingsSection(
                settings = uiState.dashboardSettings,
                onLowStorageThresholdChange = viewModel::setLowStorageThresholdMb,
            )
        }
        FilterableSection(stringResource(R.string.insights_settings_section), searchQuery) {
            InsightsSettingsSectionHost(
                insightsSettings = uiState.insightsSettings,
                onRunDailyInsightsChange = viewModel::setRunDailyInsights,
                onNotifyMeEnabledChange = viewModel::setNotifyMeEnabled,
            )
        }
        FilterableSection(stringResource(R.string.duplicates_settings_section), searchQuery) {
            DuplicatesSettingsSection(
                settings = uiState.duplicatesSettings,
                onAutoScanEnabledChange = viewModel::setAutoDuplicateScanEnabled,
            )
        }
        SettingsBodyTail(actions, searchQuery)
    }
}

// Extracted so SettingsBody() stays under detekt's LongMethod threshold -- same rationale
// InsightsSettingsSectionHost() above already documents for its own split.
@Composable
private fun SettingsBodyTail(
    actions: SettingsBodyActions,
    searchQuery: String,
) {
    val context = LocalContext.current
    FilterableSection(stringResource(R.string.app_lock_section), searchQuery) {
        AppLockSettingsSection(snackbarHostState = actions.snackbarHostState)
    }
    FilterableSection(stringResource(R.string.logs_section), searchQuery) {
        LogsSection(onOpenLogs = actions.navActions.onOpenLogs)
    }
    FilterableSection(stringResource(R.string.audit_section), searchQuery) {
        AuditSection(onOpenAudit = actions.navActions.onOpenAudit)
    }
    FilterableSection(stringResource(R.string.help_section), searchQuery) {
        HelpSection(onOpenHelp = actions.navActions.onOpenHelp)
    }
    FilterableSection(stringResource(R.string.backup_section), searchQuery) {
        BackupSettingsSection(onExport = actions.onExportBackup, onImport = actions.onImportBackup)
    }
    FilterableSection(stringResource(R.string.about_section), searchQuery, showDividerAfter = false) {
        AboutSection(
            appVersionName = currentAppVersionName(context),
            onCheckForUpdates = actions.onCheckForUpdates,
            onShareWhatsApp = { shareAppViaWhatsApp(context) },
            onShareEmail = { shareAppViaEmail(context) },
        )
    }
}

@Composable
internal fun SectionHeader(
    title: String,
    infoDescription: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        if (infoDescription != null) {
            InfoButton(title = title, description = infoDescription)
        }
    }
}

@Composable
private fun RadioOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun AppearanceSection(
    uiState: SettingsUiState,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    Column {
        SectionHeader(
            title = stringResource(R.string.appearance_section),
            infoDescription = stringResource(R.string.appearance_info_body),
        )
        SegmentedOptionRow(
            options =
                listOf(
                    SegmentedOption(AppearanceMode.LIGHT, stringResource(R.string.appearance_light)),
                    SegmentedOption(AppearanceMode.DARK, stringResource(R.string.appearance_dark)),
                    SegmentedOption(AppearanceMode.SYSTEM, stringResource(R.string.appearance_system)),
                ),
            selected = uiState.appearanceMode,
            onSelect = onAppearanceModeChange,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(stringResource(R.string.appearance_dynamic_color), modifier = Modifier.weight(1f))
                Switch(checked = uiState.dynamicColorEnabled, onCheckedChange = onDynamicColorChange)
            }
        }
    }
}

@Composable
private fun LanguageSection(
    languageOption: LanguageOption,
    onLanguageChange: (LanguageOption) -> Unit,
) {
    Column {
        SectionHeader(
            title = stringResource(R.string.language_section),
            infoDescription = stringResource(R.string.language_info_body),
        )
        SegmentedOptionRow(
            options =
                listOf(
                    SegmentedOption(LanguageOption.SYSTEM, stringResource(R.string.language_system)),
                    SegmentedOption(LanguageOption.ENGLISH, stringResource(R.string.language_english)),
                    SegmentedOption(LanguageOption.HEBREW, stringResource(R.string.language_hebrew)),
                ),
            selected = languageOption,
            onSelect = onLanguageChange,
        )
    }
}

@Composable
private fun DisplaySection(
    viewMode: ViewMode,
    onViewModeChange: (ViewMode) -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.display_section))
        SegmentedOptionRow(
            options = ViewMode.entries.map { mode -> SegmentedOption(mode, stringResource(mode.labelRes())) },
            selected = viewMode,
            onSelect = onViewModeChange,
        )
    }
}

private val ADVISOR_MIN_SIZE_PRESETS_MB = listOf(50, 100, 250, 500)
private val ADVISOR_UNUSED_PRESETS_MONTHS = listOf(3, 6, 12)
private val STAGED_REVIEW_PRESETS_DAYS = listOf(7, 14, 30, 60)

/** Bundled so [StorageAdvisorSettingsSection] stays under detekt's `LongParameterList` threshold. */
private data class AdvisorSettingsCallbacks(
    val onMinSizeChange: (Int) -> Unit,
    val onUnusedMonthsChange: (Int) -> Unit,
    val onStagedReviewDaysChange: (Int) -> Unit,
)

@Composable
private fun StorageAdvisorSettingsSection(
    settings: StorageAdvisorSettingsState,
    callbacks: AdvisorSettingsCallbacks,
) {
    Column {
        SectionHeader(title = stringResource(R.string.storage_advisor_settings_section))
        Text(
            text = stringResource(R.string.storage_advisor_settings_min_size),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        ADVISOR_MIN_SIZE_PRESETS_MB.forEach { mb ->
            RadioOptionRow(
                label = stringResource(R.string.storage_advisor_size_mb, mb),
                selected = settings.minSizeMb == mb,
                onClick = { callbacks.onMinSizeChange(mb) },
            )
        }
        Text(
            text = stringResource(R.string.storage_advisor_settings_unused_duration),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        ADVISOR_UNUSED_PRESETS_MONTHS.forEach { months ->
            RadioOptionRow(
                label = stringResource(R.string.storage_advisor_unused_months, months),
                selected = settings.unusedMonths == months,
                onClick = { callbacks.onUnusedMonthsChange(months) },
            )
        }
        Text(
            text = stringResource(R.string.storage_advisor_settings_staged_review),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        STAGED_REVIEW_PRESETS_DAYS.forEach { days ->
            RadioOptionRow(
                label = stringResource(R.string.storage_advisor_staged_review_days, days),
                selected = settings.stagedReviewDays == days,
                onClick = { callbacks.onStagedReviewDaysChange(days) },
            )
        }
    }
}

private val LOW_STORAGE_THRESHOLD_PRESETS_MB = listOf(500, 1_000, 2_000, 5_000)

@Composable
private fun DashboardSettingsSection(
    settings: DashboardSettingsState,
    onLowStorageThresholdChange: (Int) -> Unit,
) {
    Column {
        SectionHeader(
            title = stringResource(R.string.dashboard_settings_section),
            infoDescription = stringResource(R.string.dashboard_settings_info_body),
        )
        LOW_STORAGE_THRESHOLD_PRESETS_MB.forEach { mb ->
            RadioOptionRow(
                label = stringResource(R.string.dashboard_settings_threshold_mb, mb),
                selected = settings.lowStorageThresholdMb == mb,
                onClick = { onLowStorageThresholdChange(mb) },
            )
        }
    }
}

// Hosts the permission launcher itself so SettingsBody doesn't have to -- keeps that
// function's line count from creeping toward detekt's LongMethod threshold.
@Composable
private fun InsightsSettingsSectionHost(
    insightsSettings: InsightsSettingsState,
    onRunDailyInsightsChange: (Boolean) -> Unit,
    onNotifyMeEnabledChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            onNotifyMeEnabledChange(granted)
        }
    InsightsSettingsSection(
        runDailyInsights = insightsSettings.runDailyInsights,
        notifyMeEnabled = insightsSettings.notifyMeEnabled,
        onRunDailyInsightsChange = onRunDailyInsightsChange,
        onNotifyMeChange = { enabled ->
            if (needsNotificationPermission(context, enabled)) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onNotifyMeEnabledChange(enabled)
            }
        },
    )
}

@Composable
private fun InsightsSettingsSection(
    runDailyInsights: Boolean,
    notifyMeEnabled: Boolean,
    onRunDailyInsightsChange: (Boolean) -> Unit,
    onNotifyMeChange: (Boolean) -> Unit,
) {
    Column {
        SectionHeader(
            title = stringResource(R.string.insights_settings_section),
            infoDescription = stringResource(R.string.insights_settings_info_body),
        )
        SwitchRow(
            label = stringResource(R.string.insights_settings_run_daily),
            checked = runDailyInsights,
            onCheckedChange = onRunDailyInsightsChange,
        )
        SwitchRow(
            label = stringResource(R.string.insights_settings_notify_me),
            checked = notifyMeEnabled,
            onCheckedChange = onNotifyMeChange,
        )
    }
}

@Composable
internal fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionsSection(
    grantedFolderCount: Int,
    onOpenSystemSettings: () -> Unit,
) {
    Column {
        SectionHeader(
            title = stringResource(R.string.permissions_section),
            infoDescription = stringResource(R.string.permissions_protected_paths_explanation),
        )
        Text(
            text = stringResource(R.string.permissions_granted_count, grantedFolderCount),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        TextButton(
            onClick = onOpenSystemSettings,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Text(stringResource(R.string.permissions_open_system_settings))
        }
    }
}

@Composable
private fun LogsSection(onOpenLogs: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenLogs)
                .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(stringResource(R.string.logs_section), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.logs_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AuditSection(onOpenAudit: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAudit)
                .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(stringResource(R.string.audit_section), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.audit_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HelpSection(onOpenHelp: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenHelp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(stringResource(R.string.help_section), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.help_user_guide),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun openAppSystemSettings(context: Context) {
    val intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    context.startActivity(intent)
}

/** Turning "Notify me" on needs the real runtime permission on API 33+ -- below that, or when already granted, no request is needed. */
private fun needsNotificationPermission(
    context: Context,
    enabled: Boolean,
): Boolean {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
}
