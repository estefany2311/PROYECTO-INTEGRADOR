package com.proyecto.movil.navegacion

import android.net.Uri

// Todas las pantallas de la app en un solo lugar: el patrón de cada ruta y cómo armarla con sus datos
object Rutas {

    const val ARG_CODIGO_AULA = "codigoAula"
    const val ARG_ESTUDIANTE = "estudianteId"
    const val ARG_NOMBRE = "nombre"
    const val ARG_AVATAR = "avatar"
    const val ARG_NIVEL = "nivelId"
    const val ARG_EVIDENCIA = "evidenciaId"
    const val ARG_ASIGNACION = "asignacionId"
    const val ARG_MOMENTO = "momento"

    const val CODIGO_AULA = "codigoAula"
    const val PERFILES = "perfiles/{$ARG_CODIGO_AULA}"
    const val PIN = "pin/{$ARG_ESTUDIANTE}?$ARG_NOMBRE={$ARG_NOMBRE}&$ARG_AVATAR={$ARG_AVATAR}"
    const val MAPA = "mapa"
    const val NIVEL = "nivel/{$ARG_NIVEL}"
    const val LECTURA = "lectura/{$ARG_NIVEL}"
    // asignacionId solo si la lectura se abrió desde la pestaña Tareas (-1 = desde el mapa)
    const val GRABAR = "grabar/{$ARG_NIVEL}?$ARG_ASIGNACION={$ARG_ASIGNACION}"
    // Lectura de una tarea pendiente abierta desde la pestaña Tareas
    const val TAREA = "tarea/{$ARG_ASIGNACION}"
    const val SIN_TAREA = -1L
    // Fase 3: una lección de práctica de una unidad
    const val ARG_LECCION = "leccionId"
    const val PRACTICA = "practica/{$ARG_LECCION}"
    const val CONSIGNA = "consigna/{$ARG_NIVEL}"
    const val ESCRIBIR = "escribir/{$ARG_NIVEL}"
    const val ESPERA = "espera/{$ARG_EVIDENCIA}"
    // sinGrabacion: tarea de solo preguntas (escritura); se entrega al responderlas todas
    const val ARG_SIN_GRABACION = "sinGrabacion"
    const val PREGUNTAS = "preguntas/{$ARG_ASIGNACION}?$ARG_NIVEL={$ARG_NIVEL}&$ARG_SIN_GRABACION={$ARG_SIN_GRABACION}"
    // Lección: "antes" de leer (luego la lectura) o "despues" de grabar (luego el resultado de esa evidencia)
    const val LECCION = "leccion/{$ARG_NIVEL}?$ARG_MOMENTO={$ARG_MOMENTO}&$ARG_EVIDENCIA={$ARG_EVIDENCIA}"

    // Uri.encode: los nombres pueden tener tildes o espacios y el avatar es una URL con ? y &
    fun perfiles(codigoAula: String) = "perfiles/${Uri.encode(codigoAula)}"
    fun pin(estudianteId: Long, nombre: String, avatarUrl: String) =
        "pin/$estudianteId?$ARG_NOMBRE=${Uri.encode(nombre)}&$ARG_AVATAR=${Uri.encode(avatarUrl)}"
    fun nivel(nivelId: Int) = "nivel/$nivelId"
    fun lectura(nivelId: Int) = "lectura/$nivelId"
    fun grabar(nivelId: Int, asignacionId: Long? = null) = "grabar/$nivelId?$ARG_ASIGNACION=${asignacionId ?: SIN_TAREA}"
    fun tarea(asignacionId: Long) = "tarea/$asignacionId"
    fun practica(leccionId: Long) = "practica/$leccionId"
    fun consigna(nivelId: Int) = "consigna/$nivelId"
    fun escribir(nivelId: Int) = "escribir/$nivelId"
    fun espera(evidenciaId: Long) = "espera/$evidenciaId"
    fun preguntas(asignacionId: Long, nivelId: Int, sinGrabacion: Boolean = false) =
        "preguntas/$asignacionId?$ARG_NIVEL=$nivelId&$ARG_SIN_GRABACION=$sinGrabacion"
    fun leccionAntes(nivelId: Int) = "leccion/$nivelId?$ARG_MOMENTO=antes&$ARG_EVIDENCIA=0"
    fun leccionDespues(nivelId: Int, evidenciaId: Long) = "leccion/$nivelId?$ARG_MOMENTO=despues&$ARG_EVIDENCIA=$evidenciaId"
}
