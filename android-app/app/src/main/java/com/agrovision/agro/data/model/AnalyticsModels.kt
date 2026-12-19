package com.agrovision.agro.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WeatherTrendsOut(
    val state: String = "West Bengal",
    val year: String = "2026",
    val crop: String = "",
    val months: List<String> = emptyList(),
    @SerialName("temperature_c") val temperatureC: List<Double> = emptyList(),
    @SerialName("relative_humidity_pct") val relativeHumidityPct: List<Double> = emptyList(),
    @SerialName("rainfall_mm") val rainfallMm: List<Double> = emptyList(),
    @SerialName("historical_temp_mean") val historicalTempMean: List<Double> = emptyList(),
    @SerialName("historical_rain_mean") val historicalRainMean: List<Double> = emptyList(),
    @SerialName("historical_humidity_mean") val historicalHumidityMean: List<Double> = emptyList(),
    @SerialName("crop_water_demand_mm") val cropWaterDemandMm: List<Double> = emptyList(),
    @SerialName("source_attribution") val sourceAttribution: String = "",
    @SerialName("seasonal_monsoon_peak") val seasonalMonsoonPeak: String = "",
    @SerialName("primary_sporulation_window") val primarySporulationWindow: String = "",
    @SerialName("plain_summary") val plainSummary: String = "",
)

@Serializable
data class MarketTrendItem(
    val crop: String = "",
    @SerialName("msp_inr") val mspInr: Double = 0.0,
    @SerialName("mandi_price_inr") val mandiPriceInr: Double = 0.0,
    @SerialName("msp_per_quintal") val mspPerQuintal: Double = 0.0,
    @SerialName("current_mandi_price") val currentMandiPrice: Double = 0.0,
    @SerialName("price_trend") val priceTrend: String = "",
    @SerialName("change_pct") val changePct: Double = 0.0,
    @SerialName("demand_forecast") val demandForecast: String = "",
    @SerialName("markets_reporting") val marketsReporting: Int? = null,
    @SerialName("data_source") val dataSource: String = "",
    @SerialName("as_of") val asOf: String? = null,
    @SerialName("last_updated_iso") val lastUpdatedIso: String? = null,
)

@Serializable
data class MarketPricesLiveEnvelopeOut(
    val source: String = "",
    val live: Boolean = false,
    @SerialName("usd_inr") val usdInr: Double = 0.0,
    @SerialName("last_updated_iso") val lastUpdatedIso: String? = null,
    val items: List<MarketTrendItem> = emptyList(),
)

@Serializable
data class WaterTableItem(
    val state: String = "",
    val block: String = "",
    @SerialName("depth_meters") val depthMeters: Double = 0.0,
    val status: String = "",
)

@Serializable
data class SoilIndicatorItem(
    val state: String = "",
    val block: String = "",
    @SerialName("predominant_texture") val predominantTexture: String = "",
    @SerialName("water_holding_capacity_pct") val waterHoldingCapacityPct: Double = 0.0,
    @SerialName("electrical_conductivity_ds_m") val electricalConductivityDsM: Double = 0.0,
    @SerialName("salinity_status") val salinityStatus: String = "",
    @SerialName("water_table_depth_m") val waterTableDepthM: Double? = null,
    @SerialName("water_table_status") val waterTableStatus: String? = null,
)

@Serializable
data class RiskFactorDetail(
    val id: String = "",
    val name: String = "",
    val score: Int = 0,
    val severity: String = "Low",
    @SerialName("observed_value") val observedValue: String = "",
    @SerialName("critical_threshold") val criticalThreshold: String = "",
    @SerialName("influence_weight_pct") val influenceWeightPct: Int = 0,
    @SerialName("plain_explanation") val plainExplanation: String = "",
    @SerialName("agronomic_driver") val agronomicDriver: String = "",
)

@Serializable
data class ForecastWindowDetail(
    @SerialName("window_name") val windowName: String = "",
    val timeframe: String = "",
    @SerialName("risk_level") val riskLevel: String = "",
    @SerialName("primary_concern") val primaryConcern: String = "",
    @SerialName("confidence_level") val confidenceLevel: String = "",
    @SerialName("confidence_note") val confidenceNote: String = "",
    @SerialName("actionable_guidance") val actionableGuidance: String = "",
)

@Serializable
data class UncertaintyAuditDetail(
    @SerialName("verified_ground_truth") val verifiedGroundTruth: List<String> = emptyList(),
    @SerialName("modeled_algorithms") val modeledAlgorithms: List<String> = emptyList(),
    @SerialName("known_variances") val knownVariances: List<String> = emptyList(),
    @SerialName("missing_unobserved") val missingUnobserved: List<String> = emptyList(),
)

@Serializable
data class SoilAndAquiferContext(
    val block: String = "",
    val district: String = "",
    val state: String = "",
    @SerialName("predominant_texture") val predominantTexture: String = "",
    @SerialName("water_holding_capacity_pct") val waterHoldingCapacityPct: Double = 0.0,
    @SerialName("electrical_conductivity_ds_m") val electricalConductivityDsM: Double = 0.0,
    @SerialName("salinity_status") val salinityStatus: String = "",
    @SerialName("water_table_depth_meters") val waterTableDepthMeters: Double = 0.0,
    @SerialName("aquifer_depletion_status") val aquiferDepletionStatus: String = "",
    @SerialName("npk_soil_telemetry") val npkSoilTelemetry: String = "",
    @SerialName("soil_ph") val soilPh: Double = 6.5,
    @SerialName("plain_soil_assessment") val plainSoilAssessment: String = "",
)

@Serializable
data class RiskSynthesisResponse(
    val crop: String = "",
    @SerialName("growth_stage") val growthStage: String = "",
    val state: String = "",
    val district: String = "",
    val block: String = "",
    @SerialName("farm_id") val farmId: String? = null,
    @SerialName("composite_risk_score") val compositeRiskScore: Int = 0,
    @SerialName("risk_level") val riskLevel: String = "",
    @SerialName("plain_language_summary") val plainLanguageSummary: String = "",
    @SerialName("immediate_action") val immediateAction: String = "",
    @SerialName("stage_vulnerability_multiplier") val stageVulnerabilityMultiplier: Double = 1.0,
    @SerialName("stage_vulnerability_explanation") val stageVulnerabilityExplanation: String = "",
    val factors: List<RiskFactorDetail> = emptyList(),
    @SerialName("forecast_windows") val forecastWindows: List<ForecastWindowDetail> = emptyList(),
    @SerialName("soil_and_aquifer_context") val soilAndAquiferContext: SoilAndAquiferContext = SoilAndAquiferContext(),
    @SerialName("uncertainty_audit") val uncertaintyAudit: UncertaintyAuditDetail = UncertaintyAuditDetail(),
    val timestamp: String = "",
)

@Serializable
data class SporulationSimOut(
    @SerialName("ambient_temp_c") val ambientTempC: Double = 0.0,
    @SerialName("relative_humidity_pct") val relativeHumidityPct: Double = 0.0,
    @SerialName("continuous_wet_hours") val continuousWetHours: Double = 0.0,
    @SerialName("dew_point_c") val dewPointC: Double = 0.0,
    @SerialName("dew_point_depression_c") val dewPointDepressionC: Double = 0.0,
    @SerialName("foliar_condensation_active") val foliarCondensationActive: Boolean = false,
    @SerialName("thermal_efficiency_factor") val thermalEfficiencyFactor: Double = 0.0,
    @SerialName("sporulation_index") val sporulationIndex: Double = 0.0,
    @SerialName("degree_hours_accumulated") val degreeHoursAccumulated: Double = 0.0,
    @SerialName("degree_hours_threshold") val degreeHoursThreshold: Double = 15.0,
    @SerialName("critical_threshold") val criticalThreshold: Double = 10.0,
    @SerialName("risk_level") val riskLevel: String = "Low",
    @SerialName("penetration_window") val penetrationWindow: String = "",
    val advisory: String = "",
    @SerialName("recommended_action") val recommendedAction: String = "",
)

@Serializable
data class DiurnalSlot(
    val hour: Int = 0,
    val label: String = "",
    @SerialName("temp_c") val tempC: Double = 0.0,
    @SerialName("humidity_pct") val humidityPct: Double = 0.0,
    @SerialName("rain_prob_pct") val rainProbPct: Int = 0,
    @SerialName("transpiration_pct") val transpirationPct: Double = 0.0,
)

@Serializable
data class DailyForecastDay(
    val date: String = "",
    @SerialName("day_label") val dayLabel: String = "",
    @SerialName("temp_max_c") val tempMaxC: Double = 0.0,
    @SerialName("temp_min_c") val tempMinC: Double = 0.0,
    @SerialName("humidity_mean_pct") val humidityMeanPct: Double = 0.0,
    @SerialName("rain_mm") val rainMm: Double = 0.0,
    @SerialName("wind_max_kmh") val windMaxKmh: Double = 0.0,
    @SerialName("can_spray") val canSpray: Boolean = true,
    @SerialName("spray_verdict") val sprayVerdict: String = "",
)

@Serializable
data class LiveForecastOut(
    val source: String = "",
    val live: Boolean = false,
    @SerialName("last_updated_iso") val lastUpdatedIso: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val temperature: Double = 0.0,
    val humidity: Double = 0.0,
    @SerialName("dew_point_c") val dewPointC: Double = 0.0,
    val rainfall: Double = 0.0,
    @SerialName("wind_speed_kmh") val windSpeedKmh: Double = 0.0,
    @SerialName("rain_probability_6h") val rainProbability6h: Int = 0,
    @SerialName("wet_hours_24h") val wetHours24h: Int = 0,
    val sgi: Double = 0.0,
    @SerialName("can_spray") val canSpray: Boolean = true,
    @SerialName("spray_window") val sprayWindow: String = "",
    @SerialName("soil_moisture_est") val soilMoistureEst: Double = 0.0,
    @SerialName("diurnal_curve") val diurnalCurve: List<DiurnalSlot> = emptyList(),
    @SerialName("daily_forecast") val dailyForecast: List<DailyForecastDay> = emptyList(),
)

@Serializable
data class CurrentDailyPrediction(
    @SerialName("ambient_temp_c") val ambientTempC: Double = 0.0,
    @SerialName("relative_humidity_pct") val relativeHumidityPct: Double = 0.0,
    @SerialName("wind_speed_kmh") val windSpeedKmh: Double = 0.0,
    @SerialName("rainfall_mm") val rainfallMm: Double = 0.0,
    @SerialName("soil_moisture_pct") val soilMoisturePct: Double = 0.0,
    @SerialName("estimated_wet_hours") val estimatedWetHours: Double = 0.0,
    @SerialName("dew_point_c") val dewPointC: Double = 0.0,
    @SerialName("dew_point_depression_c") val dewPointDepressionC: Double = 0.0,
    @SerialName("thermal_efficiency") val thermalEfficiency: Double = 0.0,
    @SerialName("sporulation_index") val sporulationIndex: Double = 0.0,
    @SerialName("infection_probability_pct") val infectionProbabilityPct: Double = 0.0,
    @SerialName("risk_level") val riskLevel: String = "Low",
    @SerialName("dominant_pathogen") val dominantPathogen: String = "",
    @SerialName("days_to_symptoms") val daysToSymptoms: String = "",
    @SerialName("recommended_action") val recommendedAction: String = "",
    @SerialName("can_spray") val canSpray: Boolean = true,
    @SerialName("spray_window") val sprayWindow: String = "",
    @SerialName("canopy_health") val canopyHealth: Int = 90,
    @SerialName("crop_disease_temp_opt_c") val cropDiseaseTempOptC: Double? = null,
    @SerialName("crop_disease_rh_thresh_pct") val cropDiseaseRhThreshPct: Double? = null,
)

@Serializable
data class PhenologyOut(
    @SerialName("sowing_date") val sowingDate: String = "",
    @SerialName("sowing_label") val sowingLabel: String = "",
    @SerialName("today_date") val todayDate: String = "",
    @SerialName("days_elapsed") val daysElapsed: Int = 0,
    @SerialName("total_days") val totalDays: Int = 120,
    @SerialName("season_pct") val seasonPct: Int = 0,
    @SerialName("stage_name") val stageName: String = "Vegetative",
    @SerialName("stage_display") val stageDisplay: String = "",
    @SerialName("gdd_today") val gddToday: Double = 0.0,
    @SerialName("gdd_cumulative") val gddCumulative: Double = 0.0,
    @SerialName("gdd_target") val gddTarget: Int = 1800,
    @SerialName("days_remaining") val daysRemaining: Int = 0,
    @SerialName("harvest_estimate") val harvestEstimate: String = "",
)

@Serializable
data class HistorySeriesItem(
    val date: String = "",
    @SerialName("day_label") val dayLabel: String = "",
    @SerialName("short_day") val shortDay: String = "",
    @SerialName("temp_c") val tempC: Double = 0.0,
    @SerialName("humidity_pct") val humidityPct: Double = 0.0,
    @SerialName("wet_hours") val wetHours: Double = 0.0,
    @SerialName("rain_mm") val rainMm: Double = 0.0,
    val sgi: Double = 0.0,
    @SerialName("infection_probability_pct") val infectionProbabilityPct: Double = 0.0,
    @SerialName("risk_level") val riskLevel: String = "Low",
    @SerialName("gdd_day") val gddDay: Double = 0.0,
    @SerialName("n_uptake_kg_ha") val nUptakeKgHa: Double = 0.0,
    @SerialName("canopy_health") val canopyHealth: Int = 90,
)

@Serializable
data class Forecast7dItem(
    val date: String = "",
    @SerialName("day_label") val dayLabel: String = "",
    @SerialName("is_today") val isToday: Boolean = false,
    @SerialName("temp_max_c") val tempMaxC: Double = 0.0,
    @SerialName("temp_min_c") val tempMinC: Double = 0.0,
    @SerialName("temp_mean_c") val tempMeanC: Double = 0.0,
    @SerialName("humidity_mean_pct") val humidityMeanPct: Double = 0.0,
    @SerialName("rain_mm") val rainMm: Double = 0.0,
    @SerialName("wind_max_kmh") val windMaxKmh: Double = 0.0,
    @SerialName("predicted_wet_hours") val predictedWetHours: Double = 0.0,
    @SerialName("predicted_sgi") val predictedSgi: Double = 0.0,
    @SerialName("infection_probability_pct") val infectionProbabilityPct: Double = 0.0,
    @SerialName("risk_level") val riskLevel: String = "Low",
    @SerialName("can_spray") val canSpray: Boolean = true,
    @SerialName("spray_verdict") val sprayVerdict: String = "",
)

@Serializable
data class DailyPredictionOut(
    @SerialName("parcel_key") val parcelKey: String = "",
    @SerialName("farm_id") val farmId: String? = null,
    val crop: String = "",
    @SerialName("as_of_date") val asOfDate: String = "",
    @SerialName("last_updated_iso") val lastUpdatedIso: String = "",
    @SerialName("weather_source") val weatherSource: String = "",
    @SerialName("model_version") val modelVersion: String = "",
    val live: Boolean = false,
    @SerialName("current_prediction") val currentPrediction: CurrentDailyPrediction = CurrentDailyPrediction(),
    val phenology: PhenologyOut = PhenologyOut(),
    @SerialName("diurnal_curve") val diurnalCurve: List<DiurnalSlot> = emptyList(),
    @SerialName("nutrient_uptake_7d") val nutrientUptake7d: List<HistorySeriesItem> = emptyList(),
    @SerialName("history_series") val historySeries: List<HistorySeriesItem> = emptyList(),
    @SerialName("forecast_7d") val forecast7d: List<Forecast7dItem> = emptyList(),
)

@Serializable
data class DailyPredictionRefreshOut(
    val refreshed: Int = 0,
    val status: String? = null,
    val prediction: DailyPredictionOut? = null,
)

@Serializable
data class GeocodeItem(
    val name: String? = null,
    val district: String? = null,
    val state: String? = null,
    val country: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
)

@Serializable
data class GeocodeResponse(
    val query: String = "",
    val results: List<GeocodeItem> = emptyList(),
)
