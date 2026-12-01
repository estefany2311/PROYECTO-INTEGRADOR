package com.proyecto.movil.model.repository

import com.proyecto.movil.model.ImagenFragmento
import com.proyecto.movil.model.remote.ImagenesApi
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

// Imágenes de los fragmentos: ordenadas, con su url; si falla, lista vacía (la lectura sigue igual)
class ImagenesRepositoryTest {

    private class ApiFalsa(private val respuesta: () -> Response<List<ImagenFragmento>>) : ImagenesApi {
        val pedidas = mutableListOf<Long>()
        override suspend fun imagenes(asignacionId: Long): Response<List<ImagenFragmento>> {
            pedidas += asignacionId
            return respuesta()
        }
    }

    private fun repo(api: ImagenesApi) = ImagenesRepository(api) { ruta -> "http://docente/$ruta" }

    private fun imagen(id: Long, orden: Int, tamano: String) = ImagenFragmento(id, orden, 3, tamano, 400, 300)

    @Test
    fun devuelveLasImagenesOrdenadasYConSuUrl() = runTest {
        val api = ApiFalsa { Response.success(listOf(imagen(9, 2, "grande"), imagen(7, 1, "pequena"), imagen(8, 3, "mediana"))) }

        val imagenes = repo(api).imagenes(12L)

        assertEquals(listOf(7L, 9L, 8L), imagenes.map { it.id })
        assertEquals("http://docente/api/estudiante/asignaciones/12/imagenes/7", imagenes[0].url)
        assertEquals(listOf(12L), api.pedidas)
    }

    @Test
    fun sinImagenesDevuelveListaVacia() = runTest {
        assertTrue(repo(ApiFalsa { Response.success(emptyList()) }).imagenes(12L).isEmpty())
        assertTrue(repo(ApiFalsa { Response.success(null) }).imagenes(12L).isEmpty())
    }

    @Test
    fun siElBackendRespondeErrorDevuelveListaVacia() = runTest {
        val api = ApiFalsa { Response.error(403, "".toResponseBody(null)) }

        assertTrue(repo(api).imagenes(12L).isEmpty())
    }

    @Test
    fun sinConexionDevuelveListaVacia() = runTest {
        val api = ApiFalsa { throw IOException("sin internet") }

        assertTrue(repo(api).imagenes(12L).isEmpty())
    }

    @Test
    fun elTamanoDaElAnchoYLasMedidasLaProporcion() {
        assertEquals(0.4f, imagen(1, 1, "pequena").fraccionAncho)
        assertEquals(0.7f, imagen(1, 1, "mediana").fraccionAncho)
        assertEquals(1f, imagen(1, 1, "grande").fraccionAncho)
        assertEquals(0.7f, imagen(1, 1, "otro").fraccionAncho)
        assertEquals(400f / 300f, imagen(1, 1, "grande").proporcion)
        assertEquals(4f / 3f, ImagenFragmento(1, 1, null, null, null, 0).proporcion)
    }
}
