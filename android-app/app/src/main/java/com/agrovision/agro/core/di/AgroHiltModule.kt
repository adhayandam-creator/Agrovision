package com.agrovision.agro.core.di

import android.content.Context
import com.agrovision.agro.core.audio.AgroVoicePlayer
import com.agrovision.agro.core.network.AgroApiService
import com.agrovision.agro.core.network.AgroSseClient
import com.agrovision.agro.core.network.BaseUrlProvider
import com.agrovision.agro.core.network.NetworkModule
import com.agrovision.agro.core.notifications.AgroLocalNotifier
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.repository.AssistantNotificationRepository
import com.agrovision.agro.data.repository.AuthFarmRepository
import com.agrovision.agro.data.repository.DiagnosisRepository
import com.agrovision.agro.data.repository.GeospatialAnalyticsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AgroHiltModule {

    @Provides
    @Singleton
    fun provideBaseUrlProvider(): BaseUrlProvider = BaseUrlProvider()

    @Provides
    @Singleton
    fun provideSessionManager(@ApplicationContext context: Context): SessionManager =
        SessionManager(context)

    @Provides
    @Singleton
    fun provideLocalNotifier(@ApplicationContext context: Context): AgroLocalNotifier =
        AgroLocalNotifier(context)

    @Provides
    @Singleton
    fun provideVoicePlayer(
        @ApplicationContext context: Context,
        baseUrlProvider: BaseUrlProvider,
    ): AgroVoicePlayer = AgroVoicePlayer(context, baseUrlProvider)

    @Provides
    @Singleton
    @Named("api")
    fun provideApiOkHttpClient(
        baseUrlProvider: BaseUrlProvider,
        sessionManager: SessionManager,
    ): OkHttpClient =
        NetworkModule.createOkHttpClient(baseUrlProvider) { sessionManager.currentAuthTokenSync() }

    @Provides
    @Singleton
    @Named("sse")
    fun provideSseOkHttpClient(
        baseUrlProvider: BaseUrlProvider,
        sessionManager: SessionManager,
    ): OkHttpClient =
        NetworkModule.createSseOkHttpClient(baseUrlProvider) { sessionManager.currentAuthTokenSync() }

    @Provides
    @Singleton
    fun provideAgroApiService(@Named("api") okHttpClient: OkHttpClient): AgroApiService =
        NetworkModule.createAgroApiService(okHttpClient)

    @Provides
    @Singleton
    fun provideAgroSseClient(
        @Named("sse") sseOkHttpClient: OkHttpClient,
        baseUrlProvider: BaseUrlProvider,
    ): AgroSseClient = AgroSseClient(sseOkHttpClient, baseUrlProvider, NetworkModule.json)

    @Provides
    @Singleton
    fun provideAuthFarmRepository(
        api: AgroApiService,
        sessionManager: SessionManager,
    ): AuthFarmRepository = AuthFarmRepository(api, sessionManager)

    @Provides
    @Singleton
    fun provideDiagnosisRepository(
        @ApplicationContext context: Context,
        api: AgroApiService,
        sessionManager: SessionManager,
    ): DiagnosisRepository = DiagnosisRepository(context, api, sessionManager)

    @Provides
    @Singleton
    fun provideGeospatialAnalyticsRepository(
        api: AgroApiService,
    ): GeospatialAnalyticsRepository = GeospatialAnalyticsRepository(api)

    @Provides
    @Singleton
    fun provideAssistantNotificationRepository(
        api: AgroApiService,
        sseClient: AgroSseClient,
        sessionManager: SessionManager,
    ): AssistantNotificationRepository = AssistantNotificationRepository(api, sseClient, sessionManager)
}
