package com.agrovision.agro

import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.network.BaseUrlProvider
import com.agrovision.agro.core.network.NetworkModule
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.AuthResponse
import com.agrovision.agro.data.model.ChatResponse
import com.agrovision.agro.data.model.DiagnosisReportOut
import com.agrovision.agro.data.model.GoogleAuthRequest
import com.agrovision.agro.data.model.LoginRequest
import com.agrovision.agro.data.model.MarketPricesLiveEnvelopeOut
import com.agrovision.agro.data.model.PhoneOtpSendRequest
import com.agrovision.agro.data.model.PhoneOtpSendResponse
import com.agrovision.agro.data.model.SignUpRequest
import com.agrovision.agro.data.model.SseNotificationEvent
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class AgroCoreAndSerializationTest {

    @Test
    fun `app language resolves en hi pa and defaults safely`() {
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.HI, AppLanguage.fromCode("hi-IN"))
        assertEquals(AppLanguage.PA, AppLanguage.fromCode("pa_IN"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode(null))
    }

    @Test
    fun `session manager normalizes local and lan base urls`() {
        assertEquals("https://laptop-idq4639e.tail356370.ts.net/", BuildConfig.BASE_URL)
        assertEquals("http://127.0.0.1:8000/", SessionManager.normalizeBaseUrl("127.0.0.1:8000"))
        assertEquals("http://192.168.1.42:8000/", SessionManager.normalizeBaseUrl("http://192.168.1.42:8000"))
        assertNull(SessionManager.normalizeBaseUrl("   "))
    }

    @Test
    fun `base url provider rewrites default host dynamically`() {
        val provider = BaseUrlProvider()
        provider.setBaseUrl("http://127.0.0.1:8000/")

        var capturedUrl: String? = null
        val chain = object : Interceptor.Chain {
            private val initial = Request.Builder().url("${BuildConfig.BASE_URL}api/health").build()
            override fun request(): Request = initial
            override fun proceed(request: Request): Response {
                capturedUrl = request.url.toString()
                return Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody())
                    .build()
            }
            override fun connection(): Connection? = null
            override fun call(): Call = throw UnsupportedOperationException()
            override fun connectTimeoutMillis(): Int = 1000
            override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
            override fun readTimeoutMillis(): Int = 1000
            override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
            override fun writeTimeoutMillis(): Int = 1000
            override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        }

        val resp = provider.dynamicBaseUrlInterceptor().intercept(chain)
        assertEquals(200, resp.code)
        assertEquals("http://127.0.0.1:8000/api/health", capturedUrl)
    }

    @Test
    fun `kotlinx serialization decodes FastAPI responses accurately`() {
        val authJson = """
            {
              "farmer_id": "f-1",
              "phone": "9382657200",
              "name": "Adhayan Dam",
              "preferred_language": "hi",
              "onboarded": true,
              "farm_id": "farm-1",
              "farm_name": "North Plot",
              "state": "Punjab",
              "district": "Ludhiana",
              "message": "OK"
            }
        """.trimIndent()
        val auth = NetworkModule.json.decodeFromString<AuthResponse>(authJson)
        assertEquals("f-1", auth.farmerId)
        assertEquals("hi", auth.preferredLanguage)
        assertTrue(auth.onboarded)

        val sseJson = """
            {
              "type": "inbound_alert",
              "id": "log-1",
              "farmer_id": "f-1",
              "channel": "whatsapp",
              "direction": "inbound",
              "phone_number": "9382657200",
              "message_text": "WEATHER",
              "status": "RECEIVED"
            }
        """.trimIndent()
        val sse = NetworkModule.json.decodeFromString<SseNotificationEvent>(sseJson)
        assertEquals("inbound_alert", sse.type)
        assertEquals("whatsapp", sse.channel)

        val chatJson = """
            {
              "reply": "Apply neem oil 1500 ppm in early morning.",
              "language": "pa",
              "quick_suggestions": ["Spray window?", "NPK dose?"],
              "actions": [
                {
                  "step_number": 1,
                  "title": "Foliar Spray",
                  "instruction": "Mix 3 ml/L",
                  "dosage_or_metric": "3 ml/L"
                }
              ]
            }
        """.trimIndent()
        val chat = NetworkModule.json.decodeFromString<ChatResponse>(chatJson)
        assertEquals("pa", chat.language)
        assertEquals(1, chat.actions.size)

        val reportJson = """
            {
              "report_id": "rep-99",
              "status": "ANALYZED",
              "crop_type": "Wheat",
              "crop_stage": "Vegetative",
              "prediction": {
                "primary_condition": "leaf_rust",
                "condition_display_name": "Leaf Rust",
                "confidence_percent": 92.4,
                "severity": "Moderate",
                "is_low_confidence": false,
                "all_probabilities": {"leaf_rust": 92.4},
                "quality_warnings": ["motion_blur_or_out_of_focus"],
                "is_ood_suspect": false,
                "leaf_lesion_pct": 14.5,
                "needs_differential": true,
                "top_candidates": [
                  {"condition": "leaf_rust", "display_name": "Leaf Rust", "confidence_percent": 92.4},
                  {"condition": "leaf_spot", "display_name": "Leaf Spot", "confidence_percent": 3.1}
                ]
              },
              "risk_assessment": {
                "risk_score": 68,
                "risk_level": "Moderate",
                "contributing_factors": ["High dew point"]
              },
              "advisory": {
                "immediate_action": "Apply propiconazole or Trichoderma.",
                "harvest_safety_interval_days": 14,
                "audio_readout_by_lang": {"en": "Leaf rust detected."}
              }
            }
        """.trimIndent()
        val rep = NetworkModule.json.decodeFromString<DiagnosisReportOut>(reportJson)
        assertEquals("rep-99", rep.reportId)
        assertEquals(92.4, rep.prediction.confidencePercent, 0.01)
        assertEquals(14.5, rep.prediction.leafLesionPct ?: 0.0, 0.01)
        assertEquals(1, rep.prediction.qualityWarnings.size)
        assertTrue(rep.prediction.needsDifferential)
        assertEquals(2, rep.prediction.topCandidates.size)
        assertEquals(14, rep.advisory.harvestSafetyIntervalDays)

        val googleReq = NetworkModule.json.encodeToString(
            GoogleAuthRequest.serializer(),
            GoogleAuthRequest(idToken = "jwt.token.sample", preferredLanguage = "hi"),
        )
        assertTrue(googleReq.contains("\"id_token\":\"jwt.token.sample\""))
        assertTrue(BuildConfig.FIREBASE_WEB_CLIENT_ID.endsWith(".apps.googleusercontent.com"))

        val marketJson = """
            {
              "source": "Agmarknet + CBOT Futures Live Feed",
              "live": true,
              "usd_inr": 86.4,
              "items": [
                {
                  "crop": "Wheat",
                  "msp_inr": 2425.0,
                  "mandi_price_inr": 2580.0,
                  "msp_per_quintal": 2425.0,
                  "current_mandi_price": 2580.0,
                  "price_trend": "+2.4%",
                  "change_pct": 2.4,
                  "demand_forecast": "High"
                }
              ]
            }
        """.trimIndent()
        val env = NetworkModule.json.decodeFromString<MarketPricesLiveEnvelopeOut>(marketJson)
        assertTrue(env.live)
        assertEquals(1, env.items.size)
        assertEquals("Wheat", env.items.first().crop)
    }

    @Test
    fun `phone pin and otp auth models serialize and deserialize accurately`() {
        val sendOtpJson = NetworkModule.json.encodeToString(
            PhoneOtpSendRequest.serializer(),
            PhoneOtpSendRequest(phone = "9382657200", purpose = "login"),
        )
        assertTrue(sendOtpJson.contains("\"phone\":\"9382657200\""))
        assertTrue(sendOtpJson.contains("\"purpose\":\"login\""))

        val sendOtpRespJson = """
            {
              "sent": true,
              "challenge_id": "chg-42",
              "channel": "whatsapp",
              "masked_phone": "******7200",
              "expires_in_seconds": 300,
              "message": "OTP sent via WhatsApp"
            }
        """.trimIndent()
        val otpResp = NetworkModule.json.decodeFromString<PhoneOtpSendResponse>(sendOtpRespJson)
        assertTrue(otpResp.sent)
        assertEquals("chg-42", otpResp.challengeId)
        assertEquals("******7200", otpResp.maskedPhone)

        val pinLoginJson = NetworkModule.json.encodeToString(
            LoginRequest.serializer(),
            LoginRequest(phone = "9382657200", pin = "1234"),
        )
        assertTrue(pinLoginJson.contains("\"pin\":\"1234\""))

        val otpLoginJson = NetworkModule.json.encodeToString(
            LoginRequest.serializer(),
            LoginRequest(
                phone = "9382657200",
                otp = "654321",
                challengeId = "chg-42",
                newPin = "4321",
            ),
        )
        assertTrue(otpLoginJson.contains("\"challenge_id\":\"chg-42\""))
        assertTrue(otpLoginJson.contains("\"new_pin\":\"4321\""))

        val demoLoginJson = NetworkModule.json.encodeToString(
            LoginRequest.serializer(),
            LoginRequest(phone = "9382657200", demoLogin = true),
        )
        assertTrue(demoLoginJson.contains("\"demo_login\":true"))

        val signUpJson = NetworkModule.json.encodeToString(
            SignUpRequest.serializer(),
            SignUpRequest(
                phone = "9382657200",
                name = "Test Farmer",
                pin = "2468",
                otp = "112233",
                challengeId = "chg-99",
            ),
        )
        assertTrue(signUpJson.contains("\"pin\":\"2468\""))
        assertTrue(signUpJson.contains("\"challenge_id\":\"chg-99\""))

        val authWithTokenJson = """
            {
              "farmer_id": "f-9",
              "phone": "9382657200",
              "name": "Test Farmer",
              "has_pin": true,
              "auth_token": "tok_abc123",
              "preferred_language": "en",
              "onboarded": true
            }
        """.trimIndent()
        val auth = NetworkModule.json.decodeFromString<AuthResponse>(authWithTokenJson)
        assertTrue(auth.hasPin)
        assertEquals("tok_abc123", auth.authToken)
    }

    @Test
    fun `firebase fallback config and https tunnel url failover work`() {
        assertEquals("agrovision-agritech-26180", BuildConfig.FIREBASE_PROJECT_ID)
        assertTrue(BuildConfig.FIREBASE_API_KEY.isNotBlank())
        assertTrue(BuildConfig.FIREBASE_WEB_CLIENT_ID.endsWith(".apps.googleusercontent.com"))
        assertEquals(
            "https://agro-demo.trycloudflare.com/",
            BaseUrlProvider.normalizeUrl("https://agro-demo.trycloudflare.com"),
        )
    }
}
