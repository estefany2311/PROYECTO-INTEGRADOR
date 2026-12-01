package com.proyecto.movil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.movil.model.Habilidad
import com.proyecto.movil.model.ResultadoLeccion
import com.proyecto.movil.model.Unidad
import com.proyecto.movil.model.repository.IUnidadesRepository
import com.proyecto.movil.model.repository.UnidadesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Fase 3: las unidades de práctica del mapa y "Mis habilidades". Si fallan, el mapa sigue con sus niveles
class UnidadesViewModel(
    private val repository: IUnidadesRepository = UnidadesRepository()
) : ViewModel() {

    private val _unidades = MutableStateFlow<List<Unidad>>(emptyList())
    val unidades: StateFlow<List<Unidad>> = _unidades

    private val _habilidades = MutableStateFlow<List<Habilidad>>(emptyList())
    val habilidades: StateFlow<List<Habilidad>> = _habilidades

    // Sin internet se conservan las que ya se tenían
    fun cargar() {
        viewModelScope.launch { repository.unidades()?.let { _unidades.value = it } }
    }

    fun cargarHabilidades() {
        viewModelScope.launch { repository.habilidades()?.let { _habilidades.value = it } }
    }

    companion object {
        const val MENSAJE_LECCION_BLOQUEADA = "¡Todavía no! Termina la lección anterior para abrir esta."
    }
}

sealed class ResultadoPracticaUiState {
    object Esperando : ResultadoPracticaUiState()
    object Enviando : ResultadoPracticaUiState()
    data class Listo(val resultado: ResultadoLeccion) : ResultadoPracticaUiState()
    // No se pudo guardar: muestra los aciertos y deja reintentar
    data class Error(val aciertos: Int, val total: Int) : ResultadoPracticaUiState()
}

// Al terminar una práctica se envían los aciertos; el backend calcula las estrellas y abre la siguiente
class ResultadoPracticaViewModel(
    private val repository: IUnidadesRepository = UnidadesRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow<ResultadoPracticaUiState>(ResultadoPracticaUiState.Esperando)
    val estado: StateFlow<ResultadoPracticaUiState> = _estado

    fun enviar(leccionId: Long, aciertos: Int, total: Int) {
        if (_estado.value is ResultadoPracticaUiState.Enviando || _estado.value is ResultadoPracticaUiState.Listo) return
        _estado.value = ResultadoPracticaUiState.Enviando
        viewModelScope.launch {
            _estado.value = repository.enviarResultado(leccionId, aciertos)
                ?.let { ResultadoPracticaUiState.Listo(it) }
                ?: ResultadoPracticaUiState.Error(aciertos, total)
        }
    }
}
