import java.net.Inet4Address
import java.net.NetworkInterface

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

val hasGoogleServicesJson = listOf(
    "google-services.json",
    "src/debug/google-services.json",
    "src/release/google-services.json",
).any { layout.projectDirectory.file(it).asFile.exists() }
if (hasGoogleServicesJson) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
} else {
    logger.lifecycle(
        "AGROVISION: app/google-services.json not found; skipping com.google.gms.google-services. Place google-services.json (com.agrovision.app) in app/ to enable Google Sign-In."
    )
}

val detectedLanUrls: String = runCatching {
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback && !it.isVirtual }
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>()
        .filter { it.isSiteLocalAddress }
        .sortedBy { addr -> if (addr.hostAddress?.endsWith(".1") == true) 1 else 0 }
        .mapNotNull { addr -> addr.hostAddress?.let { "http://$it:8000/" } }
        .distinct()
        .take(4)
        .joinToString(",")
}.getOrDefault("")

android {
    namespace = "com.agrovision.agro"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.agrovision.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8000/\"")
        buildConfigField("String", "LAN_BASE_URLS", "\"$detectedLanUrls\"")
        buildConfigField(
            "String",
            "FIREBASE_WEB_CLIENT_ID",
            "\"1030035197820-b8ktrs874qrh54bihqegjjd4ns288ee5.apps.googleusercontent.com\"",
        )
        buildConfigField(
            "String",
            "FIREBASE_API_KEY",
            "\"AIzaSyB_tRhIU_a86_KcmMu-rV8WRotsvEWAvb0\"",
        )
        buildConfigField(
            "String",
            "FIREBASE_PROJECT_ID",
            "\"agrovision-agritech-26180\"",
        )
        buildConfigField(
            "String",
            "FIREBASE_STORAGE_BUCKET",
            "\"agrovision-agritech-26180.firebasestorage.app\"",
        )
        buildConfigField(
            "String",
            "FIREBASE_SENDER_ID",
            "\"1030035197820\"",
        )
        buildConfigField(
            "String",
            "FIREBASE_APP_ID",
            "\"1:1030035197820:web:be1115912a2f08fade1ef9\"",
        )
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.sse)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.osmdroid.android)

    implementation(libs.play.services.location)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
