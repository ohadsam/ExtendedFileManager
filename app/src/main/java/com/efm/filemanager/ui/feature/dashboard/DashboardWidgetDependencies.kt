package com.efm.filemanager.ui.feature.dashboard

import com.efm.filemanager.data.prefs.PreferencesRepository
import com.efm.filemanager.data.statistics.DeviceStorageRepository
import com.efm.filemanager.data.vault.VaultAuthRepository
import com.efm.filemanager.data.vault.VaultRepository
import com.efm.filemanager.data.vault.VaultUnlockState
import javax.inject.Inject

/**
 * Bundles [DashboardViewModel]'s low-storage- and Vault-status-widget dependencies together so
 * its own constructor stays under detekt's `LongParameterList` threshold -- a single catch-all
 * bundle rather than one per widget, since each new auto/metadata-only widget would otherwise
 * need its own dedicated constructor param just to stay under that same threshold again.
 */
class DashboardWidgetDependencies
    @Inject
    constructor(
        val deviceStorageRepository: DeviceStorageRepository,
        val preferencesRepository: PreferencesRepository,
        val vaultRepository: VaultRepository,
        val vaultUnlockState: VaultUnlockState,
        val vaultAuthRepository: VaultAuthRepository,
    )
