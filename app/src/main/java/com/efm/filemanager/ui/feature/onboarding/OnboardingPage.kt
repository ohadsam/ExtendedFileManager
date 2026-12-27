package com.efm.filemanager.ui.feature.onboarding

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Security
import androidx.compose.ui.graphics.vector.ImageVector
import com.efm.filemanager.R

/** One page of the first-launch onboarding carousel [OnboardingScreen] shows. */
data class OnboardingPage(
    val icon: ImageVector,
    val titleRes: Int,
    val bodyRes: Int,
)

val onboardingPages =
    listOf(
        OnboardingPage(Icons.Filled.Dashboard, R.string.onboarding_welcome_title, R.string.onboarding_welcome_body),
        OnboardingPage(Icons.Filled.Folder, R.string.onboarding_browse_title, R.string.onboarding_browse_body),
        OnboardingPage(Icons.Filled.FileCopy, R.string.onboarding_cleanup_title, R.string.onboarding_cleanup_body),
        OnboardingPage(Icons.Filled.Security, R.string.onboarding_security_title, R.string.onboarding_security_body),
    )
