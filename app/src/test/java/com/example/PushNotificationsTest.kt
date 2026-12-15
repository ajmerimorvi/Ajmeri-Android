package com.example

import com.example.core.push.PushNotificationStatus
import com.example.core.push.PushNotificationTypes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PushNotificationsTest {

    @Test
    fun sanitizeMutedTypesNeverIncludesEventCancelledOrUnknown() {
        val sanitized = PushNotificationTypes.sanitizeMutedTypes(
            listOf(
                PushNotificationTypes.EVENT_REMINDER,
                PushNotificationTypes.EVENT_CANCELLED,
                "unknown_type",
                "  event_published ",
                PushNotificationTypes.EVENT_REMINDER,
            ),
        )
        assertEquals(
            listOf(
                PushNotificationTypes.EVENT_REMINDER,
                PushNotificationTypes.EVENT_PUBLISHED,
            ),
            sanitized,
        )
        assertFalse(PushNotificationTypes.EVENT_CANCELLED in sanitized)
    }

    @Test
    fun statusDefaultsAndEffectiveMutedTypes() {
        val status = PushNotificationStatus(
            deviceCount = 2,
            thisDeviceRegistered = true,
            pushEnabled = null,
            mutedTypes = listOf(
                PushNotificationTypes.EVENT_INVITATION,
                PushNotificationTypes.EVENT_CANCELLED,
            ),
        )
        assertTrue(status.effectivePushEnabled)
        assertEquals(setOf(PushNotificationTypes.EVENT_INVITATION), status.effectiveMutedTypes)
    }
}
