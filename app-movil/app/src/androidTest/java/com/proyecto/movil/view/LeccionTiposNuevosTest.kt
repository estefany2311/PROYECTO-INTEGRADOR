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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Fase 2: selecciona los pares, arma la oración, dictado, elige la forma, clasifica y corrige
@RunWith(AndroidJUnit4::class)
class LeccionTiposNuevosTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class RepositorioFalso(private val ejercicios: List<Ejercicio>) : IEjercicioRepository {
        override suspend fun obtenerEjercicios(nivelId: Int, usarGuardados: Boolean) =
            ResultadoEjercicios.Exito(EjerciciosNivel(nivelId, "base", 5L, ejercicios))
    }

    private class Voz : IPronunciador {
        val dichas = mutableListOf<Pair<String, Boolean>>()
        override fun decir(palabra: String) { dichas += palabra to false }
        override fun decir(texto: String, lento: Boolean) { dichas += texto to lento }
    }

    private val voz = Voz()
    private lateinit var vm: LeccionViewModel

    private fun mostrar(vararg ejercicios: Ejercicio) {
        vm = LeccionViewModel(RepositorioFalso(ejercicios.toList()), voz)
        composeRule.setContent { PantallaLeccion(nivelId = 1, momento = "antes", onTerminar = {}, viewModel = vm) }
        composeRule.waitForIdle()
    }

    private fun tocar(tag: String) = composeRule.onNodeWithTag(tag).performClick()

    // Toca en la columna el lugar donde quedó el par indicado (las columnas vienen desordenadas)
    private fun tocarPar(izquierda: Boolean, par: Int) {
        val orden = if (izquierda) vm.uiState.value.pares.izquierda else vm.uiState.value.pares.derecha
        tocar((if (izquierda) "par_izq_" else "par_der_") + orden.indexOf(par))
    }

    @Test
    fun seleccionaLosParesYAlUnirTodosEstaCorrecto() {
        mostrar(Ejercicio(1, "antes", "pares", "Une las palabras que riman",
            listOf("gato=pato", "sol=col", "mesa=fresa"), "gato=pato|sol=col|mesa=fresa"))

        composeRule.onNodeWithText("Selecciona los pares").assertIsDisplayed()
        composeRule.onNodeWithText("Une las palabras que riman").assertIsDisplayed()
        composeRule.onNodeWithTag("boton_comprobar").assertIsNotEnabled()
        tocarPar(true, 0); tocarPar(false, 1)                   // no son pareja: parpadean y se sueltan
        composeRule.waitForIdle()
        assertEquals(0, vm.uiState.value.pares.hechos.size)
        tocarPar(true, 0); tocarPar(false, 0)
        tocarPar(true, 1); tocarPar(false, 1)
        tocarPar(true, 2); tocarPar(false, 2)

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
    }

    @Test
    fun armaLaOracionConDistractores() {
        mostrar(Ejercicio(1, "antes", "arma_oracion", "Escríbela en plural: El niño juega.",
            listOf("Los", "niños", "juegan", "El", "juega"), "Los niños juegan"))

        composeRule.onNodeWithText("Arma la oración").assertIsDisplayed()
        composeRule.onNodeWithText("Escríbela en plural: El niño juega.").assertIsDisplayed()
        tocar("ficha_0"); tocar("ficha_1"); tocar("ficha_2")
        composeRule.onNodeWithTag("boton_comprobar").assertIsEnabled()   // sobran dos fichas y se puede comprobar
        tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
    }

    @Test
    fun elDictadoTieneBotonNormalYLentoYSeArma() {
        mostrar(Ejercicio(1, "antes", "dictado", "Mi perro come", listOf("come", "Mi", "perro", "pera"), "Mi perro come"))

        composeRule.onNodeWithText("Escucha y arma la oración").assertIsDisplayed()
        composeRule.onNodeWithText("Mi perro come").assertDoesNotExist()   // la oración no se muestra
        tocar("boton_escuchar_lento")
        tocar("boton_escuchar")
        composeRule.waitForIdle()
        assertEquals(listOf("Mi perro come" to false, "Mi perro come" to true, "Mi perro come" to false), voz.dichas)
        tocar("ficha_1"); tocar("ficha_2"); tocar("ficha_0")
        tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
    }

    @Test
    fun noPuedoEscucharLoCambiaPorOrdenaLaOracion() {
        mostrar(Ejercicio(1, "antes", "dictado", "Mi perro come", listOf("come", "Mi", "perro", "pera"), "Mi perro come"))

        tocar("boton_no_puedo_escuchar")

        composeRule.onNodeWithText("Ordena la oración").assertIsDisplayed()
        composeRule.onNodeWithTag("boton_escuchar").assertDoesNotExist()
        composeRule.onNodeWithTag("boton_no_puedo_escuchar").assertDoesNotExist()
        composeRule.onNodeWithText("pera").assertDoesNotExist()
    }

    @Test
    fun eligeLaFormaCorrecta() {
        mostrar(Ejercicio(1, "antes", "elige_forma", "Elige la forma correcta: Ayer yo ____ (cantar).",
            listOf("canto", "canté", "cantaré"), "canté"))

        composeRule.onNodeWithText("Elige la forma correcta").assertIsDisplayed()
        tocar("opcion_1"); tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
    }

    @Test
    fun clasificaLaPalabraConError() {
        mostrar(Ejercicio(1, "antes", "clasifica", "¿La palabra árbol es aguda, grave o esdrújula?",
            listOf("aguda", "grave", "esdrújula"), "grave"))

        composeRule.onNodeWithText("Clasifica la palabra").assertIsDisplayed()
        tocar("opcion_0"); tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_incorrecto").assertIsDisplayed()
        composeRule.onNodeWithText("La respuesta era:").assertIsDisplayed()
    }

    @Test
    fun corrigeLaOracion() {
        mostrar(Ejercicio(1, "antes", "corrige", "¿Cuál oración está bien escrita?",
            listOf("hoy hace calor.", "Hoy hace calor.", "Hoy hace calor"), "Hoy hace calor."))

        composeRule.onNodeWithText("Corrige la oración").assertIsDisplayed()
        tocar("opcion_1"); tocar("boton_comprobar")

        composeRule.onNodeWithTag("franja_correcto").assertIsDisplayed()
    }
}
