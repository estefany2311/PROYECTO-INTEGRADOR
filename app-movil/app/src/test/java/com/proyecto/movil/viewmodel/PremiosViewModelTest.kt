package com.proyecto.movil.viewmodel

import com.proyecto.movil.model.Cofre
import com.proyecto.movil.model.CompraPremio
import com.proyecto.movil.model.Desafio
import com.proyecto.movil.model.Insignia
import com.proyecto.movil.model.Premios
import com.proyecto.movil.model.ResultadoCompra
import com.proyecto.movil.model.local.IAlmacenCelebraciones
import com.proyecto.movil.model.local.YaCelebrado
import com.proyecto.movil.model.repository.IPremiosRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

// Fase 4: hojitas, cofre, protector y la celebración al volver al mapa (sin repetirla)
@OptIn(ExperimentalCoroutinesApi::class)
class PremiosViewModelTest {

    private class RepositorioFalso(var premios: Premios?) : IPremiosRepository {
        var cofre: ResultadoCompra = ResultadoCompra.SinConexion
        var protector: ResultadoCompra = ResultadoCompra.SinConexion
        var compras = 0
        override suspend fun premios() = premios
        override suspend fun abrirCofre(): ResultadoCompra { compras++; return cofre }
        override suspend fun comprarProtector(): ResultadoCompra { compras++; return protector }
    }

    private class AlmacenEnMemoria : IAlmacenCelebraciones {
        val guardado = mutableMapOf<Long, YaCelebrado>()
        override fun leer(estudianteId: Long) = guardado[estudianteId]
        override fun guardar(estudianteId: Long, visto: YaCelebrado) { guardado[estudianteId] = visto }
    }

    private val hoy = "2026-12-01"

    private fun premios(
        racha: Int = 2, practicoHoy: Boolean = true, hojas: Int = 0, completos: Boolean = false,
        insignias: Set<Int> = emptySet(), protectores: Int = 0
    ) = Premios(
        hojas, racha, practicoHoy, protectores, 30,
        listOf(Desafio("leer", "Lee 1 lectura", if (completos) 1 else 0, 1, completos),
            Desafio("estrellas", "Gana 3 estrellas", if (completos) 3 else 1, 3, completos),
            Desafio("leer_dos", "Lee 2 lecturas", if (completos) 2 else 0, 2, completos)),
        Cofre(completos, false, 15),
        listOf(3, 7, 15, 30).map { Insignia("racha:$it", if (it == 7) "Una semana" else "$it días", it, it, it in insignias, null) },
        emptyList()
    )

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: RepositorioFalso, almacen: AlmacenEnMemoria = AlmacenEnMemoria()) =
        PremiosViewModel(repo, almacen, { 8L }, { hoy })

    @Test
    fun cargaLasHojitasYLosDesafios() = runTest {
        val vm = vm(RepositorioFalso(premios(hojas = 35)))

        vm.cargar(); advanceUntilIdle()

        assertEquals(35, vm.premios.value!!.hojas)
        assertEquals(3, vm.premios.value!!.desafios!!.size)
    }

    @Test
    fun sinInternetNoSeMuestraNadaNuevo() = runTest {
        val vm = vm(RepositorioFalso(null))

        vm.cargar(celebrar = true); advanceUntilIdle()

        assertNull(vm.premios.value)
        assertNull(vm.celebracion.value)
    }

    @Test
    fun laPrimeraVezNoCelebraSoloGuarda() = runTest {
        val almacen = AlmacenEnMemoria()
        val vm = vm(RepositorioFalso(premios(racha = 5, insignias = setOf(3))), almacen)

        vm.cargar(celebrar = true); advanceUntilIdle()

        assertNull(vm.celebracion.value)
        assertEquals(YaCelebrado(5, setOf("racha:3"), null), almacen.guardado[8L])
    }

    @Test
    fun alSubirLaRachaCelebraUnaSolaVez() = runTest {
        val almacen = AlmacenEnMemoria().apply { guardado[8L] = YaCelebrado(2, emptySet(), null) }
        val repo = RepositorioFalso(premios(racha = 3, insignias = emptySet()))
        val vm = vm(repo, almacen)

        vm.cargar(celebrar = true); advanceUntilIdle()
        assertEquals(TipoCelebracion.RACHA, vm.celebracion.value?.tipo)
        assertEquals("¡Tu racha subió a 3 días!", vm.celebracion.value?.titulo)

        vm.cerrarCelebracion()
        vm.cargar(celebrar = true); advanceUntilIdle()
        assertNull(vm.celebracion.value)
    }

    @Test
    fun unaInsigniaNuevaSeCelebraPrimero() = runTest {
        val almacen = AlmacenEnMemoria().apply { guardado[8L] = YaCelebrado(6, setOf("racha:3"), null) }
        val vm = vm(RepositorioFalso(premios(racha = 7, insignias = setOf(3, 7))), almacen)

        vm.cargar(celebrar = true); advanceUntilIdle()

        val c = vm.celebracion.value!!
        assertEquals(TipoCelebracion.INSIGNIA, c.tipo)
        assertEquals("¡Ganaste una insignia: Una semana!", c.titulo)
    }

    @Test
    fun losDesafiosCompletosSeCelebranUnaVezPorDia() = runTest {
        val almacen = AlmacenEnMemoria().apply { guardado[8L] = YaCelebrado(2, emptySet(), "2026-11-30") }
        val vm = vm(RepositorioFalso(premios(racha = 2, completos = true)), almacen)

        vm.cargar(celebrar = true); advanceUntilIdle()
        assertEquals(TipoCelebracion.DESAFIOS, vm.celebracion.value?.tipo)
        vm.cerrarCelebracion()
        vm.cargar(celebrar = true); advanceUntilIdle()

        assertNull(vm.celebracion.value)
        assertEquals(hoy, almacen.guardado[8L]!!.desafiosDel)
    }

    @Test
    fun enLogrosNoSeCelebraNiSeGastaLaCelebracion() = runTest {
        val almacen = AlmacenEnMemoria().apply { guardado[8L] = YaCelebrado(2, emptySet(), null) }
        val vm = vm(RepositorioFalso(premios(racha = 3)), almacen)

        vm.cargar(celebrar = false); advanceUntilIdle()
        assertNull(vm.celebracion.value)
        assertEquals(2, almacen.guardado[8L]!!.racha)

        vm.cargar(celebrar = true); advanceUntilIdle()
        assertEquals(TipoCelebracion.RACHA, vm.celebracion.value?.tipo)
    }

    @Test
    fun alAbrirElCofreMuestraLasHojitasYActualiza() = runTest {
        val repo = RepositorioFalso(premios(completos = true, hojas = 0))
        repo.cofre = ResultadoCompra.Exito(CompraPremio(true, 15, 15, 0))
        val vm = vm(repo)
        vm.cargar(); advanceUntilIdle()

        repo.premios = premios(completos = true, hojas = 15)
        vm.abrirCofre()
        vm.abrirCofre()        // dos toques seguidos: una sola compra
        advanceUntilIdle()

        assertEquals(1, repo.compras)
        assertEquals(15, vm.cofreGanado.value)
        assertEquals(15, vm.premios.value!!.hojas)
        vm.animacionCofreVista()
        assertNull(vm.cofreGanado.value)
    }

    @Test
    fun siLeFaltanHojitasDiceElMotivo() = runTest {
        val repo = RepositorioFalso(premios(hojas = 10))
        repo.protector = ResultadoCompra.Rechazo("Te faltan hojitas: el protector cuesta 30")
        val vm = vm(repo)

        vm.comprarProtector(); advanceUntilIdle()

        assertEquals("Te faltan hojitas: el protector cuesta 30", vm.mensaje.value)
        vm.cerrarMensaje()
        assertNull(vm.mensaje.value)
    }

    @Test
    fun puedeComprarProtectorSoloConHojitasYSinOtroGuardado() {
        assertTrue(premios(hojas = 30).puedeComprarProtector)
        assertFalse(premios(hojas = 29).puedeComprarProtector)
        assertFalse(premios(hojas = 80, protectores = 1).puedeComprarProtector)
    }
}
