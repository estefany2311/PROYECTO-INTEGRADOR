package com.proyecto.movil.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.movil.model.Racha
import com.proyecto.movil.model.repository.IRachaRepository
import com.proyecto.movil.model.repository.RachaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Racha de la barra de arriba y de Logros. null = todavía no se sabe (no se muestra).
// Si falla la red se queda la última que llegó
class RachaViewModel(
    private val repository: IRachaRepository = RachaRepository()
) : ViewModel() {

    private val _racha = MutableStateFlow<Racha?>(null)
    val racha: StateFlow<Racha?> = _racha

    fun cargar() {
        viewModelScope.launch {
            repository.racha().onSuccess { _racha.value = it }
        }
    }
}
