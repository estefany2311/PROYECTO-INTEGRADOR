package com.proyecto.movil.model.remote
import com.proyecto.movil.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    // IP local de mi PC, para probar en el teléfono físico por USB/WiFi
    // Salen de app-movil/local.properties: cada integrante pone la IP de su PC
    private val BASE_URL = BuildConfig.API_BASE_URL            // backend estudiante (8082)
    private val DOCENTE_URL = BuildConfig.API_DOCENTE_URL      // backend docente (8081), T-210

    // Lo asigna Dependencias.iniciar(): devuelve el token de la sesión actual o null
    @Volatile
    var proveedorToken: () -> String? = { null }


    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC   // sin cuerpos: el PIN y el token no aparecen en Logcat
        redactHeader("Authorization")
    }
    // Público para que Coil cargue las imágenes de los fragmentos con el mismo token
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        // Agrega "Authorization: Bearer <token>" si hay sesión guardada
        .addInterceptor { chain ->
            val token = proveedorToken()
            val peticion = if (token != null) {
                chain.request().newBuilder().header("Authorization", "Bearer $token").build()
            } else {
                chain.request()
            }
            chain.proceed(peticion)
        }
        .addInterceptor(loggingInterceptor)
        // Un audio de 5 minutos pesa unos 9,6 MB: más tiempo para subirlo con WiFi lento
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    // Perfiles y PIN (backend estudiante)
    val instance: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    // Dirección completa de una ruta del backend docente (para las imágenes que carga Coil)
    fun urlDocente(ruta: String): String = DOCENTE_URL.trimEnd('/') + "/" + ruta.trimStart('/')

    // mapa de niveles (backend docente). Usa el mismo cliente, así también lleva el token
    val docente: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(DOCENTE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
