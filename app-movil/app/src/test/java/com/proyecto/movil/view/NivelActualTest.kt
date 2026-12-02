package com.proyecto.movil.view

import com.proyecto.movil.model.NivelMapa
import com.proyecto.movil.view.componentes.nivelActual
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// El nivel donde toca jugar: el primero disponible (por orden) que no está completado
class NivelActualTest {

    private fun nivel(orden: Int, estado: String) = NivelMapa(orden, orden, "Nivel $orden", "lectura", null, estado)

    @Test
    fun esElPrimerDisponibleSinCompletar() {
        val niveles = listOf(nivel(3, "bloqueado"), nivel(2, "desbloqueado"), nivel(1, "completado"))
        assertEquals(2, nivelActual(niveles)?.orden)
    }

    @Test
    fun conVariosDisponiblesGanaElDeMenorOrden() {
        val niveles = listOf(nivel(4, "desbloqueado"), nivel(3, "desbloqueado"), nivel(1, "completado"))
        assertEquals(3, nivelActual(niveles)?.orden)
    }

    @Test
    fun siTerminoTodoNoHayActual() {
        assertNull(nivelActual(listOf(nivel(1, "completado"), nivel(2, "completado"))))
    }
}
