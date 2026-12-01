package com.proyecto.movil.model

// GET /api/estudiante/racha: días seguidos practicando. practicoHoy = false: se pierde si hoy no practica
data class Racha(val dias: Int, val practicoHoy: Boolean)
