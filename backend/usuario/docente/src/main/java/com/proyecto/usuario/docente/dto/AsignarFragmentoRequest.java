package com.proyecto.usuario.docente.dto;

import jakarta.validation.constraints.FutureOrPresent;

import java.time.LocalDate;

/**
 * Biblioteca: a quién se asigna un fragmento. Debe venir exactamente uno de
 * {@code estudianteId}, {@code grupoId} o {@code gradoId}. La fecha límite es
 * opcional.
 */
public record AsignarFragmentoRequest(
        Long estudianteId,
        Long grupoId,
        Short gradoId,

        @FutureOrPresent(message = "La fecha límite no puede estar en el pasado")
        LocalDate fechaLimite
) {
}
