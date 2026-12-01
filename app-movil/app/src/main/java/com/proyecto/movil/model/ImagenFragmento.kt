package com.proyecto.movil.model

// Imagen que el docente recortó del libro para un fragmento (backend de Noemí, 8081):
// GET /api/estudiante/asignaciones/{asignacionId}/imagenes. ancho y alto en píxeles.
// url la pone el repositorio: es la dirección del JPEG
data class ImagenFragmento(
    val id: Long,
    val orden: Int,
    val pagina: Int?,
    val tamano: String?,
    val ancho: Int?,
    val alto: Int?,
    val url: String? = null
) {
    // Parte del ancho del texto: pequena 40 %, mediana 70 %, grande 100 %
    val fraccionAncho: Float
        get() = when (tamano) {
            PEQUENA -> 0.4f
            GRANDE -> 1f
            else -> 0.7f
        }

    // Ancho entre alto, para reservar el espacio mientras carga (4:3 si no vienen las medidas)
    val proporcion: Float
        get() {
            val a = ancho ?: 0
            val h = alto ?: 0
            return if (a > 0 && h > 0) a.toFloat() / h else 4f / 3f
        }

    companion object {
        const val PEQUENA = "pequena"
        const val MEDIANA = "mediana"
        const val GRANDE = "grande"
    }
}
