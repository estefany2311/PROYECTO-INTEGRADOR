package com.proyecto.movil.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.proyecto.movil.model.Ejercicio
import com.proyecto.movil.model.EjerciciosNivel
import com.proyecto.movil.model.Habilidad
import com.proyecto.movil.model.LeccionMapa
import com.proyecto.movil.model.MapaRespuesta
import com.proyecto.movil.model.NivelMapa
import com.proyecto.movil.model.ResultadoEjercicios
import com.proyecto.movil.model.ResultadoLeccion
import com.proyecto.movil.model.Unidad
import com.proyecto.movil.model.repository.IEjercicioRepository
import com.proyecto.movil.model.repository.IUnidadesRepository
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.view.componentes.RecorridoNiveles
import com.proyecto.movil.viewmodel.LeccionViewModel
import com.proyecto.movil.viewmodel.ResultadoPracticaUiState
import com.proyecto.movil.viewmodel.ResultadoPracticaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Fase 3: secciones del camino, lecciones de práctica con sus estrellas y "Mis habilidades"
@RunWith(AndroidJUnit4::class)
class SeccionesPracticaTest {

    @get:Rule
    val regla = createComposeRule()

    private val tipos = listOf("lectura", "escritura", "oralidad")
    private val mapaCompleto = MapaRespuesta(8, "Luana", "Quispe", 6, 6, 60,
        (1..6).map { NivelMapa(it, it, "Nivel $it", tipos[(it - 1) % 3], null, "completado") })
    private val verbos = Unidad(1, 2, "Verbos", "verbos", listOf(
        LeccionMapa(101, 1, "Práctica 1", "completado", 2), LeccionMapa(102, 2, "Práctica 2", "desbloqueado", 0),
        LeccionMapa(103, 3, "Práctica 3", "bloqueado", 0), LeccionMapa(104, 4, "Repaso", "bloqueado", 0)))
    private val tildes = Unidad(2, 3, "Tildes", "tildes", listOf(LeccionMapa(201, 1, "Práctica 1", "bloqueado", 0)))

    private val tocadas = mutableListOf<LeccionMapa>()

    private fun mapa(unidades: List<Unidad>) {
        regla.setContent {
            AppMovilTheme { RecorridoNiveles(mapaCompleto, unidades = unidades, onLeccionTocada = { tocadas += it }) }
        }
    }

    private fun top(tag: String) = regla.onNodeWithTag(tag).getUnclippedBoundsInRoot().top

    @Test
    fun lasSeccionesVanDespuesDeLosNivelesYConservanLasEtiquetas() {
        mapa(listOf(verbos, tildes))

        regla.onNodeWithTag("resumen_mapa").assertIsDisplayed()
        regla.onNodeWithTag("koala_mapa").assertExists()
        (1..6).forEach { regla.onNodeWithTag("nivel_$it").assertExists() }
        regla.onNodeWithText("Leo y comprendo").assertExists()
        regla.onNodeWithTag("seccion_2").performScrollTo().assertIsDisplayed()
        regla.onNodeWithText("Verbos").assertExists()
        // Orden: sección 1, niveles, sección 2 con sus lecciones, sección 3
        assertTrue(top("seccion_1") < top("nivel_1"))
        assertTrue(top("nivel_6") < top("seccion_2"))
        assertTrue(top("seccion_2") < top("leccion_101"))
        assertTrue(top("leccion_101") < top("leccion_104"))
        assertTrue(top("leccion_104") < top("seccion_3"))
    }

    @Test
    fun tocarUnaLeccionAvisaCualSeToco() {
        mapa(listOf(verbos))

        regla.onNodeWithTag("leccion_102").performScrollTo().performClick()
        regla.onNodeWithTag("leccion_103").performScrollTo().performClick()

        assertEquals(listOf(102L, 103L), tocadas.map { it.id })
        assertTrue(tocadas[1].bloqueada)
    }

    @Test
    fun sinUnidadesElMapaQuedaComoAntes() {
        mapa(emptyList())

        regla.onNodeWithTag("nivel_1").assertExists()
        regla.onNodeWithTag("seccion_1").assertDoesNotExist()
        regla.onNodeWithTag("seccion_2").assertDoesNotExist()
    }

    // ---- Práctica ----

    private class Ejercicios(private val lista: List<Ejercicio>) : IEjercicioRepository {
        override suspend fun obtenerEjercicios(nivelId: Int, usarGuardados: Boolean) = ResultadoEjercicios.Error
        override suspend fun obtenerEjerciciosDeLeccion(leccionId: Long) =
            ResultadoEjercicios.Exito(EjerciciosNivel(0, null, null, lista))
    }

    private class Resultados : IUnidadesRepository {
        val enviados = mutableListOf<Pair<Long, Int>>()
        override suspend fun unidades() = null
        override suspend fun habilidades() = null
        override suspend fun enviarResultado(leccionId: Long, aciertos: Int): ResultadoLeccion {
            enviados += leccionId to aciertos
            return ResultadoLeccion(leccionId, aciertos, 1, 3, true, 3, 103, "Práctica 3")
        }
    }

    private val conjuga = Ejercicio(1, "antes", "elige_forma", "Elige la forma correcta: Ayer yo ____ (cantar).",
        listOf("canto", "canté", "cantaré"), "canté")

    @Test
    fun alTerminarUnaPracticaSeGuardaYMuestraLasEstrellas() {
        val resultados = Resultados()
        var salio = 0
        regla.setContent {
            AppMovilTheme(dynamicColor = false) {
                PantallaPractica(102, onSalir = { salio++ },
                    viewModel = LeccionViewModel(Ejercicios(listOf(conjuga))),
                    resultadoViewModel = ResultadoPracticaViewModel(resultados))
            }
        }
        regla.waitForIdle()

        regla.onNodeWithTag("opcion_1").performClick()
        regla.onNodeWithTag("boton_comprobar").performClick()
        regla.onNodeWithTag("boton_continuar").performClick()
        regla.waitForIdle()

        assertEquals(listOf(102L to 1), resultados.enviados)
        regla.onNodeWithTag("estrellas_practica").assertIsDisplayed()
        regla.onNodeWithText("Acertaste 1 de 1").assertIsDisplayed()
        regla.onNodeWithTag("siguiente_practica").assertIsDisplayed()
        regla.onNodeWithTag("boton_continuar_practica").performClick()
        assertEquals(1, salio)
    }

    @Test
    fun saltarUnaPracticaVuelveSinGuardar() {
        val resultados = Resultados()
        var salio = 0
        regla.setContent {
            AppMovilTheme(dynamicColor = false) {
                PantallaPractica(102, onSalir = { salio++ },
                    viewModel = LeccionViewModel(Ejercicios(listOf(conjuga))),
                    resultadoViewModel = ResultadoPracticaViewModel(resultados))
            }
        }
        regla.waitForIdle()

        regla.onNodeWithTag("boton_saltar_leccion").performClick()
        regla.waitForIdle()

        assertEquals(1, salio)
        assertTrue(resultados.enviados.isEmpty())
    }

    @Test
    fun siNoSePudoGuardarOfreceIntentarDeNuevo() {
        var reintentos = 0
        regla.setContent {
            AppMovilTheme(dynamicColor = false) {
                ContenidoResultadoPractica(ResultadoPracticaUiState.Error(3, 5), onReintentar = { reintentos++ }, onContinuar = {})
            }
        }

        regla.onNodeWithTag("error_practica").assertIsDisplayed()
        regla.onNodeWithTag("boton_reintentar_practica").performClick()
        assertEquals(1, reintentos)
    }

    // ---- Mis habilidades ----

    @Test
    fun misHabilidadesMuestraUnaBarraPorCompetencia() {
        val habilidades = listOf(
            Habilidad("lectura", "Lectura en voz alta", 82, true, null),
            Habilidad("comprension", "Comprensión", 50, true, null),
            Habilidad("verbos", "Verbos", 0, false, "Desde 5.º grado"),
            Habilidad("ortografia", "Ortografía y tildes", 25, true, null),
            Habilidad("vocabulario", "Vocabulario", 0, true, null),
            Habilidad("escritura", "Escritura", 50, true, null))
        regla.setContent { AppMovilTheme { ContenidoLogros(mapaCompleto, habilidades = habilidades) } }

        regla.onNodeWithText("Mis habilidades").performScrollTo().assertIsDisplayed()
        listOf("lectura", "comprension", "verbos", "ortografia", "vocabulario", "escritura")
            .forEach { regla.onNodeWithTag("habilidad_$it").assertExists() }
        regla.onNodeWithText("82 %", useUnmergedTree = true).assertExists()
        regla.onNodeWithText("Desde 5.º grado", useUnmergedTree = true).assertExists()
    }

    @Test
    fun sinHabilidadesNoApareceLaSeccion() {
        regla.setContent { AppMovilTheme { ContenidoLogros(mapaCompleto) } }

        regla.onNodeWithTag("mis_habilidades").assertDoesNotExist()
    }
}
