package com.proyecto.movil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.movil.model.ResultadoTareas
import com.proyecto.movil.model.Tarea
import com.proyecto.movil.model.repository.ITareasRepository
import com.proyecto.movil.model.repository.TareasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class TareasUiState {
    object Cargando : TareasUiState()
    data class Lista(val tareas: List<Tarea>) : TareasUiState()
    data class Error(val mensaje: String, val puedeReintentar: Boolean) : TareasUiState()
}

// Pestaña Tareas: la lista y cuántas faltan (para el puntito rojo del menú)
class TareasViewModel(
    private val repository: ITareasRepository = TareasRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<TareasUiState>(TareasUiState.Cargando)
    val uiState: StateFlow<TareasUiState> = _uiState

    private val _pendientes = MutableStateFlow(0)
    val pendientes: StateFlow<Int> = _pendientes

    fun cargar() {
        // Si ya hay lista se deja a la vista mientras se actualiza (al volver de una tarea)
        if (_uiState.value !is TareasUiState.Lista) _uiState.value = TareasUiState.Cargando
        viewModelScope.launch {
            when (val r = repository.tareas()) {
                is ResultadoTareas.Exito -> {
                    _uiState.value = TareasUiState.Lista(r.tareas)
                    _pendientes.value = r.tareas.count { it.esPendiente }
                }
                ResultadoTareas.SesionVencida ->
                    _uiState.value = TareasUiState.Error(MENSAJE_SESION_VENCIDA, puedeReintentar = false)
                // Sin internet se conserva la lista que ya se tenía
                ResultadoTareas.SinConexion ->
                    if (_uiState.value !is TareasUiState.Lista) {
                        _uiState.value = TareasUiState.Error(MENSAJE_SIN_CONEXION, puedeReintentar = true)
                    }
            }
        }
    }

    fun urlMiniatura(tarea: Tarea): String? = repository.urlMiniatura(tarea)

    companion object {
        const val MENSAJE_SIN_CONEXION = "No pudimos traer tus tareas. Revisa el internet e intenta de nuevo."
        const val MENSAJE_SESION_VENCIDA = "Tu sesión terminó. Pide ayuda para volver a entrar."
    }
}
