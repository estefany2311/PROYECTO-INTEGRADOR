package com.proyecto.usuario.estudiante.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Cuántos ejercicios de la lección respondió bien
public record ResultadoLeccionRequest(@NotNull(message = "Faltan los aciertos") @Min(value = 0, message = "Los aciertos no pueden ser negativos") Integer aciertos) {}
