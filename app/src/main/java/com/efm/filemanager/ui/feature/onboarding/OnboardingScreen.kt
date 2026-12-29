package com.efm.filemanager.ui.feature.onboarding

import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.efm.filemanager.R
import kotlinx.coroutines.launch

/**
 * The first-launch carousel [onboardingPages] walk through -- shown once ([OnboardingViewModel]
 * tracks that via [com.efm.filemanager.data.prefs.PreferencesRepository.hasCompletedOnboarding]),
 * skippable from any page, with the last page's button finishing it instead of advancing.
 */
@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == onboardingPages.lastIndex

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onComplete) { Text(stringResource(R.string.onboarding_skip)) }
            }
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                OnboardingPageBody(onboardingPages[page])
            }
            OnboardingPageIndicator(pageCount = onboardingPages.size, currentPage = pagerState.currentPage)
            Button(
                onClick = {
                    if (isLastPage) {
                        onComplete()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) {
                Text(stringResource(if (isLastPage) R.string.onboarding_get_started else R.string.onboarding_next))
            }
        }
    }
}

private const val HERO_SIZE_DP = 240

/** True when the system "remove animations" accessibility setting is on. */
@Composable
private fun isReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

@Composable
private fun OnboardingPageBody(page: OnboardingPage) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(32.dp),
    ) {
        OnboardingHero(page)
        Text(
            stringResource(page.titleRes),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 24.dp),
        )
        Text(
            stringResource(page.bodyRes),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/**
 * The brand-kit hero visual for one onboarding page. Plays its Lottie animation on loop (or once,
 * for the splash mark on the welcome page), unless dark theme is active (the kit's animations are
 * light-panel artwork, so dark theme uses the pre-recolored dark illustration instead) or the
 * system "remove animations" setting is on (then the light illustration, as a static substitute).
 */
@Composable
private fun OnboardingHero(page: OnboardingPage) {
    val modifier = Modifier.size(HERO_SIZE_DP.dp)
    if (isSystemInDarkTheme()) {
        Image(painterResource(page.illustrationResDark), contentDescription = null, modifier = modifier)
    } else if (isReducedMotionEnabled()) {
        Image(painterResource(page.illustrationRes), contentDescription = null, modifier = modifier)
    } else {
        val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(page.animationRes))
        val iterations = if (page.loopAnimation) LottieConstants.IterateForever else 1
        val progress by animateLottieCompositionAsState(composition, iterations = iterations)
        LottieAnimation(composition = composition, progress = { progress }, modifier = modifier)
    }
}

private val INDICATOR_DOT_SIZE = 8.dp
private val INDICATOR_DOT_SPACING = 6.dp

@Composable
private fun OnboardingPageIndicator(
    pageCount: Int,
    currentPage: Int,
) {
    val description = stringResource(R.string.onboarding_page_indicator, currentPage + 1, pageCount)
    Row(
        horizontalArrangement = Arrangement.spacedBy(INDICATOR_DOT_SPACING, Alignment.CenterHorizontally),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .semantics { contentDescription = description },
    ) {
        repeat(pageCount) { index ->
            val color = if (index == currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            IndicatorDot(color = color)
        }
    }
}

@Composable
private fun IndicatorDot(color: Color) {
    Surface(color = color, shape = CircleShape, modifier = Modifier.size(INDICATOR_DOT_SIZE).clip(CircleShape)) {}
}
