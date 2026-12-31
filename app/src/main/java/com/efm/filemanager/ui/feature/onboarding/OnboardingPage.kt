package com.efm.filemanager.ui.feature.onboarding

import com.efm.filemanager.R

/**
 * One page of the first-launch onboarding carousel [OnboardingScreen] shows.
 *
 * Each page's hero visual is a looping [animationRes] Lottie animation from the FilOS brand kit,
 * falling back to a static illustration when the system "remove animations" accessibility setting
 * is on, or to [illustrationResDark] in dark theme (the brand kit's animations are light-panel-only;
 * dark theme uses the kit's pre-recolored dark illustration instead of attempting to recolor the
 * animation at runtime).
 */
data class OnboardingPage(
    val animationRes: Int,
    val illustrationRes: Int,
    val illustrationResDark: Int,
    val loopAnimation: Boolean,
    val titleRes: Int,
    val bodyRes: Int,
)

val onboardingPages =
    listOf(
        OnboardingPage(
            animationRes = R.raw.filos_anim_splash,
            illustrationRes = R.drawable.ic_launcher_foreground,
            illustrationResDark = R.drawable.ic_launcher_foreground,
            loopAnimation = false,
            titleRes = R.string.onboarding_welcome_title,
            bodyRes = R.string.onboarding_welcome_body,
        ),
        OnboardingPage(
            animationRes = R.raw.filos_anim_onboarding_browse,
            illustrationRes = R.drawable.filos_illustration_onboarding_browse,
            illustrationResDark = R.drawable.filos_illustration_onboarding_browse_dark,
            loopAnimation = true,
            titleRes = R.string.onboarding_browse_title,
            bodyRes = R.string.onboarding_browse_body,
        ),
        OnboardingPage(
            animationRes = R.raw.filos_anim_onboarding_extract,
            illustrationRes = R.drawable.filos_illustration_onboarding_extract,
            illustrationResDark = R.drawable.filos_illustration_onboarding_extract_dark,
            loopAnimation = true,
            titleRes = R.string.onboarding_extract_title,
            bodyRes = R.string.onboarding_extract_body,
        ),
        OnboardingPage(
            animationRes = R.raw.filos_anim_onboarding_dashboard,
            illustrationRes = R.drawable.filos_illustration_onboarding_dashboard,
            illustrationResDark = R.drawable.filos_illustration_onboarding_dashboard_dark,
            loopAnimation = true,
            titleRes = R.string.onboarding_cleanup_title,
            bodyRes = R.string.onboarding_cleanup_body,
        ),
        OnboardingPage(
            animationRes = R.raw.filos_anim_onboarding_vault,
            illustrationRes = R.drawable.filos_illustration_onboarding_vault,
            illustrationResDark = R.drawable.filos_illustration_onboarding_vault_dark,
            loopAnimation = true,
            titleRes = R.string.onboarding_security_title,
            bodyRes = R.string.onboarding_security_body,
        ),
    )
