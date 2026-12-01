package com.proyecto.usuario.estudiante.dto;

// Una barra de "Mis habilidades": porcentaje de 0 a 100. disponible = false si todavía no le toca por su grado
public record HabilidadResponse(String clave, String nombre, int porcentaje, boolean disponible, String nota) {}
