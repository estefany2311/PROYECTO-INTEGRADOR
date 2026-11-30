package com.proyecto.usuario.docente.dto;

/**
 * Biblioteca: resultado de asignar un fragmento. {@code yaLoTenian} cuenta a los
 * alumnos que ya lo tenían y se omitieron.
 */
public record AsignacionFragmentoResponse(
        Long fragmentoId,
        int asignados,
        int yaLoTenian
) {
}
