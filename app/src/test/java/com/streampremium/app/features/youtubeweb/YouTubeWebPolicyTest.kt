package com.streampremium.app.features.youtubeweb

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeWebPolicyTest {
    @Test
    fun allowsOfficialYouTubeAndGoogleSignInOverHttps() {
        assertTrue(YouTubeWebPolicy.shouldOpenInApp("https://m.youtube.com/watch?v=HR20Uic-keI"))
        assertTrue(YouTubeWebPolicy.shouldOpenInApp("https://www.youtube.com/shorts/Qcyo_bKvIKw"))
        assertTrue(YouTubeWebPolicy.shouldOpenInApp("https://youtu.be/HR20Uic-keI"))
        assertTrue(YouTubeWebPolicy.shouldOpenInApp("https://accounts.google.com/v3/signin"))
    }

    @Test
    fun rejectsNonHttpsAndExternalDomains() {
        assertFalse(YouTubeWebPolicy.shouldOpenInApp("http://m.youtube.com"))
        assertFalse(YouTubeWebPolicy.shouldOpenInApp("javascript:alert(1)"))
        assertFalse(YouTubeWebPolicy.shouldOpenInApp("file:///etc/passwd"))
        assertFalse(YouTubeWebPolicy.shouldOpenInApp("https://evil-youtube.com/phish"))
        assertFalse(YouTubeWebPolicy.shouldOpenInApp("https://example.com/promo"))
    }
}
