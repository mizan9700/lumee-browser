package com.lumee.browser.domain.usecase

import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.repository.SettingsRepository
import javax.inject.Inject

class SearchEngineUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    suspend fun completeOnboarding(engine: SearchEngine) =
        settingsRepository.completeOnboarding(engine)

    suspend fun selectSearchEngine(engine: SearchEngine) =
        settingsRepository.setSearchEngine(engine)

    fun buildSearchUrl(query: String, engine: SearchEngine): String =
        engine.buildSearchUrl(query)
}
