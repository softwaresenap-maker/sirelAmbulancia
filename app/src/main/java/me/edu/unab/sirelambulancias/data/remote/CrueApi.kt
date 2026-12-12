package me.edu.unab.sirelambulancias.data.remote

import com.google.gson.annotations.SerializedName
import me.edu.unab.sirelambulancias.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class RemisionesResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("datos") val datos: List<RemisionDto>? = null,
)

data class RemisionDto(
    @SerializedName("id") val id: Int,
    @SerializedName("fecha_remi") val fechaRemi: String?,
    @SerializedName("nombres_completos") val nombresCompletos: String?,
    @SerializedName("apellidos_completos") val apellidosCompletos: String?,
    @SerializedName("institucion_solicitante") val institucionSolicitante: String?,
    @SerializedName("institucion_acepta") val institucionAcepta: String?,
)

interface CrueApi {
    @GET("remisiones-aceptadas")
    suspend fun remisionesAceptadas(
        @Query("limit") limit: Int = 100,
        @Query("api_key") apiKey: String = BuildConfig.CRUE_API_KEY,
    ): RemisionesResponse

    companion object {
        fun crear(
            baseUrl: String = BuildConfig.CRUE_API_BASE_URL,
            apiKey: String = BuildConfig.CRUE_API_KEY,
        ): CrueApi {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("X-API-KEY", apiKey)
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(CrueApi::class.java)
        }
    }
}
