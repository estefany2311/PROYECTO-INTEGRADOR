package com.proyecto.movil.model.repository

import com.proyecto.movil.model.Habilidad
import com.proyecto.movil.model.ResultadoLeccion
import com.proyecto.movil.model.ResultadoLeccionRequest
import com.proyecto.movil.model.Unidad
import com.proyecto.movil.model.remote.ApiService
import com.proyecto.movil.model.remote.RetrofitClient

// Interfaz: en las pruebas se reemplaza por una versión falsa. null = no se pudo (sin internet o error):
// el mapa sigue mostrando los niveles como siempre
interface IUnidadesRepository {
    suspend fun unidades(): List<Unidad>?
    suspend fun habilidades(): List<Habilidad>?
    suspend fun enviarResultado(leccionId: Long, aciertos: Int): ResultadoLeccion?
}

class UnidadesRepository : IUnidadesRepository {
    private val api by lazy { RetrofitClient.instance.create(ApiService::class.java) }

    override suspend fun unidades(): List<Unidad>? = try {
        api.obtenerUnidades().takeIf { it.isSuccessful }?.body()
    } catch (e: Exception) {
        null
    }

    override suspend fun habilidades(): List<Habilidad>? = try {
        api.obtenerHabilidades().takeIf { it.isSuccessful }?.body()
    } catch (e: Exception) {
        null
    }

    override suspend fun enviarResultado(leccionId: Long, aciertos: Int): ResultadoLeccion? = try {
        api.enviarResultadoLeccion(leccionId, ResultadoLeccionRequest(aciertos)).takeIf { it.isSuccessful }?.body()
    } catch (e: Exception) {
        null
    }
}
