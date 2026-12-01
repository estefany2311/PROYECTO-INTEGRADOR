package com.proyecto.movil.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.proyecto.movil.model.MapaRespuesta
import com.proyecto.movil.model.Racha
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.view.componentes.BarraAventura
import org.junit.Rule
import org.junit.Test

// La racha en la barra de arriba y en la pestaña Logros
class RachaPantallaTest {

    @get:Rule
    val regla = createComposeRule()

    private val mapa = MapaRespuesta(7L, "Ana", "Rojas", 0, 0, 20, emptyList(), estrellas = 3)

    @Test
    fun laBarraMuestraLaRacha() {
        regla.setContent { AppMovilTheme { BarraAventura("Ana", "", racha = 4, estrellas = 3, puntos = 20) } }

        regla.onNodeWithTag("barra_racha").assertIsDisplayed()
    }

    @Test
    fun sinRachaLaBarraNoLaMuestra() {
        regla.setContent { AppMovilTheme { BarraAventura("Ana", "", racha = null, estrellas = 3, puntos = 20) } }

        regla.onNodeWithTag("barra_racha").assertDoesNotExist()
    }

    @Test
    fun logrosMuestraLosDiasYQuePracticoHoy() {
        regla.setContent { AppMovilTheme { ContenidoLogros(mapa, racha = Racha(4, true)) } }

        regla.onNodeWithTag("logro_racha").assertIsDisplayed()
        regla.onNodeWithText("4 días seguidos").assertIsDisplayed()
        regla.onNodeWithText("¡Ya practicaste hoy! Vuelve mañana").assertIsDisplayed()
    }

    @Test
    fun siHoyNoPracticoLoAnima() {
        regla.setContent { AppMovilTheme { ContenidoLogros(mapa, racha = Racha(1, false)) } }

        regla.onNodeWithText("1 día seguido").assertIsDisplayed()
        regla.onNodeWithText("¡Practica hoy para no perderla!").assertIsDisplayed()
    }

    @Test
    fun sinRachaLogrosNoMuestraLaTarjeta() {
        regla.setContent { AppMovilTheme { ContenidoLogros(mapa) } }

        regla.onNodeWithTag("logro_racha").assertDoesNotExist()
    }
}
