package com.agrovision.agro

import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.NetworkModule
import com.agrovision.agro.core.session.DraftSanitizer
import com.agrovision.agro.core.session.LayoutDensity
import com.agrovision.agro.core.session.ThemeMode
import com.agrovision.agro.data.model.AuthResponse
import com.agrovision.agro.data.model.FarmOut
import com.agrovision.agro.data.model.GlobalSearchResponse
import com.agrovision.agro.data.model.NotificationConfigOut
import com.agrovision.agro.data.model.NotificationMatrixHelper
import com.agrovision.agro.data.model.SseNotificationEvent
import com.agrovision.agro.ui.components.AgroTimeFormatter
import com.agrovision.agro.ui.components.AgroTourCatalog
import com.agrovision.agro.ui.components.agroTr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgroUxAndDataSyncTest {

    @Test
    fun `theme mode and layout density wire roundtrip safely`() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromWire("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromWire("LIGHT"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromWire("unknown"))
        assertEquals(LayoutDensity.COMPACT, LayoutDensity.fromWire("compact"))
        assertEquals(LayoutDensity.COMFORTABLE, LayoutDensity.fromWire(null))
    }

    @Test
    fun `notification matrix normalizer locks security_alerts ON across all channels`() {
        val raw = mapOf(
            "diagnosis" to mapOf("in_app" to true, "push" to false, "email" to true),
            "weather_spray" to mapOf("in_app" to false, "push" to false, "email" to false),
            "security_alerts" to mapOf("in_app" to false, "push" to false, "email" to false),
        )
        val normalized = NotificationMatrixHelper.normalize(raw)
        assertEquals(true, normalized["security_alerts"]?.get("in_app"))
        assertEquals(true, normalized["security_alerts"]?.get("push"))
        assertEquals(true, normalized["security_alerts"]?.get("email"))
        assertEquals(false, normalized["weather_spray"]?.get("in_app"))
        assertEquals(true, normalized["diagnosis"]?.get("email"))
    }

    @Test
    fun `non-secret draft sanitizer strips PINs, OTPs, passwords, and tokens`() {
        val json = DraftSanitizer.sanitizeMap(
            mapOf(
                "name" to "Adhayan Dam",
                "farmName" to "Bardhaman North",
                "pin" to "1234",
                "signupPin" to "9999",
                "otpCode" to "445566",
                "authToken" to "secret-jwt",
            )
        )
        assertTrue(json.contains("Adhayan Dam"))
        assertTrue(json.contains("Bardhaman North"))
        assertFalse(json.contains("1234"))
        assertFalse(json.contains("9999"))
        assertFalse(json.contains("445566"))
        assertFalse(json.contains("secret-jwt"))
    }

    @Test
    fun `utc timestamp and date-only calendar formatting preserve date-only values`() {
        val formattedDate = AgroTimeFormatter.formatDateOnly("2026-11-01")
        assertTrue(formattedDate.contains("2026"))
        assertTrue(formattedDate.contains("1"))
        val localText = AgroTimeFormatter.formatUtcToLocal("2026-03-08T07:30:00Z")
        assertTrue(localText.isNotBlank())
        assertTrue(localText.contains("2026"))
    }

    @Test
    fun `preferences, search, farm version, and SSE sync decode cleanly from backend JSON`() {
        val authJson = """
            {
              "farmer_id": "f-99",
              "name": "Adhayan Dam",
              "role": "agronomist",
              "version": 3,
              "preferences": {
                "theme": "dark",
                "language": "hi",
                "layout": "compact",
                "tutorial_completed": true,
                "version": 3
              },
              "message": "OK"
            }
        """.trimIndent()
        val auth = NetworkModule.json.decodeFromString<AuthResponse>(authJson)
        assertEquals("agronomist", auth.role)
        assertEquals("dark", auth.preferences.theme)
        assertEquals("compact", auth.preferences.layout)
        assertTrue(auth.preferences.tutorialCompleted)

        val farmJson = """
            {
              "id": "farm-1",
              "farmer_id": "f-99",
              "farm_name": "North Plot",
              "version": 4,
              "duplicate_warnings": ["Likely duplicate parcel nearby"],
              "created_at": "2026-12-26T10:00:00Z"
            }
        """.trimIndent()
        val farm = NetworkModule.json.decodeFromString<FarmOut>(farmJson)
        assertEquals(4, farm.version)
        assertEquals(1, farm.duplicateWarnings.size)

        val searchJson = """
            {
              "query": "Wheat",
              "groups": {
                "parcels": [{"id": "farm-1", "title": "North Plot", "subtitle": "Wheat", "type": "parcel"}],
                "reports": [],
                "crops": [{"id": "wheat", "title": "Wheat", "subtitle": "Cereals", "type": "crop"}]
              },
              "total": 2
            }
        """.trimIndent()
        val search = NetworkModule.json.decodeFromString<GlobalSearchResponse>(searchJson)
        assertEquals(2, search.total)
        assertEquals("North Plot", search.groups.parcels.first().title)

        val sseJson = """
            {"type":"farmer_sync","farmer_id":"f-99","entity":"farm","action":"update","entity_id":"farm-1","version":5}
        """.trimIndent()
        val sse = NetworkModule.json.decodeFromString<SseNotificationEvent>(sseJson)
        assertEquals("farmer_sync", sse.type)
        assertEquals("farm", sse.entity)
        assertEquals(5, sse.version)
    }

    @Test
    fun `multilingual helper and guided tour cover every route in en, hi, and pa`() {
        assertEquals("Hello", agroTr("en", "Hello", "नमस्ते", "ਸਤ ਸ੍ਰੀ ਅਕਾਲ"))
        assertEquals("नमस्ते", agroTr("hi", "Hello", "नमस्ते", "ਸਤ ਸ੍ਰੀ ਅਕਾਲ"))
        assertEquals("ਸਤ ਸ੍ਰੀ ਅਕਾਲ", agroTr("pa", "Hello", "नमस्ते", "ਸਤ ਸ੍ਰੀ ਅਕਾਲ"))

        val routes = AgroTourCatalog.steps.map { it.route }.toSet()
        assertTrue(routes.containsAll(listOf("dashboard", "diagnosis", "geospatial", "analytics", "advisory", "assistant", "profile")))
        AgroTourCatalog.steps.forEach { step ->
            assertTrue(step.titleEn.isNotBlank() && step.titleHi.isNotBlank() && step.titlePa.isNotBlank())
            assertTrue(step.voiceEn.isNotBlank() && step.voiceHi.isNotBlank() && step.voicePa.isNotBlank())
        }
    }
}
