package com.proyecto.movil.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.proyecto.movil.model.Ejercicio
import com.proyecto.movil.model.EjerciciosNivel
import com.proyecto.movil.model.ResultadoEjercicios
import com.proyecto.movil.model.audio.IPronunciador
import com.proyecto.movil.model.repository.IEjercicioRepository
import com.proyecto.movil.viewmodel.LeccionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Lección interactiva: cada tipo de ejercicio, la franja verde o roja, combo y saltar
@RunWith(AndroidJUnit4::class)
class LeccionPantallaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class RepositorioFalso(private val ejercicios: List<Ejercicio>) : IEjercicioRepository {
        override suspend fun obtenerEjercicios(nivelId: Int, usarGuardados: Boolean) =
            ResultadoEjercicios.Exito(EjerciciosNivel(nivelId, "base", 5L, ejercicios))
    }

    private class PronunciadorFalso : IPronunciador {
        val dichas = mutableListOf<String>()
        override fun decir(palabra: String) { dichas += palabra }
    }

    private val pregunta = Ejercicio(1, "despues", "opcion_multiple", "¿Quién soy? Tengo lana suave.", listOf("el cóndor", "la llama", "el gato"), "la llama")
    private val pregunta2 = Ejercicio(2, "despues", "opcion_multiple", "¿Qué hace si lo molestan?", listOf("canta", "escupe"), "escupe")
    private val pregunta3 = Ejercicio(3, "despues", "opcion_multiple", "¿Dónde vive?", listOf("en los Andes", "en el mar"), "en los Andes")
    private val formaPalabra = Ejercicio(1, "antes", "forma_palabra", "Forma la palabra", listOf("ma", "lla"), "llama")
    private val completa = Ejercicio(2, "antes", "completa", "Lucho es ____ y tiene ojos verdes.", listOf("verde", "gris", "pelota"), "gris")
    private val ordena = Ejercicio(3, "antes", "ordena_oracion", "Ordena la oración", listOf("gato", "Tengo", "un"), "Tengo un gato")

    private var terminadas = 0
    private val voz = PronunciadorFalso()

    private fun mostrar(momento: String, vararg ejercicios: Ejercicio) {
        val vm = LeccionViewModel(RepositorioFalso(ejercicios.toList()), voz)
        composeRule.setContent {
            PantallaLeccion(nivelId = 1, momento = momento, onTerminar = { terminadas++ }, viewModel = vm)
        }
        composeRule.waitForIdle()
    }

    private fun tocar(tag: String) = composeRule.onNodeWithTag(tag).performClick()

    @Test
    fun opcionMultipleCorrectaMuestraLaFranjaVerdeYElKoalaFeliz() {
        mostrar("despues", pregunta)

        composeRule.onNodeWithText("Lee y responde").assertIsDisplayed()
        composeRule.onNodeWithText("¿Quién soy? Tengo lana suave.").assertIsDisplayed()
        composeRule.onNodeWithTag("boton_comprobar").assertIsNotEnabled()
        tocar("opcion_1")
        composeRule.onNodeWithTag("boton_comprobar").assertIsEnabled()
        tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
        composeRule.onNodeWithText("¡Correcto!").assertIsDisplayed()
        composeRule.onNodeWithTag("koala_feliz").assertExists()
        tocar("boton_continuar")
        composeRule.waitForIdle()
        assertEquals(1, terminadas)
    }

    @Test
    fun unErrorMuestraLaFranjaRojaConLaRespuesta() {
        mostrar("despues", pregunta)

        tocar("opcion_0")
        tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_incorrecto").assertIsDisplayed()
        composeRule.onNodeWithText("La respuesta era:").assertIsDisplayed()
        composeRule.onNodeWithTag("koala_leccion").assertExists()
        composeRule.onNodeWithTag("boton_continuar").assertIsDisplayed()
    }

    @Test
    fun formaLaPalabraTocandoLasSilabas() {
        mostrar("antes", formaPalabra)

        composeRule.onNodeWithText("Forma la palabra").assertIsDisplayed()
        tocar("ficha_0")                                    // "ma"
        tocar("ficha_elegida_0")                            // vuelve abajo
        composeRule.onNodeWithTag("ficha_elegida_0").assertDoesNotExist()
        tocar("ficha_1")                                    // "lla"
        tocar("ficha_0")                                    // "ma"
        tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
    }

    @Test
    fun ordenaLaOracionTocandoLasPalabras() {
        mostrar("antes", ordena)

        composeRule.onNodeWithText("Ordena la oración").assertIsDisplayed()
        composeRule.onNodeWithTag("boton_comprobar").assertIsNotEnabled()
        tocar("ficha_1"); tocar("ficha_2"); tocar("ficha_0")   // Tengo un gato
        tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
    }

    @Test
    fun completaEligiendoLaPalabra() {
        mostrar("antes", completa)

        composeRule.onNodeWithText("Completa la oración").assertIsDisplayed()
        composeRule.onNodeWithText("Lucho es ____ y tiene ojos verdes.").assertIsDisplayed()
        tocar("opcion_1")
        tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
    }

    // "Escucha y elige" (lo manda el backend en el ciclo III): el koala dice la palabra
    private val escucha = Ejercicio(4, "antes", "escucha_elige", "Escucha y elige la palabra",
        listOf("verde", "llama", "gris", "pelota"), "llama")

    @Test
    fun escuchaYEligeDiceLaPalabraYSeElige() {
        mostrar("antes", formaPalabra, completa, ordena, escucha)

        tocar("ficha_1"); tocar("ficha_0"); tocar("boton_comprobar"); tocar("boton_continuar")
        tocar("opcion_1"); tocar("boton_comprobar"); tocar("boton_continuar")
        tocar("ficha_1"); tocar("ficha_2"); tocar("ficha_0"); tocar("boton_comprobar"); tocar("boton_continuar")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Escucha y elige la palabra").assertIsDisplayed()
        assertEquals(listOf("llama"), voz.dichas)
        tocar("boton_escuchar")
        assertEquals(listOf("llama", "llama"), voz.dichas)
        composeRule.onNodeWithText("llama").performClick()
        tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
        // Cuatro aciertos seguidos: COMBO
        composeRule.onNodeWithTag("combo_leccion").assertIsDisplayed()
    }

    @Test
    fun tresAciertosSeguidosMuestranCombo() {
        mostrar("despues", pregunta, pregunta2, pregunta3)

        tocar("opcion_1"); tocar("boton_comprobar"); tocar("boton_continuar")
        tocar("opcion_1"); tocar("boton_comprobar")
        composeRule.onNodeWithTag("combo_leccion").assertDoesNotExist()
        tocar("boton_continuar")
        tocar("opcion_0"); tocar("boton_comprobar")

        composeRule.onNodeWithText("COMBO x3").assertIsDisplayed()
    }

    @Test
    fun saltarTerminaLaLeccion() {
        mostrar("despues", pregunta, pregunta2)

        tocar("boton_saltar_leccion")
        composeRule.waitForIdle()

        assertEquals(1, terminadas)
    }

    @Test
    fun sinEjerciciosSigueDirectoALaLectura() {
        mostrar("antes")

        assertTrue(terminadas >= 1)
    }
}
