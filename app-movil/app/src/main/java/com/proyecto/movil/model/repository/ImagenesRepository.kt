package com.proyecto.movil.model.repository

import com.proyecto.movil.model.ImagenFragmento
import com.proyecto.movil.model.remote.ImagenesApi
import com.proyecto.movil.model.remote.RetrofitClient

// Interfaz: en las pruebas se reemplaza por una versión falsa
interface IImagenesRepository {
    // Ordenadas por "orden" y con su url. Si falla, lista vacía: las imágenes nunca bloquean la lectura
    suspend fun imagenes(asignacionId: Long): List<ImagenFragmento>
}

class ImagenesRepository(
    private val api: ImagenesApi = RetrofitClient.docente.create(ImagenesApi::class.java),
    private val urlDe: (String) -> String = RetrofitClient::urlDocente
) : IImagenesRepository {

    override suspend fun imagenes(asignacionId: Long): List<ImagenFragmento> = try {
        val respuesta = api.imagenes(asignacionId)
        if (respuesta.isSuccessful) {
            respuesta.body().orEmpty()
                .sortedBy { it.orden }
                .map { it.copy(url = urlDe(ImagenesApi.rutaImagen(asignacionId, it.id))) }
        } else {
            emptyList()
        }
    } catch (e: Exception) {
        emptyList()
    }
}
