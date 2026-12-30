package software.henrik.starwarsdemo.di

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import software.henrik.starwarsdemo.BuildConfig
import software.henrik.starwarsdemo.data.remote.SwapiApi
import software.henrik.starwarsdemo.data.remote.SwapiApiClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideSwapiApiClient(client: OkHttpClient): SwapiApiClient = SwapiApiClient(
        primary = createRetrofit(BuildConfig.API_PRIMARY_BASE_URL, client)
            .create(SwapiApi::class.java),
        fallback = createRetrofit(BuildConfig.API_FALLBACK_BASE_URL, client)
            .create(SwapiApi::class.java),
    )

    private fun createRetrofit(baseUrl: String, client: OkHttpClient): Retrofit {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            explicitNulls = false
        }
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }
}
