package com.proyecto.movil.model.audio

import androidx.work.ListenableWorker.Result
import com.google.gson.Gson
import com.proyecto.movil.model.AudioRecibido
import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.model.ResultadoEnvio
import com.proyecto.movil.model.repository.IAudioRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// Fragmentos de libros del Minedu: la app manda al backend de dónde salió el texto ("lectura" o "fragmento")
class OrigenFragmentoTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    // Guarda con qué origen se pidió el envío
    private class AudiosQueAnotan : IAudioRepository {
        val origenes = mutableListOf<String>()
        override suspend fun enviar(nivelId: Int, lecturaId: Long, archivo: File, alAvanzar: (Float) -> Unit): ResultadoEnvio =
            enviar(nivelId, lecturaId, LecturaNivel.ORIGEN_LECTURA, archivo, alAvanzar)

        override suspend fun enviar(nivelId: Int, lecturaId: Long, origen: String, archivo: File, alAvanzar: (Float) -> Unit): ResultadoEnvio {
            origenes += origen
            return ResultadoEnvio.Exito(AudioRecibido(50L, nivelId, lecturaId, 1_000, "procesando", origen))
        }
    }

    private lateinit var almacen: AlmacenGrabaciones

    @Before
    fun preparar() {
        almacen = AlmacenGrabaciones(File(carpeta.root, "grabaciones"))
        val wav = File(carpeta.root, "temporal.wav").apply { writeBytes(ByteArray(44 + 32_000)) }
        almacen.guardar(7L, 1, Grabacion(wav, 1_000))
    }

    @Test
    fun laLecturaDelBackendTraeElOrigen() {
        val json = """{"nivelId":1,"lecturaId":12,"titulo":"El zorro","texto":"El zorro corría.","grado":2,
            "dificultad":null,"asignadaPorDocente":true,"origen":"fragmento","asignacionId":40}"""
        val lectura = Gson().fromJson(json, LecturaNivel::class.java)

        assertEquals("fragmento", lectura.origenParaEnviar)
        assertEquals(40L, lectura.asignacionId)
    }

    @Test
    fun unBackendAnteriorSinOrigenSeTomaComoLectura() {
        val json = """{"nivelId":1,"lecturaId":3,"titulo":"El cóndor","texto":"Había una vez.","grado":2,
            "dificultad":"basica","asignadaPorDocente":false}"""
        val lectura = Gson().fromJson(json, LecturaNivel::class.java)

        assertEquals("lectura", lectura.origenParaEnviar)
    }

    @Test
    fun laColaSinInternetEnviaElFragmentoConSuOrigen() = runTest {
        val audios = AudiosQueAnotan()

        val resultado = EnvioPendienteWorker.enviarPendiente(7L, 1, 12L, 0, almacen, { 7L }, audios, origen = "fragmento")

        assertEquals(Result.success(), resultado)
        assertEquals(listOf("fragmento"), audios.origenes)
    }

    @Test
    fun sinOrigenLaColaLaMandaComoLectura() = runTest {
        val audios = AudiosQueAnotan()

        EnvioPendienteWorker.enviarPendiente(7L, 1, 3L, 0, almacen, { 7L }, audios)

        assertEquals(listOf("lectura"), audios.origenes)
    }
}
