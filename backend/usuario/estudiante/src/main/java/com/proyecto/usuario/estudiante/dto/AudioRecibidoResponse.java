package com.proyecto.usuario.estudiante.dto;

// T-413/T-414: respuesta al subir la grabación de una lectura (lecturaId es el id del fragmento si origen = fragmento)
public record AudioRecibidoResponse(
        Long evidenciaId,
        int nivelId,
        long lecturaId,
        long duracionMs,
        String estado,
        String origen
) {
    public AudioRecibidoResponse(Long evidenciaId, int nivelId, long lecturaId, long duracionMs, String estado) {
        this(evidenciaId, nivelId, lecturaId, duracionMs, estado, "lectura");
    }
}
