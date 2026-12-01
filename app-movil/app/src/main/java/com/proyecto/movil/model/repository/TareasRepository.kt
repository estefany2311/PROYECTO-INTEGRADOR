package com.proyecto.movil.model.repository

import com.proyecto.movil.model.ResultadoTareas
import com.proyecto.movil.model.Tarea
import com.proyecto.movil.model.remote.ApiService
import com.proyecto.movil.model.remote.ImagenesApi
import com.proyecto.movil.model.remote.RetrofitClient

// Interfaz: en las pruebas de la pestaña Tareas se reemplaza por una versión falsa
interface ITareasRepository {
    suspend fun tareas(): ResultadoTareas

    // Dirección de la miniatura (la sirve el backend docente con el token del alumno)
    fun urlMiniatura(tarea: Tarea): String? = null
}

class TareasRepository : ITareasRepository {
    private val api by lazy { RetrofitClient.instance.create(ApiService::class.java) }

    override suspend fun tareas(): ResultadoTareas = try {
        val respuesta = api.obtenerTareas()
        val lista = respuesta.body()
        when {
            respuesta.isSuccessful && lista != null -> ResultadoTareas.Exito(lista)
            respuesta.code() == 401 -> ResultadoTareas.SesionVencida
            else -> ResultadoTareas.SinConexion
        }
    } catch (e: Exception) {
        ResultadoTareas.SinConexion
    }

    override fun urlMiniatura(tarea: Tarea): String? =
        tarea.imagenId?.let { RetrofitClient.urlDocente(ImagenesApi.rutaImagen(tarea.asignacionId, it)) }
}
