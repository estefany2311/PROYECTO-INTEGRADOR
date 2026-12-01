package com.proyecto.movil.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.proyecto.movil.model.PreguntaTarea
import com.proyecto.movil.model.ResumenPreguntas
import com.proyecto.movil.model.TareaPreguntas
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.viewmodel.PreguntasUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

// Pantalla de preguntas de los fragmentos y el aviso en el resultado de la lectura
class PreguntasPantallaTest {

    @get:Rule
    val regla = createComposeRule()

    private val escrita = PreguntaTarea(1, 1, "¿Qué encontró la profesora?", "texto", null, false, null)
    private val conVoz = PreguntaTarea(2, 2, "¿Cómo la ayudarías?", "audio", null, false, null)
    private val tarea = TareaPreguntas(8L, "Regresando a clases", "Ana", "2026-12-05", true, "", listOf(escrita, conVoz), null, null)

    private fun mostrar(estado: PreguntasUiState, acciones: AccionesPreguntas = AccionesPreguntas()) =
        regla.setContent { AppMovilTheme { ContenidoPreguntas(estado, acciones) } }

    @Test
    fun muestraLasPreguntasNumeradasYCuantasFaltan() {
        mostrar(PreguntasUiState.Lista(tarea))

        regla.onNodeWithText("¿Qué encontró la profesora?").assertIsDisplayed()
        regla.onNodeWithTag("faltan_preguntas").assertTextContains("Te faltan 2 preguntas", substring = true)
        regla.onNodeWithTag("grabar_2").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun escribirYEnviarUnaRespuesta() {
        var escrito = ""
        var enviada = 0L
        mostrar(
            PreguntasUiState.Lista(tarea, borradores = mapOf(1L to "Un cuaderno")),
            AccionesPreguntas(onEscribir = { _, t -> escrito = t }, onEnviarTexto = { enviada = it })
        )

        regla.onNodeWithTag("respuesta_1").performTextInput("!")
        regla.onNodeWithTag("enviar_1").assertIsEnabled().performClick()

        assertEquals(1L, enviada)
        assertEquals(true, escrito.contains("!"))
    }

    @Test
    fun conLaTareaCerradaMuestraElMotivoYNoDejaEnviar() {
        mostrar(PreguntasUiState.Lista(tarea.copy(abierta = false, motivoCierre = "Se terminó el plazo de esta tarea")))

        regla.onNodeWithTag("tarea_cerrada").assertTextContains("Se terminó el plazo", substring = true)
        regla.onNodeWithTag("enviar_1").assertDoesNotExist()
        regla.onNodeWithTag("grabar_2").assertDoesNotExist()
    }

    @Test
    fun conNotaMuestraLaNotaYElComentario() {
        mostrar(PreguntasUiState.Lista(tarea.copy(nota = 18, comentario = "¡Muy buenas respuestas!")))

        regla.onNodeWithText("Tu nota: 18/20").assertIsDisplayed()
        regla.onNodeWithText("¡Muy buenas respuestas!").assertIsDisplayed()
    }

    @Test
    fun conUnAudioGrabadoSePuedeEscucharYEnviar() {
        mostrar(PreguntasUiState.Lista(tarea, grabadas = setOf(2L)))

        regla.onNodeWithTag("escuchar_2").performScrollTo().assertIsDisplayed()
        regla.onNodeWithTag("enviar_2").performScrollTo().assertIsEnabled()
    }

    @Test
    fun mientrasGrabaMuestraElTiempoYNoDejaVolver() {
        mostrar(PreguntasUiState.Lista(tarea, grabando = 2L, duracionMs = 12_000))

        regla.onNodeWithTag("grabando_2").performScrollTo().assertTextContains("0:12", substring = true)
        regla.onNodeWithTag("boton_volver_preguntas").assertIsNotEnabled()
    }

    @Test
    fun elResultadoAvisaQueFaltanPreguntas() {
        var abrio = false
        regla.setContent {
            AppMovilTheme {
                ContenidoEspera(
                    com.proyecto.movil.viewmodel.EsperaUiState.Resultado(RESULTADO), null, {}, {}, {},
                    resumenPreguntas = ResumenPreguntas(3, 1, true), onResponderPreguntas = { abrio = true }
                )
            }
        }

        regla.onNodeWithText("Te faltan 2 preguntas de tu profesor").performScrollTo().assertIsDisplayed()
        regla.onNodeWithTag("boton_responder_preguntas").performScrollTo().performClick()
        assertEquals(true, abrio)
    }
}

private val RESULTADO = com.proyecto.movil.model.ResultadoEvaluacion(
    50L, 1, "listo", "Regresando a clases", 100, 28, 28, 3, 10, null, null, 8L
)
