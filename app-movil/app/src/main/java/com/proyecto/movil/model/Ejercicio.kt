package com.proyecto.movil.model

// Un ejercicio de la lección (GET /niveles/{id}/ejercicios). momento: "antes" o "despues" de leer.
// respuesta: la opción correcta; en forma_palabra la palabra entera; en ordena_oracion las palabras en orden
data class Ejercicio(
    val orden: Int,
    val momento: String?,
    val tipo: String?,
    val enunciado: String?,
    val opciones: List<String>?,
    val respuesta: String?
) {
    // Gson puede dejar campos en null si el backend cambia: solo se usan los ejercicios completos
    val esValido: Boolean
        get() = tipo in TIPOS && !respuesta.isNullOrBlank() && !opciones.isNullOrEmpty() &&
            (tipo != PARES || opciones.size >= 2 && opciones.all { it.split("=").size == 2 })

    // Los que se arman tocando fichas en orden
    val esDeSecuencia: Boolean get() = tipo == FORMA_PALABRA || tipo == ORDENA_ORACION || tipo == ARMA_ORACION || tipo == DICTADO

    // En "arma la oración" y "dictado" sobran fichas (distractores): no hay que usarlas todas
    val tieneDistractores: Boolean get() = tipo == ARMA_ORACION || tipo == DICTADO

    // Pares izquierda=derecha, en el orden en que llegan
    val pares: List<Pair<String, String>>
        get() = if (tipo != PARES) emptyList()
        else opciones.orEmpty().mapNotNull { o -> o.split("=").takeIf { it.size == 2 }?.let { it[0] to it[1] } }

    companion object {
        const val ANTES = "antes"
        const val DESPUES = "despues"

        const val OPCION_MULTIPLE = "opcion_multiple"
        const val FORMA_PALABRA = "forma_palabra"
        const val COMPLETA = "completa"
        const val ORDENA_ORACION = "ordena_oracion"
        const val ESCUCHA_ELIGE = "escucha_elige"
        // Fase 2
        const val PARES = "pares"
        const val ARMA_ORACION = "arma_oracion"
        const val DICTADO = "dictado"            // enunciado = la oración que dice el koala
        const val ELIGE_FORMA = "elige_forma"
        const val CLASIFICA = "clasifica"
        const val CORRIGE = "corrige"

        val TIPOS = setOf(OPCION_MULTIPLE, FORMA_PALABRA, COMPLETA, ORDENA_ORACION, ESCUCHA_ELIGE,
            PARES, ARMA_ORACION, DICTADO, ELIGE_FORMA, CLASIFICA, CORRIGE)
    }
}

data class EjerciciosNivel(
    val nivelId: Int,
    val origen: String?,
    val lecturaId: Long?,
    val ejercicios: List<Ejercicio>?
)

sealed class ResultadoEjercicios {
    data class Exito(val datos: EjerciciosNivel) : ResultadoEjercicios()
    object Error : ResultadoEjercicios()
}
