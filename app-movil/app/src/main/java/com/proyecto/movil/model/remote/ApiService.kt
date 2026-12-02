package com.proyecto.movil.model.remote

import com.proyecto.movil.model.AudioRecibido
import com.proyecto.movil.model.CompletarNivelRequest
import com.proyecto.movil.model.EstadoEvidencia
import com.proyecto.movil.model.ResultadoEvaluacion
import com.proyecto.movil.model.ConsignaNivel
import com.proyecto.movil.model.EjerciciosNivel
import com.proyecto.movil.model.EnviarTextoRequest
import com.proyecto.movil.model.InicioSesionRequest
import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.model.MensajeDocente
import com.proyecto.movil.model.Racha
import com.proyecto.movil.model.NivelDetalle
import com.proyecto.movil.model.Perfil
import com.proyecto.movil.model.RespuestaOrtografia
import com.proyecto.movil.model.ResultadoReto
import com.proyecto.movil.model.SesionRespuesta
import com.proyecto.movil.model.Tarea
import com.proyecto.movil.model.Unidad
import com.proyecto.movil.model.LeccionEjercicios
import com.proyecto.movil.model.ResultadoLeccion
import com.proyecto.movil.model.ResultadoLeccionRequest
import com.proyecto.movil.model.Habilidad
import com.proyecto.movil.model.Premios
import com.proyecto.movil.model.CompraPremio
import com.proyecto.movil.model.TextoRecibido
import com.proyecto.movil.model.VerificarTextoRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @GET("api/estudiante/perfiles")
    suspend fun obtenerPerfiles(@Query("codigoAula") codigoAula: String): List<Perfil>

    // Response<> para poder leer el cuerpo de los errores 401 (PIN incorrecto) y 423 (bloqueado)
    @POST("api/estudiante/sesion")
    suspend fun iniciarSesion(@Body request: InicioSesionRequest): Response<SesionRespuesta>

    // T-236: invalida el token en el backend. El token lo pone solo el interceptor de RetrofitClient.
    @DELETE("api/estudiante/sesion")
    suspend fun cerrarSesion(): Response<Unit>

    // T-215: detalle de un nivel (T-214). Response<> para leer el 403 de un nivel bloqueado
    @GET("api/estudiante/niveles/{nivelId}")
    suspend fun obtenerNivel(@Path("nivelId") nivelId: Int): Response<NivelDetalle>

    // T-219: el texto que el niño lee en el nivel (T-218). Response<> para leer el 403 y el 404
    @GET("api/estudiante/niveles/{nivelId}/lectura")
    suspend fun obtenerLectura(@Path("nivelId") nivelId: Int): Response<LecturaNivel>

    // Fase 4: hojitas, desafíos, cofre, insignias y protector de racha
    @GET("api/estudiante/premios")
    suspend fun obtenerPremios(): Response<Premios>

    @POST("api/estudiante/premios/cofre")
    suspend fun abrirCofre(): Response<CompraPremio>

    @POST("api/estudiante/premios/protector")
    suspend fun comprarProtector(): Response<CompraPremio>

    // Fase 3: unidades de práctica con sus lecciones y estado
    @GET("api/estudiante/unidades")
    suspend fun obtenerUnidades(): Response<List<Unidad>>

    @GET("api/estudiante/lecciones/{leccionId}/ejercicios")
    suspend fun obtenerEjerciciosDeLeccion(@Path("leccionId") leccionId: Long): Response<LeccionEjercicios>

    @POST("api/estudiante/lecciones/{leccionId}/resultado")
    suspend fun enviarResultadoLeccion(
        @Path("leccionId") leccionId: Long,
        @Body request: ResultadoLeccionRequest
    ): Response<ResultadoLeccion>

    // "Mis habilidades" en Logros
    @GET("api/estudiante/habilidades")
    suspend fun obtenerHabilidades(): Response<List<Habilidad>>

    // Pestaña Tareas: todas las tareas del alumno del token, las más recientes primero
    @GET("api/estudiante/tareas")
    suspend fun obtenerTareas(): Response<List<Tarea>>

    // El texto de una tarea pendiente; nivelId es el nivel donde se guardará la grabación (409 si ya no está pendiente)
    @GET("api/estudiante/tareas/{asignacionId}/lectura")
    suspend fun obtenerLecturaDeTarea(@Path("asignacionId") asignacionId: Long): Response<LecturaNivel>

    // Lección del nivel: ejercicios antes y después de leer, del mismo texto que /lectura
    @GET("api/estudiante/niveles/{nivelId}/ejercicios")
    suspend fun obtenerEjercicios(@Path("nivelId") nivelId: Int): Response<EjerciciosNivel>

    // T-321: la consigna de un nivel de escritura (T-320). Response<> para leer el 403 y el 404
    @GET("api/estudiante/niveles/{nivelId}/consigna")
    suspend fun obtenerConsigna(@Path("nivelId") nivelId: Int): Response<ConsignaNivel>

    // T-330: errores de ortografía del texto del editor (T-328)
    @POST("api/estudiante/ortografia/verificar")
    suspend fun verificarOrtografia(@Body request: VerificarTextoRequest): Response<RespuestaOrtografia>

    // T-216: terminar un reto (T-198/T-309). Al volver, el mapa se refresca y anima lo desbloqueado
    @POST("api/estudiante/niveles/{nivelId}/completar")
    suspend fun completarNivel(
        @Path("nivelId") nivelId: Int,
        @Body request: CompletarNivelRequest
    ): Response<ResultadoReto>

    // T-417: sube la grabación de la lectura (T-413). Response<> para leer el mensaje de los 400/413/415
    @Multipart
    @POST("api/estudiante/niveles/{nivelId}/audio")
    suspend fun subirAudio(
        @Path("nivelId") nivelId: Int,
        @Part("lecturaId") lecturaId: RequestBody,
        @Part("origen") origen: RequestBody,   // "lectura", "fragmento" o "base"
        @Part audio: MultipartBody.Part,
        // Solo desde la pestaña Tareas; null no se envía
        @Part("asignacionId") asignacionId: RequestBody?
    ): Response<AudioRecibido>

    // T-418: cómo va la transcripción de la lectura (T-416). Response<> para leer el 401 y el 404
    @GET("api/estudiante/evidencias/{evidenciaId}/estado")
    suspend fun estadoEvidencia(@Path("evidenciaId") evidenciaId: Long): Response<EstadoEvidencia>

    // T-426: precisión, estrellas, puntos y nivel desbloqueado (T-425)
    @GET("api/estudiante/evidencias/{evidenciaId}/resultado")
    suspend fun resultadoLectura(@Path("evidenciaId") evidenciaId: Long): Response<ResultadoEvaluacion>

    // T-435: envía el texto final del editor (T-434). Response<> para leer el mensaje de los 400
    @POST("api/estudiante/niveles/{nivelId}/texto")
    suspend fun enviarTexto(
        @Path("nivelId") nivelId: Int,
        @Body request: EnviarTextoRequest
    ): Response<TextoRecibido>

    // T-435: con el texto ya calificado registra el intento y desbloquea el siguiente nivel
    @POST("api/estudiante/evidencias/{evidenciaId}/completar")
    suspend fun completarEscritura(@Path("evidenciaId") evidenciaId: Long): Response<ResultadoReto>

    // Comentarios del profesor para el alumno del token (los escribe el portal docente)
    @GET("api/estudiante/mensajes")
    suspend fun mensajes(): Response<List<MensajeDocente>>

    // Días seguidos practicando del alumno del token
    @GET("api/estudiante/racha")
    suspend fun racha(): Response<Racha>
}
