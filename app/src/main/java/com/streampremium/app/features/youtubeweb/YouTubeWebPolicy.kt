package com.streampremium.app.features.youtubeweb

import java.net.URI

object YouTubeWebPolicy {
    const val HOME_URL = "https://m.youtube.com"

    private val allowedHostSuffixes = listOf(
        "youtube.com",
        "youtu.be",
        "accounts.google.com",
        "consent.google.com",
        "myaccount.google.com",
    )

    fun shouldOpenInApp(url: String?): Boolean {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val uri = runCatching { URI(raw) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "https") return false
        val host = uri.host?.lowercase().orEmpty()
        if (host.isEmpty()) return false
        return allowedHostSuffixes.any { suffix ->
            host == suffix || host.endsWith(".$suffix")
        }
    }
}
