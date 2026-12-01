package com.proyecto.movil.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.proyecto.movil.model.ImagenFragmento
import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.model.TareaPreguntas
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.viewmodel.LecturaUiState
import com.proyecto.movil.viewmodel.PreguntasUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Imágenes de los fragmentos: en orden, con su tamaño, ampliables; sin imágenes la pantalla queda igual.
// No hay backend: se prueba el espacio reservado de cada imagen (la foto real la carga Coil)
@RunWith(AndroidJUnit4::class)
class ImagenesFragmentoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val fragmento = LecturaNivel(1, 4, "Caminando por el campo", "El campo estaba verde.", 1, null, true, "fragmento", 11L)
    private val imagenes = listOf(
        ImagenFragmento(7, 1, 3, "pequena", 400, 300, "http://127.0.0.1:1/7"),
        ImagenFragmento(9, 2, 3, "grande", 800, 400, "http://127.0.0.1:1/9"),
        ImagenFragmento(8, 3, 4, "mediana", 300, 300, "http://127.0.0.1:1/8")
    )

    private fun mostrarLectura(lista: List<ImagenFragmento>) {
        composeRule.setContent {
            AppMovilTheme(dynamicColor = false) {
                ContenidoLectura(LecturaUiState.Exito(fragmento), onVolver = {}, onGrabar = {}, onReintentar = {}, imagenes = lista)
            }
        }
    }

    private fun caja(tag: String) = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    @Test
    fun seMuestranEnOrdenConSuTamano() {
        mostrarLectura(imagenes)

        val pequena = caja("imagen_fragmento_0")
        val grande = caja("imagen_fragmento_1")
        val mediana = caja("imagen_fragmento_2")
        // En orden, una debajo de otra
        assertTrue(pequena.top < grande.top && grande.top < mediana.top)
        // 40 %, 100 % y 70 % del ancho del texto
        val anchoTexto = grande.width.value
        assertEquals(0.4f, pequena.width.value / anchoTexto, 0.02f)
        assertEquals(0.7f, mediana.width.value / anchoTexto, 0.02f)
        // El alto sale de ancho y alto (espacio reservado mientras carga)
        assertEquals(grande.width.value / 2f, grande.height.value, 1f)
        assertEquals(mediana.width.value, mediana.height.value, 1f)
        // Centradas
        assertEquals(grande.left.value + grande.width.value / 2, pequena.left.value + pequena.width.value / 2, 1f)
        // Arriba del texto
        assertTrue(mediana.bottom < caja("cuerpo_lectura").top)
    }

    @Test
    fun alTocarUnaSeAbreEnGrandeYSePuedeCerrar() {
        mostrarLectura(imagenes)

        composeRule.onNodeWithTag("imagen_fragmento_0").performClick()
        composeRule.onNodeWithTag("visor_imagen").assertIsDisplayed()
        composeRule.onNodeWithTag("imagen_ampliada").assertIsDisplayed()
        composeRule.onNodeWithTag("boton_cerrar_imagen").performClick()

        composeRule.onNodeWithTag("visor_imagen").assertDoesNotExist()
        composeRule.onNodeWithTag("boton_grabar").assertIsDisplayed()
    }

    @Test
    fun sinImagenesLaLecturaQuedaIgual() {
        mostrarLectura(emptyList())

        composeRule.onNodeWithTag("imagenes_fragmento").assertDoesNotExist()
        composeRule.onNodeWithTag("cuerpo_lectura").assertIsDisplayed()
        composeRule.onNodeWithTag("boton_grabar").assertIsDisplayed()
        composeRule.onNodeWithTag("boton_preguntas_lectura").assertIsDisplayed()
    }

    @Test
    fun enLasPreguntasVanArribaDelTexto() {
        val tarea = TareaPreguntas(11L, "Caminando por el campo", "Ana", null, true, "", emptyList(), null, null)
        composeRule.setContent {
            AppMovilTheme(dynamicColor = false) {
                ContenidoPreguntas(PreguntasUiState.Lista(tarea, fragmento), AccionesPreguntas(), imagenes.take(1))
            }
        }

        composeRule.onNodeWithTag("imagen_fragmento_0").assertIsDisplayed()
        assertTrue(caja("imagen_fragmento_0").bottom < caja("texto_fragmento").top)
    }

    @Test
    fun enLasPreguntasSinImagenesQuedaIgual() {
        val tarea = TareaPreguntas(11L, "Caminando por el campo", "Ana", null, true, "", emptyList(), null, null)
        composeRule.setContent {
            AppMovilTheme(dynamicColor = false) {
                ContenidoPreguntas(PreguntasUiState.Lista(tarea, fragmento), AccionesPreguntas())
            }
        }

        composeRule.onNodeWithTag("imagenes_fragmento").assertDoesNotExist()
        composeRule.onNodeWithTag("texto_fragmento").assertIsDisplayed()
    }
}
