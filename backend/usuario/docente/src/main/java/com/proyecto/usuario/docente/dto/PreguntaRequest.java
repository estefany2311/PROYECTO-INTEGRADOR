package com.proyecto.usuario.docente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Biblioteca: una pregunta del fragmento y cómo la responderá el alumno. */
public record PreguntaRequest(
        @NotBlank(message = "Hay una pregunta vacía")
        @Size(max = 500, message = "Cada pregunta puede tener hasta 500 caracteres")
        String enunciado,

        @NotBlank(message = "Elige cómo se responde cada pregunta")
        @Pattern(regexp = "texto|audio", message = "Las respuestas son escritas o en audio")
        String tipoRespuesta
) {
}
