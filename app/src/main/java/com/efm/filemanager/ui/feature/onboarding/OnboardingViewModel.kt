package com.efm.filemanager.ui.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efm.filemanager.data.prefs.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Null means "not determined yet" (the DataStore read hasn't completed) -- distinct from a real true/false answer. */
@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val preferencesRepository: PreferencesRepository,
    ) : ViewModel() {
        private val _shouldShow = MutableStateFlow<Boolean?>(null)
        val shouldShow: StateFlow<Boolean?> = _shouldShow.asStateFlow()

        init {
            viewModelScope.launch {
                _shouldShow.value = !preferencesRepository.hasCompletedOnboarding.first()
            }
        }

        /** Marks onboarding as seen so it never shows again, whether the user finished it or skipped it. */
        fun complete() {
            viewModelScope.launch {
                preferencesRepository.setHasCompletedOnboarding(true)
                _shouldShow.value = false
            }
        }
    }
