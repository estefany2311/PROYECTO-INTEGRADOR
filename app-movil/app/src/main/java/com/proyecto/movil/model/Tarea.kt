package com.proyecto.movil.model

// Una tarea del docente para la pestaña Tareas (GET /api/estudiante/tareas, backend estudiante).
// estado: pendiente, entregada, vencida o calificada. imagenId: primera imagen del fragmento
data class Tarea(
    val asignacionId: Long,
    val titulo: String?,
    val tipoReto: String?,
    val origen: String?,
    val fechaLimite: String?,      // "2026-12-05"; null si no tiene plazo
    val estado: String?,
    val preguntasTotal: Int,
    val preguntasRespondidas: Int,
    val nota: Int?,
    val comentario: String?,
    val imagenId: Long?,
    val imagenAncho: Int?,
    val imagenAlto: Int?
) {
    val esPendiente: Boolean get() = estado == PENDIENTE
    val esDeEscritura: Boolean get() = tipoReto == "escritura"

    // Preguntas que le faltan responder (0 si no tiene)
    val preguntasFaltan: Int get() = (preguntasTotal - preguntasRespondidas).coerceAtLeast(0)

    // "Pendiente · falta grabar", "Pendiente · faltan 2 preguntas", "Entregada", "Vencida" o "Calificada · 18/20".
    // Las de escritura no se graban: se entregan al responder todas sus preguntas
    val textoEstado: String
        get() = when (estado) {
            PENDIENTE -> when {
                !esDeEscritura -> "Pendiente · falta grabar"
                preguntasFaltan == 1 -> "Pendiente · falta 1 pregunta"
                preguntasFaltan > 1 -> "Pendiente · faltan $preguntasFaltan preguntas"
                else -> "Pendiente"
            }
            ENTREGADA -> "Entregada"
            VENCIDA -> "Vencida"
            CALIFICADA -> "Calificada · ${nota ?: 0}/20"
            else -> "Pendiente"
        }

    val textoTipo: String
        get() = when (tipoReto) {
            "oralidad" -> "Oralidad"
            "escritura" -> "Escritura"
            else -> "Lectura"
        }

    // "Hasta el 5 dic"; null si no tiene plazo
    val textoFecha: String? get() = LecturaNivel.fechaCorta(fechaLimite)?.let { "Hasta el $it" }

    // "Respondiste 1 de 3 preguntas"; null si la tarea no tiene preguntas
    val textoPreguntas: String?
        get() = if (preguntasTotal <= 0) null
        else "Respondiste $preguntasRespondidas de $preguntasTotal " + if (preguntasTotal == 1) "pregunta" else "preguntas"

    val proporcionImagen: Float
        get() {
            val a = imagenAncho ?: 0
            val h = imagenAlto ?: 0
            return if (a > 0 && h > 0) a.toFloat() / h else 4f / 3f
        }

    companion object {
        const val PENDIENTE = "pendiente"
        const val ENTREGADA = "entregada"
        const val VENCIDA = "vencida"
        const val CALIFICADA = "calificada"
    }
}

sealed class ResultadoTareas {
    data class Exito(val tareas: List<Tarea>) : ResultadoTareas()
    object SesionVencida : ResultadoTareas()
    object SinConexion : ResultadoTareas()
}
