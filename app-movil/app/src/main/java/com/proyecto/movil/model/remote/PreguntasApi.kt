package com.proyecto.movil.model.remote

import com.proyecto.movil.model.RespuestaTextoRequest
import com.proyecto.movil.model.TareaPreguntas
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Streaming

// Preguntas de los fragmentos: backend docente (Noemí, 8081), con el token del alumno
interface PreguntasApi {

    @GET("api/estudiante/asignaciones/{asignacionId}/preguntas")
    suspend fun tarea(@Path("asignacionId") asignacionId: Long): Response<TareaPreguntas>

    // Responde o corrige una pregunta escrita (máximo 2000 caracteres)
    @PUT("api/estudiante/asignaciones/{asignacionId}/preguntas/{preguntaId}/texto")
    suspend fun responderTexto(
        @Path("asignacionId") asignacionId: Long,
        @Path("preguntaId") preguntaId: Long,
        @Body cuerpo: RespuestaTextoRequest
    ): Response<TareaPreguntas>

    // Responde o corrige con un WAV (campo "audio", máximo 5 MB)
    @Multipart
    @POST("api/estudiante/asignaciones/{asignacionId}/preguntas/{preguntaId}/audio")
    suspend fun responderAudio(
        @Path("asignacionId") asignacionId: Long,
        @Path("preguntaId") preguntaId: Long,
        @Part audio: MultipartBody.Part
    ): Response<TareaPreguntas>

    // T-389 de Noemí: marca la tarea como entregada en asignacion (idempotente)
    @POST("api/estudiante/asignaciones/{asignacionId}/entregar")
    suspend fun entregar(@Path("asignacionId") asignacionId: Long): Response<Unit>

    // El audio que el niño ya envió, para escucharlo
    @Streaming
    @GET("api/estudiante/asignaciones/{asignacionId}/preguntas/{preguntaId}/audio")
    suspend fun audio(
        @Path("asignacionId") asignacionId: Long,
        @Path("preguntaId") preguntaId: Long
    ): Response<ResponseBody>
}
