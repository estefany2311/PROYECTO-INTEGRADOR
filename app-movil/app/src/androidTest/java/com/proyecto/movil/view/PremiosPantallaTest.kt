package com.proyecto.movil.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.proyecto.movil.model.Cofre
import com.proyecto.movil.model.Desafio
import com.proyecto.movil.model.Insignia
import com.proyecto.movil.model.MapaRespuesta
import com.proyecto.movil.model.NivelMapa
import com.proyecto.movil.model.Premios
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.view.componentes.BarraAventura
import com.proyecto.movil.viewmodel.Celebracion
import com.proyecto.movil.viewmodel.TipoCelebracion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Fase 4: hojitas en la barra, desafíos, cofre, insignias, protector y la celebración
@RunWith(AndroidJUnit4::class)
class PremiosPantallaTest {

    @get:Rule
    val regla = createComposeRule()

    private val mapa = MapaRespuesta(8, "Luana", "Quispe", 6, 1, 10,
        (1..6).map { NivelMapa(it, it, "Nivel $it", "lectura", null, if (it == 1) "completado" else "bloqueado") })

    private fun premios(completos: Boolean = false, abierto: Boolean = false, hojas: Int = 35, protectores: Int = 0) = Premios(
        hojas, 7, true, protectores, 30,
        listOf(Desafio("leer", "Lee 1 lectura en voz alta", 1, 1, true),
            Desafio("leer_dos", "Lee 2 lecturas en voz alta", if (completos) 2 else 1, 2, completos),
            Desafio("estrellas", "Gana 3 estrellas", if (completos) 3 else 2, 3, completos)),
        Cofre(completos, abierto, 15),
        listOf(Insignia("racha:3", "3 días seguidos", 3, 10, true, "2026-11-28"),
            Insignia("racha:7", "Una semana", 7, 25, true, "2026-12-01"),
            Insignia("racha:15", "15 días seguidos", 15, 50, false, null),
            Insignia("racha:30", "Un mes", 30, 100, false, null)),
        emptyList()
    )

    private var cofres = 0
    private var protectores = 0

    private fun logros(p: Premios, cofreGanado: Int? = null) {
        regla.setContent {
            AppMovilTheme {
                ContenidoLogros(mapa, premios = p, onAbrirCofre = { cofres++ }, onComprarProtector = { protectores++ },
                    cofreGanado = cofreGanado)
            }
        }
    }

    @Test
    fun lasHojitasVanEnLaBarraJuntoALaRacha() {
        regla.setContent { AppMovilTheme { BarraAventura("Luana", "", racha = 7, estrellas = 12, puntos = 40, hojas = 35) } }

        regla.onNodeWithTag("barra_hojas").assertIsDisplayed()
        regla.onNodeWithText("35").assertIsDisplayed()
    }

    @Test
    fun sinPremiosLaBarraQuedaComoAntes() {
        regla.setContent { AppMovilTheme { BarraAventura("Luana", "", racha = 7, estrellas = 12, puntos = 40) } }

        regla.onNodeWithTag("barra_hojas").assertDoesNotExist()
    }

    @Test
    fun losDesafiosMuestranSuAvance() {
        logros(premios())

        regla.onNodeWithTag("desafio_leer").assertIsDisplayed()
        regla.onNodeWithText("Gana 3 estrellas", useUnmergedTree = true).assertExists()
        regla.onNodeWithText("2/3", useUnmergedTree = true).assertExists()
        regla.onNodeWithTag("boton_abrir_cofre").assertDoesNotExist()   // faltan desafíos
    }

    @Test
    fun conLosTresDesafiosSeAbreElCofre() {
        logros(premios(completos = true))

        regla.onNodeWithTag("boton_abrir_cofre").performScrollTo().performClick()

        assertEquals(1, cofres)
    }

    @Test
    fun alAbrirloMuestraLasHojitasGanadas() {
        logros(premios(completos = true, abierto = true), cofreGanado = 15)

        regla.onNodeWithText("¡+15 hojitas!").performScrollTo().assertIsDisplayed()
        regla.onNodeWithTag("boton_abrir_cofre").assertDoesNotExist()
    }

    @Test
    fun yaAbiertoNoSeVuelveAAbrir() {
        logros(premios(completos = true, abierto = true))

        regla.onNodeWithText("Ya abriste el cofre de hoy. Vuelve mañana.").performScrollTo().assertIsDisplayed()
        regla.onNodeWithTag("boton_abrir_cofre").assertDoesNotExist()
    }

    @Test
    fun lasInsigniasGanadasYPorGanar() {
        logros(premios())

        regla.onNodeWithTag("insignia_racha_7").performScrollTo().assertIsDisplayed()
        regla.onNodeWithTag("insignia_racha_15").assertExists()
        regla.onNodeWithText("Faltan 8", useUnmergedTree = true).assertExists()
    }

    @Test
    fun elProtectorSeCompraConHojitas() {
        logros(premios(hojas = 35))

        regla.onNodeWithTag("boton_comprar_protector").performScrollTo().assertIsEnabled().performClick()

        assertEquals(1, protectores)
    }

    @Test
    fun sinHojitasSuficientesNoSePuedeComprar() {
        logros(premios(hojas = 10))

        regla.onNodeWithTag("boton_comprar_protector").performScrollTo().assertIsNotEnabled()
        regla.onNodeWithText("Te faltan 20 hojitas.").assertExists()
    }

    @Test
    fun conUnProtectorGuardadoNoOfreceOtro() {
        logros(premios(hojas = 80, protectores = 1))

        regla.onNodeWithTag("boton_comprar_protector").assertDoesNotExist()
        regla.onNodeWithTag("texto_protector", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun laCelebracionTieneAlKoalaFelizYSeCierra() {
        var cerro = 0
        regla.setContent {
            AppMovilTheme {
                PantallaCelebracion(Celebracion(TipoCelebracion.RACHA, "¡Tu racha subió a 3 días!", "Sigue practicando cada día."),
                    onContinuar = { cerro++ })
            }
        }

        regla.onNodeWithTag("celebracion").assertIsDisplayed()
        regla.onNodeWithText("¡Tu racha subió a 3 días!").assertIsDisplayed()
        regla.onNodeWithTag("boton_continuar_celebracion").performClick()
        assertEquals(1, cerro)
    }
}
