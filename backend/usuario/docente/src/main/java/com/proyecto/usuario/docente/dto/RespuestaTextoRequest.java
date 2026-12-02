package com.proyecto.usuario.docente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RespuestaTextoRequest(
        @NotBlank(message = "Escribe tu respuesta")
        @Size(max = 2000, message = "La respuesta puede tener hasta 2000 caracteres")
        String texto
) {
}
