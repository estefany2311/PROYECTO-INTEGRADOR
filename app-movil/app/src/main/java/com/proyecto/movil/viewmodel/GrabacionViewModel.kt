package com.proyecto.movil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.movil.Dependencias
import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.model.ResultadoEnvio
import com.proyecto.movil.model.audio.AlmacenGrabaciones
import com.proyecto.movil.model.audio.GrabadoraWav
import com.proyecto.movil.model.audio.Grabacion
import com.proyecto.movil.model.audio.IColaEnvios
import com.proyecto.movil.model.audio.IGrabadora
import com.proyecto.movil.model.audio.IReproductor
import com.proyecto.movil.model.audio.ReproductorAudio
import com.proyecto.movil.model.repository.AudioRepository
import com.proyecto.movil.model.repository.IAudioRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// T-314: lo que muestra la parte de grabación
sealed class GrabacionUiState {
    object Lista : GrabacionUiState()                                        // todavía no graba
    data class Grabando(val duracionMs: Long, val nivelVoz: Float) : GrabacionUiState()
    // T-316: porTiempo = true cuando se detuvo sola al llegar a los 5 minutos
    // T-317: deAntes = true cuando es una grabación que ya estaba guardada en la tablet
    data class Grabada(
        val grabacion: Grabacion,
        val porTiempo: Boolean = false,
        val deAntes: Boolean = false
    ) : GrabacionUiState()
    data class Error(val mensaje: String) : GrabacionUiState()
    // T-417: subiendo el audio (progreso de 0 a 1), ya enviado o falló el envío
    data class Enviando(val grabacion: Grabacion, val progreso: Float) : GrabacionUiState()
    data class Enviada(val evidenciaId: Long) : GrabacionUiState()
    data class ErrorEnvio(val grabacion: Grabacion, val mensaje: String, val puedeReintentar: Boolean) : GrabacionUiState()
    // T-419: sin internet; quedó guardada y se enviará sola cuando vuelva la conexión
    data class EnCola(val grabacion: Grabacion) : GrabacionUiState()
}

// T-407: estado del reproductor de la grabación
data class Reproduccion(
    val reproduciendo: Boolean = false,
    val posicionMs: Long = 0,
    val error: String? = null
)

class GrabacionViewModel(
    private val grabadora: IGrabadora = GrabadoraWav(),
    private val almacen: AlmacenGrabaciones = Dependencias.almacenGrabaciones,
    // T-317: cada niño tiene sus grabaciones (varios usan la misma tablet)
    private val estudianteId: () -> Long = { Dependencias.almacenSesion.leer()?.estudianteId ?: 0L },
    private val reproductor: IReproductor = ReproductorAudio(),
    private val audios: IAudioRepository = AudioRepository(),
    // T-419: se leen recién al enviar (las pruebas antiguas no las necesitan)
    private val cola: () -> IColaEnvios = { Dependencias.colaEnvios },
    private val hayInternet: () -> Boolean = { Dependencias.monitorRed.conectado.value }
) : ViewModel() {

    private val _uiState = MutableStateFlow<GrabacionUiState>(GrabacionUiState.Lista)
    val uiState: StateFlow<GrabacionUiState> = _uiState

    private val _reproduccion = MutableStateFlow(Reproduccion())
    val reproduccion: StateFlow<Reproduccion> = _reproduccion

    private var reloj: Job? = null
    private var avance: Job? = null
    private var envio: Job? = null
    private var nivelActual = 0

    // T-317: al abrir la pantalla, si ya grabó este nivel se le muestra su grabación
    fun revisarGuardada(nivelId: Int) {
        if (_uiState.value !is GrabacionUiState.Lista) return
        almacen.guardada(estudianteId(), nivelId)?.let {
            _uiState.value = GrabacionUiState.Grabada(it, deAntes = true)
        }
    }

    fun grabar(nivelId: Int) {
        if (grabadora.grabando) return
        liberarReproductor()
        nivelActual = nivelId
        try {
            // Se graba en un archivo aparte; la grabación anterior se reemplaza solo si esta sale bien (T-317)
            grabadora.iniciar(almacen.archivoEnCurso(estudianteId(), nivelId))
        } catch (e: Exception) {
            _uiState.value = GrabacionUiState.Error(MENSAJE_SIN_MICROFONO)
            return
        }
        _uiState.value = GrabacionUiState.Grabando(0, 0f)
        // Cada 0,1 s se actualizan el tiempo y el volumen (los usa el indicador de T-315)
        reloj = viewModelScope.launch {
            while (isActive && grabadora.grabando) {
                val duracion = grabadora.duracionMs
                // T-316: al llegar a los 5 minutos se detiene sola, así el audio no crece sin control
                if (duracion >= DURACION_MAXIMA_MS) {
                    detenerGrabacion(porTiempo = true)
                    break
                }
                _uiState.value = GrabacionUiState.Grabando(duracion, grabadora.nivelVoz)
                delay(INTERVALO_MS)
            }
        }
    }

    // El niño toca "Terminar"
    fun terminar() {
        reloj?.cancel()
        detenerGrabacion(porTiempo = false)
    }

    private fun detenerGrabacion(porTiempo: Boolean) {
        val grabacion = grabadora.detener()
        _uiState.value = if (grabacion != null && grabacion.duracionMs > 0) {
            // T-317: queda guardada en la tablet hasta que se envíe (US-13)
            GrabacionUiState.Grabada(almacen.guardar(estudianteId(), nivelActual, grabacion), porTiempo)
        } else {
            almacen.descartar(estudianteId(), nivelActual)
            GrabacionUiState.Error(MENSAJE_SIN_AUDIO)
        }
    }

    // T-408: vuelve al botón de grabar. La grabación anterior se reemplaza cuando la nueva sale bien.
    fun grabarOtraVez() {
        liberarReproductor()
        _uiState.value = GrabacionUiState.Lista
    }

    // T-407: el mismo botón sirve para escuchar y para pausar
    fun escuchar() {
        val grabada = _uiState.value as? GrabacionUiState.Grabada ?: return
        if (reproductor.reproduciendo) {
            pausar()
            return
        }
        try {
            if (!reproductor.preparado) reproductor.preparar(grabada.grabacion.archivo, ::alTerminarDeEscuchar)
            reproductor.reproducir()
        } catch (e: Exception) {
            liberarReproductor()
            _reproduccion.value = Reproduccion(error = MENSAJE_NO_SE_ESCUCHA)
            return
        }
        _reproduccion.value = Reproduccion(reproduciendo = true, posicionMs = reproductor.posicionMs)
        avance = viewModelScope.launch {
            while (isActive && reproductor.reproduciendo) {
                _reproduccion.value = Reproduccion(reproduciendo = true, posicionMs = reproductor.posicionMs)
                delay(INTERVALO_MS)
            }
        }
    }

    // T-410: también se pausa cuando la app pasa a segundo plano o se va a enviar
    fun pausar() {
        avance?.cancel()
        reproductor.pausar()
        if (_reproduccion.value.reproduciendo) {
            _reproduccion.value = Reproduccion(reproduciendo = false, posicionMs = reproductor.posicionMs)
        }
    }

    // T-417: sube la grabación; si no hay internet se puede reintentar sin volver a grabar
    // origen: "lectura", "fragmento" o "base" (de LecturaNivel.origenParaEnviar).
    // asignacionId: solo si la tarea se abrió desde la pestaña Tareas
    fun enviar(nivelId: Int, lecturaId: Long, origen: String = LecturaNivel.ORIGEN_LECTURA, asignacionId: Long? = null) {
        val grabacion = when (val estado = _uiState.value) {
            is GrabacionUiState.Grabada -> estado.grabacion
            is GrabacionUiState.ErrorEnvio -> estado.grabacion
            is GrabacionUiState.EnCola -> estado.grabacion
            else -> return
        }
        pausar()
        // T-419: sin internet ni se intenta; queda en la cola
        if (!hayInternet()) {
            ponerEnCola(grabacion, nivelId, lecturaId, origen, asignacionId)
            return
        }
        _uiState.value = GrabacionUiState.Enviando(grabacion, 0f)
        envio = viewModelScope.launch {
            val resultado = audios.enviar(nivelId, lecturaId, origen, asignacionId, grabacion.archivo) { progreso ->
                val estado = _uiState.value
                if (estado is GrabacionUiState.Enviando) _uiState.value = estado.copy(progreso = progreso)
            }
            _uiState.value = when (resultado) {
                is ResultadoEnvio.Exito -> {
                    liberarReproductor()
                    almacen.borrar(estudianteId(), nivelId)   // T-317: ya está en el servidor
                    cola().cancelar(estudianteId(), nivelId)   // por si estaba pendiente de antes
                    GrabacionUiState.Enviada(resultado.recibido.evidenciaId)
                }
                is ResultadoEnvio.Rechazado -> GrabacionUiState.ErrorEnvio(grabacion, resultado.mensaje, puedeReintentar = false)
                ResultadoEnvio.SinConexion -> {
                    ponerEnCola(grabacion, nivelId, lecturaId, origen, asignacionId)   // T-419
                    return@launch
                }
                ResultadoEnvio.SesionVencida -> GrabacionUiState.ErrorEnvio(grabacion, MENSAJE_SESION_VENCIDA, puedeReintentar = false)
            }
        }
    }

    private fun ponerEnCola(grabacion: Grabacion, nivelId: Int, lecturaId: Long, origen: String, asignacionId: Long?) {
        cola().programar(estudianteId(), nivelId, lecturaId, origen, asignacionId)
        _uiState.value = GrabacionUiState.EnCola(grabacion)
    }

    private fun alTerminarDeEscuchar() {
        avance?.cancel()
        _reproduccion.value = Reproduccion()
    }

    private fun liberarReproductor() {
        avance?.cancel()
        reproductor.liberar()
        _reproduccion.value = Reproduccion()
    }

    // Si el niño sale de la pantalla mientras graba, se apaga el micrófono y se borra la grabación a medias
    override fun onCleared() {
        liberarReproductor()   // T-410
        reloj?.cancel()
        if (grabadora.grabando) {
            grabadora.detener()
            almacen.descartar(estudianteId(), nivelActual)
        }
    }

    companion object {
        const val INTERVALO_MS = 100L
        // T-315/T-316: tiempo máximo de una lectura (decisión de T-327). La barra lo muestra y ahí se detiene sola
        const val DURACION_MAXIMA_MS = 300_000L   // 5 minutos: lecturas de hasta 450 palabras (6.º grado)
        // T-316: en los últimos 30 segundos se avisa cuánto queda
        const val AVISO_FINAL_MS = 30_000L
        const val MENSAJE_SIN_MICROFONO = "No pudimos usar el micrófono. Pide ayuda a tu profesor."
        const val MENSAJE_SIN_AUDIO = "No escuchamos nada. Intenta grabar otra vez."
        const val MENSAJE_NO_SE_ESCUCHA = "No pudimos reproducir tu grabación. Vuelve a grabar."
        const val MENSAJE_SIN_CONEXION = "No pudimos enviar tu lectura. Revisa el internet e intenta otra vez."
        const val MENSAJE_SESION_VENCIDA = "Tu sesión terminó. Pide ayuda a tu profesor para entrar otra vez."
    }
}
