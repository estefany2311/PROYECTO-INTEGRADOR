package com.proyecto.movil.model

// Preguntas de una tarea del docente (backend de Noemí, 8081):
// GET /api/estudiante/asignaciones/{asignacionId}/preguntas
data class TareaPreguntas(
    val asignacionId: Long,
    val titulo: String?,
    val alumno: String?,
    val fechaLimite: String?,       // "2026-12-05"; null si no tiene plazo
    val abierta: Boolean,           // false: ya no se puede responder ni corregir
    val motivoCierre: String?,
    val preguntas: List<PreguntaTarea>?,
    val nota: Int?,                 // de 0 a 20; null mientras no califica
    val comentario: String?
) {
    val lista: List<PreguntaTarea> get() = preguntas.orEmpty().sortedBy { it.orden }
}

data class PreguntaTarea(
    val preguntaId: Long,
    val orden: Int,
    val enunciado: String,
    val tipoRespuesta: String,      // "texto" o "audio"
    val respuestaTexto: String?,
    val tieneAudio: Boolean,
    val enviadaEn: String?
) {
    val esAudio: Boolean get() = tipoRespuesta == TIPO_AUDIO
    val respondida: Boolean get() = enviadaEn != null || tieneAudio || !respuestaTexto.isNullOrBlank()

    companion object {
        const val TIPO_AUDIO = "audio"
    }
}

data class RespuestaTextoRequest(val texto: String)

// Para avisarle al niño cuántas le faltan
data class ResumenPreguntas(val total: Int, val respondidas: Int, val abierta: Boolean) {
    val faltan: Int get() = total - respondidas
}

fun TareaPreguntas.resumen() = ResumenPreguntas(lista.size, lista.count { it.respondida }, abierta)

// "Te faltan 2 preguntas" / "Te falta 1 pregunta"
fun textoFaltan(faltan: Int): String =
    if (faltan == 1) "Te falta 1 pregunta de tu profesor" else "Te faltan $faltan preguntas de tu profesor"

sealed class ResultadoPreguntas {
    data class Exito(val tarea: TareaPreguntas) : ResultadoPreguntas()
    // cerrada = 409: la tarea venció o ya la calificó
    data class Error(val mensaje: String, val cerrada: Boolean = false) : ResultadoPreguntas()
    object SinConexion : ResultadoPreguntas()
}
