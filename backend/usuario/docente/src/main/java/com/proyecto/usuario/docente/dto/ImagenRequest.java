package com.proyecto.usuario.docente.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Biblioteca: un recorte de una hoja del libro. x, y, ancho y alto son
 * fracciones de la hoja (0 a 1), medidas desde la esquina de arriba a la izquierda.
 */
public record ImagenRequest(
        @NotNull(message = "Indica la hoja de la imagen")
        @Min(value = 1, message = "La primera página es la 1")
        Integer pagina,

        @NotNull(message = "Falta marcar el recorte")
        Double x,

        @NotNull(message = "Falta marcar el recorte")
        Double y,

        @NotNull(message = "Falta marcar el recorte")
        Double ancho,

        @NotNull(message = "Falta marcar el recorte")
        Double alto,

        @NotBlank(message = "Elige el tamaño de la imagen")
        @Pattern(regexp = "pequena|mediana|grande",
                message = "El tamaño debe ser pequena, mediana o grande")
        String tamano
) {
}
