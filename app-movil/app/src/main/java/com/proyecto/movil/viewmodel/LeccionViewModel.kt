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

// Lo que muestra la lección. seleccion: posiciones de las opciones que tocó, en orden
data class LeccionUiState(
    val cargando: Boolean = true,
    val ejercicios: List<Ejercicio> = emptyList(),
    val indice: Int = 0,
    val seleccion: List<Int> = emptyList(),
    val estado: EstadoRespuesta = EstadoRespuesta.RESPONDIENDO,
    val combo: Int = 0,
    val aciertos: Int = 0,
    val terminado: Boolean = false
) {
    val actual: Ejercicio? get() = ejercicios.getOrNull(indice)

    val progreso: Float
        get() = if (ejercicios.isEmpty()) 0f
        else (indice + if (estado == EstadoRespuesta.RESPONDIENDO) 0 else 1).toFloat() / ejercicios.size

    // En los de fichas hay que usar todas; en los demás basta con elegir una
    val puedeComprobar: Boolean
        get() {
            val e = actual ?: return false
            if (estado != EstadoRespuesta.RESPONDIENDO) return false
            return if (e.esDeSecuencia) seleccion.size == e.opciones.orEmpty().size else seleccion.isNotEmpty()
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
                Ejercicio.ORDENA_ORACION -> elegidas.joinToString(" ")
                else -> elegidas.firstOrNull().orEmpty()
            }
        }
}

class LeccionViewModel(
    private val repository: IEjercicioRepository = EjercicioRepository(),
    private val pronunciador: IPronunciador? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(LeccionUiState())
    val uiState: StateFlow<LeccionUiState> = _uiState

    private var cargado: Pair<Int, String>? = null

    // momento: "antes" o "despues". Si falla o no hay ejercicios, la lección termina sola (se sigue con el reto)
    fun cargar(nivelId: Int, momento: String) {
        if (cargado == nivelId to momento) return   // al girar la tablet no se vuelve a pedir
        cargado = nivelId to momento
        _uiState.value = LeccionUiState()
        viewModelScope.launch {
            val r = repository.obtenerEjercicios(nivelId, usarGuardados = momento == Ejercicio.DESPUES)
            val todos = (r as? ResultadoEjercicios.Exito)?.datos?.ejercicios.orEmpty()
            val delMomento = todos.filter { it.momento == momento && it.esValido }.sortedBy { it.orden }
            val ejercicios = if (momento == Ejercicio.ANTES) delMomento + listOfNotNull(armarEscuchaElige(delMomento)) else delMomento
            _uiState.value = LeccionUiState(cargando = false, ejercicios = ejercicios, terminado = ejercicios.isEmpty())
        }
    }

    fun elegir(posicion: Int) {
        val s = _uiState.value
        val e = s.actual ?: return
        if (s.estado != EstadoRespuesta.RESPONDIENDO || posicion !in e.opciones.orEmpty().indices) return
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
        _uiState.value = s.copy(
            indice = siguiente,
            seleccion = emptyList(),
            estado = EstadoRespuesta.RESPONDIENDO,
            terminado = siguiente >= s.ejercicios.size
        )
    }

    // Saltar la lección entera: se sigue con la lectura (no cambia las estrellas)
    fun saltar() {
        _uiState.value = _uiState.value.copy(terminado = true)
    }

    // El koala dice la palabra de "escucha y elige"
    fun escuchar() {
        val e = _uiState.value.actual ?: return
        if (e.tipo == Ejercicio.ESCUCHA_ELIGE) e.respuesta?.let { (pronunciador ?: pronunciadorApp())?.decir(it) }
    }

    private fun pronunciadorApp(): IPronunciador? = try {
        Dependencias.pronunciador
    } catch (e: UninitializedPropertyAccessException) {
        null
    }

    companion object {
        private fun normalizar(texto: String) = texto.trim().lowercase().replace(Regex("\\s+"), " ")

        // "Escucha y elige": la palabra de "forma la palabra" y otras del mismo texto, en un orden fijo
        fun armarEscuchaElige(antes: List<Ejercicio>): Ejercicio? {
            val palabra = antes.firstOrNull { it.tipo == Ejercicio.FORMA_PALABRA }?.respuesta?.lowercase() ?: return null
            val otras = antes
                .filter { it.tipo == Ejercicio.COMPLETA || it.tipo == Ejercicio.ORDENA_ORACION }
                .flatMap { it.opciones.orEmpty() }
                .map { it.lowercase() }
                .filter { it.length >= 3 && it != palabra && it.all(Char::isLetter) }
                .distinct()
                .take(3)
            if (otras.size < 2) return null
            val opciones = (otras + palabra).shuffled(Random(palabra.hashCode()))
            return Ejercicio(antes.size + 1, Ejercicio.ANTES, Ejercicio.ESCUCHA_ELIGE,
                "Escucha y elige la palabra", opciones, palabra)
        }
    }
}
