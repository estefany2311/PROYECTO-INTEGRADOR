package com.proyecto.movil.model.repository

import com.google.gson.JsonParser
import com.proyecto.movil.model.RespuestaTextoRequest
import com.proyecto.movil.model.ResultadoPreguntas
import com.proyecto.movil.model.TareaPreguntas
import com.proyecto.movil.model.remote.PreguntasApi
import com.proyecto.movil.model.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Response
import java.io.File
import java.io.IOException

// Interfaz: en las pruebas se reemplaza por una versión falsa
interface IPreguntasRepository {
    suspend fun tarea(asignacionId: Long): ResultadoPreguntas
    suspend fun responderTexto(asignacionId: Long, preguntaId: Long, texto: String): ResultadoPreguntas
    suspend fun responderAudio(asignacionId: Long, preguntaId: Long, archivo: File): ResultadoPreguntas
    // Guarda en destino el audio que ya envió; false si no se pudo
    suspend fun descargarAudio(asignacionId: Long, preguntaId: Long, destino: File): Boolean
    // Avisa al backend docente que la tarea quedó entregada; false si no se pudo
    suspend fun entregar(asignacionId: Long): Boolean = false
}

class PreguntasRepository : IPreguntasRepository {
    private val api by lazy { RetrofitClient.docente.create(PreguntasApi::class.java) }

    override suspend fun tarea(asignacionId: Long) = llamar { api.tarea(asignacionId) }

    override suspend fun responderTexto(asignacionId: Long, preguntaId: Long, texto: String) =
        llamar { api.responderTexto(asignacionId, preguntaId, RespuestaTextoRequest(texto)) }

    override suspend fun responderAudio(asignacionId: Long, preguntaId: Long, archivo: File) = llamar {
        val parte = MultipartBody.Part.createFormData("audio", archivo.name, archivo.asRequestBody("audio/wav".toMediaType()))
        api.responderAudio(asignacionId, preguntaId, parte)
    }

    override suspend fun entregar(asignacionId: Long): Boolean = try {
        api.entregar(asignacionId).isSuccessful
    } catch (e: Exception) {
        false   // sin conexión: se vuelve a intentar la próxima vez que abra la tarea
    }

    // Con @Streaming el cuerpo se lee al copiarlo: tiene que ser fuera del hilo principal
    override suspend fun descargarAudio(asignacionId: Long, preguntaId: Long, destino: File): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val respuesta = api.audio(asignacionId, preguntaId)
                val cuerpo = respuesta.body()
                if (respuesta.isSuccessful && cuerpo != null) {
                    destino.parentFile?.mkdirs()
                    cuerpo.byteStream().use { entrada -> destino.outputStream().use { entrada.copyTo(it) } }
                    true
                } else {
                    android.util.Log.w(ETIQUETA, "No se pudo descargar el audio enviado: HTTP ${respuesta.code()}")
                    false
                }
            } catch (e: Exception) {
                android.util.Log.w(ETIQUETA, "No se pudo descargar el audio enviado", e)
                destino.delete()   // no dejar un archivo a medias
                false
            }
        }

    private suspend fun llamar(peticion: suspend () -> Response<TareaPreguntas>): ResultadoPreguntas = try {
        val respuesta = peticion()
        val tarea = respuesta.body()
        when {
            respuesta.isSuccessful && tarea != null -> ResultadoPreguntas.Exito(tarea)
            respuesta.code() == 401 -> ResultadoPreguntas.Error(MENSAJE_SESION)
            else -> ResultadoPreguntas.Error(
                mensajeDe(respuesta.errorBody()?.string()) ?: MENSAJE_ERROR,
                cerrada = respuesta.code() == 409
            )
        }
    } catch (e: IOException) {
        ResultadoPreguntas.SinConexion
    } catch (e: Exception) {
        ResultadoPreguntas.Error(MENSAJE_ERROR)
    }

    companion object {
        private const val ETIQUETA = "PreguntasRepository"

        const val MENSAJE_SESION = "Tu sesión terminó. Vuelve a entrar con tu clave."
        const val MENSAJE_ERROR = "Algo salió mal. Inténtalo otra vez."

        // El backend docente manda {"mensaje": "..."} en los errores
        fun mensajeDe(cuerpo: String?): String? = try {
            cuerpo?.let { JsonParser.parseString(it).asJsonObject.get("mensaje")?.asString }?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            null
        }
    }
}
