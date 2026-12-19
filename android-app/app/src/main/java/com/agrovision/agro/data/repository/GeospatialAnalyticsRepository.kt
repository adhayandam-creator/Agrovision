package com.agrovision.agro.data.repository

import com.agrovision.agro.core.network.AgroApiService
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.safeApiCall
import com.agrovision.agro.data.model.CropSummaryOut
import com.agrovision.agro.data.model.DailyPredictionOut
import com.agrovision.agro.data.model.DailyPredictionRefreshOut
import com.agrovision.agro.data.model.GeoFarmPoint
import com.agrovision.agro.data.model.GeocodeItem
import com.agrovision.agro.data.model.GeospatialLayersOut
import com.agrovision.agro.data.model.GeospatialSummaryOut
import com.agrovision.agro.data.model.LiveForecastOut
import com.agrovision.agro.data.model.MarketPricesLiveEnvelopeOut
import com.agrovision.agro.data.model.MarketTrendItem
import com.agrovision.agro.data.model.RiskSynthesisResponse
import com.agrovision.agro.data.model.SoilIndicatorItem
import com.agrovision.agro.data.model.SporulationSimOut
import com.agrovision.agro.data.model.WaterTableItem
import com.agrovision.agro.data.model.WeatherTrendsOut

class GeospatialAnalyticsRepository(
    private val api: AgroApiService,
) {
    // 104 Crops Advisory
    suspend fun listCrops(): ApiResult<List<CropSummaryOut>> = safeApiCall { api.listCrops() }

    suspend fun getCropDetails(cropName: String): ApiResult<CropSummaryOut> =
        safeApiCall { api.getCropDetails(cropName) }

    // Geospatial Intelligence
    suspend fun getGeospatialFarms(
        state: String? = null,
        district: String? = null,
        riskFilter: String? = null,
        crop: String? = null,
        hasBoundary: Boolean? = null,
        limit: Int = 300,
    ): ApiResult<List<GeoFarmPoint>> = safeApiCall {
        api.getGeospatialFarms(state, district, riskFilter, crop, hasBoundary, limit)
    }

    suspend fun getGeospatialSummary(): ApiResult<GeospatialSummaryOut> =
        safeApiCall { api.getGeospatialSummary() }

    suspend fun getGeospatialLayers(): ApiResult<GeospatialLayersOut> =
        safeApiCall { api.getGeospatialLayers() }

    suspend fun getNearestFarm(lat: Double, lon: Double): ApiResult<GeoFarmPoint?> =
        safeApiCall { api.getNearestFarm(lat, lon) }

    // Predictive Analytics & Live Telemetry
    suspend fun getWeatherTrends(
        state: String = "West Bengal",
        year: String = "2026",
        crop: String? = null,
    ): ApiResult<WeatherTrendsOut> = safeApiCall { api.getWeatherTrends(state, year, crop) }

    suspend fun getMarketPrices(
        limit: Int = 12,
        activeCrop: String? = null,
        force: Boolean = false,
    ): ApiResult<List<MarketTrendItem>> = safeApiCall { api.getMarketPrices(limit, activeCrop, force) }

    suspend fun getMarketPricesLive(
        limit: Int = 12,
        activeCrop: String? = null,
        force: Boolean = false,
    ): ApiResult<MarketPricesLiveEnvelopeOut> = safeApiCall {
        api.getMarketPricesLive(limit, activeCrop, force)
    }

    suspend fun getWaterTable(
        state: String? = null,
        limit: Int = 50,
    ): ApiResult<List<WaterTableItem>> = safeApiCall { api.getWaterTable(state, limit) }

    suspend fun getSoilIndicators(
        state: String? = null,
        block: String? = null,
        limit: Int = 50,
    ): ApiResult<List<SoilIndicatorItem>> = safeApiCall { api.getSoilIndicators(state, block, limit) }

    suspend fun simulateSporulation(
        tempC: Double,
        rhPct: Double,
        wetHours: Double = 8.0,
    ): ApiResult<SporulationSimOut> = safeApiCall { api.simulateSporulation(tempC, rhPct, wetHours) }

    suspend fun getRiskSynthesis(
        crop: String = "Wheat",
        growthStage: String = "Vegetative",
        state: String = "West Bengal",
        district: String? = null,
        block: String? = null,
        farmId: String? = null,
        year: String = "2026",
    ): ApiResult<RiskSynthesisResponse> = safeApiCall {
        api.getRiskSynthesis(crop, growthStage, state, district, block, farmId, year)
    }

    suspend fun getLiveForecast(
        lat: Double? = null,
        lon: Double? = null,
        region: String? = null,
        force: Boolean = false,
    ): ApiResult<LiveForecastOut> = safeApiCall { api.getLiveForecast(lat, lon, region, force) }

    suspend fun getDailyPredictions(
        farmId: String? = null,
        lat: Double? = null,
        lon: Double? = null,
        crop: String? = null,
        sowingDate: String? = null,
        state: String? = null,
        district: String? = null,
        force: Boolean = false,
    ): ApiResult<DailyPredictionOut> = safeApiCall {
        api.getDailyPredictions(farmId, lat, lon, crop, sowingDate, state, district, force)
    }

    suspend fun refreshDailyPredictions(
        farmId: String? = null,
        lat: Double? = null,
        lon: Double? = null,
        crop: String? = null,
        sowingDate: String? = null,
        state: String? = null,
        district: String? = null,
    ): ApiResult<DailyPredictionRefreshOut> = safeApiCall {
        api.refreshDailyPredictions(farmId, lat, lon, crop, sowingDate, state, district)
    }

    suspend fun geocodeLocation(query: String): ApiResult<List<GeocodeItem>> =
        safeApiCall { api.geocodeLocation(query).results }
}
