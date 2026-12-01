package com.proyecto.usuario.estudiante.dto;

import java.time.LocalDate;

// Una tarea del alumno para la pestaña Tareas.
// estado: pendiente, entregada, vencida o calificada (con nota de 0 a 20 y comentario).
// imagenId: la primera imagen del fragmento (la sirve el backend docente), null si no tiene
public record TareaResponse(
        long asignacionId,
        String titulo,
        String tipoReto,
        String origen,
        LocalDate fechaLimite,
        String estado,
        int preguntasTotal,
        int preguntasRespondidas,
        Integer nota,
        String comentario,
        Long imagenId,
        Integer imagenAncho,
        Integer imagenAlto
) {
    public static final String PENDIENTE = "pendiente";
    public static final String ENTREGADA = "entregada";
    public static final String VENCIDA = "vencida";
    public static final String CALIFICADA = "calificada";
}
