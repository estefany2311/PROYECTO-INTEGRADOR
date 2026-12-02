package com.proyecto.usuario.estudiante.dto;

// Días seguidos con al menos una lectura o escritura enviada.
// practicoHoy = false: la racha sigue viva desde ayer, pero se pierde si hoy no practica
public record RachaResponse(int dias, boolean practicoHoy) {}
