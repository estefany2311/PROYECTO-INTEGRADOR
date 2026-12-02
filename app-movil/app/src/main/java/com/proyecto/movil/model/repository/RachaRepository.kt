package com.proyecto.movil.model.repository

import com.proyecto.movil.model.Racha
import com.proyecto.movil.model.remote.ApiService
import com.proyecto.movil.model.remote.RetrofitClient

// Interfaz: en las pruebas se reemplaza por una versión falsa
interface IRachaRepository {
    suspend fun racha(): Result<Racha>
}

class RachaRepository : IRachaRepository {
    private val api by lazy { RetrofitClient.instance.create(ApiService::class.java) }

    override suspend fun racha(): Result<Racha> {
        return try {
            val respuesta = api.racha()
            val racha = respuesta.body()
            if (!respuesta.isSuccessful || racha == null) {
                return Result.failure(Exception("HTTP ${respuesta.code()}"))
            }
            Result.success(racha)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
