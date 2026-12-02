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

    // Fase 2: los ejercicios ya llegan mezclados del backend; la app no agrega otros
    @Test
    fun antesDeLeerUsaLosQueMandaElBackendEnSuOrden() = runTest {
        val (_, vm) = lecc(ordena, formaPalabra, completa)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        assertEquals(listOf(formaPalabra, completa, ordena), vm.uiState.value.ejercicios)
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

    private val escucha = Ejercicio(4, "antes", "escucha_elige", "Escucha y elige la palabra", listOf("gato", "llama", "sol"), "llama")

    @Test
    fun escuchaYEligeDiceLaPalabraConElPronunciador() = runTest {
        val voz = PronunciadorFalso()
        val (_, vm) = lecc(formaPalabra, escucha, pronunciador = voz)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        vm.escuchar()                                  // en "forma la palabra" no dice nada
        vm.elegir(1); vm.elegir(0); vm.comprobar(); vm.continuar()
        vm.escuchar()
        vm.elegir(1); vm.comprobar()

        assertEquals(listOf("llama"), voz.dichas)
        assertEquals(EstadoRespuesta.CORRECTO, vm.uiState.value.estado)
    }

    // ---------- Fase 2: tipos nuevos ----------

    private val paresRima = Ejercicio(1, "antes", "pares", "Une las palabras que riman",
        listOf("gato=pato", "sol=col", "mesa=fresa"), "gato=pato|sol=col|mesa=fresa")
    private val armaPlural = Ejercicio(2, "antes", "arma_oracion", "Escríbela en plural: El niño juega.",
        listOf("Los", "niños", "juegan", "El", "juega"), "Los niños juegan")
    private val dictado = Ejercicio(3, "antes", "dictado", "Mi perro come",
        listOf("come", "Mi", "perro", "pera"), "Mi perro come")
    private val eligeForma = Ejercicio(4, "antes", "elige_forma", "Elige la forma correcta: Ayer yo ____ (cantar).",
        listOf("canto", "canté", "cantaré"), "canté")
    private val clasifica = Ejercicio(5, "antes", "clasifica", "¿La palabra árbol es aguda, grave o esdrújula?",
        listOf("aguda", "grave", "esdrújula"), "grave")
    private val corrige = Ejercicio(6, "antes", "corrige", "¿Cuál oración está bien escrita?",
        listOf("hoy hace calor.", "Hoy hace calor.", "Hoy hace calor"), "Hoy hace calor.")

    private class VozConVelocidad : IPronunciador {
        val dichas = mutableListOf<Pair<String, Boolean>>()
        override fun decir(palabra: String) { dichas += palabra to false }
        override fun decir(texto: String, lento: Boolean) { dichas += texto to lento }
    }

    @Test
    fun losParesSeUnenYAlTerminarEstaCorrecto() = runTest {
        val (_, vm) = lecc(paresRima)
        vm.cargar(1, "antes")
        advanceUntilIdle()
        val inicio = vm.uiState.value.pares
        assertEquals(setOf(0, 1, 2), inicio.izquierda.toSet())
        assertEquals(setOf(0, 1, 2), inicio.derecha.toSet())
        assertFalse(vm.uiState.value.puedeComprobar)              // en pares no hay COMPROBAR

        vm.elegirIzquierda(0); vm.elegirDerecha(1)                // gato con col: no es pareja
        assertEquals(0 to 1, vm.uiState.value.pares.fallo)
        assertTrue(vm.uiState.value.pares.hechos.isEmpty())
        vm.limpiarFallo()
        assertNull(vm.uiState.value.pares.fallo)

        vm.elegirDerecha(0); vm.elegirIzquierda(0)                // en cualquier orden
        vm.elegirIzquierda(1); vm.elegirDerecha(1)
        assertEquals(EstadoRespuesta.RESPONDIENDO, vm.uiState.value.estado)
        vm.elegirIzquierda(2); vm.elegirDerecha(2)

        val s = vm.uiState.value
        assertEquals(setOf(0, 1, 2), s.pares.hechos)
        assertEquals(EstadoRespuesta.CORRECTO, s.estado)
        assertEquals(1, s.aciertos)
    }

    @Test
    fun armaLaOracionConDistractoresNoObligaAUsarTodasLasFichas() = runTest {
        val (_, vm) = lecc(armaPlural)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        vm.elegir(0); vm.elegir(1)
        assertTrue(vm.uiState.value.puedeComprobar)
        vm.elegir(2)
        assertEquals("Los niños juegan", vm.uiState.value.respuestaDada)
        vm.comprobar()

        assertEquals(EstadoRespuesta.CORRECTO, vm.uiState.value.estado)
    }

    @Test
    fun armaLaOracionConUnDistractorEsError() = runTest {
        val (_, vm) = lecc(armaPlural)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        vm.elegir(0); vm.elegir(1); vm.elegir(4)                  // "Los niños juega"
        vm.comprobar()

        assertEquals(EstadoRespuesta.INCORRECTO, vm.uiState.value.estado)
        assertEquals("Los niños juegan", vm.uiState.value.respuestaCorrecta)
    }

    @Test
    fun elDictadoSeEscuchaNormalOLentoYSeArmaConFichas() = runTest {
        val voz = VozConVelocidad()
        val (_, vm) = lecc(dictado, pronunciador = voz)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        vm.escuchar()
        vm.escuchar(lento = true)
        assertEquals(listOf("Mi perro come" to false, "Mi perro come" to true), voz.dichas)

        vm.elegir(1); vm.elegir(2); vm.elegir(0)
        vm.comprobar()
        assertEquals(EstadoRespuesta.CORRECTO, vm.uiState.value.estado)
    }

    @Test
    fun noPuedoEscucharCambiaElDictadoPorUnoSinAudio() = runTest {
        val voz = VozConVelocidad()
        val (_, vm) = lecc(dictado, eligeForma, pronunciador = voz)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        vm.elegir(3)
        vm.noPuedoEscuchar()

        val s = vm.uiState.value
        val cambiado = s.actual!!
        assertEquals(Ejercicio.ORDENA_ORACION, cambiado.tipo)
        assertEquals("Mi perro come", cambiado.respuesta)
        assertEquals(listOf("Mi", "perro", "come").sorted(), cambiado.opciones!!.sorted())   // sin el distractor
        assertTrue(s.seleccion.isEmpty())
        assertEquals(2, s.ejercicios.size)
        vm.escuchar()
        assertTrue(voz.dichas.isEmpty())                          // ya no hay audio
    }

    @Test
    fun eligeClasificaYCorrigeSeRespondenComoOpcionMultiple() = runTest {
        val (_, vm) = lecc(eligeForma, clasifica, corrige)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        vm.elegir(1); vm.comprobar()                              // canté
        assertEquals(EstadoRespuesta.CORRECTO, vm.uiState.value.estado)
        vm.continuar(); vm.elegir(0); vm.comprobar()              // aguda: no
        assertEquals(EstadoRespuesta.INCORRECTO, vm.uiState.value.estado)
        vm.continuar(); vm.elegir(1); vm.comprobar()              // Hoy hace calor.
        assertEquals(EstadoRespuesta.CORRECTO, vm.uiState.value.estado)
        assertEquals(2, vm.uiState.value.aciertos)
    }

    @Test
    fun unosParesMalFormadosNoSeMuestran() = runTest {
        val roto = paresRima.copy(opciones = listOf("gato", "sol=col"))
        val (_, vm) = lecc(roto, eligeForma)
        vm.cargar(1, "antes")
        advanceUntilIdle()

        assertEquals(listOf(eligeForma), vm.uiState.value.ejercicios)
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

}
