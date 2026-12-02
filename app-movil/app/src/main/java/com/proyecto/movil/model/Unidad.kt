package com.proyecto.movil.model

// Fase 3: unidades de práctica del camino (sección 2 en adelante; la 1 son los niveles del mapa)
data class Unidad(
    val id: Long,
    val orden: Int,
    val titulo: String?,
    val tema: String?,
    val lecciones: List<LeccionMapa>?
)

// Una lección como nodo del camino. estado: bloqueado, desbloqueado o completado
data class LeccionMapa(
    val id: Long,
    val orden: Int,
    val titulo: String?,
    val estado: String?,
    val estrellas: Int
) {
    val bloqueada: Boolean get() = estado != DESBLOQUEADO && estado != COMPLETADO
    val completada: Boolean get() = estado == COMPLETADO
    val disponible: Boolean get() = estado == DESBLOQUEADO

    companion object {
        const val DESBLOQUEADO = "desbloqueado"
        const val COMPLETADO = "completado"
    }
}

data class LeccionEjercicios(
    val leccionId: Long,
    val titulo: String?,
    val unidad: String?,
    val ejercicios: List<Ejercicio>?
)

data class ResultadoLeccionRequest(val aciertos: Int)

// siguienteLeccionId: la lección que se abrió por primera vez con este intento
data class ResultadoLeccion(
    val leccionId: Long,
    val aciertos: Int,
    val total: Int,
    val estrellas: Int,
    val completada: Boolean,
    val mejoresEstrellas: Int,
    val siguienteLeccionId: Long?,
    val siguienteTitulo: String?
)

// Una barra de "Mis habilidades" (0 a 100). disponible = false: todavía no le toca por su grado
data class Habilidad(
    val clave: String,
    val nombre: String?,
    val porcentaje: Int,
    val disponible: Boolean,
    val nota: String?
)
