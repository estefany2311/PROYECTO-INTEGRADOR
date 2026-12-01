package com.proyecto.movil.viewmodel

import com.proyecto.movil.model.ImagenFragmento
import com.proyecto.movil.model.repository.IImagenesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImagenesViewModelTest {

    private class RepositorioFalso(private val imagenes: List<ImagenFragmento>) : IImagenesRepository {
        val pedidas = mutableListOf<Long>()
        override suspend fun imagenes(asignacionId: Long): List<ImagenFragmento> {
            pedidas += asignacionId
            return imagenes
        }
    }

    private val dos = listOf(
        ImagenFragmento(7, 1, 3, "pequena", 400, 300, "u7"),
        ImagenFragmento(9, 2, 3, "grande", 800, 600, "u9")
    )

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun cargaLasImagenesDeLaTarea() = runTest {
        val repo = RepositorioFalso(dos)
        val vm = ImagenesViewModel(repo)

        vm.cargar(12L)
        advanceUntilIdle()

        assertEquals(dos, vm.imagenes.value)
        assertEquals(listOf(12L), repo.pedidas)
    }

    @Test
    fun sinTareaNoPideNadaYNoHayImagenes() = runTest {
        val repo = RepositorioFalso(dos)
        val vm = ImagenesViewModel(repo)

        vm.cargar(null)
        advanceUntilIdle()

        assertTrue(vm.imagenes.value.isEmpty())
        assertTrue(repo.pedidas.isEmpty())
    }

    @Test
    fun siElRepositorioNoTraeNadaLaListaQuedaVacia() = runTest {
        val vm = ImagenesViewModel(RepositorioFalso(emptyList()))

        vm.cargar(12L)
        advanceUntilIdle()

        assertTrue(vm.imagenes.value.isEmpty())
    }

    @Test
    fun noSeVuelveAPedirLaMismaTarea() = runTest {
        val repo = RepositorioFalso(dos)
        val vm = ImagenesViewModel(repo)

        vm.cargar(12L); advanceUntilIdle()
        vm.cargar(12L); advanceUntilIdle()

        assertEquals(1, repo.pedidas.size)
    }
}
