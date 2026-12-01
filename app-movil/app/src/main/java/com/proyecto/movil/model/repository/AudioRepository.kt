package com.proyecto.movil.model.repository

import com.google.gson.Gson
import com.proyecto.movil.model.AudioRecibido
import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.model.ResultadoEnvio
import com.proyecto.movil.model.remote.ApiService
import com.proyecto.movil.model.remote.CuerpoConProgreso
import com.proyecto.movil.model.remote.RetrofitClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.File

// Interfaz: en las pruebas del ViewModel se reemplaza por una versión falsa
interface IAudioRepository {
    suspend fun enviar(nivelId: Int, lecturaId: Long, archivo: File, alAvanzar: (Float) -> Unit): ResultadoEnvio

    // Con origen ("lectura" o "fragmento"). Por defecto va como lectura, así las versiones falsas no cambian
    suspend fun enviar(nivelId: Int, lecturaId: Long, origen: String, archivo: File, alAvanzar: (Float) -> Unit): ResultadoEnvio =
        enviar(nivelId, lecturaId, archivo, alAvanzar)

    // Con la tarea abierta desde la pestaña Tareas (asignacionId null desde el mapa)
    suspend fun enviar(
        nivelId: Int, lecturaId: Long, origen: String, asignacionId: Long?, archivo: File, alAvanzar: (Float) -> Unit
    ): ResultadoEnvio = enviar(nivelId, lecturaId, origen, archivo, alAvanzar)
}

// T-417 (US-13): sube la grabación al backend estudiante (T-413/T-414); el token lo pone el interceptor
class AudioRepository : IAudioRepository {
    private val api by lazy { RetrofitClient.instance.create(ApiService::class.java) }
    private val gson = Gson()

    override suspend fun enviar(nivelId: Int, lecturaId: Long, archivo: File, alAvanzar: (Float) -> Unit): ResultadoEnvio =
        enviar(nivelId, lecturaId, LecturaNivel.ORIGEN_LECTURA, archivo, alAvanzar)

    override suspend fun enviar(nivelId: Int, lecturaId: Long, origen: String, archivo: File, alAvanzar: (Float) -> Unit): ResultadoEnvio =
        enviar(nivelId, lecturaId, origen, null, archivo, alAvanzar)

    override suspend fun enviar(
        nivelId: Int, lecturaId: Long, origen: String, asignacionId: Long?, archivo: File, alAvanzar: (Float) -> Unit
    ): ResultadoEnvio {
        return try {
            val texto = "text/plain".toMediaType()
            val cuerpo = CuerpoConProgreso(archivo, "audio/wav".toMediaType(), alAvanzar)
            val audio = MultipartBody.Part.createFormData("audio", archivo.name, cuerpo)
            val lectura = lecturaId.toString().toRequestBody(texto)
            val textoOrigen = origen.toRequestBody(texto)
            val tarea = asignacionId?.toString()?.toRequestBody(texto)
            val respuesta = api.subirAudio(nivelId, lectura, textoOrigen, audio, tarea)
            val recibido = respuesta.body()
            when {
                respuesta.isSuccessful && recibido != null -> ResultadoEnvio.Exito(recibido)
                respuesta.code() == 401 -> ResultadoEnvio.SesionVencida
                respuesta.code() in RECHAZOS -> ResultadoEnvio.Rechazado(leerMensaje(respuesta) ?: MENSAJE_RECHAZO)
                else -> ResultadoEnvio.SinConexion
            }
        } catch (e: Exception) {
            ResultadoEnvio.SinConexion
        }
    }

    // El backend responde los errores como {"mensaje": "..."}
    private fun leerMensaje(respuesta: Response<AudioRecibido>): String? = try {
        respuesta.errorBody()?.string()?.let { gson.fromJson(it, MensajeError::class.java)?.mensaje }
    } catch (e: Exception) {
        null
    }

    private data class MensajeError(val mensaje: String?)

    companion object {
        private val RECHAZOS = setOf(400, 403, 404, 409, 413, 415)
        const val MENSAJE_RECHAZO = "No pudimos usar esta grabación. Vuelve a grabar."
    }
}
