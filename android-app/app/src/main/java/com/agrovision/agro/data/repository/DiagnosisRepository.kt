package com.agrovision.agro.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.AgroApiService
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.safeApiCall
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.DiagnosisReportOut
import com.agrovision.agro.data.model.FeedbackCreateRequest
import com.agrovision.agro.data.model.FeedbackOut
import com.agrovision.agro.data.model.HealthCheckOut
import com.agrovision.agro.data.model.ResendSmsRequest
import com.agrovision.agro.data.model.SmsOut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File

class DiagnosisRepository(
    private val context: Context,
    private val api: AgroApiService,
    private val sessionManager: SessionManager,
) {
    suspend fun healthCheck(): ApiResult<HealthCheckOut> = safeApiCall { api.healthCheck() }

    suspend fun analyzeCropImages(
        imageUris: List<Uri>,
        cropType: String,
        cropStage: String,
        latitude: Double?,
        longitude: Double?,
        farmerSymptoms: String?,
        audioTranscript: String?,
        currentN: Double? = null,
        currentP: Double? = null,
        currentK: Double? = null,
        currentPh: Double? = null,
        currentMoisture: Double? = null,
    ): ApiResult<DiagnosisReportOut> {
        val session = sessionManager.getCurrentSession()
        val syncedLang = LocaleManager.syncedApiLanguageCode(session.preferredLanguage)

        val parts = withContext(Dispatchers.IO) {
            imageUris.take(5).mapIndexedNotNull { index, uri ->
                uriToJpegMultipartPart(uri, index)
            }
        }
        if (parts.isEmpty()) {
            return ApiResult.Error("Select at least 1 readable crop leaf image.")
        }

        val textMediaType = "text/plain".toMediaType()
        val formFields = buildMap<String, RequestBody> {
            put("crop_type", cropType.toRequestBody(textMediaType))
            put("crop_stage", cropStage.toRequestBody(textMediaType))
            put("language", syncedLang.toRequestBody(textMediaType))
            latitude?.let { put("latitude", it.toString().toRequestBody(textMediaType)) }
            longitude?.let { put("longitude", it.toString().toRequestBody(textMediaType)) }
            farmerSymptoms?.takeIf { it.isNotBlank() }?.let {
                put("farmer_symptoms", it.trim().toRequestBody(textMediaType))
            }
            audioTranscript?.takeIf { it.isNotBlank() }?.let {
                put("audio_transcript", it.trim().toRequestBody(textMediaType))
            }
            currentN?.let { put("current_n", it.toString().toRequestBody(textMediaType)) }
            currentP?.let { put("current_p", it.toString().toRequestBody(textMediaType)) }
            currentK?.let { put("current_k", it.toString().toRequestBody(textMediaType)) }
            currentPh?.let { put("current_ph", it.toString().toRequestBody(textMediaType)) }
            currentMoisture?.let { put("current_moisture", it.toString().toRequestBody(textMediaType)) }
            session.farmerId?.let { put("farmer_id", it.toRequestBody(textMediaType)) }
            session.farmId?.let { put("farm_id", it.toRequestBody(textMediaType)) }
        }

        return safeApiCall { api.predictCropHealth(files = parts, formFields = formFields) }
    }

    suspend fun listReports(
        limit: Int = 20,
        farmerId: String? = null,
        farmId: String? = null,
    ): ApiResult<List<DiagnosisReportOut>> = safeApiCall {
        api.listReports(limit = limit, farmerId = farmerId, farmId = farmId)
    }

    suspend fun getReportDetail(reportId: String): ApiResult<DiagnosisReportOut> =
        safeApiCall { api.getReportDetail(reportId) }

    suspend fun submitFeedback(
        reportId: String,
        outcome: String,
        comments: String? = null,
    ): ApiResult<FeedbackOut> = safeApiCall {
        api.submitFeedback(FeedbackCreateRequest(reportId = reportId, outcome = outcome, comments = comments))
    }

    suspend fun listSms(limit: Int = 10): ApiResult<List<SmsOut>> =
        safeApiCall { api.listSms(limit) }

    suspend fun resendSms(reportId: String, phoneNumber: String): ApiResult<SmsOut> =
        safeApiCall { api.resendSms(ResendSmsRequest(reportId = reportId, phoneNumber = phoneNumber)) }

    suspend fun copySampleAssetToCache(assetFileName: String): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val samplesDir = File(context.cacheDir, "samples").apply { mkdirs() }
            val outFile = File(samplesDir, assetFileName)
            if (!outFile.exists() || outFile.length() == 0L) {
                context.assets.open("samples/$assetFileName").use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
            }
            Uri.fromFile(outFile)
        }.getOrNull()
    }

    private fun uriToJpegMultipartPart(uri: Uri, index: Int): MultipartBody.Part? {
        return runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return null
            if (rawBytes.size < 512) return null

            // Decode and downscale very large camera images so inference upload stays fast
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, options)

            val uploadBytes = if (options.outWidth > 1600 || options.outHeight > 1600) {
                val sampleSize = maxOf(options.outWidth / 1280, options.outHeight / 1280, 1)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                if (bmp != null) {
                    val baos = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 90, baos)
                    bmp.recycle()
                    baos.toByteArray()
                } else {
                    rawBytes
                }
            } else {
                rawBytes
            }

            val fileName = resolveFileName(uri, index)
            val requestBody = uploadBytes.toRequestBody("image/jpeg".toMediaType())
            MultipartBody.Part.createFormData("files", fileName, requestBody)
        }.getOrNull()
    }

    private fun resolveFileName(uri: Uri, index: Int): String {
        val queried = if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
            }.getOrNull()
        } else {
            uri.lastPathSegment
        }
        val base = queried?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "leaf_${index + 1}"
        return "$base.jpg"
    }
}
