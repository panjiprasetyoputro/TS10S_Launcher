package com.panji.headunitlauncher.media

import android.graphics.drawable.Icon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class HeadunitNotificationListenerServiceTest {

    @Test
    fun `buildResourceIconCacheKey skips resId and resPackage for non-resource icons`() {
        val nonResourceTypes = listOf(
            null,
            Icon.TYPE_BITMAP,
            Icon.TYPE_DATA,
            Icon.TYPE_URI,
            Icon.TYPE_ADAPTIVE_BITMAP,
            Icon.TYPE_URI_ADAPTIVE_BITMAP,
        )

        for (type in nonResourceTypes) {
            val key = HeadunitNotificationListenerService.buildResourceIconCacheKey(
                packageName = "com.google.android.apps.maps",
                iconType = type,
                resPackageProvider = { fail("resPackage must not be accessed for iconType=$type"); null },
                resIdProvider = { fail("resId must not be accessed for iconType=$type"); 0 },
                title = "Belok kanan",
            )
            assertNull("Expected null cache key for iconType=$type", key)
        }
    }

    @Test
    fun `buildResourceIconCacheKey builds key for resource icons`() {
        val key = HeadunitNotificationListenerService.buildResourceIconCacheKey(
            packageName = "com.google.android.apps.maps",
            iconType = Icon.TYPE_RESOURCE,
            resPackageProvider = { "com.google.android.apps.maps" },
            resIdProvider = { 12345 },
            title = "200 m • Belok kanan",
        )

        assertEquals(
            "com.google.android.apps.maps|${Icon.TYPE_RESOURCE}|com.google.android.apps.maps|12345|200 m • Belok kanan",
            key,
        )
    }

    @Test
    fun `buildResourceIconCacheKey returns null when resource lookup fails`() {
        val key = HeadunitNotificationListenerService.buildResourceIconCacheKey(
            packageName = "com.waze",
            iconType = Icon.TYPE_RESOURCE,
            resPackageProvider = { throw IllegalStateException("unavailable") },
            resIdProvider = { throw IllegalStateException("unavailable") },
            title = "Lurus terus",
        )

        assertNull(key)
    }
}
