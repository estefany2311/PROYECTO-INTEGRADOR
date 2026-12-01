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
        get() = tipo in TIPOS && !respuesta.isNullOrBlank() && !opciones.isNullOrEmpty()

    // Los que se arman tocando fichas en orden
    val esDeSecuencia: Boolean get() = tipo == FORMA_PALABRA || tipo == ORDENA_ORACION

    companion object {
        const val ANTES = "antes"
        const val DESPUES = "despues"

        const val OPCION_MULTIPLE = "opcion_multiple"
        const val FORMA_PALABRA = "forma_palabra"
        const val COMPLETA = "completa"
        const val ORDENA_ORACION = "ordena_oracion"
        const val ESCUCHA_ELIGE = "escucha_elige"     // lo arma la app con palabras de los otros ejercicios

        val TIPOS = setOf(OPCION_MULTIPLE, FORMA_PALABRA, COMPLETA, ORDENA_ORACION, ESCUCHA_ELIGE)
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
