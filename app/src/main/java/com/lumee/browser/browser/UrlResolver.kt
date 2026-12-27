package com.lumee.browser.browser

import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.SearchEngine
import java.net.IDN
import java.net.URI
import java.util.Locale

sealed interface ResolvedInput {
    data object Home : ResolvedInput
    data class LoadUrl(val url: String) : ResolvedInput
    data class Search(val query: String, val searchUrl: String) : ResolvedInput
    data class ExternalScheme(val uri: String, val scheme: String) : ResolvedInput
}

/**
 * Resolves raw address bar text into either a validated URL, a search query using
 * the user's selected [SearchEngine], or a safe external scheme.
 *
 * Security invariant: arbitrary text and dangerous inline schemes (such as javascript: or data:)
 * typed directly by the user are never executed as trusted URLs.
 */
object UrlResolver {

    private val externalSchemes = setOf("tel", "mailto", "sms", "geo", "market")
    private val blockedDirectSchemes = setOf("javascript", "data", "vbscript", "file", "content")
    private val ipv4Regex = Regex(
        """^((25[0-5]|2[0-4]\d|[01]?\d\d?)\.){3}(25[0-5]|2[0-4]\d|[01]?\d\d?)(:\d{1,5})?(/.*)?$"""
    )
    private val hostWithTldRegex = Regex(
        """^(localhost|[a-zA-Z0-9-]+(\.[a-zA-Z0-9-]+)+)(:\d{1,5})?(/[^\s]*)?$"""
    )

    fun resolve(rawInput: String, searchEngine: SearchEngine): ResolvedInput {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.equals(BrowserSettings.LUMEE_HOME_URL, ignoreCase = true)) {
            return ResolvedInput.Home
        }

        if (trimmed.equals("about:blank", ignoreCase = true)) {
            return ResolvedInput.LoadUrl("about:blank")
        }

        // Reject whitespace-containing input immediately as a search query (URLs cannot contain unencoded spaces)
        if (trimmed.any { it.isWhitespace() }) {
            return ResolvedInput.Search(trimmed, searchEngine.buildSearchUrl(trimmed))
        }

        val colonIdx = trimmed.indexOf(':')
        if (colonIdx > 0) {
            val schemeCandidate = trimmed.substring(0, colonIdx).lowercase(Locale.US)
            val isSchemeSyntax = schemeCandidate.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }
            if (isSchemeSyntax) {
                if (schemeCandidate in blockedDirectSchemes) {
                    return ResolvedInput.Search(trimmed, searchEngine.buildSearchUrl(trimmed))
                }
                if (schemeCandidate in externalSchemes) {
                    return ResolvedInput.ExternalScheme(trimmed, schemeCandidate)
                }
                if (schemeCandidate == "http" || schemeCandidate == "https") {
                    val normalized = normalizeExplicitHttpUrl(trimmed)
                    return if (normalized != null) {
                        ResolvedInput.LoadUrl(normalized)
                    } else {
                        ResolvedInput.Search(trimmed, searchEngine.buildSearchUrl(trimmed))
                    }
                }
            }
        }

        // Check for host:port without scheme (e.g. localhost:8080 or 127.0.0.1:3000) or domain.tld
        if (ipv4Regex.matches(trimmed)) {
            // Local/IP endpoints often serve HTTP or HTTPS; default to http for raw IPs only if explicitly local, else https
            val isPrivateIp = trimmed.startsWith("127.") ||
                trimmed.startsWith("10.") ||
                trimmed.startsWith("192.168.")
            val scheme = if (isPrivateIp) "http" else "https"
            return ResolvedInput.LoadUrl("$scheme://$trimmed")
        }

        if (hostWithTldRegex.matches(trimmed)) {
            val hostPart = trimmed.substringBefore('/').substringBefore(':')
            if (isValidDomainOrLocalhost(hostPart)) {
                val scheme = if (hostPart.equals("localhost", ignoreCase = true)) "http" else "https"
                val asciiUrl = toAsciiUrl("$scheme://$trimmed")
                if (asciiUrl != null) {
                    return ResolvedInput.LoadUrl(asciiUrl)
                }
            }
        }

        return ResolvedInput.Search(trimmed, searchEngine.buildSearchUrl(trimmed))
    }

    fun isSafeExternalScheme(uriString: String): Boolean {
        val scheme = uriString.substringBefore(':', "").lowercase(Locale.US)
        return scheme in externalSchemes || scheme == "intent"
    }

    fun isHttpOrHttps(uriString: String): Boolean {
        val lower = uriString.lowercase(Locale.US)
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    fun extractHost(uriString: String): String {
        return try {
            URI(uriString).host.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    fun displayHostOrUrl(uriString: String): String {
        if (uriString == BrowserSettings.LUMEE_HOME_URL || uriString.isBlank()) return ""
        return try {
            val uri = URI(uriString)
            val host = uri.host?.removePrefix("www.")
            if (!host.isNullOrBlank()) host else uriString
        } catch (_: Exception) {
            uriString
        }
    }

    private fun normalizeExplicitHttpUrl(candidate: String): String? {
        return try {
            val uri = URI(candidate)
            val host = uri.host ?: return null
            if (host.isBlank()) return null
            val asciiHost = IDN.toASCII(host)
            if (asciiHost.isBlank()) null else candidate
        } catch (_: Exception) {
            null
        }
    }

    private fun toAsciiUrl(candidate: String): String? {
        return try {
            val uri = URI(candidate)
            val host = uri.host ?: return null
            if (host.isBlank()) return null
            val asciiHost = IDN.toASCII(host)
            if (asciiHost.isBlank()) null else candidate
        } catch (_: Exception) {
            null
        }
    }

    private fun isValidDomainOrLocalhost(host: String): Boolean {
        if (host.equals("localhost", ignoreCase = true)) return true
        val parts = host.split('.')
        if (parts.size < 2) return false
        val tld = parts.last()
        // TLD must be 2..24 letters (or punycode xn--...) and labels non-empty
        val validTld = (tld.length in 2..24 && tld.all { it.isLetter() }) ||
            tld.startsWith("xn--", ignoreCase = true)
        return validTld && parts.all { part ->
            part.isNotEmpty() && !part.startsWith("-") && !part.endsWith("-")
        }
    }
}
