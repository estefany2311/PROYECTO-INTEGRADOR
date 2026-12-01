package com.proyecto.usuario.docente.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Biblioteca: fragmento que el docente revisó y quiere guardar en su catálogo. */
public record FragmentoRequest(
        @NotNull(message = "Debes elegir el libro")
        Long libroId,

        @NotNull(message = "Indica la primera página")
        @Min(value = 1, message = "La primera página es la 1")
        Integer paginaDesde,

        @NotNull(message = "Indica la última página")
        @Min(value = 1, message = "La primera página es la 1")
        @Max(value = 2000, message = "Ese número de página es demasiado grande")
        Integer paginaHasta,

        @NotBlank(message = "Escribe un título")
        @Size(max = 150, message = "El título no puede superar los 150 caracteres")
        String titulo,

        @NotBlank(message = "El texto no puede quedar vacío")
        @Size(max = 5000, message = "El texto no puede superar los 5000 caracteres")
        String texto,

        @NotBlank(message = "Elige el tipo de reto")
        @Pattern(regexp = "lectura|escritura|oralidad",
                message = "El tipo de reto debe ser lectura, escritura u oralidad")
        String tipoReto
) {
}
