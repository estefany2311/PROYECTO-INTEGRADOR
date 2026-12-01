package com.proyecto.usuario.docente.dto;

/** Biblioteca: datos de una imagen de un fragmento (el archivo se pide aparte). */
public record ImagenResponse(
        Long id,
        int orden,
        int pagina,
        String tamano,
        int ancho,
        int alto
) {
}
