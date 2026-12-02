package com.proyecto.movil.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Los textos de cada tarjeta de la pestaña Tareas
class TareaTest {

    private val base = Tarea(11, "Caminando por el campo", "oralidad", "fragmento", "2026-12-05", "pendiente",
        3, 1, null, null, null, null, null)

    @Test
    fun cadaEstadoTieneSuTexto() {
        assertEquals("Pendiente · falta grabar", base.textoEstado)
        assertEquals("Entregada", base.copy(estado = "entregada").textoEstado)
        assertEquals("Vencida", base.copy(estado = "vencida").textoEstado)
        assertEquals("Calificada · 18/20", base.copy(estado = "calificada", nota = 18).textoEstado)
    }

    // Una de escritura no se graba: dice cuántas preguntas le faltan
    @Test
    fun unaDeSoloPreguntasDiceCuantasFaltan() {
        val escritura = base.copy(tipoReto = "escritura")
        assertEquals("Pendiente · faltan 2 preguntas", escritura.textoEstado)
        assertEquals("Pendiente · falta 1 pregunta", escritura.copy(preguntasRespondidas = 2).textoEstado)
        assertEquals("Pendiente", escritura.copy(preguntasTotal = 0, preguntasRespondidas = 0).textoEstado)
        assertEquals(0, escritura.copy(preguntasRespondidas = 5).preguntasFaltan)
    }

    // Una de lectura pendiente necesita la grabación aunque ya respondió todo
    @Test
    fun unaDeLecturaPendienteFaltaGrabarAunqueRespondioTodo() {
        assertEquals("Pendiente · falta grabar", base.copy(tipoReto = "lectura", preguntasRespondidas = 3).textoEstado)
        assertEquals("Entregada", base.copy(tipoReto = "escritura", estado = "entregada", preguntasRespondidas = 3).textoEstado)
    }

    @Test
    fun fechaTipoYPreguntas() {
        assertEquals("Hasta el 5 dic", base.textoFecha)
        assertNull(base.copy(fechaLimite = null).textoFecha)
        assertEquals("Oralidad", base.textoTipo)
        assertEquals("Respondiste 1 de 3 preguntas", base.textoPreguntas)
        assertEquals("Respondiste 0 de 1 pregunta", base.copy(preguntasTotal = 1, preguntasRespondidas = 0).textoPreguntas)
        assertNull(base.copy(preguntasTotal = 0).textoPreguntas)
    }

    @Test
    fun soloLasPendientesSeAbrenParaLeer() {
        assertTrue(base.esPendiente)
        assertFalse(base.copy(estado = "vencida").esPendiente)
        assertTrue(base.copy(tipoReto = "escritura").esDeEscritura)
    }
}
