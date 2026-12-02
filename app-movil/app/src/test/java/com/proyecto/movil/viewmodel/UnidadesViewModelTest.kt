package com.proyecto.movil.viewmodel

import com.proyecto.movil.model.Ejercicio
import com.proyecto.movil.model.EjerciciosNivel
import com.proyecto.movil.model.Habilidad
import com.proyecto.movil.model.LeccionMapa
import com.proyecto.movil.model.ResultadoEjercicios
import com.proyecto.movil.model.ResultadoLeccion
import com.proyecto.movil.model.Unidad
import com.proyecto.movil.model.repository.IEjercicioRepository
import com.proyecto.movil.model.repository.IUnidadesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

// Fase 3: unidades del mapa, "Mis habilidades" y el resultado de una práctica
@OptIn(ExperimentalCoroutinesApi::class)
class UnidadesViewModelTest {

    private class RepositorioFalso(
        var unidades: List<Unidad>? = null,
        var habilidades: List<Habilidad>? = null,
        var resultado: ResultadoLeccion? = null
    ) : IUnidadesRepository {
        val enviados = mutableListOf<Pair<Long, Int>>()
        override suspend fun unidades() = unidades
        override suspend fun habilidades() = habilidades
        override suspend fun enviarResultado(leccionId: Long, aciertos: Int): ResultadoLeccion? {
            enviados += leccionId to aciertos
            return resultado
        }
    }

    private val verbos = Unidad(1, 2, "Verbos", "verbos", listOf(
        LeccionMapa(101, 1, "Práctica 1", "completado", 2), LeccionMapa(102, 2, "Práctica 2", "desbloqueado", 0),
        LeccionMapa(103, 3, "Práctica 3", "bloqueado", 0)))

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun cargaLasUnidadesConSuEstado() = runTest {
        val vm = UnidadesViewModel(RepositorioFalso(unidades = listOf(verbos)))

        vm.cargar(); advanceUntilIdle()

        val lecciones = vm.unidades.value.single().lecciones!!
        assertTrue(lecciones[0].completada)
        assertTrue(lecciones[1].disponible)
        assertTrue(lecciones[2].bloqueada)
    }

    @Test
    fun sinInternetElMapaSigueSinSeccionesOConLasQueTenia() = runTest {
        val repo = RepositorioFalso(unidades = null)
        val vm = UnidadesViewModel(repo)

        vm.cargar(); advanceUntilIdle()
        assertTrue(vm.unidades.value.isEmpty())

        repo.unidades = listOf(verbos)
        vm.cargar(); advanceUntilIdle()
        repo.unidades = null
        vm.cargar(); advanceUntilIdle()
        assertEquals(listOf(verbos), vm.unidades.value)
    }

    @Test
    fun cargaMisHabilidades() = runTest {
        val vm = UnidadesViewModel(RepositorioFalso(habilidades = listOf(Habilidad("verbos", "Verbos", 0, false, "Desde 5.º grado"))))

        vm.cargarHabilidades(); advanceUntilIdle()

        assertFalse(vm.habilidades.value.single().disponible)
    }

    @Test
    fun alTerminarLaPracticaSeEnvianLosAciertosUnaVez() = runTest {
        val repo = RepositorioFalso(resultado = ResultadoLeccion(102, 4, 5, 2, true, 2, 103, "Práctica 3"))
        val vm = ResultadoPracticaViewModel(repo)

        vm.enviar(102, 4, 5)
        vm.enviar(102, 4, 5)        // otra vez mientras se envía: no se duplica
        advanceUntilIdle()
        vm.enviar(102, 4, 5)        // ya listo: tampoco

        assertEquals(listOf(102L to 4), repo.enviados)
        assertEquals(2, (vm.estado.value as ResultadoPracticaUiState.Listo).resultado.estrellas)
    }

    @Test
    fun siNoSePudoGuardarSePuedeReintentar() = runTest {
        val repo = RepositorioFalso(resultado = null)
        val vm = ResultadoPracticaViewModel(repo)

        vm.enviar(102, 3, 5); advanceUntilIdle()
        assertEquals(ResultadoPracticaUiState.Error(3, 5), vm.estado.value)

        repo.resultado = ResultadoLeccion(102, 3, 5, 1, true, 1, null, null)
        vm.enviar(102, 3, 5); advanceUntilIdle()
        assertTrue(vm.estado.value is ResultadoPracticaUiState.Listo)
        assertEquals(2, repo.enviados.size)
    }

    // ---- LeccionViewModel con una lección de práctica ----

    private class EjerciciosDeLeccion(private val ejercicios: List<Ejercicio>?) : IEjercicioRepository {
        val pedidas = mutableListOf<Long>()
        override suspend fun obtenerEjercicios(nivelId: Int, usarGuardados: Boolean) = ResultadoEjercicios.Error
        override suspend fun obtenerEjerciciosDeLeccion(leccionId: Long): ResultadoEjercicios {
            pedidas += leccionId
            return ejercicios?.let { ResultadoEjercicios.Exito(EjerciciosNivel(0, null, null, it)) } ?: ResultadoEjercicios.Error
        }
    }

    private val conjuga = Ejercicio(1, "antes", "elige_forma", "Elige la forma correcta: Ayer yo ____ (cantar).",
        listOf("canto", "canté", "cantaré"), "canté")
    private val clasifica = Ejercicio(2, "antes", "clasifica", "¿La palabra árbol es aguda, grave o esdrújula?",
        listOf("aguda", "grave", "esdrújula"), "grave")

    @Test
    fun unaLeccionDePracticaCargaSusEjerciciosYCuentaLosAciertos() = runTest {
        val repo = EjerciciosDeLeccion(listOf(clasifica, conjuga))
        val vm = LeccionViewModel(repo)

        vm.cargarLeccion(102); advanceUntilIdle()
        vm.cargarLeccion(102); advanceUntilIdle()    // al girar la tablet no se pide otra vez
        assertEquals(listOf(102L), repo.pedidas)
        assertEquals(listOf(conjuga, clasifica), vm.uiState.value.ejercicios)

        vm.elegir(1); vm.comprobar(); vm.continuar()   // canté: bien
        vm.elegir(0); vm.comprobar(); vm.continuar()   // aguda: mal
        val s = vm.uiState.value
        assertTrue(s.terminado)
        assertFalse(s.saltada)
        assertEquals(1, s.aciertos)
    }

    @Test
    fun saltarUnaPracticaQuedaMarcado() = runTest {
        val vm = LeccionViewModel(EjerciciosDeLeccion(listOf(conjuga)))

        vm.cargarLeccion(102); advanceUntilIdle()
        vm.saltar()

        assertTrue(vm.uiState.value.terminado)
        assertTrue(vm.uiState.value.saltada)
    }

    @Test
    fun siLaLeccionNoLlegaTerminaSinEjercicios() = runTest {
        val vm = LeccionViewModel(EjerciciosDeLeccion(null))

        vm.cargarLeccion(102); advanceUntilIdle()

        assertTrue(vm.uiState.value.terminado)
        assertTrue(vm.uiState.value.ejercicios.isEmpty())
    }
}
