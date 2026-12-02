package com.proyecto.movil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.movil.Dependencias
import com.proyecto.movil.model.Ejercicio
import com.proyecto.movil.model.ResultadoEjercicios
import com.proyecto.movil.model.audio.IPronunciador
import com.proyecto.movil.model.repository.EjercicioRepository
import com.proyecto.movil.model.repository.IEjercicioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class EstadoRespuesta { RESPONDIENDO, CORRECTO, INCORRECTO }

// "Selecciona los pares": el orden de cada columna (posiciones en la lista de pares), lo ya unido,
// lo elegido de cada lado y el último intento fallido (parpadea en rojo)
data class EstadoPares(
    val izquierda: List<Int> = emptyList(),
    val derecha: List<Int> = emptyList(),
    val hechos: Set<Int> = emptySet(),
    val elegidaIzquierda: Int? = null,
    val elegidaDerecha: Int? = null,
    val fallo: Pair<Int, Int>? = null
)

// Lo que muestra la lección. seleccion: posiciones de las opciones que tocó, en orden
data class LeccionUiState(
    val cargando: Boolean = true,
    val ejercicios: List<Ejercicio> = emptyList(),
    val indice: Int = 0,
    val seleccion: List<Int> = emptyList(),
    val estado: EstadoRespuesta = EstadoRespuesta.RESPONDIENDO,
    val combo: Int = 0,
    val aciertos: Int = 0,
    val terminado: Boolean = false,
    val pares: EstadoPares = EstadoPares(),
    // true si terminó con "Saltar" (en una práctica no se guarda resultado)
    val saltada: Boolean = false
) {
    val actual: Ejercicio? get() = ejercicios.getOrNull(indice)

    val progreso: Float
        get() = if (ejercicios.isEmpty()) 0f
        else (indice + if (estado == EstadoRespuesta.RESPONDIENDO) 0 else 1).toFloat() / ejercicios.size

    // En "forma la palabra" y "ordena" hay que usar todas las fichas; en "arma" y "dictado" sobran
    // distractores; en pares no hay COMPROBAR (se corrige al unir); en los demás basta con elegir una
    val puedeComprobar: Boolean
        get() {
            val e = actual ?: return false
            if (estado != EstadoRespuesta.RESPONDIENDO) return false
            return when {
                e.tipo == Ejercicio.PARES -> false
                e.tieneDistractores -> seleccion.isNotEmpty()
                e.esDeSecuencia -> seleccion.size == e.opciones.orEmpty().size
                else -> seleccion.isNotEmpty()
            }
        }

    // COMBO desde 3 aciertos seguidos
    val mostrarCombo: Boolean get() = combo >= 3

    // Lo que armó o eligió el niño, para comparar con la respuesta
    val respuestaDada: String
        get() {
            val e = actual ?: return ""
            val elegidas = seleccion.mapNotNull { e.opciones?.getOrNull(it) }
            return when (e.tipo) {
                Ejercicio.FORMA_PALABRA -> elegidas.joinToString("")
                Ejercicio.ORDENA_ORACION, Ejercicio.ARMA_ORACION, Ejercicio.DICTADO -> elegidas.joinToString(" ")
                else -> elegidas.firstOrNull().orEmpty()
            }
        }

    // "La respuesta era: ...": en pares no hace falta (se corrige al unir)
    val respuestaCorrecta: String get() = actual?.respuesta.orEmpty()
}

class LeccionViewModel(
    private val repository: IEjercicioRepository = EjercicioRepository(),
    private val pronunciador: IPronunciador? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(LeccionUiState())
    val uiState: StateFlow<LeccionUiState> = _uiState

    private var cargado: Pair<Int, String>? = null

    // momento: "antes" o "despues". Si falla o no hay ejercicios, la lección termina sola (se sigue con el reto).
    // Los ejercicios ya vienen mezclados del backend según el ciclo del alumno
    fun cargar(nivelId: Int, momento: String) {
        if (cargado == nivelId to momento) return   // al girar la tablet no se vuelve a pedir
        cargado = nivelId to momento
        _uiState.value = LeccionUiState()
        viewModelScope.launch {
            val r = repository.obtenerEjercicios(nivelId, usarGuardados = momento == Ejercicio.DESPUES)
            val todos = (r as? ResultadoEjercicios.Exito)?.datos?.ejercicios.orEmpty()
            val ejercicios = todos.filter { it.momento == momento && it.esValido }.sortedBy { it.orden }
            _uiState.value = prepararPares(
                LeccionUiState(cargando = false, ejercicios = ejercicios, terminado = ejercicios.isEmpty())
            )
        }
    }

    // Fase 3: lección de práctica de una unidad. Todos sus ejercicios son "antes"
    fun cargarLeccion(leccionId: Long) {
        if (cargado == leccionId.toInt() to "leccion") return
        cargado = leccionId.toInt() to "leccion"
        _uiState.value = LeccionUiState()
        viewModelScope.launch {
            val r = repository.obtenerEjerciciosDeLeccion(leccionId)
            val ejercicios = (r as? ResultadoEjercicios.Exito)?.datos?.ejercicios.orEmpty()
                .filter { it.esValido }.sortedBy { it.orden }
            _uiState.value = prepararPares(
                LeccionUiState(cargando = false, ejercicios = ejercicios, terminado = ejercicios.isEmpty())
            )
        }
    }

    fun elegir(posicion: Int) {
        val s = _uiState.value
        val e = s.actual ?: return
        if (s.estado != EstadoRespuesta.RESPONDIENDO || posicion !in e.opciones.orEmpty().indices || e.tipo == Ejercicio.PARES) return
        _uiState.value = if (e.esDeSecuencia) {
            if (posicion in s.seleccion) s else s.copy(seleccion = s.seleccion + posicion)
        } else {
            s.copy(seleccion = listOf(posicion))
        }
    }

    // En los de fichas: tocar una de arriba la devuelve abajo
    fun quitar(lugar: Int) {
        val s = _uiState.value
        if (s.estado != EstadoRespuesta.RESPONDIENDO || lugar !in s.seleccion.indices) return
        _uiState.value = s.copy(seleccion = s.seleccion.filterIndexed { i, _ -> i != lugar })
    }

    // ---- Selecciona los pares ----

    fun elegirIzquierda(par: Int) = elegirPar(izquierda = par)

    fun elegirDerecha(par: Int) = elegirPar(derecha = par)

    private fun elegirPar(izquierda: Int? = null, derecha: Int? = null) {
        val s = _uiState.value
        val ejercicio = s.actual ?: return
        if (ejercicio.tipo != Ejercicio.PARES || s.estado != EstadoRespuesta.RESPONDIENDO) return
        val p = s.pares
        if ((izquierda ?: derecha) in p.hechos) return
        val izq = izquierda ?: p.elegidaIzquierda
        val der = derecha ?: p.elegidaDerecha
        if (izq == null || der == null) {
            _uiState.value = s.copy(pares = p.copy(elegidaIzquierda = izq, elegidaDerecha = der, fallo = null))
            return
        }
        if (izq == der) {
            // Forman pareja: quedan en verde y se apagan. Al unir todas, el ejercicio está bien
            val hechos = p.hechos + izq
            val listo = hechos.size == ejercicio.pares.size
            _uiState.value = s.copy(
                pares = p.copy(hechos = hechos, elegidaIzquierda = null, elegidaDerecha = null, fallo = null),
                estado = if (listo) EstadoRespuesta.CORRECTO else s.estado,
                combo = if (listo) s.combo + 1 else s.combo,
                aciertos = if (listo) s.aciertos + 1 else s.aciertos
            )
        } else {
            // No forman pareja: parpadean en rojo y se sueltan
            _uiState.value = s.copy(pares = p.copy(elegidaIzquierda = null, elegidaDerecha = null, fallo = izq to der))
        }
    }

    fun limpiarFallo() {
        val s = _uiState.value
        if (s.pares.fallo != null) _uiState.value = s.copy(pares = s.pares.copy(fallo = null))
    }

    fun comprobar() {
        val s = _uiState.value
        if (!s.puedeComprobar) return
        val correcto = normalizar(s.respuestaDada) == normalizar(s.actual?.respuesta.orEmpty())
        _uiState.value = s.copy(
            estado = if (correcto) EstadoRespuesta.CORRECTO else EstadoRespuesta.INCORRECTO,
            combo = if (correcto) s.combo + 1 else 0,
            aciertos = s.aciertos + if (correcto) 1 else 0
        )
    }

    fun continuar() {
        val s = _uiState.value
        if (s.estado == EstadoRespuesta.RESPONDIENDO) return
        val siguiente = s.indice + 1
        _uiState.value = prepararPares(s.copy(
            indice = siguiente,
            seleccion = emptyList(),
            estado = EstadoRespuesta.RESPONDIENDO,
            terminado = siguiente >= s.ejercicios.size
        ))
    }

    // Saltar la lección entera: se sigue con la lectura (no cambia las estrellas)
    fun saltar() {
        _uiState.value = _uiState.value.copy(terminado = true, saltada = true)
    }

    // El koala dice la palabra (escucha y elige) o la oración (dictado); lento = velocidad 0,6
    fun escuchar(lento: Boolean = false) {
        val e = _uiState.value.actual ?: return
        val texto = when (e.tipo) {
            Ejercicio.ESCUCHA_ELIGE -> e.respuesta
            Ejercicio.DICTADO -> e.enunciado ?: e.respuesta
            else -> null
        } ?: return
        (pronunciador ?: pronunciadorApp())?.decir(texto, lento)
    }

    // "No puedo escuchar ahora": el dictado se cambia por "ordena la oración" con las mismas palabras, sin audio
    fun noPuedoEscuchar() {
        val s = _uiState.value
        val e = s.actual ?: return
        if (e.tipo != Ejercicio.DICTADO || s.estado != EstadoRespuesta.RESPONDIENDO) return
        val palabras = e.respuesta.orEmpty().split(" ").filter { it.isNotBlank() }
        val desordenadas = palabras.shuffled(Random(e.respuesta.hashCode())).let {
            if (it == palabras && it.size > 1) it.drop(1) + it.first() else it
        }
        val sinAudio = Ejercicio(e.orden, e.momento, Ejercicio.ORDENA_ORACION, "Ordena la oración", desordenadas, e.respuesta)
        _uiState.value = s.copy(
            ejercicios = s.ejercicios.toMutableList().also { it[s.indice] = sinAudio },
            seleccion = emptyList()
        )
    }

    private fun pronunciadorApp(): IPronunciador? = try {
        Dependencias.pronunciador
    } catch (e: UninitializedPropertyAccessException) {
        null
    }

    companion object {
        private fun normalizar(texto: String) = texto.trim().lowercase().replace(Regex("\\s+"), " ")

        // Al entrar a un ejercicio de pares se desordenan las dos columnas (siempre igual para el mismo ejercicio)
        private fun prepararPares(s: LeccionUiState): LeccionUiState {
            val e = s.actual
            if (e?.tipo != Ejercicio.PARES) return s.copy(pares = EstadoPares())
            val indices = e.pares.indices.toList()
            val semilla = (e.enunciado + e.opciones).hashCode()
            return s.copy(pares = EstadoPares(
                izquierda = indices.shuffled(Random(semilla)),
                derecha = indices.shuffled(Random(semilla + 1))
            ))
        }
    }
}
