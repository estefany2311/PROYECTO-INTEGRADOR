package com.proyecto.movil.viewmodel

import com.proyecto.movil.model.Racha
import com.proyecto.movil.model.repository.IRachaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RachaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // Devuelve en orden las respuestas que se le den (la última se repite)
    private class RepositorioFalso(val respuestas: List<Result<Racha>>) : IRachaRepository {
        var llamadas = 0
        override suspend fun racha(): Result<Racha> = respuestas[minOf(llamadas++, respuestas.lastIndex)]
    }

    @Test
    fun alCargarMuestraLaRacha() = runTest {
        val vm = RachaViewModel(RepositorioFalso(listOf(Result.success(Racha(4, true)))))

        vm.cargar()
        advanceUntilIdle()

        assertEquals(Racha(4, true), vm.racha.value)
    }

    @Test
    fun sinConexionLaPrimeraVezNoSeMuestra() = runTest {
        val vm = RachaViewModel(RepositorioFalso(listOf(Result.failure(Exception("sin red")))))

        vm.cargar()
        advanceUntilIdle()

        assertNull(vm.racha.value)
    }

    @Test
    fun sinConexionSeQuedaLaUltima() = runTest {
        val vm = RachaViewModel(RepositorioFalso(listOf(Result.success(Racha(2, false)), Result.failure(Exception("sin red")))))

        vm.cargar()
        advanceUntilIdle()
        vm.cargar()
        advanceUntilIdle()

        assertEquals(Racha(2, false), vm.racha.value)
    }
}
