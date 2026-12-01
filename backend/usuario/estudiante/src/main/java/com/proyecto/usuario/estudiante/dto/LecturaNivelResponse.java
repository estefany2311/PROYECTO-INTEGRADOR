package com.proyecto.usuario.estudiante.dto;

// origen: "lectura" (catálogo), "fragmento" (libro del Minedu que asignó el docente) o "base" (lectura_base).
// La app devuelve origen y lecturaId al subir el audio
public record LecturaNivelResponse(
        int nivelId,
        long lecturaId,
        String titulo,
        String texto,
        int grado,
        String dificultad,
        boolean asignadaPorDocente,
        String origen,
        Long asignacionId
) {
    // Para quien ya la creaba sin origen: es una lectura del catálogo
    public LecturaNivelResponse(int nivelId, long lecturaId, String titulo, String texto, int grado,
                                String dificultad, boolean asignadaPorDocente) {
        this(nivelId, lecturaId, titulo, texto, grado, dificultad, asignadaPorDocente, "lectura", null);
    }
}
