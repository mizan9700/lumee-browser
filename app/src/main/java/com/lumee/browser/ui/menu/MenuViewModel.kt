package com.lumee.browser.ui.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.repository.SettingsRepository
import com.lumee.browser.domain.usecase.SearchEngineUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MenuViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val searchEngineUseCase: SearchEngineUseCase
) : ViewModel() {

    val settings: StateFlow<BrowserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowserSettings())

    private val _isMenuOpen = MutableStateFlow(false)
    val isMenuOpen: StateFlow<Boolean> = _isMenuOpen.asStateFlow()

    private val _isSearchEnginePickerOpen = MutableStateFlow(false)
    val isSearchEnginePickerOpen: StateFlow<Boolean> = _isSearchEnginePickerOpen.asStateFlow()

    fun openMenu() {
        _isMenuOpen.value = true
    }

    fun closeMenu() {
        _isMenuOpen.value = false
        _isSearchEnginePickerOpen.value = false
    }

    fun openSearchEnginePicker() {
        _isSearchEnginePickerOpen.value = true
    }

    fun closeSearchEnginePicker() {
        _isSearchEnginePickerOpen.value = false
    }

    fun selectSearchEngine(engine: SearchEngine) {
        viewModelScope.launch {
            searchEngineUseCase.selectSearchEngine(engine)
            _isSearchEnginePickerOpen.value = false
        }
    }
}
