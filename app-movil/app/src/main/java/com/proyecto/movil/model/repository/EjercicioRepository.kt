package com.proyecto.movil.model.repository

import com.proyecto.movil.model.EjerciciosNivel
import com.proyecto.movil.model.ResultadoEjercicios
import com.proyecto.movil.model.remote.ApiService
import com.proyecto.movil.model.remote.RetrofitClient

// Interfaz: en las pruebas de la lección se reemplaza por una versión falsa
interface IEjercicioRepository {
    // usarGuardados: para los de "despues", los que se trajeron antes de leer (mismo texto que leyó)
    suspend fun obtenerEjercicios(nivelId: Int, usarGuardados: Boolean = false): ResultadoEjercicios

    // Fase 3: los ejercicios de una lección de práctica (las versiones falsas anteriores no la usan)
    suspend fun obtenerEjerciciosDeLeccion(leccionId: Long): ResultadoEjercicios = ResultadoEjercicios.Error
}

class EjercicioRepository : IEjercicioRepository {
    private val api = RetrofitClient.instance.create(ApiService::class.java)

    override suspend fun obtenerEjercicios(nivelId: Int, usarGuardados: Boolean): ResultadoEjercicios {
        if (usarGuardados) guardados[nivelId]?.let { return ResultadoEjercicios.Exito(it) }
        return try {
            val respuesta = api.obtenerEjercicios(nivelId)
            val datos = respuesta.body()
            if (respuesta.isSuccessful && datos != null) {
                guardados[nivelId] = datos
                ResultadoEjercicios.Exito(datos)
            } else {
                ResultadoEjercicios.Error
            }
        } catch (e: Exception) {
            ResultadoEjercicios.Error
        }
    }

    override suspend fun obtenerEjerciciosDeLeccion(leccionId: Long): ResultadoEjercicios = try {
        val respuesta = api.obtenerEjerciciosDeLeccion(leccionId)
        val datos = respuesta.body()
        if (respuesta.isSuccessful && datos != null) {
            ResultadoEjercicios.Exito(EjerciciosNivel(0, null, null, datos.ejercicios))
        } else {
            ResultadoEjercicios.Error
        }
    } catch (e: Exception) {
        ResultadoEjercicios.Error
    }

    companion object {
        // Al entregar una tarea el backend ya devuelve otro texto: después de leer se usan los guardados
        private val guardados = java.util.concurrent.ConcurrentHashMap<Int, EjerciciosNivel>()
    }
}
