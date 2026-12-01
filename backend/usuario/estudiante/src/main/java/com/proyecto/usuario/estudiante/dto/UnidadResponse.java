package com.proyecto.usuario.estudiante.dto;

import java.util.List;

// Una unidad de práctica (sección del camino desde la 2) con sus lecciones.
// estado de cada lección: bloqueado, desbloqueado o completado; estrellas: su mejor resultado (0 a 3)
public record UnidadResponse(long id, int orden, String titulo, String tema, List<Leccion> lecciones) {

    public record Leccion(long id, int orden, String titulo, String estado, int estrellas) {}
}
