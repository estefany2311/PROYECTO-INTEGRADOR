package com.proyecto.movil.model

data class LecturaNivel(
    val nivelId: Int,
    val lecturaId: Long,
    val titulo: String,
    val texto: String,
    val grado: Int,
    val dificultad: String?,          // los fragmentos del docente no tienen dificultad
    val asignadaPorDocente: Boolean,
    // "lectura" (catálogo) o "fragmento" (libro del Minedu que asignó el docente); null en backends anteriores
    val origen: String? = null,
    val asignacionId: Long? = null
) {
    // Lo que se manda al subir el audio para que el backend busque el texto en la tabla correcta
    val origenParaEnviar: String get() = origen ?: ORIGEN_LECTURA

    companion object {
        const val ORIGEN_LECTURA = "lectura"
        const val ORIGEN_FRAGMENTO = "fragmento"
    }
}

// Lo que puede pasar al pedir la lectura de un nivel
sealed class ResultadoLectura {
    data class Exito(val lectura: LecturaNivel) : ResultadoLectura()
    data class Bloqueado(val nivelAnterior: String?) : ResultadoLectura()   // 403
    object SinLectura : ResultadoLectura()                                 // 404: aún no hay lectura para su grado
    object SesionVencida : ResultadoLectura()                              // 401
    object ErrorConexion : ResultadoLectura()
}
