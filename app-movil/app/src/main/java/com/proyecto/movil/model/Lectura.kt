package com.proyecto.movil.model

data class LecturaNivel(
    val nivelId: Int,
    val lecturaId: Long,
    val titulo: String,
    val texto: String,
    val grado: Int,
    val dificultad: String?,          // los fragmentos del docente no tienen dificultad
    val asignadaPorDocente: Boolean,
    // "lectura" (catálogo), "fragmento" (libro del Minedu que asignó el docente) o "base" (lectura propia
    // del módulo); null en backends anteriores
    val origen: String? = null,
    val asignacionId: Long? = null,
    // Plazo de la tarea del docente, "aaaa-mm-dd"; null si no es tarea o no tiene plazo
    val fechaLimite: String? = null
) {
    // Lo que se manda al subir el audio para que el backend busque el texto en la tabla correcta
    val origenParaEnviar: String get() = origen ?: ORIGEN_LECTURA

    // "5 dic" a partir de "2026-12-05"; null si no hay fecha o no se entiende
    val fechaLimiteCorta: String? get() = fechaCorta(fechaLimite)

    companion object {
        const val ORIGEN_LECTURA = "lectura"
        const val ORIGEN_FRAGMENTO = "fragmento"
        const val ORIGEN_BASE = "base"

        private val MESES = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "set", "oct", "nov", "dic")

        fun fechaCorta(fecha: String?): String? {
            val partes = fecha?.take(10)?.split("-") ?: return null
            if (partes.size != 3) return null
            val mes = partes[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
            val dia = partes[2].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
            return "$dia ${MESES[mes - 1]}"
        }
    }
}

// Lo que puede pasar al pedir la lectura de un nivel
sealed class ResultadoLectura {
    data class Exito(val lectura: LecturaNivel) : ResultadoLectura()
    data class Bloqueado(val nivelAnterior: String?) : ResultadoLectura()   // 403
    object SinLectura : ResultadoLectura()                                 // 404: aún no hay lectura para su grado
    object SesionVencida : ResultadoLectura()                              // 401
    object ErrorConexion : ResultadoLectura()
    data class TareaCerrada(val mensaje: String?) : ResultadoLectura()     // 409: la tarea venció o ya se entregó
}
