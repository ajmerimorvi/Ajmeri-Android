package com.example

import com.example.feature.business.resolveBusinessCardImageUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BusinessCardImageTest {

    @Test
    fun logoOnlyReturnsLogo() {
        val result = resolveBusinessCardImageUrl(
            logoUrl = "https://ik.imagekit.io/ajmeri/logo.webp",
            photoUrls = null,
        )
        assertEquals("https://ik.imagekit.io/ajmeri/logo.webp", result)
    }

    @Test
    fun photosOnlyReturnsFirstPhoto() {
        val result = resolveBusinessCardImageUrl(
            logoUrl = null,
            photoUrls = listOf(
                "https://ik.imagekit.io/ajmeri/photo1.jpg",
                "https://ik.imagekit.io/ajmeri/photo2.jpg",
            ),
        )
        assertEquals("https://ik.imagekit.io/ajmeri/photo1.jpg", result)
    }

    @Test
    fun bothPresentPrefersLogoOverPhotos() {
        val result = resolveBusinessCardImageUrl(
            logoUrl = "https://ik.imagekit.io/ajmeri/logo.png",
            photoUrls = listOf("https://ik.imagekit.io/ajmeri/photo1.jpg"),
        )
        assertEquals("https://ik.imagekit.io/ajmeri/logo.png", result)
    }

    @Test
    fun nonePresentReturnsNull() {
        assertNull(resolveBusinessCardImageUrl(logoUrl = null, photoUrls = null))
        assertNull(resolveBusinessCardImageUrl(logoUrl = null, photoUrls = emptyList()))
    }

    @Test
    fun blankStringsFallBackOrReturnNull() {
        // Blank logo falls back to first non-blank photo
        val fallback = resolveBusinessCardImageUrl(
            logoUrl = "   ",
            photoUrls = listOf("", "  ", "https://ik.imagekit.io/ajmeri/photo3.webp"),
        )
        assertEquals("https://ik.imagekit.io/ajmeri/photo3.webp", fallback)

        // All blank returns null
        assertNull(
            resolveBusinessCardImageUrl(
                logoUrl = "   ",
                photoUrls = listOf("", "   ", "\t"),
            ),
        )
    }
}
