package com.proyecto.usuario.docente.dto;

import java.time.LocalDateTime;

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
        LocalDateTime creadoEn
) {
}
