package com.proyecto.movil.model.remote

import com.proyecto.movil.model.ImagenFragmento
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

// Imágenes de los fragmentos: backend docente (Noemí, 8081), con el token del alumno.
// La imagen misma (JPEG) la carga Coil con el mismo OkHttp
interface ImagenesApi {

    @GET("api/estudiante/asignaciones/{asignacionId}/imagenes")
    suspend fun imagenes(@Path("asignacionId") asignacionId: Long): Response<List<ImagenFragmento>>

    companion object {
        fun rutaImagen(asignacionId: Long, imagenId: Long) = "api/estudiante/asignaciones/$asignacionId/imagenes/$imagenId"
    }
}
