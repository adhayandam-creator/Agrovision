package com.agrovision.agro.core.network

import com.agrovision.agro.core.network.UnlockRequestResponse
import com.agrovision.agro.data.model.AuthResponse
import com.agrovision.agro.data.model.BridgeStatusOut
import com.agrovision.agro.data.model.ChannelConfigUpdateRequest
import com.agrovision.agro.data.model.ChatRequest
import com.agrovision.agro.data.model.ChatResponse
import com.agrovision.agro.data.model.CropSummaryOut
import com.agrovision.agro.data.model.DailyPredictionOut
import com.agrovision.agro.data.model.DailyPredictionRefreshOut
import com.agrovision.agro.data.model.DeleteAccountResponse
import com.agrovision.agro.data.model.DiagnosisReportOut
import com.agrovision.agro.data.model.FarmCreateRequest
import com.agrovision.agro.data.model.FarmDeleteResponse
import com.agrovision.agro.data.model.FarmOut
import com.agrovision.agro.data.model.FarmUpdateRequest
import com.agrovision.agro.data.model.FarmerPreferencesDto
import com.agrovision.agro.data.model.FarmerPreferencesUpdateRequest
import com.agrovision.agro.data.model.FeedbackCreateRequest
import com.agrovision.agro.data.model.FeedbackOut
import com.agrovision.agro.data.model.GeoFarmPoint
import com.agrovision.agro.data.model.GeocodeResponse
import com.agrovision.agro.data.model.GeospatialLayersOut
import com.agrovision.agro.data.model.GeospatialSummaryOut
import com.agrovision.agro.data.model.GlobalSearchResponse
import com.agrovision.agro.data.model.GoogleAuthRequest
import com.agrovision.agro.data.model.HealthCheckOut
import com.agrovision.agro.data.model.LiveForecastOut
import com.agrovision.agro.data.model.LoginRequest
import com.agrovision.agro.data.model.MarkReadRequest
import com.agrovision.agro.data.model.MarketPricesLiveEnvelopeOut
import com.agrovision.agro.data.model.MarketTrendItem
import com.agrovision.agro.data.model.NotificationConfigOut
import com.agrovision.agro.data.model.NotificationLogOut
import com.agrovision.agro.data.model.OnboardingRequest
import com.agrovision.agro.data.model.PhoneOtpSendRequest
import com.agrovision.agro.data.model.PhoneOtpSendResponse
import com.agrovision.agro.data.model.ResendSmsRequest
import com.agrovision.agro.data.model.RiskSynthesisResponse
import com.agrovision.agro.data.model.SendNotificationRequest
import com.agrovision.agro.data.model.SendNotificationResponse
import com.agrovision.agro.data.model.SignUpRequest
import com.agrovision.agro.data.model.SimpleOkResponse
import com.agrovision.agro.data.model.SimulateInboundRequest
import com.agrovision.agro.data.model.SimulateInboundResponse
import com.agrovision.agro.data.model.SmsOut
import com.agrovision.agro.data.model.SoilIndicatorItem
import com.agrovision.agro.data.model.SporulationSimOut
import com.agrovision.agro.data.model.WaterTableItem
import com.agrovision.agro.data.model.WeatherTrendsOut
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query

interface AgroApiService {

    @GET("api/health")
    suspend fun healthCheck(): HealthCheckOut

    // -------------------------------------------------------------------------
    // Auth & Onboarding
    // -------------------------------------------------------------------------
    @POST("api/auth/phone/send-otp")
    suspend fun sendPhoneOtp(@Body request: PhoneOtpSendRequest): PhoneOtpSendResponse

    @POST("api/auth/signup")
    suspend fun signUp(@Body request: SignUpRequest): AuthResponse

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("api/auth/google")
    suspend fun googleSignIn(@Body request: GoogleAuthRequest): AuthResponse

    @GET("api/auth/me")
    suspend fun getCurrentUser(
        @Query("farmer_id") farmerId: String? = null,
        @Query("phone") phone: String? = null,
        @Header("Authorization") authorization: String? = null,
    ): AuthResponse

    @POST("api/auth/onboarding")
    suspend fun completeOnboarding(
        @Body request: OnboardingRequest,
        @Header("Authorization") authorization: String? = null,
    ): AuthResponse

    @DELETE("api/auth/account")
    suspend fun deleteAccount(
        @Query("farmer_id") farmerId: String,
        @Header("Authorization") authorization: String? = null,
    ): DeleteAccountResponse

    @GET("api/auth/preferences")
    suspend fun getPreferences(): FarmerPreferencesDto

    @PUT("api/auth/preferences")
    suspend fun updatePreferences(
        @Body request: FarmerPreferencesUpdateRequest,
    ): FarmerPreferencesDto

    @GET("api/search")
    suspend fun globalSearch(
        @Query("q") query: String,
        @Query("limit") limit: Int = 6,
    ): GlobalSearchResponse

    @Multipart
    @POST("api/auth/unlock-request")
    suspend fun submitUnlockRequest(
        @Part voiceNote: MultipartBody.Part,
        @PartMap formFields: Map<String, @JvmSuppressWildcards RequestBody>,
    ): UnlockRequestResponse

    // -------------------------------------------------------------------------
    // Farms & Parcels
    // -------------------------------------------------------------------------
    @GET("api/farms")
    suspend fun listFarms(@Query("farmer_id") farmerId: String? = null): List<FarmOut>

    @POST("api/farms")
    suspend fun createFarm(@Body request: FarmCreateRequest): FarmOut

    @PUT("api/farms/{farm_id}")
    suspend fun updateFarm(
        @Path("farm_id") farmId: String,
        @Body request: FarmUpdateRequest,
    ): FarmOut

    @DELETE("api/farms/{farm_id}")
    suspend fun deleteFarm(@Path("farm_id") farmId: String): FarmDeleteResponse

    @GET("api/farms/trash")
    suspend fun listDeletedFarms(): List<FarmOut>

    @POST("api/farms/{farm_id}/restore")
    suspend fun restoreFarm(@Path("farm_id") farmId: String): FarmOut

    // -------------------------------------------------------------------------
    // 104 Crops Agronomic Advisory Registry
    // -------------------------------------------------------------------------
    @GET("api/crops")
    suspend fun listCrops(): List<CropSummaryOut>

    @GET("api/crops/{crop_name}")
    suspend fun getCropDetails(@Path("crop_name") cropName: String): CropSummaryOut

    // -------------------------------------------------------------------------
    // Vision AI Lab Diagnosis, Reports & Feedback
    // -------------------------------------------------------------------------
    @Multipart
    @POST("api/predict")
    suspend fun predictCropHealth(
        @Part files: List<MultipartBody.Part>,
        @PartMap formFields: Map<String, @JvmSuppressWildcards RequestBody>,
    ): DiagnosisReportOut

    @GET("api/reports")
    suspend fun listReports(
        @Query("limit") limit: Int = 15,
        @Query("farmer_id") farmerId: String? = null,
        @Query("farm_id") farmId: String? = null,
    ): List<DiagnosisReportOut>

    @GET("api/reports/{report_id}")
    suspend fun getReportDetail(@Path("report_id") reportId: String): DiagnosisReportOut

    @POST("api/feedback")
    suspend fun submitFeedback(@Body request: FeedbackCreateRequest): FeedbackOut

    @GET("api/sms")
    suspend fun listSms(@Query("limit") limit: Int = 10): List<SmsOut>

    @POST("api/sms/send")
    suspend fun resendSms(@Body request: ResendSmsRequest): SmsOut

    // -------------------------------------------------------------------------
    // Kisan AI Multilingual Assistant
    // -------------------------------------------------------------------------
    @POST("api/chat")
    suspend fun chat(@Body request: ChatRequest): ChatResponse

    // -------------------------------------------------------------------------
    // Geospatial Farm Intelligence
    // -------------------------------------------------------------------------
    @GET("api/geospatial/farms")
    suspend fun getGeospatialFarms(
        @Query("state") state: String? = null,
        @Query("district") district: String? = null,
        @Query("risk_filter") riskFilter: String? = null,
        @Query("crop") crop: String? = null,
        @Query("has_boundary") hasBoundary: Boolean? = null,
        @Query("limit") limit: Int = 300,
    ): List<GeoFarmPoint>

    @GET("api/geospatial/summary")
    suspend fun getGeospatialSummary(): GeospatialSummaryOut

    @GET("api/geospatial/layers")
    suspend fun getGeospatialLayers(): GeospatialLayersOut

    @GET("api/geospatial/nearest")
    suspend fun getNearestFarm(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
    ): GeoFarmPoint?

    // -------------------------------------------------------------------------
    // Predictive Analytics & Live Telemetry
    // -------------------------------------------------------------------------
    @GET("api/analytics/weather-trends")
    suspend fun getWeatherTrends(
        @Query("state") state: String = "West Bengal",
        @Query("year") year: String = "2026",
        @Query("crop") crop: String? = null,
    ): WeatherTrendsOut

    @GET("api/analytics/market-prices")
    suspend fun getMarketPrices(
        @Query("limit") limit: Int = 12,
        @Query("active_crop") activeCrop: String? = null,
        @Query("force") force: Boolean = false,
    ): List<MarketTrendItem>

    @GET("api/analytics/market-prices/live")
    suspend fun getMarketPricesLive(
        @Query("limit") limit: Int = 12,
        @Query("active_crop") activeCrop: String? = null,
        @Query("force") force: Boolean = false,
    ): MarketPricesLiveEnvelopeOut

    @GET("api/analytics/water-table")
    suspend fun getWaterTable(
        @Query("state") state: String? = null,
        @Query("limit") limit: Int = 50,
    ): List<WaterTableItem>

    @GET("api/analytics/soil-indicators")
    suspend fun getSoilIndicators(
        @Query("state") state: String? = null,
        @Query("block") block: String? = null,
        @Query("limit") limit: Int = 50,
    ): List<SoilIndicatorItem>

    @GET("api/analytics/sporulation-sim")
    suspend fun simulateSporulation(
        @Query("temp_c") tempC: Double,
        @Query("rh_pct") rhPct: Double,
        @Query("wet_hours") wetHours: Double = 8.0,
    ): SporulationSimOut

    @GET("api/analytics/risk-synthesis")
    suspend fun getRiskSynthesis(
        @Query("crop") crop: String = "Wheat",
        @Query("growth_stage") growthStage: String = "Vegetative",
        @Query("state") state: String = "West Bengal",
        @Query("district") district: String? = null,
        @Query("block") block: String? = null,
        @Query("farm_id") farmId: String? = null,
        @Query("year") year: String = "2026",
    ): RiskSynthesisResponse

    @GET("api/analytics/live-forecast")
    suspend fun getLiveForecast(
        @Query("lat") lat: Double? = null,
        @Query("lon") lon: Double? = null,
        @Query("region") region: String? = null,
        @Query("force") force: Boolean = false,
    ): LiveForecastOut

    @GET("api/analytics/daily-predictions")
    suspend fun getDailyPredictions(
        @Query("farm_id") farmId: String? = null,
        @Query("lat") lat: Double? = null,
        @Query("lon") lon: Double? = null,
        @Query("crop") crop: String? = null,
        @Query("sowing_date") sowingDate: String? = null,
        @Query("state") state: String? = null,
        @Query("district") district: String? = null,
        @Query("force") force: Boolean = false,
    ): DailyPredictionOut

    @POST("api/analytics/daily-predictions/refresh")
    suspend fun refreshDailyPredictions(
        @Query("farm_id") farmId: String? = null,
        @Query("lat") lat: Double? = null,
        @Query("lon") lon: Double? = null,
        @Query("crop") crop: String? = null,
        @Query("sowing_date") sowingDate: String? = null,
        @Query("state") state: String? = null,
        @Query("district") district: String? = null,
    ): DailyPredictionRefreshOut

    @GET("api/analytics/geocode")
    suspend fun geocodeLocation(@Query("q") query: String): GeocodeResponse

    // -------------------------------------------------------------------------
    // WhatsApp & SMS Gateway Notifications
    // -------------------------------------------------------------------------
    @GET("api/notifications/config")
    suspend fun getNotificationConfig(
        @Query("farmer_id") farmerId: String? = null,
    ): NotificationConfigOut

    @PUT("api/notifications/config")
    suspend fun updateNotificationConfig(
        @Body request: ChannelConfigUpdateRequest,
    ): NotificationConfigOut

    @POST("api/notifications/send")
    suspend fun sendNotification(
        @Body request: SendNotificationRequest,
    ): SendNotificationResponse

    @GET("api/notifications/logs")
    suspend fun listNotificationLogs(
        @Query("farmer_id") farmerId: String? = null,
        @Query("channel") channel: String? = null,
        @Query("limit") limit: Int = 40,
    ): List<NotificationLogOut>

    @POST("api/notifications/mark-read")
    suspend fun markNotificationsRead(@Body request: MarkReadRequest): SimpleOkResponse

    @DELETE("api/notifications/logs")
    suspend fun clearNotificationLogs(
        @Query("farmer_id") farmerId: String? = null,
    ): SimpleOkResponse

    @POST("api/notifications/inbound/simulate")
    suspend fun simulateInboundNotification(
        @Body request: SimulateInboundRequest,
    ): SimulateInboundResponse

    @GET("api/notifications/whatsapp/bridge/status")
    suspend fun getWaBridgeStatus(): BridgeStatusOut

    @POST("api/notifications/whatsapp/bridge/connect")
    suspend fun connectWaBridge(): BridgeStatusOut

    @POST("api/notifications/whatsapp/bridge/logout")
    suspend fun logoutWaBridge(): BridgeStatusOut

    @POST("api/notifications/whatsapp/bridge/pairing-code")
    suspend fun requestWaPairingCode(): BridgeStatusOut
}
