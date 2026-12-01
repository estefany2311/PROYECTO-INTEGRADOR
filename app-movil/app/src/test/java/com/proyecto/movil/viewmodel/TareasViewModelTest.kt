package com.proyecto.movil.viewmodel

import com.proyecto.movil.model.ResultadoTareas
import com.proyecto.movil.model.Tarea
import com.proyecto.movil.model.repository.ITareasRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

// Pestaña Tareas: la lista, cuántas faltan y qué pasa si falla la red
@OptIn(ExperimentalCoroutinesApi::class)
class TareasViewModelTest {

    private class RepositorioFalso(respuestas: List<ResultadoTareas>) : ITareasRepository {
        private val cola = respuestas.toMutableList()
        var pedidos = 0
        override suspend fun tareas(): ResultadoTareas {
            pedidos++
            return if (cola.size > 1) cola.removeAt(0) else cola.first()
        }
    }

    private fun tarea(id: Long, estado: String) =
        Tarea(id, "Tarea $id", "lectura", "fragmento", "2026-12-05", estado, 2, 1, null, null, null, null, null)

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun cargaLaListaYCuentaLasPendientes() = runTest {
        val vm = TareasViewModel(RepositorioFalso(listOf(ResultadoTareas.Exito(listOf(
            tarea(1, "pendiente"), tarea(2, "vencida"), tarea(3, "pendiente"), tarea(4, "calificada"))))))

        assertEquals(TareasUiState.Cargando, vm.uiState.value)
        vm.cargar()
        advanceUntilIdle()

        assertEquals(4, (vm.uiState.value as TareasUiState.Lista).tareas.size)
        assertEquals(2, vm.pendientes.value)
    }

    @Test
    fun sinInternetMuestraUnMensajeAmableConReintentar() = runTest {
        val repo = RepositorioFalso(listOf(ResultadoTareas.SinConexion, ResultadoTareas.Exito(listOf(tarea(1, "pendiente")))))
        val vm = TareasViewModel(repo)

        vm.cargar()
        advanceUntilIdle()
        val error = vm.uiState.value as TareasUiState.Error
        assertEquals(TareasViewModel.MENSAJE_SIN_CONEXION, error.mensaje)
        assertTrue(error.puedeReintentar)
        assertEquals(0, vm.pendientes.value)

        vm.cargar()
        advanceUntilIdle()
        assertTrue(vm.uiState.value is TareasUiState.Lista)
        assertEquals(1, vm.pendientes.value)
    }

    @Test
    fun siYaHabiaListaUnFalloDeRedLaConserva() = runTest {
        val vm = TareasViewModel(RepositorioFalso(listOf(ResultadoTareas.Exito(listOf(tarea(1, "pendiente"))), ResultadoTareas.SinConexion)))

        vm.cargar(); advanceUntilIdle()
        vm.cargar(); advanceUntilIdle()

        assertEquals(1, (vm.uiState.value as TareasUiState.Lista).tareas.size)
        assertEquals(1, vm.pendientes.value)
    }

    @Test
    fun conLaSesionVencidaNoOfreceReintentar() = runTest {
        val vm = TareasViewModel(RepositorioFalso(listOf(ResultadoTareas.SesionVencida)))

        vm.cargar(); advanceUntilIdle()

        val error = vm.uiState.value as TareasUiState.Error
        assertFalse(error.puedeReintentar)
    }
}
