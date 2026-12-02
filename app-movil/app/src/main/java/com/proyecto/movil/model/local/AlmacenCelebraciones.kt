package com.proyecto.movil.model.local

import android.content.Context

// Lo último que el niño ya celebró, para no repetir la celebración: su racha, las insignias
// que ya vio y el día en que celebró los desafíos completos
data class YaCelebrado(val racha: Int, val insignias: Set<String>, val desafiosDel: String?)

// Interfaz: en las pruebas se reemplaza por una versión en memoria
interface IAlmacenCelebraciones {
    fun leer(estudianteId: Long): YaCelebrado?
    fun guardar(estudianteId: Long, visto: YaCelebrado)
}

class AlmacenCelebraciones(context: Context) : IAlmacenCelebraciones {

    private val prefs = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    override fun leer(estudianteId: Long): YaCelebrado? {
        if (!prefs.contains("racha_$estudianteId")) return null
        return YaCelebrado(
            racha = prefs.getInt("racha_$estudianteId", 0),
            insignias = prefs.getStringSet("insignias_$estudianteId", emptySet()).orEmpty().toSet(),
            desafiosDel = prefs.getString("desafios_$estudianteId", null)
        )
    }

    override fun guardar(estudianteId: Long, visto: YaCelebrado) {
        prefs.edit()
            .putInt("racha_$estudianteId", visto.racha)
            .putStringSet("insignias_$estudianteId", visto.insignias)
            .putString("desafios_$estudianteId", visto.desafiosDel)
            .apply()
    }

    companion object {
        private const val ARCHIVO = "celebraciones"
    }
}
