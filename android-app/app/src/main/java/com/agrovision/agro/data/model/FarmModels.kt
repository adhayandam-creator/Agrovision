package com.agrovision.agro.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FarmCreateRequest(
    @SerialName("farmer_id") val farmerId: String? = null,
    @SerialName("farm_name") val farmName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val region: String? = null,
    val state: String? = null,
    val district: String? = null,
    val acreage: Double? = 2.0,
    @SerialName("current_crop") val currentCrop: String = "Wheat",
    @SerialName("crop_stage") val cropStage: String = "Vegetative",
    @SerialName("soil_type") val soilType: String? = "Alluvial",
    @SerialName("sowing_date") val sowingDate: String? = null,
)

@Serializable
data class FarmUpdateRequest(
    @SerialName("farm_name") val farmName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val region: String? = null,
    val state: String? = null,
    val district: String? = null,
    val acreage: Double? = null,
    @SerialName("current_crop") val currentCrop: String? = null,
    @SerialName("crop_stage") val cropStage: String? = null,
    @SerialName("soil_type") val soilType: String? = null,
    @SerialName("sowing_date") val sowingDate: String? = null,
    val version: Int? = null,
)

@Serializable
data class FarmOut(
    val id: String,
    @SerialName("farmer_id") val farmerId: String,
    @SerialName("farm_name") val farmName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val region: String? = null,
    val state: String? = null,
    val district: String? = null,
    val acreage: Double? = null,
    @SerialName("current_crop") val currentCrop: String = "Wheat",
    @SerialName("crop_stage") val cropStage: String = "Vegetative",
    @SerialName("soil_type") val soilType: String? = null,
    @SerialName("sowing_date") val sowingDate: String? = null,
    val version: Int = 1,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("duplicate_warnings") val duplicateWarnings: List<String> = emptyList(),
)

@Serializable
data class FarmDeleteResponse(
    val deleted: Boolean = false,
    @SerialName("farm_id") val farmId: String = "",
)
