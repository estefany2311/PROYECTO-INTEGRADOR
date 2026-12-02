package com.proyecto.movil.viewmodel

import com.proyecto.movil.model.AudioRecibido
import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.model.ResultadoEnvio
import com.proyecto.movil.model.ResultadoLectura
import com.proyecto.movil.model.audio.AlmacenGrabaciones
import com.proyecto.movil.model.audio.Grabacion
import com.proyecto.movil.model.audio.IColaEnvios
import com.proyecto.movil.model.audio.IGrabadora
import com.proyecto.movil.model.audio.IReproductor
import com.proyecto.movil.model.repository.IAudioRepository
import com.proyecto.movil.model.repository.ILecturaRepository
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

// Pestaña Tareas: la lectura de una tarea por su asignacionId y la grabación que la lleva al backend
@OptIn(ExperimentalCoroutinesApi::class)
class LecturaDeTareaTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private class LecturasFalsas(private val deTarea: List<ResultadoLectura>) : ILecturaRepository {
        private val cola = deTarea.toMutableList()
        val tareasPedidas = mutableListOf<Long>()
        val nivelesPedidos = mutableListOf<Int>()
        override suspend fun obtenerLectura(nivelId: Int): ResultadoLectura {
            nivelesPedidos += nivelId
            return ResultadoLectura.SinLectura
        }
        override suspend fun obtenerLecturaDeTarea(asignacionId: Long): ResultadoLectura {
            tareasPedidas += asignacionId
            return if (cola.size > 1) cola.removeAt(0) else cola.first()
        }
    }

    // Una tarea de oralidad de Luana: va al nivel 3 (bloqueado en su mapa)
    private val fragmento = LecturaNivel(3, 4, "Caminando por el campo", "El campo estaba verde.", 1, null, true,
        "fragmento", 11L, "2026-12-05")

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun cargaElTextoDeLaTareaYNoElDelNivel() = runTest(dispatcher) {
        val repo = LecturasFalsas(listOf(ResultadoLectura.Exito(fragmento)))
        val vm = LecturaViewModel(repo)

        vm.cargarTarea(11L)
        advanceUntilIdle()

        assertEquals(LecturaUiState.Exito(fragmento), vm.uiState.value)
        assertEquals(listOf(11L), repo.tareasPedidas)
        assertTrue(repo.nivelesPedidos.isEmpty())
    }

    @Test
    fun siYaEstaCargadaNoLaVuelveAPedir() = runTest(dispatcher) {
        val repo = LecturasFalsas(listOf(ResultadoLectura.Exito(fragmento)))
        val vm = LecturaViewModel(repo)

        vm.cargarTarea(11L); advanceUntilIdle()
        vm.cargarTarea(11L); advanceUntilIdle()   // al volver con "Intentar de nuevo" o al grabar

        assertEquals(1, repo.tareasPedidas.size)
    }

    @Test
    fun unaTareaQueYaNoEstaPendienteMuestraElMotivoSinReintentar() = runTest(dispatcher) {
        val vm = LecturaViewModel(LecturasFalsas(listOf(ResultadoLectura.TareaCerrada("Esta tarea ya venció"))))

        vm.cargarTarea(11L); advanceUntilIdle()

        assertEquals(LecturaUiState.Error("Esta tarea ya venció", puedeReintentar = false), vm.uiState.value)
    }

    @Test
    fun sinInternetReintentaLaMismaTarea() = runTest(dispatcher) {
        val repo = LecturasFalsas(listOf(ResultadoLectura.ErrorConexion, ResultadoLectura.Exito(fragmento)))
        val vm = LecturaViewModel(repo)

        vm.cargarTarea(11L); advanceUntilIdle()
        assertTrue((vm.uiState.value as LecturaUiState.Error).puedeReintentar)
        vm.reintentar(); advanceUntilIdle()

        assertEquals(listOf(11L, 11L), repo.tareasPedidas)
        assertTrue(vm.uiState.value is LecturaUiState.Exito)
    }

    // ---- La grabación lleva la tarea al backend (y a la cola sin internet) ----

    private class Audios : IAudioRepository {
        val enviados = mutableListOf<Pair<Int, Long?>>()
        override suspend fun enviar(nivelId: Int, lecturaId: Long, archivo: File, alAvanzar: (Float) -> Unit) =
            ResultadoEnvio.SinConexion as ResultadoEnvio
        override suspend fun enviar(
            nivelId: Int, lecturaId: Long, origen: String, asignacionId: Long?, archivo: File, alAvanzar: (Float) -> Unit
        ): ResultadoEnvio {
            enviados += nivelId to asignacionId
            return ResultadoEnvio.Exito(AudioRecibido(70L, nivelId, lecturaId, 3_000, "procesando", origen))
        }
    }

    private class Cola : IColaEnvios {
        val programados = mutableListOf<Pair<Int, Long?>>()
        override fun programar(estudianteId: Long, nivelId: Int, lecturaId: Long) {}
        override fun programar(estudianteId: Long, nivelId: Int, lecturaId: Long, origen: String, asignacionId: Long?) {
            programados += nivelId to asignacionId
        }
        override fun cancelar(estudianteId: Long, nivelId: Int) {}
    }

    private object Quieta : IGrabadora {
        override val grabando = false
        override val nivelVoz = 0f
        override val duracionMs = 0L
        override fun iniciar(archivo: File) {}
        override fun detener(): Grabacion? = null
    }

    private object SinSonido : IReproductor {
        override val preparado = false
        override val reproduciendo = false
        override val posicionMs = 0L
        override fun preparar(archivo: File, alTerminar: () -> Unit) {}
        override fun reproducir() {}
        override fun pausar() {}
        override fun liberar() {}
    }

    private fun grabacion(internet: Boolean, audios: Audios, cola: Cola): GrabacionViewModel {
        val almacen = AlmacenGrabaciones(File(carpeta.root, "grabaciones"))
        val wav = File(carpeta.root, "temporal.wav").apply { writeBytes(ByteArray(44 + 32_000)) }
        almacen.guardar(8L, 3, Grabacion(wav, 1_000))
        return GrabacionViewModel(Quieta, almacen, { 8L }, SinSonido, audios, { cola }, { internet }).also {
            it.revisarGuardada(3)
        }
    }

    @Test
    fun alEnviarLaGrabacionLlevaLaTarea() = runTest(dispatcher) {
        val audios = Audios()
        val vm = grabacion(internet = true, audios, Cola())

        vm.enviar(3, 4L, "fragmento", 11L)
        advanceUntilIdle()

        assertEquals(listOf(3 to 11L), audios.enviados)
        assertEquals(GrabacionUiState.Enviada(70L), vm.uiState.value)
    }

    @Test
    fun sinInternetLaColaGuardaLaTarea() = runTest(dispatcher) {
        val cola = Cola()
        val vm = grabacion(internet = false, Audios(), cola)

        vm.enviar(3, 4L, "fragmento", 11L)
        advanceUntilIdle()

        assertEquals(listOf(3 to 11L), cola.programados)
    }

    @Test
    fun desdeElMapaNoSeMandaTarea() = runTest(dispatcher) {
        val audios = Audios()
        val vm = grabacion(internet = true, audios, Cola())

        vm.enviar(3, 4L, "fragmento")
        advanceUntilIdle()

        assertEquals(listOf(3 to null), audios.enviados)
    }
}
