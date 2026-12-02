package com.proyecto.movil.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Plazo de la tarea del docente en forma corta para la etiqueta "Tarea de tu profesor"
class FechaLimiteTest {

    private val lectura = LecturaNivel(1, 3, "El cóndor", "Había una vez un cóndor.", 2, "basica", true)

    @Test
    fun laFechaDelBackendSeMuestraCorta() {
        assertEquals("5 dic", lectura.copy(fechaLimite = "2026-12-05").fechaLimiteCorta)
        assertEquals("30 nov", lectura.copy(fechaLimite = "2026-11-30").fechaLimiteCorta)
        assertEquals("1 ene", LecturaNivel.fechaCorta("2027-01-01"))
    }

    @Test
    fun sinFechaOConUnaFechaRaraNoSeMuestraPlazo() {
        assertNull(lectura.fechaLimiteCorta)
        assertNull(LecturaNivel.fechaCorta("mañana"))
        assertNull(LecturaNivel.fechaCorta("2026-13-05"))
    }
}
