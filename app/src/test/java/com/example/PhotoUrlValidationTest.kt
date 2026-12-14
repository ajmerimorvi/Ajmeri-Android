package com.example

import com.example.core.media.isValidHttpsPhotoUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for HTTPS photo URL validation used before saving member profile photos
 * and parsing ImageKit upload responses.
 */
class PhotoUrlValidationTest {

    @Test
    fun acceptsValidHttpsUrls() {
        assertTrue(isValidHttpsPhotoUrl("https://ik.imagekit.io/ajmeri/persons/abc123.jpg"))
        assertTrue(isValidHttpsPhotoUrl("https://ik.imagekit.io/ajmeri/events/cover.webp?tr=w-1600"))
        assertTrue(isValidHttpsPhotoUrl("  HTTPS://cdn.example.org/photos/member.png  "))
    }

    @Test
    fun rejectsEmptyAndBlankValues() {
        assertFalse(isValidHttpsPhotoUrl(null))
        assertFalse(isValidHttpsPhotoUrl(""))
        assertFalse(isValidHttpsPhotoUrl("   "))
    }

    @Test
    fun rejectsHttpUrls() {
        assertFalse(isValidHttpsPhotoUrl("http://ik.imagekit.io/ajmeri/persons/abc123.jpg"))
        assertFalse(isValidHttpsPhotoUrl("HTTP://example.com/photo.jpg"))
    }

    @Test
    fun rejectsNonUrlTextAndMalformedUrls() {
        assertFalse(isValidHttpsPhotoUrl("not a url"))
        assertFalse(isValidHttpsPhotoUrl("ftp://example.com/photo.jpg"))
        assertFalse(isValidHttpsPhotoUrl("https://"))
        assertFalse(isValidHttpsPhotoUrl("https://localhost/photo.jpg"))
        assertFalse(isValidHttpsPhotoUrl("https://example.com/has space.jpg"))
        assertFalse(isValidHttpsPhotoUrl("/ajmeri/persons/local-path.jpg"))
    }
}
