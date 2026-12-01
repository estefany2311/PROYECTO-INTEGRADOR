package com.proyecto.usuario.estudiante.dto;

import java.time.LocalDate;

// origen: "lectura" (catálogo), "fragmento" (libro del Minedu que asignó el docente) o "base" (lectura_base).
// La app devuelve origen y lecturaId al subir el audio.
// fechaLimite: plazo de la tarea del docente (null si no es tarea o no tiene plazo)
public record LecturaNivelResponse(
        int nivelId,
        long lecturaId,
        String titulo,
        String texto,
        int grado,
        String dificultad,
        boolean asignadaPorDocente,
        String origen,
        Long asignacionId,
        LocalDate fechaLimite
) {
    // Para quien ya la creaba sin fecha límite
    public LecturaNivelResponse(int nivelId, long lecturaId, String titulo, String texto, int grado,
                                String dificultad, boolean asignadaPorDocente, String origen, Long asignacionId) {
        this(nivelId, lecturaId, titulo, texto, grado, dificultad, asignadaPorDocente, origen, asignacionId, null);
    }

    // Para quien ya la creaba sin origen: es una lectura del catálogo
    public LecturaNivelResponse(int nivelId, long lecturaId, String titulo, String texto, int grado,
                                String dificultad, boolean asignadaPorDocente) {
        this(nivelId, lecturaId, titulo, texto, grado, dificultad, asignadaPorDocente, "lectura", null, null);
    }
}
