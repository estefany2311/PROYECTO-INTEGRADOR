package com.proyecto.usuario.docente.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CalificarPreguntasRequest(
        @NotNull(message = "Escribe la nota")
        @Min(value = 0, message = "La nota va de 0 a 20")
        @Max(value = 20, message = "La nota va de 0 a 20")
        Short nota,

        @Size(max = 500, message = "El comentario puede tener hasta 500 caracteres")
        String comentario
) {
}
