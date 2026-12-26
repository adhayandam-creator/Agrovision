package com.agrovision.agro.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PhoneOtpSendRequest(
    val phone: String,
    val purpose: String = "login",
)

@Serializable
data class PhoneOtpSendResponse(
    val sent: Boolean = true,
    @SerialName("challenge_id") val challengeId: String = "",
    val channel: String = "whatsapp",
    @SerialName("masked_phone") val maskedPhone: String = "",
    @SerialName("expires_in_seconds") val expiresInSeconds: Int = 300,
    val message: String = "",
)

@Serializable
data class SignUpRequest(
    val phone: String,
    val name: String = "Farmer",
    val pin: String,
    val otp: String,
    @SerialName("challenge_id") val challengeId: String,
    val state: String? = "West Bengal",
    val district: String? = "Bardhaman",
    @SerialName("farm_name") val farmName: String? = "My Main Farm",
    @SerialName("preferred_language") val preferredLanguage: String = "en",
)

@Serializable
data class LoginRequest(
    val phone: String,
    val pin: String? = null,
    val otp: String? = null,
    @SerialName("challenge_id") val challengeId: String? = null,
    @SerialName("new_pin") val newPin: String? = null,
    @SerialName("demo_login") val demoLogin: Boolean = false,
)

@Serializable
data class GoogleAuthRequest(
    @SerialName("id_token") val idToken: String,
    @SerialName("preferred_language") val preferredLanguage: String = "en",
)

@Serializable
data class OnboardingRequest(
    @SerialName("farmer_id") val farmerId: String,
    val name: String,
    val phone: String? = null,
    @SerialName("preferred_language") val preferredLanguage: String = "en",
    @SerialName("farm_name") val farmName: String,
    val state: String = "West Bengal",
    val district: String = "Bardhaman",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val acreage: Double? = 2.5,
    @SerialName("current_crop") val currentCrop: String = "Wheat",
    @SerialName("crop_stage") val cropStage: String = "Vegetative",
    @SerialName("soil_type") val soilType: String? = "Alluvial Loam",
    @SerialName("sowing_date") val sowingDate: String? = null,
)

@Serializable
data class FarmerPreferencesDto(
    val theme: String = "system",
    val language: String = "en",
    val layout: String = "comfortable",
    @SerialName("tutorial_completed") val tutorialCompleted: Boolean = false,
    val version: Int = 1,
)

@Serializable
data class FarmerPreferencesUpdateRequest(
    val theme: String? = null,
    val language: String? = null,
    val layout: String? = null,
    @SerialName("tutorial_completed") val tutorialCompleted: Boolean? = null,
    val version: Int? = null,
)

@Serializable
data class SearchHit(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val crop: String? = null,
    val type: String = "",
)

@Serializable
data class GlobalSearchGroups(
    val parcels: List<SearchHit> = emptyList(),
    val reports: List<SearchHit> = emptyList(),
    val crops: List<SearchHit> = emptyList(),
)

@Serializable
data class GlobalSearchResponse(
    val query: String = "",
    val groups: GlobalSearchGroups = GlobalSearchGroups(),
    val total: Int = 0,
)

@Serializable
data class AuthResponse(
    @SerialName("farmer_id") val farmerId: String,
    val phone: String? = null,
    val name: String,
    val email: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("firebase_uid") val firebaseUid: String? = null,
    @SerialName("auth_provider") val authProvider: String? = "phone",
    @SerialName("has_pin") val hasPin: Boolean = false,
    @SerialName("auth_token") val authToken: String? = null,
    @SerialName("preferred_language") val preferredLanguage: String = "en",
    val onboarded: Boolean = false,
    @SerialName("farm_id") val farmId: String? = null,
    @SerialName("farm_name") val farmName: String? = null,
    val state: String? = null,
    val district: String? = null,
    val role: String = "farmer",
    val version: Int = 1,
    val preferences: FarmerPreferencesDto = FarmerPreferencesDto(),
    @SerialName("duplicate_warnings") val duplicateWarnings: List<String> = emptyList(),
    val message: String = "",
)

@Serializable
data class DeleteAccountResponse(
    val deleted: Boolean = false,
    @SerialName("farmer_id") val farmerId: String = "",
    @SerialName("reports_removed") val reportsRemoved: Int = 0,
    @SerialName("farms_removed") val farmsRemoved: Int = 0,
    val message: String = "",
)
