package com.proyecto.usuario.docente.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Biblioteca: un fragmento del catálogo propio del docente. */
public record FragmentoResponse(
        Long id,
        Long libroId,
        String libroTitulo,
        int paginaDesde,
        int paginaHasta,
        String titulo,
        String texto,
        String tipoReto,
        Integer grado,
        LocalDateTime creadoEn,
        List<PreguntaResponse> preguntas,
        List<ImagenResponse> imagenes
) {
}
