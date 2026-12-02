package com.proyecto.usuario.docente.dto;

/**
 * Biblioteca: borrador del texto de unas páginas.
 *
 * @param aviso  vacío, o la explicación de por qué no salió texto
 */
public record TextoLibroResponse(
        int desde,
        int hasta,
        int totalPaginas,
        String texto,
        String aviso
) {
}
