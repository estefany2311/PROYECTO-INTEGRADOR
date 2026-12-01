package com.proyecto.movil.model

import com.google.gson.Gson
import com.proyecto.movil.model.repository.PreguntasRepository
import org.junit.Assert.*
import org.junit.Test

class TareaPreguntasTest {

    private fun pregunta(id: Long, orden: Int, texto: String? = null, audio: Boolean = false, enviada: String? = null) =
        PreguntaTarea(id, orden, "¿Pregunta $orden?", if (audio) "audio" else "texto", texto, audio, enviada)

    @Test
    fun cuentaLasRespondidasYLasQueFaltan() {
        val tarea = TareaPreguntas(8L, "T", "Ana", null, true, "", listOf(
            pregunta(1, 1, texto = "Un cuaderno", enviada = "2026-11-30T10:00:00"),
            pregunta(2, 2, audio = true, enviada = "2026-11-30T10:05:00"),
            pregunta(3, 3)
        ), null, null)

        assertEquals(ResumenPreguntas(3, 2, true), tarea.resumen())
        assertEquals(1, tarea.resumen().faltan)
    }

    @Test
    fun lasPreguntasSeOrdenanPorSuNumero() {
        val tarea = TareaPreguntas(8L, "T", "Ana", null, true, "", listOf(pregunta(2, 2), pregunta(1, 1)), null, null)
        assertEquals(listOf(1L, 2L), tarea.lista.map { it.preguntaId })
    }

    @Test
    fun sinPreguntasLaListaQuedaVacia() {
        val json = """{"asignacionId":8,"titulo":"T","alumno":"Ana","fechaLimite":null,"abierta":true,"motivoCierre":"","preguntas":null,"nota":null,"comentario":null}"""
        val tarea = Gson().fromJson(json, TareaPreguntas::class.java)
        assertTrue(tarea.lista.isEmpty())
        assertEquals(0, tarea.resumen().total)
    }

    @Test
    fun elAvisoUsaSingularYPlural() {
        assertEquals("Te falta 1 pregunta de tu profesor", textoFaltan(1))
        assertEquals("Te faltan 3 preguntas de tu profesor", textoFaltan(3))
    }

    @Test
    fun leeElMensajeDeErrorDelBackendDocente() {
        assertEquals("Se terminó el plazo de esta tarea", PreguntasRepository.mensajeDe("""{"mensaje":"Se terminó el plazo de esta tarea"}"""))
        assertNull(PreguntasRepository.mensajeDe("no es json"))
        assertNull(PreguntasRepository.mensajeDe(null))
    }
}
