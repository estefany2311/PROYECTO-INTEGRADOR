package com.proyecto.usuario.estudiante.dto;

// Resultado de una lección: estrellas de este intento y las mejores guardadas.
// siguienteLeccionId: la lección que se abrió por primera vez con este intento (null si ninguna)
public record ResultadoLeccionResponse(long leccionId, int aciertos, int total, int estrellas, boolean completada,
                                       int mejoresEstrellas, Long siguienteLeccionId, String siguienteTitulo) {}
