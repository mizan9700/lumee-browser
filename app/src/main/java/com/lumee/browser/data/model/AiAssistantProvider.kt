package com.lumee.browser.data.model

enum class AiAssistantProvider(
    val id: String,
    val displayName: String,
    val url: String,
    val domain: String,
    val shortBadge: String,
    val accentHex: Long
) {
    CHATGPT(
        id = "chatgpt",
        displayName = "ChatGPT",
        url = "https://chatgpt.com/",
        domain = "chatgpt.com",
        shortBadge = "GPT",
        accentHex = 0xFF10A37F
    ),
    COPILOT(
        id = "copilot",
        displayName = "Microsoft Copilot",
        url = "https://copilot.microsoft.com/",
        domain = "copilot.microsoft.com",
        shortBadge = "CP",
        accentHex = 0xFF2563EB
    ),
    CLAUDE(
        id = "claude",
        displayName = "Claude",
        url = "https://claude.ai/",
        domain = "claude.ai",
        shortBadge = "CL",
        accentHex = 0xFFD97757
    ),
    PERPLEXITY(
        id = "perplexity",
        displayName = "Perplexity",
        url = "https://www.perplexity.ai/",
        domain = "perplexity.ai",
        shortBadge = "PX",
        accentHex = 0xFF20808D
    );

    companion object {
        fun fromId(id: String?): AiAssistantProvider =
            entries.firstOrNull { it.id == id } ?: CHATGPT
    }
}
