package com.proyecto.movil.model.repository

import com.google.gson.Gson
import com.proyecto.movil.model.CompraPremio
import com.proyecto.movil.model.Premios
import com.proyecto.movil.model.ResultadoCompra
import com.proyecto.movil.model.remote.ApiService
import com.proyecto.movil.model.remote.RetrofitClient
import retrofit2.Response

// Interfaz: en las pruebas se reemplaza por una versión falsa. premios() = null si no se pudo:
// la app sigue como siempre, sin hojitas ni desafíos
interface IPremiosRepository {
    suspend fun premios(): Premios?
    suspend fun abrirCofre(): ResultadoCompra
    suspend fun comprarProtector(): ResultadoCompra
}

class PremiosRepository : IPremiosRepository {
    private val api by lazy { RetrofitClient.instance.create(ApiService::class.java) }
    private val gson = Gson()

    override suspend fun premios(): Premios? = try {
        api.obtenerPremios().takeIf { it.isSuccessful }?.body()
    } catch (e: Exception) {
        null
    }

    override suspend fun abrirCofre() = comprar { api.abrirCofre() }

    override suspend fun comprarProtector() = comprar { api.comprarProtector() }

    private suspend fun comprar(peticion: suspend () -> Response<CompraPremio>): ResultadoCompra = try {
        val r = peticion()
        val cuerpo = r.body()
        when {
            r.isSuccessful && cuerpo != null -> ResultadoCompra.Exito(cuerpo)
            r.code() == 409 -> ResultadoCompra.Rechazo(mensaje(r.errorBody()?.string()) ?: MENSAJE_NO_SE_PUDO)
            else -> ResultadoCompra.SinConexion
        }
    } catch (e: Exception) {
        ResultadoCompra.SinConexion
    }

    private fun mensaje(cuerpo: String?): String? = try {
        cuerpo?.let { gson.fromJson(it, Mensaje::class.java)?.mensaje }
    } catch (e: Exception) {
        null
    }

    private data class Mensaje(val mensaje: String?)

    companion object {
        const val MENSAJE_NO_SE_PUDO = "No se pudo hacer ahora. Intenta más tarde."
    }
}
