package com.proyecto.movil.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.proyecto.movil.model.Tarea
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.view.componentes.MenuInferior
import com.proyecto.movil.view.componentes.Pestana
import com.proyecto.movil.viewmodel.TareasUiState
import com.proyecto.movil.viewmodel.TareasViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Pestaña Tareas: tarjetas con estado, fecha, preguntas y miniatura; tocar abre; sin red se reintenta
@RunWith(AndroidJUnit4::class)
class TareasPantallaTest {

    @get:Rule
    val regla = createComposeRule()

    private val pendiente = Tarea(11, "Caminando por el campo", "oralidad", "fragmento", "2026-12-05", "pendiente",
        3, 1, null, null, 2L, 413, 202)
    private val vencida = Tarea(10, "El aguaje", "lectura", "fragmento", "2026-11-30", "vencida",
        2, 0, null, null, null, null, null)
    private val calificada = Tarea(8, "Las frutas de la Amazonía", "lectura", "fragmento", null, "calificada",
        2, 2, 18, "Muy bien", null, null, null)

    private val abiertas = mutableListOf<Long>()
    private var reintentos = 0

    private fun mostrar(estado: TareasUiState) {
        regla.setContent {
            AppMovilTheme(dynamicColor = false) {
                ContenidoTareas(
                    estado,
                    onAbrir = { abiertas += it.asignacionId },
                    onReintentar = { reintentos++ },
                    urlMiniatura = { t -> t.imagenId?.let { "http://127.0.0.1:1/$it" } }
                )
            }
        }
    }

    @Test
    fun cadaTarjetaMuestraTituloTipoFechaEstadoYPreguntas() {
        mostrar(TareasUiState.Lista(listOf(pendiente, vencida, calificada)))

        regla.onNodeWithText("Tienes 1 tarea pendiente.").assertIsDisplayed()
        regla.onNodeWithText("Caminando por el campo").assertIsDisplayed()
        regla.onNodeWithText("Oralidad · Hasta el 5 dic").assertIsDisplayed()
        regla.onNodeWithText("Respondiste 1 de 3 preguntas").assertIsDisplayed()
        regla.onNodeWithText("Pendiente · falta grabar").assertIsDisplayed()
        regla.onNodeWithText("Vencida").assertIsDisplayed()
        regla.onNodeWithText("Calificada · 18/20").assertIsDisplayed()
        // En orden: la más reciente primero, como llega del backend
        assertTrue(regla.onNodeWithTag("tarea_11").getUnclippedBoundsInRoot().top <
            regla.onNodeWithTag("tarea_10").getUnclippedBoundsInRoot().top)
    }

    // Una de solo preguntas: pendiente dice cuántas faltan; con todas respondidas llega entregada
    @Test
    fun unaDeSoloPreguntasMuestraCuantasFaltanOEntregada() {
        val faltan = Tarea(20, "Mi cuento", "escritura", "fragmento", null, "pendiente", 3, 1, null, null, null, null, null)
        val lista = Tarea(21, "Mi familia", "escritura", "fragmento", null, "entregada", 2, 2, null, null, null, null, null)
        mostrar(TareasUiState.Lista(listOf(faltan, lista)))

        regla.onNodeWithText("Pendiente · faltan 2 preguntas").assertIsDisplayed()
        regla.onNodeWithText("Entregada").assertIsDisplayed()
        regla.onNodeWithText("Tienes 1 tarea pendiente.").assertIsDisplayed()
    }

    @Test
    fun soloLaQueTieneImagenLlevaMiniatura() {
        mostrar(TareasUiState.Lista(listOf(pendiente, vencida)))

        regla.onNodeWithTag("miniatura_tarea_11", useUnmergedTree = true).assertExists()
        regla.onNodeWithTag("miniatura_tarea_10", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun tocarUnaTareaLaAbre() {
        mostrar(TareasUiState.Lista(listOf(pendiente, vencida)))

        regla.onNodeWithTag("tarea_11").performClick()
        regla.onNodeWithTag("tarea_10").performClick()

        assertEquals(listOf(11L, 10L), abiertas)
    }

    @Test
    fun sinInternetUnMensajeAmableYIntentarDeNuevo() {
        mostrar(TareasUiState.Error(TareasViewModel.MENSAJE_SIN_CONEXION, puedeReintentar = true))

        regla.onNodeWithText(TareasViewModel.MENSAJE_SIN_CONEXION).assertIsDisplayed()
        regla.onNodeWithTag("boton_reintentar_tareas").performClick()

        assertEquals(1, reintentos)
    }

    @Test
    fun sinTareasLoDiceConCalma() {
        mostrar(TareasUiState.Lista(emptyList()))

        regla.onNodeWithTag("sin_tareas").assertIsDisplayed()
        regla.onNodeWithTag("lista_tareas").assertDoesNotExist()
    }

    // Abrir una tarea pendiente: su texto (no el del nivel), con la etiqueta y grabar en el nivel que dio el backend
    private class LecturasDeTarea(private val r: com.proyecto.movil.model.ResultadoLectura) :
        com.proyecto.movil.model.repository.ILecturaRepository {
        override suspend fun obtenerLectura(nivelId: Int) = com.proyecto.movil.model.ResultadoLectura.SinLectura
        override suspend fun obtenerLecturaDeTarea(asignacionId: Long) = r
    }

    private class SinImagenes : com.proyecto.movil.model.repository.IImagenesRepository {
        override suspend fun imagenes(asignacionId: Long) = emptyList<com.proyecto.movil.model.ImagenFragmento>()
    }

    @Test
    fun laTareaPendienteAbreSuLecturaYSeGrabaEnSuNivel() {
        val texto = com.proyecto.movil.model.LecturaNivel(3, 4, "Caminando por el campo", "El campo estaba verde.", 1, null,
            true, "fragmento", 11L, "2026-12-05")
        val grabadas = mutableListOf<Int>()
        regla.setContent {
            AppMovilTheme(dynamicColor = false) {
                PantallaLectura(
                    nivelId = 0, asignacionId = 11L, onVolver = {}, onGrabar = { grabadas += it.nivelId },
                    viewModel = com.proyecto.movil.viewmodel.LecturaViewModel(
                        LecturasDeTarea(com.proyecto.movil.model.ResultadoLectura.Exito(texto))),
                    imagenesViewModel = com.proyecto.movil.viewmodel.ImagenesViewModel(SinImagenes())
                )
            }
        }
        regla.waitForIdle()

        regla.onNodeWithText("El campo estaba verde.").assertIsDisplayed()
        regla.onNodeWithTag("etiqueta_tarea_profesor").assertIsDisplayed()
        regla.onNodeWithTag("boton_grabar").performClick()
        assertEquals(listOf(3), grabadas)
    }

    // "Responder preguntas" solo si la tarea tiene preguntas (lo dice el backend docente)
    private class PreguntasFalsas(private val cuantas: Int) : com.proyecto.movil.model.repository.IPreguntasRepository {
        override suspend fun tarea(asignacionId: Long) = com.proyecto.movil.model.ResultadoPreguntas.Exito(
            com.proyecto.movil.model.TareaPreguntas(asignacionId, "Caminando por el campo", "Luana", null, true, null,
                List(cuantas) { com.proyecto.movil.model.PreguntaTarea(it + 1L, it + 1, "¿Pregunta ${it + 1}?", "texto", null, false, null) },
                null, null))
        override suspend fun responderTexto(asignacionId: Long, preguntaId: Long, texto: String) = tarea(asignacionId)
        override suspend fun responderAudio(asignacionId: Long, preguntaId: Long, archivo: java.io.File) = tarea(asignacionId)
        override suspend fun descargarAudio(asignacionId: Long, preguntaId: Long, destino: java.io.File) = false
    }

    private fun mostrarTareaConPreguntas(cuantas: Int) {
        val texto = com.proyecto.movil.model.LecturaNivel(3, 4, "Caminando por el campo", "El campo estaba verde.", 1, null,
            true, "fragmento", 11L, "2026-12-05")
        regla.setContent {
            AppMovilTheme(dynamicColor = false) {
                PantallaLectura(
                    nivelId = 0, asignacionId = 11L, onVolver = {}, onGrabar = {},
                    viewModel = com.proyecto.movil.viewmodel.LecturaViewModel(
                        LecturasDeTarea(com.proyecto.movil.model.ResultadoLectura.Exito(texto))),
                    imagenesViewModel = com.proyecto.movil.viewmodel.ImagenesViewModel(SinImagenes()),
                    resumenViewModel = com.proyecto.movil.viewmodel.ResumenPreguntasViewModel(PreguntasFalsas(cuantas))
                )
            }
        }
        regla.waitForIdle()
    }

    @Test
    fun unaTareaSinPreguntasNoMuestraResponderPreguntas() {
        mostrarTareaConPreguntas(0)

        regla.onNodeWithTag("boton_grabar").assertIsDisplayed()
        regla.onNodeWithTag("boton_preguntas_lectura").assertDoesNotExist()
    }

    @Test
    fun unaTareaConPreguntasMuestraResponderPreguntas() {
        mostrarTareaConPreguntas(2)

        regla.onNodeWithTag("boton_preguntas_lectura").assertIsDisplayed()
    }

    @Test
    fun unaTareaQueYaNoEstaPendienteDiceElMotivo() {
        regla.setContent {
            AppMovilTheme(dynamicColor = false) {
                PantallaLectura(
                    nivelId = 0, asignacionId = 11L, onVolver = {}, onGrabar = {},
                    viewModel = com.proyecto.movil.viewmodel.LecturaViewModel(
                        LecturasDeTarea(com.proyecto.movil.model.ResultadoLectura.TareaCerrada("Esta tarea ya venció"))),
                    imagenesViewModel = com.proyecto.movil.viewmodel.ImagenesViewModel(SinImagenes())
                )
            }
        }
        regla.waitForIdle()

        regla.onNodeWithText("Esta tarea ya venció").assertIsDisplayed()
        regla.onNodeWithTag("boton_grabar").assertDoesNotExist()
    }

    // Menú: Tareas va entre Logros y Perfil, con el puntito rojo si hay pendientes
    @Test
    fun laPestanaTareasVaEntreLogrosYPerfilConSuAviso() {
        val elegidas = mutableListOf<Pestana>()
        regla.setContent {
            AppMovilTheme { MenuInferior(actual = Pestana.TAREAS, onElegir = { elegidas += it }, conAviso = setOf(Pestana.TAREAS)) }
        }

        val logros = regla.onNodeWithTag("pestana_logros").getUnclippedBoundsInRoot()
        val tareas = regla.onNodeWithTag("pestana_tareas").getUnclippedBoundsInRoot()
        val perfil = regla.onNodeWithTag("pestana_perfil").getUnclippedBoundsInRoot()
        assertTrue(logros.left < tareas.left && tareas.left < perfil.left)
        regla.onNodeWithTag("pestana_tareas").assertIsSelected()
        regla.onNodeWithTag("aviso_pestana_tareas", useUnmergedTree = true).assertExists()
        regla.onNodeWithTag("pestana_perfil").performClick()
        assertEquals(listOf(Pestana.PERFIL), elegidas)
    }

    @Test
    fun sinPendientesNoHayPuntitoRojo() {
        regla.setContent { AppMovilTheme { MenuInferior(actual = Pestana.AVENTURA, onElegir = {}) } }

        regla.onNodeWithTag("aviso_pestana_tareas", useUnmergedTree = true).assertDoesNotExist()
    }
}
