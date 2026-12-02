package com.proyecto.movil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.movil.model.ImagenFragmento
import com.proyecto.movil.model.repository.IImagenesRepository
import com.proyecto.movil.model.repository.ImagenesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Imágenes del fragmento asignado. Aparte de la lectura: si fallan, la lectura sigue igual
class ImagenesViewModel(
    private val repository: IImagenesRepository = ImagenesRepository()
) : ViewModel() {

    private val _imagenes = MutableStateFlow<List<ImagenFragmento>>(emptyList())
    val imagenes: StateFlow<List<ImagenFragmento>> = _imagenes

    private var pedida: Long? = null

    // asignacionId null: no es una tarea con fragmento, no hay imágenes
    fun cargar(asignacionId: Long?) {
        if (asignacionId == null) {
            pedida = null
            _imagenes.value = emptyList()
            return
        }
        if (pedida == asignacionId) return    // al girar la tablet no se vuelve a pedir
        pedida = asignacionId
        viewModelScope.launch { _imagenes.value = repository.imagenes(asignacionId) }
    }
}
