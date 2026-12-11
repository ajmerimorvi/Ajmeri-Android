package com.example.feature.synnera

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import java.util.UUID

sealed interface ResolvedSynneraDestination {
    data object BrandHub : ResolvedSynneraDestination
    data class ExternalUrl(val url: String, val destinationType: String) : ResolvedSynneraDestination
    data class PhoneDial(val telUri: String) : ResolvedSynneraDestination
    data object None : ResolvedSynneraDestination

    val isOutbound: Boolean
        get() = this is ExternalUrl || this is PhoneDial

    val outboundType: String?
        get() = when (this) {
            is ExternalUrl -> destinationType
            is PhoneDial -> "phone"
            BrandHub, None -> null
        }
}

private val WHATSAPP_DIGITS_REGEX = Regex("^\\d{10,15}$")
private val PHONE_REGEX = Regex("^\\+?\\d{10,15}$")
private val HEX_COLOR_REGEX = Regex("^#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")

/**
 * Strictly validates and resolves Synnera destination_type and destination_value per specification:
 * - brand_hub -> open Brand Hub inside the app
 * - website -> only if value starts with https://
 * - whatsapp -> starts with https://wa.me/ or https://api.whatsapp.com/, or 10..15 digits -> https://wa.me/<digits>
 * - phone -> optional + followed by 10..15 digits -> tel:<value>
 * - brochure / product -> only if value starts with https://
 * - anything else -> None (do nothing)
 */
fun resolveSynneraDestination(
    destinationType: String?,
    destinationValue: String?,
): ResolvedSynneraDestination {
    val type = destinationType?.trim()?.lowercase().orEmpty()
    val value = destinationValue?.trim().orEmpty()

    return when (type) {
        "brand_hub" -> ResolvedSynneraDestination.BrandHub

        "website", "brochure", "product" -> {
            if (isSafeHttpsUrl(value)) {
                ResolvedSynneraDestination.ExternalUrl(url = value, destinationType = type)
            } else {
                ResolvedSynneraDestination.None
            }
        }

        "whatsapp" -> {
            when {
                isSafeWhatsAppUrl(value) -> {
                    ResolvedSynneraDestination.ExternalUrl(url = value, destinationType = "whatsapp")
                }
                WHATSAPP_DIGITS_REGEX.matches(value) -> {
                    ResolvedSynneraDestination.ExternalUrl(
                        url = "https://wa.me/$value",
                        destinationType = "whatsapp",
                    )
                }
                else -> ResolvedSynneraDestination.None
            }
        }

        "phone" -> {
            if (PHONE_REGEX.matches(value)) {
                ResolvedSynneraDestination.PhoneDial(telUri = "tel:$value")
            } else {
                ResolvedSynneraDestination.None
            }
        }

        else -> ResolvedSynneraDestination.None
    }
}

private fun isSafeHttpsUrl(value: String): Boolean {
    if (!value.startsWith("https://")) return false
    if (value.length <= "https://".length) return false
    if (value.any { it.isWhitespace() || it.isISOControl() }) return false
    return true
}

private fun isSafeWhatsAppUrl(value: String): Boolean {
    val validPrefix = value.startsWith("https://wa.me/") ||
        value.startsWith("https://api.whatsapp.com/")
    if (!validPrefix) return false
    if (value.any { it.isWhitespace() || it.isISOControl() }) return false
    return true
}

/**
 * Executes a resolved Synnera destination.
 * Returns true if an external activity was launched, false otherwise.
 */
fun executeSynneraDestination(
    context: Context,
    destination: ResolvedSynneraDestination,
    onOpenBrandHub: () -> Unit,
): Boolean = when (destination) {
    ResolvedSynneraDestination.BrandHub -> {
        onOpenBrandHub()
        false
    }
    is ResolvedSynneraDestination.ExternalUrl -> {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(destination.url))
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
    is ResolvedSynneraDestination.PhoneDial -> {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse(destination.telUri))
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
    ResolvedSynneraDestination.None -> false
}

/**
 * Parses a strict #RRGGBB or #AARRGGBB hex string into a Compose Color, falling back safely if invalid.
 */
fun parseSynneraHexColor(raw: String?, fallback: Color): Color {
    val trimmed = raw?.trim().orEmpty()
    if (!HEX_COLOR_REGEX.matches(trimmed)) return fallback
    val hex = trimmed.removePrefix("#")
    val parsedLong = hex.toLongOrNull(16) ?: return fallback
    return when (hex.length) {
        6 -> Color(0xFF000000L or parsedLong)
        8 -> Color(parsedLong)
        else -> fallback
    }
}

fun generateSynneraClientEventId(): String {
    val randomPart = UUID.randomUUID().toString().replace("-", "").take(10)
    return "evt_${System.currentTimeMillis()}_$randomPart"
}
