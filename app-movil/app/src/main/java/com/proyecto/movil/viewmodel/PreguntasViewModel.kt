package com.proyecto.movil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.movil.Dependencias
import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.model.ResultadoLectura
import com.proyecto.movil.model.ResultadoPreguntas
import com.proyecto.movil.model.ResumenPreguntas
import com.proyecto.movil.model.TareaPreguntas
import com.proyecto.movil.model.resumen
import com.proyecto.movil.model.audio.GrabadoraWav
import com.proyecto.movil.model.audio.IGrabadora
import com.proyecto.movil.model.audio.IReproductor
import com.proyecto.movil.model.audio.ReproductorAudio
import com.proyecto.movil.model.repository.ILecturaRepository
import com.proyecto.movil.model.repository.IPreguntasRepository
import com.proyecto.movil.model.repository.LecturaRepository
import com.proyecto.movil.model.repository.PreguntasRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

// Mensaje corto debajo de una pregunta: "¡Respuesta enviada!" o el error
data class AvisoPregunta(val texto: String, val esError: Boolean)

sealed class PreguntasUiState {
    object Cargando : PreguntasUiState()
    data class Error(val mensaje: String) : PreguntasUiState()
    data class Lista(
        val tarea: TareaPreguntas,
        val lectura: LecturaNivel? = null,           // el texto del fragmento (null si no cargó)
        val borradores: Map<Long, String> = emptyMap(),
        val enviando: Long? = null,                  // pregunta que se está enviando
        val avisos: Map<Long, AvisoPregunta> = emptyMap(),
        val grabando: Long? = null,                  // pregunta que se está grabando
        val duracionMs: Long = 0,
        val grabadas: Set<Long> = emptySet(),        // con un audio nuevo listo para enviar
        val sonando: Long? = null                    // pregunta cuyo audio se está escuchando
    ) : PreguntasUiState()
}

// Preguntas de un fragmento: responder escribiendo o con audio, corregir, ver la nota.
// Una tarea con lectura se entrega al grabarla (POST /entregar desde la espera). Una sin lectura para
// grabar (escritura) se entrega aquí, cuando quedan respondidas todas sus preguntas
class PreguntasViewModel(
    private val preguntas: IPreguntasRepository = PreguntasRepository(),
    private val lecturas: ILecturaRepository = LecturaRepository(),
    private val grabadora: IGrabadora = GrabadoraWav(),
    private val reproductor: IReproductor = ReproductorAudio(),
    private val carpeta: () -> File = { Dependencias.carpetaRespuestas }
) : ViewModel() {

    private val _uiState = MutableStateFlow<PreguntasUiState>(PreguntasUiState.Cargando)
    val uiState: StateFlow<PreguntasUiState> = _uiState

    private var asignacionId = 0L
    private var nivelId = 0
    private var sinGrabacion = false
    private var entregada = false          // ya se avisó al backend docente en esta pantalla
    private var reloj: Job? = null

    private val lista: PreguntasUiState.Lista? get() = _uiState.value as? PreguntasUiState.Lista
    private fun actualizar(cambio: (PreguntasUiState.Lista) -> PreguntasUiState.Lista) {
        lista?.let { _uiState.value = cambio(it) }
    }

    // sinGrabacion: la tarea no tiene lectura para grabar (escritura), solo preguntas
    fun cargar(asignacionId: Long, nivelId: Int, sinGrabacion: Boolean = false) {
        this.asignacionId = asignacionId
        this.nivelId = nivelId
        this.sinGrabacion = sinGrabacion
        _uiState.value = PreguntasUiState.Cargando
        viewModelScope.launch {
            _uiState.value = when (val r = preguntas.tarea(asignacionId)) {
                is ResultadoPreguntas.Exito -> PreguntasUiState.Lista(r.tarea)
                is ResultadoPreguntas.Error -> PreguntasUiState.Error(r.mensaje)
                ResultadoPreguntas.SinConexion -> PreguntasUiState.Error(MENSAJE_SIN_INTERNET_CARGAR)
            }
            // Si ya las había respondido todas (por ejemplo, sin internet al entregar), se entrega ahora
            entregarSiCompleta()
            // El texto del fragmento viene del backend estudiante; si falla, igual se ven las preguntas.
            // Desde la pestaña Tareas no hay nivel (0): se pide por la tarea (solo si sigue pendiente)
            val texto = if (nivelId > 0) lecturas.obtenerLectura(nivelId) else lecturas.obtenerLecturaDeTarea(asignacionId)
            (texto as? ResultadoLectura.Exito)?.lectura?.let { lectura -> actualizar { it.copy(lectura = lectura) } }
        }
    }

    fun reintentar() = cargar(asignacionId, nivelId, sinGrabacion)

    // Solo las de escritura, abiertas y con todas sus preguntas respondidas. Es idempotente en el
    // backend docente, pero se pide una sola vez por pantalla. Si falla no se avisa al niño
    private suspend fun entregarSiCompleta() {
        val tarea = lista?.tarea ?: return
        val resumen = tarea.resumen()
        if (!sinGrabacion || entregada || !tarea.abierta || resumen.total == 0 || resumen.faltan > 0) return
        entregada = preguntas.entregar(asignacionId)
    }

    fun escribir(preguntaId: Long, texto: String) = actualizar {
        it.copy(borradores = it.borradores + (preguntaId to texto.take(MAXIMO_CARACTERES)), avisos = it.avisos - preguntaId)
    }

    fun enviarTexto(preguntaId: Long) {
        val estado = lista ?: return
        val pregunta = estado.tarea.lista.firstOrNull { it.preguntaId == preguntaId } ?: return
        val texto = (estado.borradores[preguntaId] ?: pregunta.respuestaTexto ?: "").trim()
        if (texto.isEmpty()) {
            actualizar { it.copy(avisos = it.avisos + (preguntaId to AvisoPregunta(MENSAJE_ESCRIBE, true))) }
            return
        }
        enviar(preguntaId) { preguntas.responderTexto(asignacionId, preguntaId, texto) }
    }

    // ---------- Audio ----------

    fun grabar(preguntaId: Long) {
        val estado = lista ?: return
        if (!estado.tarea.abierta || estado.grabando != null) return
        detenerSonido()
        val archivo = archivoNuevo(preguntaId).apply { parentFile?.mkdirs() }
        try {
            grabadora.iniciar(archivo)
        } catch (e: Exception) {
            actualizar { it.copy(avisos = it.avisos + (preguntaId to AvisoPregunta(MENSAJE_SIN_MICROFONO, true))) }
            return
        }
        actualizar { it.copy(grabando = preguntaId, duracionMs = 0, grabadas = it.grabadas - preguntaId, avisos = it.avisos - preguntaId) }
        reloj = viewModelScope.launch {
            while (lista?.grabando == preguntaId) {
                val duracion = grabadora.duracionMs
                actualizar { it.copy(duracionMs = duracion) }
                if (duracion >= DURACION_MAXIMA_MS) {   // 2,5 min: así el WAV no pasa de 5 MB
                    terminarGrabacion()
                    break
                }
                delay(INTERVALO_MS)
            }
        }
    }

    fun terminarGrabacion() {
        val preguntaId = lista?.grabando ?: return
        reloj?.cancel()
        val grabacion = grabadora.detener()
        if (grabacion == null || grabacion.duracionMs < DURACION_MINIMA_MS) {
            archivoNuevo(preguntaId).delete()
            actualizar { it.copy(grabando = null, avisos = it.avisos + (preguntaId to AvisoPregunta(MENSAJE_SIN_AUDIO, true))) }
        } else {
            actualizar { it.copy(grabando = null, duracionMs = grabacion.duracionMs, grabadas = it.grabadas + preguntaId) }
        }
    }

    // Escucha el audio nuevo (si grabó otro) o el que ya envió; si ya suena, lo pausa
    fun escuchar(preguntaId: Long) {
        val estado = lista ?: return
        if (estado.sonando == preguntaId) {
            detenerSonido()
            return
        }
        detenerSonido()
        viewModelScope.launch {
            val archivo = if (preguntaId in estado.grabadas) {
                archivoNuevo(preguntaId)
            } else {
                File(carpeta(), "enviada_$preguntaId.wav").takeIf { preguntas.descargarAudio(asignacionId, preguntaId, it) }
            }
            if (archivo == null || !archivo.exists()) {
                actualizar { it.copy(avisos = it.avisos + (preguntaId to AvisoPregunta(MENSAJE_NO_SE_ESCUCHA, true))) }
                return@launch
            }
            try {
                reproductor.preparar(archivo) { actualizar { it.copy(sonando = null) } }
                reproductor.reproducir()
                actualizar { it.copy(sonando = preguntaId) }
            } catch (e: Exception) {
                actualizar { it.copy(avisos = it.avisos + (preguntaId to AvisoPregunta(MENSAJE_NO_SE_ESCUCHA, true))) }
            }
        }
    }

    fun enviarAudio(preguntaId: Long) {
        val archivo = archivoNuevo(preguntaId)
        if (preguntaId !in (lista?.grabadas ?: emptySet()) || !archivo.exists()) return
        detenerSonido()
        enviar(preguntaId) { preguntas.responderAudio(asignacionId, preguntaId, archivo) }
    }

    // ---------- Común ----------

    private fun enviar(preguntaId: Long, peticion: suspend () -> ResultadoPreguntas) {
        if (lista?.enviando != null) return
        actualizar { it.copy(enviando = preguntaId, avisos = it.avisos - preguntaId) }
        viewModelScope.launch {
            when (val r = peticion()) {
                is ResultadoPreguntas.Exito -> {
                    archivoNuevo(preguntaId).delete()
                    actualizar {
                        it.copy(
                            tarea = r.tarea, enviando = null,
                            borradores = it.borradores - preguntaId, grabadas = it.grabadas - preguntaId,
                            avisos = it.avisos + (preguntaId to AvisoPregunta(MENSAJE_ENVIADA, false))
                        )
                    }
                    entregarSiCompleta()
                }
                // 409: venció el plazo o ya la calificó. Se bloquea todo con el motivo de su backend
                is ResultadoPreguntas.Error -> actualizar {
                    val tarea = if (r.cerrada) it.tarea.copy(abierta = false, motivoCierre = r.mensaje) else it.tarea
                    it.copy(tarea = tarea, enviando = null, avisos = it.avisos + (preguntaId to AvisoPregunta(r.mensaje, true)))
                }
                ResultadoPreguntas.SinConexion -> actualizar {
                    it.copy(enviando = null, avisos = it.avisos + (preguntaId to AvisoPregunta(MENSAJE_SIN_INTERNET, true)))
                }
            }
        }
    }

    private fun archivoNuevo(preguntaId: Long) = File(carpeta(), "respuesta_${asignacionId}_$preguntaId.wav")

    private fun detenerSonido() {
        reproductor.pausar()
        reproductor.liberar()
        actualizar { it.copy(sonando = null) }
    }

    override fun onCleared() {
        reloj?.cancel()
        if (grabadora.grabando) grabadora.detener()
        reproductor.liberar()
    }

    companion object {
        const val MAXIMO_CARACTERES = 2000
        const val DURACION_MAXIMA_MS = 150_000L     // 2,5 minutos de WAV 16 kHz mono ≈ 4,8 MB
        const val DURACION_MINIMA_MS = 1_000L
        const val INTERVALO_MS = 100L
        const val MENSAJE_ENVIADA = "¡Respuesta enviada!"
        const val MENSAJE_ESCRIBE = "Escribe tu respuesta antes de enviarla."
        const val MENSAJE_SIN_AUDIO = "No escuchamos nada. Intenta grabar otra vez."
        const val MENSAJE_SIN_MICROFONO = "No pudimos usar el micrófono. Pide ayuda a tu profesor."
        const val MENSAJE_NO_SE_ESCUCHA = "No pudimos reproducir el audio."
        const val MENSAJE_SIN_INTERNET = "No hay internet. Tu respuesta no se envió; inténtalo cuando vuelva."
        const val MENSAJE_SIN_INTERNET_CARGAR = "No hay internet para ver las preguntas. Inténtalo cuando vuelva."
    }
}

// Cuántas preguntas le faltan, para avisarle en el resultado de la lectura
class ResumenPreguntasViewModel(
    private val preguntas: IPreguntasRepository = PreguntasRepository()
) : ViewModel() {

    private val _resumen = MutableStateFlow<ResumenPreguntas?>(null)
    val resumen: StateFlow<ResumenPreguntas?> = _resumen

    fun cargar(asignacionId: Long) {
        viewModelScope.launch {
            (preguntas.tarea(asignacionId) as? ResultadoPreguntas.Exito)?.let {
                _resumen.value = it.tarea.resumen()
            }
        }
    }
}
