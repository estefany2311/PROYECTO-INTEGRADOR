package com.proyecto.movil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.movil.Dependencias
import com.proyecto.movil.model.Premios
import com.proyecto.movil.model.ResultadoCompra
import com.proyecto.movil.model.local.IAlmacenCelebraciones
import com.proyecto.movil.model.local.YaCelebrado
import com.proyecto.movil.model.repository.IPremiosRepository
import com.proyecto.movil.model.repository.PremiosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class TipoCelebracion { INSIGNIA, RACHA, DESAFIOS }

// Lo que dice la pantalla de celebración
data class Celebracion(val tipo: TipoCelebracion, val titulo: String, val detalle: String)

// Fase 4: hojitas, desafíos, cofre, insignias y protector; y la celebración al volver al mapa
class PremiosViewModel(
    private val repository: IPremiosRepository = PremiosRepository(),
    private val almacen: IAlmacenCelebraciones? = null,
    private val estudianteId: () -> Long? = { sesionActual() },
    private val hoy: () -> String = { hoyEnPeru() }
) : ViewModel() {

    private val _premios = MutableStateFlow<Premios?>(null)
    val premios: StateFlow<Premios?> = _premios

    private val _celebracion = MutableStateFlow<Celebracion?>(null)
    val celebracion: StateFlow<Celebracion?> = _celebracion

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    // Hojitas que acaba de dar el cofre (para la animación); null si no se abrió ahora
    private val _cofreGanado = MutableStateFlow<Int?>(null)
    val cofreGanado: StateFlow<Int?> = _cofreGanado

    private var enviando = false

    // celebrar = true al volver al mapa: compara con lo último que celebró y muestra la celebración
    fun cargar(celebrar: Boolean = false) {
        viewModelScope.launch {
            val p = repository.premios() ?: return@launch   // sin internet: queda lo que había
            _premios.value = p
            if (celebrar) revisarCelebracion(p)
        }
    }

    private fun revisarCelebracion(p: Premios) {
        val id = estudianteId() ?: return
        val guardado = (almacen ?: almacenApp())
        val (celebracion, visto) = celebracionPara(p, guardado?.leer(id), hoy())
        guardado?.guardar(id, visto)
        if (celebracion != null) _celebracion.value = celebracion
    }

    fun cerrarCelebracion() {
        _celebracion.value = null
    }

    fun abrirCofre() = comprar { repository.abrirCofre() }

    fun comprarProtector() = comprar { repository.comprarProtector() }

    private fun comprar(accion: suspend () -> ResultadoCompra) {
        if (enviando) return   // dos toques seguidos no compran dos veces
        enviando = true
        viewModelScope.launch {
            when (val r = accion()) {
                is ResultadoCompra.Exito -> {
                    if (r.compra.hojasGanadas > 0) _cofreGanado.value = r.compra.hojasGanadas
                    repository.premios()?.let { _premios.value = it }
                }
                is ResultadoCompra.Rechazo -> _mensaje.value = r.mensaje
                ResultadoCompra.SinConexion -> _mensaje.value = MENSAJE_SIN_CONEXION
            }
            enviando = false
        }
    }

    fun cerrarMensaje() {
        _mensaje.value = null
    }

    fun animacionCofreVista() {
        _cofreGanado.value = null
    }

    companion object {
        const val MENSAJE_SIN_CONEXION = "No hay internet. Intenta de nuevo en un momento."

        // Qué celebrar (una cosa a la vez): una insignia nueva, la racha que subió o los desafíos completos.
        // La primera vez solo guarda lo que hay, sin celebrar
        fun celebracionPara(p: Premios, visto: YaCelebrado?, hoy: String): Pair<Celebracion?, YaCelebrado> {
            val ganadas = p.insignias.orEmpty().filter { it.ganada }
            val nuevoVisto = YaCelebrado(
                racha = p.racha,
                insignias = ganadas.map { it.clave }.toSet(),
                desafiosDel = if (p.desafiosCompletos) hoy else visto?.desafiosDel
            )
            if (visto == null) return null to nuevoVisto
            val insignia = ganadas.firstOrNull { it.clave !in visto.insignias }
            val celebracion = when {
                insignia != null -> Celebracion(
                    TipoCelebracion.INSIGNIA, "¡Ganaste una insignia: ${insignia.titulo}!",
                    "Te regalamos ${insignia.hojas} hojitas de eucalipto."
                )
                p.racha > visto.racha && p.practicoHoy -> Celebracion(
                    TipoCelebracion.RACHA, "¡Tu racha subió a ${p.racha} " + (if (p.racha == 1) "día" else "días") + "!",
                    "Sigue practicando cada día."
                )
                p.desafiosCompletos && visto.desafiosDel != hoy -> Celebracion(
                    TipoCelebracion.DESAFIOS, "¡Completaste los desafíos de hoy!",
                    "Abre tu cofre en Logros."
                )
                else -> null
            }
            return celebracion to nuevoVisto
        }

        fun hoyEnPeru(): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            .apply { timeZone = TimeZone.getTimeZone("America/Lima") }
            .format(Date())

        private fun sesionActual(): Long? = try {
            Dependencias.almacenSesion.leer()?.estudianteId
        } catch (e: UninitializedPropertyAccessException) {
            null
        }

        private fun almacenApp(): IAlmacenCelebraciones? = try {
            Dependencias.almacenCelebraciones
        } catch (e: UninitializedPropertyAccessException) {
            null
        }
    }
}
