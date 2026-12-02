package com.proyecto.movil.viewmodel

import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.model.PreguntaTarea
import com.proyecto.movil.model.ResultadoLectura
import com.proyecto.movil.model.ResultadoPreguntas
import com.proyecto.movil.model.TareaPreguntas
import com.proyecto.movil.model.audio.Grabacion
import com.proyecto.movil.model.audio.IGrabadora
import com.proyecto.movil.model.audio.IReproductor
import com.proyecto.movil.model.repository.ILecturaRepository
import com.proyecto.movil.model.repository.IPreguntasRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class PreguntasViewModelTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val escrita = PreguntaTarea(1, 1, "¿Qué encontró la profesora?", "texto", null, false, null)
    private val conVoz = PreguntaTarea(2, 2, "¿Cómo la ayudarías?", "audio", null, false, null)
    private val tarea = TareaPreguntas(8L, "Regresando a clases", "Ana", "2026-12-05", true, "", listOf(escrita, conVoz), null, null)
    private val respondida = tarea.copy(preguntas = listOf(escrita.copy(respuestaTexto = "Un cuaderno", enviadaEn = "2026-11-30T10:00:00"), conVoz))
    private val lectura = LecturaNivel(1, 2, "Regresando a clases", "La profesora encontró un cuaderno.", 2, null, true, "fragmento", 8L)

    private class PreguntasFalsas(var respuestaTarea: ResultadoPreguntas, var respuestaEnvio: ResultadoPreguntas) : IPreguntasRepository {
        var textoEnviado: String? = null
        var audioEnviado: File? = null
        override suspend fun tarea(asignacionId: Long) = respuestaTarea
        override suspend fun responderTexto(asignacionId: Long, preguntaId: Long, texto: String): ResultadoPreguntas {
            textoEnviado = texto; return respuestaEnvio
        }
        override suspend fun responderAudio(asignacionId: Long, preguntaId: Long, archivo: File): ResultadoPreguntas {
            audioEnviado = archivo; return respuestaEnvio
        }
        override suspend fun descargarAudio(asignacionId: Long, preguntaId: Long, destino: File) = false
        val entregas = mutableListOf<Long>()
        var entregaOk = true
        override suspend fun entregar(asignacionId: Long): Boolean { entregas += asignacionId; return entregaOk }
    }

    private inner class LecturasFalsas : ILecturaRepository {
        override suspend fun obtenerLectura(nivelId: Int): ResultadoLectura = ResultadoLectura.Exito(lectura)
    }

    // Graba "de mentira": escribe un archivo y dice cuánto duró
    private class GrabadoraFalsa : IGrabadora {
        override var grabando = false
        override val nivelVoz = 0.5f
        override var duracionMs = 0L
        private var archivo: File? = null
        override fun iniciar(archivo: File) { this.archivo = archivo; grabando = true; archivo.writeBytes(ByteArray(100)) }
        override fun detener(): Grabacion? { grabando = false; return archivo?.let { Grabacion(it, duracionMs) } }
    }

    private class ReproductorFalso : IReproductor {
        override var preparado = false
        override var reproduciendo = false
        override val posicionMs = 0L
        override fun preparar(archivo: File, alTerminar: () -> Unit) { preparado = true }
        override fun reproducir() { reproduciendo = true }
        override fun pausar() { reproduciendo = false }
        override fun liberar() { preparado = false }
    }

    private fun crear(repo: PreguntasFalsas, grabadora: GrabadoraFalsa = GrabadoraFalsa()) =
        PreguntasViewModel(repo, LecturasFalsas(), grabadora, ReproductorFalso()) { carpeta.root }

    private fun PreguntasViewModel.lista() = uiState.value as PreguntasUiState.Lista

    @Test
    fun alCargarMuestraLasPreguntasYElTexto() = runTest(dispatcher) {
        val vm = crear(PreguntasFalsas(ResultadoPreguntas.Exito(tarea), ResultadoPreguntas.Exito(tarea)))

        vm.cargar(8L, 1)
        advanceUntilIdle()

        assertEquals(2, vm.lista().tarea.lista.size)
        assertEquals("La profesora encontró un cuaderno.", vm.lista().lectura?.texto)
    }

    // ---- Entregar una tarea de solo preguntas (escritura) ----

    private val soloEscrita = tarea.copy(preguntas = listOf(escrita))
    private val soloEscritaRespondida = tarea.copy(preguntas = listOf(escrita.copy(respuestaTexto = "Un cuaderno", enviadaEn = "2026-11-30T10:00:00")))

    @Test
    fun alResponderLaUltimaPreguntaSeEntregaLaTarea() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(soloEscrita), ResultadoPreguntas.Exito(soloEscritaRespondida))
        val vm = crear(repo)
        vm.cargar(8L, 0, sinGrabacion = true); advanceUntilIdle()
        assertTrue(repo.entregas.isEmpty())          // todavía le falta una

        vm.escribir(1L, "Un cuaderno"); vm.enviarTexto(1L); advanceUntilIdle()

        assertEquals(listOf(8L), repo.entregas)
    }

    @Test
    fun siTodaviaLeFaltanPreguntasNoSeEntrega() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(tarea), ResultadoPreguntas.Exito(respondida))   // falta la de voz
        val vm = crear(repo)
        vm.cargar(8L, 0, sinGrabacion = true); advanceUntilIdle()

        vm.escribir(1L, "Un cuaderno"); vm.enviarTexto(1L); advanceUntilIdle()

        assertTrue(repo.entregas.isEmpty())
    }

    // Una tarea con lectura se entrega al grabar, no al responder
    @Test
    fun unaTareaConLecturaNoSeEntregaAlResponder() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(soloEscrita), ResultadoPreguntas.Exito(soloEscritaRespondida))
        val vm = crear(repo)
        vm.cargar(8L, 1); advanceUntilIdle()

        vm.escribir(1L, "Un cuaderno"); vm.enviarTexto(1L); advanceUntilIdle()

        assertTrue(repo.entregas.isEmpty())
    }

    // Si ya las respondió todas (por ejemplo, sin internet al entregar), se entrega al abrirla, una sola vez
    @Test
    fun siYaEstabaCompletaSeEntregaAlAbrirUnaSolaVez() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(soloEscritaRespondida), ResultadoPreguntas.Exito(soloEscritaRespondida))
        val vm = crear(repo)
        vm.cargar(8L, 0, sinGrabacion = true); advanceUntilIdle()

        vm.escribir(1L, "Un cuaderno rojo"); vm.enviarTexto(1L); advanceUntilIdle()   // corrige su respuesta

        assertEquals(listOf(8L), repo.entregas)
    }

    @Test
    fun siNoSePudoEntregarSeReintentaConLaSiguienteRespuesta() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(soloEscritaRespondida), ResultadoPreguntas.Exito(soloEscritaRespondida))
        repo.entregaOk = false
        val vm = crear(repo)
        vm.cargar(8L, 0, sinGrabacion = true); advanceUntilIdle()

        repo.entregaOk = true
        vm.escribir(1L, "Un cuaderno rojo"); vm.enviarTexto(1L); advanceUntilIdle()

        assertEquals(listOf(8L, 8L), repo.entregas)
    }

    @Test
    fun unaTareaCerradaNoSeEntrega() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(soloEscritaRespondida.copy(abierta = false)), ResultadoPreguntas.SinConexion)
        val vm = crear(repo)

        vm.cargar(8L, 0, sinGrabacion = true); advanceUntilIdle()

        assertTrue(repo.entregas.isEmpty())
    }

    @Test
    fun sinInternetAlCargarMuestraElError() = runTest(dispatcher) {
        val vm = crear(PreguntasFalsas(ResultadoPreguntas.SinConexion, ResultadoPreguntas.SinConexion))

        vm.cargar(8L, 1)
        advanceUntilIdle()

        assertEquals(PreguntasUiState.Error(PreguntasViewModel.MENSAJE_SIN_INTERNET_CARGAR), vm.uiState.value)
    }

    @Test
    fun enviarUnaRespuestaEscritaLaMarcaComoRespondida() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(tarea), ResultadoPreguntas.Exito(respondida))
        val vm = crear(repo)
        vm.cargar(8L, 1); advanceUntilIdle()

        vm.escribir(1L, "  Un cuaderno  ")
        vm.enviarTexto(1L)
        advanceUntilIdle()

        assertEquals("Un cuaderno", repo.textoEnviado)
        assertTrue(vm.lista().tarea.lista.first().respondida)
        assertEquals(AvisoPregunta(PreguntasViewModel.MENSAJE_ENVIADA, false), vm.lista().avisos[1L])
        assertNull(vm.lista().borradores[1L])
    }

    @Test
    fun sinEscribirNadaNoSeEnvia() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(tarea), ResultadoPreguntas.Exito(respondida))
        val vm = crear(repo)
        vm.cargar(8L, 1); advanceUntilIdle()

        vm.enviarTexto(1L)
        advanceUntilIdle()

        assertNull(repo.textoEnviado)
        assertEquals(AvisoPregunta(PreguntasViewModel.MENSAJE_ESCRIBE, true), vm.lista().avisos[1L])
    }

    @Test
    fun siLaTareaSeCerroSeBloqueaConElMotivo() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(tarea), ResultadoPreguntas.Error("Se terminó el plazo de esta tarea", cerrada = true))
        val vm = crear(repo)
        vm.cargar(8L, 1); advanceUntilIdle()

        vm.escribir(1L, "Un cuaderno")
        vm.enviarTexto(1L)
        advanceUntilIdle()

        assertFalse(vm.lista().tarea.abierta)
        assertEquals("Se terminó el plazo de esta tarea", vm.lista().tarea.motivoCierre)
    }

    @Test
    fun sinInternetAlEnviarAvisaYGuardaLoEscrito() = runTest(dispatcher) {
        val vm = crear(PreguntasFalsas(ResultadoPreguntas.Exito(tarea), ResultadoPreguntas.SinConexion))
        vm.cargar(8L, 1); advanceUntilIdle()

        vm.escribir(1L, "Un cuaderno")
        vm.enviarTexto(1L)
        advanceUntilIdle()

        assertEquals(PreguntasViewModel.MENSAJE_SIN_INTERNET, vm.lista().avisos[1L]?.texto)
        assertEquals("Un cuaderno", vm.lista().borradores[1L])
    }

    @Test
    fun grabarTerminarYEnviarUnaRespuestaConVoz() = runTest(dispatcher) {
        val repo = PreguntasFalsas(ResultadoPreguntas.Exito(tarea), ResultadoPreguntas.Exito(tarea))
        val grabadora = GrabadoraFalsa()
        val vm = crear(repo, grabadora)
        vm.cargar(8L, 1); advanceUntilIdle()

        vm.grabar(2L)
        assertEquals(2L, vm.lista().grabando)
        grabadora.duracionMs = 5_000
        vm.terminarGrabacion()
        assertTrue(2L in vm.lista().grabadas)

        vm.enviarAudio(2L)
        advanceUntilIdle()

        assertNotNull(repo.audioEnviado)
        assertFalse(2L in vm.lista().grabadas)
        assertEquals(PreguntasViewModel.MENSAJE_ENVIADA, vm.lista().avisos[2L]?.texto)
    }

    @Test
    fun unaGrabacionDeMenosDeUnSegundoNoSeGuarda() = runTest(dispatcher) {
        val grabadora = GrabadoraFalsa()
        val vm = crear(PreguntasFalsas(ResultadoPreguntas.Exito(tarea), ResultadoPreguntas.Exito(tarea)), grabadora)
        vm.cargar(8L, 1); advanceUntilIdle()

        vm.grabar(2L)
        grabadora.duracionMs = 300
        vm.terminarGrabacion()

        assertFalse(2L in vm.lista().grabadas)
        assertEquals(PreguntasViewModel.MENSAJE_SIN_AUDIO, vm.lista().avisos[2L]?.texto)
    }

    @Test
    fun alLlegarAlMaximoLaGrabacionSeDetieneSola() = runTest(dispatcher) {
        val grabadora = GrabadoraFalsa()
        val vm = crear(PreguntasFalsas(ResultadoPreguntas.Exito(tarea), ResultadoPreguntas.Exito(tarea)), grabadora)
        vm.cargar(8L, 1); advanceUntilIdle()

        vm.grabar(2L)
        grabadora.duracionMs = PreguntasViewModel.DURACION_MAXIMA_MS
        advanceTimeBy(PreguntasViewModel.INTERVALO_MS * 2)
        runCurrent()

        assertNull(vm.lista().grabando)
        assertTrue(2L in vm.lista().grabadas)
    }

    @Test
    fun conLaTareaCerradaNoSePuedeGrabar() = runTest(dispatcher) {
        val vm = crear(PreguntasFalsas(ResultadoPreguntas.Exito(tarea.copy(abierta = false)), ResultadoPreguntas.Exito(tarea)))
        vm.cargar(8L, 1); advanceUntilIdle()

        vm.grabar(2L)

        assertNull(vm.lista().grabando)
    }
}
