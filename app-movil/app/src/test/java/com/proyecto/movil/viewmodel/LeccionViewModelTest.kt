package com.proyecto.movil.viewmodel

import com.proyecto.movil.model.Ejercicio
import com.proyecto.movil.model.EjerciciosNivel
import com.proyecto.movil.model.ResultadoEjercicios
import com.proyecto.movil.model.audio.IPronunciador
import com.proyecto.movil.model.repository.IEjercicioRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

// Lección interactiva: comprobar, acierto, error, combo y saltar
@OptIn(ExperimentalCoroutinesApi::class)
class LeccionViewModelTest {

    private class RepositorioFalso(private val resultado: ResultadoEjercicios) : IEjercicioRepository {
        val pedidos = mutableListOf<Pair<Int, Boolean>>()
        override suspend fun obtenerEjercicios(nivelId: Int, usarGuardados: Boolean): ResultadoEjercicios {
            pedidos += nivelId to usarGuardados
            return resultado
        }
    }

    private class PronunciadorFalso : IPronunciador {
        val dichas = mutableListOf<String>()
        override fun decir(palabra: String) { dichas += palabra }
    }

    private val formaPalabra = Ejercicio(1, "antes", "forma_palabra", "Forma la palabra", listOf("ma", "lla"), "llama")
    private val completa = Ejercicio(2, "antes", "completa", "Mi gato es ____ y suave.", listOf("verde", "gris", "pelota"), "gris")
    private val ordena = Ejercicio(3, "antes", "ordena_oracion", "Ordena la oración", listOf("gato", "Tengo", "un"), "Tengo un gato")
    private val pregunta1 = Ejercicio(1, "despues", "opcion_multiple", "¿Quién soy?", listOf("el cóndor", "la llama", "el gato"), "la llama")
    private val pregunta2 = Ejercicio(2, "despues", "opcion_multiple", "¿Qué hace?", listOf("canta", "escupe", "vuela"), "escupe")
    private val pregunta3 = Ejercicio(3, "despues", "opcion_multiple", "¿Dónde vive?", listOf("en los Andes", "en el mar"), "en los Andes")

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun lecc(vararg ejercicios: Ejercicio, pronunciador: IPronunciador? = null): Pair<RepositorioFalso, LeccionViewModel> {
        val repo = RepositorioFalso(ResultadoEjercicios.Exito(EjerciciosNivel(1, "base", 5L, ejercicios.toList())))
        return repo to LeccionViewModel(repo, pronunciador)
    }

    @Test
    fun cargaSoloLosDelMomentoYEnOrden() = runTest {
        val (repo, vm) = lecc(pregunta2, completa, pregunta1)
        vm.cargar(1, "despues")
        advanceUntilIdle()

        val s = vm.uiState.value
        assertFalse(s.cargando)
        assertEquals(listOf(pregunta1, pregunta2), s.ejercicios)
        assertFalse(s.terminado)
        // Después de leer se usan los ejercicios guardados (mismo texto que leyó)
        assertEquals(listOf(1 to true), repo.pedidos)
    }

    @Test
    fun antesDeLeerSeAgregaEscuchaYElige() = runTest {
        val (_, vm) = lecc(formaPalabra, completa, ordena)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(4, s.ejercicios.size)
        val escucha = s.ejercicios.last()
        assertEquals(Ejercicio.ESCUCHA_ELIGE, escucha.tipo)
        assertEquals("llama", escucha.respuesta)
        assertTrue(escucha.opciones!!.contains("llama"))
        assertTrue(escucha.opciones!!.size in 3..4)
    }

    @Test
    fun sinEjerciciosOConErrorLaLeccionTerminaSola() = runTest {
        val vacio = LeccionViewModel(RepositorioFalso(ResultadoEjercicios.Exito(EjerciciosNivel(1, null, null, emptyList()))))
        val conError = LeccionViewModel(RepositorioFalso(ResultadoEjercicios.Error))
        vacio.cargar(1, "antes")
        conError.cargar(1, "despues")
        advanceUntilIdle()

        assertTrue(vacio.uiState.value.terminado)
        assertTrue(conError.uiState.value.terminado)
    }

    @Test
    fun sinElegirNoSePuedeComprobar() = runTest {
        val (_, vm) = lecc(pregunta1)
        vm.cargar(1, "despues")
        advanceUntilIdle()

        assertFalse(vm.uiState.value.puedeComprobar)
        vm.comprobar()
        assertEquals(EstadoRespuesta.RESPONDIENDO, vm.uiState.value.estado)
    }

    @Test
    fun unaRespuestaCorrectaSumaAcierto() = runTest {
        val (_, vm) = lecc(pregunta1)
        vm.cargar(1, "despues")
        advanceUntilIdle()

        vm.elegir(0)
        vm.elegir(1)             // cambia de opinión: en opción múltiple vale la última
        vm.comprobar()

        val s = vm.uiState.value
        assertEquals(EstadoRespuesta.CORRECTO, s.estado)
        assertEquals(1, s.aciertos)
        assertEquals(1, s.combo)
        assertEquals(1f, s.progreso)
    }

    @Test
    fun unErrorReiniciaElComboYNoSumaAcierto() = runTest {
        val (_, vm) = lecc(pregunta1, pregunta2)
        vm.cargar(1, "despues")
        advanceUntilIdle()

        vm.elegir(1); vm.comprobar(); vm.continuar()
        vm.elegir(0); vm.comprobar()

        val s = vm.uiState.value
        assertEquals(EstadoRespuesta.INCORRECTO, s.estado)
        assertEquals(1, s.aciertos)
        assertEquals(0, s.combo)
        // Ya respondida no se puede cambiar
        vm.elegir(1)
        assertEquals(listOf(0), vm.uiState.value.seleccion)
    }

    @Test
    fun tresAciertosSeguidosMuestranCombo() = runTest {
        val (_, vm) = lecc(pregunta1, pregunta2, pregunta3)
        vm.cargar(1, "despues")
        advanceUntilIdle()

        vm.elegir(1); vm.comprobar()
        assertFalse(vm.uiState.value.mostrarCombo)
        vm.continuar(); vm.elegir(1); vm.comprobar()
        assertFalse(vm.uiState.value.mostrarCombo)
        vm.continuar(); vm.elegir(0); vm.comprobar()

        assertTrue(vm.uiState.value.mostrarCombo)
        assertEquals(3, vm.uiState.value.combo)
        vm.continuar()
        assertTrue(vm.uiState.value.terminado)
    }

    @Test
    fun formaLaPalabraTocandoLasSilabasEnOrden() = runTest {
        val (_, vm) = lecc(formaPalabra)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        vm.elegir(0)                                  // "ma"
        assertFalse(vm.uiState.value.puedeComprobar)  // faltan sílabas
        vm.quitar(0)                                  // la devuelve abajo
        vm.elegir(1); vm.elegir(0)                    // "lla" + "ma"
        assertEquals("llama", vm.uiState.value.respuestaDada)
        vm.comprobar()

        assertEquals(EstadoRespuesta.CORRECTO, vm.uiState.value.estado)
    }

    @Test
    fun ordenaLaOracionEnDesordenEsError() = runTest {
        val (_, vm) = lecc(ordena)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        vm.elegir(0); vm.elegir(1); vm.elegir(2)      // "gato Tengo un"
        vm.elegir(0)                                  // repetir una ficha no hace nada
        assertEquals(3, vm.uiState.value.seleccion.size)
        vm.comprobar()

        assertEquals(EstadoRespuesta.INCORRECTO, vm.uiState.value.estado)
    }

    @Test
    fun saltarTerminaLaLeccion() = runTest {
        val (_, vm) = lecc(pregunta1, pregunta2)
        vm.cargar(1, "despues")
        advanceUntilIdle()

        vm.saltar()

        assertTrue(vm.uiState.value.terminado)
        assertEquals(0, vm.uiState.value.aciertos)
    }

    @Test
    fun escuchaYEligeDiceLaPalabraConElPronunciador() = runTest {
        val voz = PronunciadorFalso()
        val (_, vm) = lecc(formaPalabra, completa, ordena, pronunciador = voz)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        vm.escuchar()                                  // en "forma la palabra" no dice nada
        repeat(3) { vm.elegir(0); vm.elegir(1); vm.elegir(2); vm.comprobar(); vm.continuar() }
        vm.escuchar()

        assertEquals(Ejercicio.ESCUCHA_ELIGE, vm.uiState.value.actual?.tipo)
        assertEquals(listOf("llama"), voz.dichas)
    }

    @Test
    fun noSeVuelveAPedirAlGirarLaTablet() = runTest {
        val (repo, vm) = lecc(pregunta1)
        vm.cargar(1, "despues")
        advanceUntilIdle()
        vm.elegir(1)
        vm.cargar(1, "despues")
        advanceUntilIdle()

        assertEquals(1, repo.pedidos.size)
        assertEquals(listOf(1), vm.uiState.value.seleccion)
    }

    @Test
    fun escuchaYEligeNecesitaPalabrasSuficientes() {
        assertNull(LeccionViewModel.armarEscuchaElige(listOf(formaPalabra)))
        assertEquals(
            LeccionViewModel.armarEscuchaElige(listOf(formaPalabra, completa, ordena)),
            LeccionViewModel.armarEscuchaElige(listOf(formaPalabra, completa, ordena))
        )
    }
}
