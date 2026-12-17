package com.example.agroalerta.data

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.PUT
import retrofit2.Response
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

object AppConfig {
    // Dirección configurada para este entorno. En emulador estándar suele ser 10.0.2.2;
    // en un teléfono físico debe usarse la IPv4 LAN del computador con Spring Boot.
    const val BASE_URL = "http://10.253.4.25:8080/"
    const val INTERVALO_REFRESCO_MS = 8_000L
}

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body r: LoginRequest): LoginResponse

    @POST("api/auth/register")
    suspend fun register(@Body r: RegisterRequest): LoginResponse

    /** Lo que ve cada perfil ya viene filtrado por el servidor según el token. */
    @GET("api/snapshot")
    suspend fun snapshot(): Snapshot

    @POST("api/alertas/{id}/atencion")
    suspend fun atender(@Path("id") id: String, @Body r: AtencionRequest): Alerta

    /**
     * Envía el cambio de estado al endpoint de SensorController.
     * Retrofit sustituye las variables de ruta y codifica nombres con espacios o tildes.
     */
    @PATCH("api/cuarteles/{cuartelId}/sensores/{sensorNombre}/estado")
    suspend fun actualizarEstadoSensor(
        @Path(value = "cuartelId", encoded = false) cuartelId: String,
        @Path(value = "sensorNombre", encoded = false) sensorNombre: String,
        @Body r: SensorEstadoRequest
    ): Response<Unit>

    /** Supervisor: activa o desactiva un actuador (o lo devuelve a modo automático). */
    @PATCH("api/cuarteles/{cuartelId}/actuadores/{nombre}/estado")
    suspend fun actualizarActuador(
        @Path("cuartelId") cuartelId: String,
        @Path("nombre") nombre: String,
        @Body r: ActuadorEstadoRequest
    ): Response<Unit>

    /** Preferencias por usuario autenticado para avisos SMS y/o llamada. */
    @GET("api/notificaciones/preferencias")
    suspend fun preferenciasAlerta(): PreferenciasAlerta

    @PUT("api/notificaciones/preferencias")
    suspend fun guardarPreferenciasAlerta(@Body r: PreferenciasAlerta): PreferenciasAlerta

    /** Envía un aviso de prueba al teléfono guardado del usuario. */
    @POST("api/notificaciones/prueba")
    suspend fun avisoPrueba(): PruebaAvisoResponse

    @GET("api/admin/usuarios")
    suspend fun usuarios(): List<Usuario>

    @PATCH("api/admin/usuarios/{id}")
    suspend fun actualizarUsuario(@Path("id") id: Long, @Body r: UsuarioUpdate): Usuario
}

object ApiClient {
    fun create(tokenProvider: () -> String?): ApiService {
        val http = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val token = tokenProvider()
                val req = if (token != null)
                    chain.request().newBuilder().header("Authorization", "Bearer $token").build()
                else chain.request()
                chain.proceed(req)
            }
            .build()
        return Retrofit.Builder()
            .baseUrl(AppConfig.BASE_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
