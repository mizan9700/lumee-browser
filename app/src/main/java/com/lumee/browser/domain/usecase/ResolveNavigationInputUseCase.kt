package com.lumee.browser.domain.usecase

import com.lumee.browser.browser.ResolvedInput
import com.lumee.browser.browser.UrlResolver
import com.lumee.browser.data.model.SearchEngine
import javax.inject.Inject

class ResolveNavigationInputUseCase @Inject constructor() {
    operator fun invoke(rawInput: String, searchEngine: SearchEngine): ResolvedInput {
        return UrlResolver.resolve(rawInput, searchEngine)
    }
}
