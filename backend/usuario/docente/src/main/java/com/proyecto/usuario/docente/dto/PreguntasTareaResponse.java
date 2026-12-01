package com.proyecto.usuario.docente.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Biblioteca: las preguntas de una tarea con lo respondido. La usan la app del
 * alumno y el portal del docente.
 *
 * @param abierta       si el alumno todavía puede responder o corregir
 * @param motivoCierre  vacío si está abierta; si no, por qué se cerró
 * @param nota          de 0 a 20; nula mientras el docente no califica
 */
public record PreguntasTareaResponse(
        Long asignacionId,
        String titulo,
        String alumno,
        LocalDate fechaLimite,
        boolean abierta,
        String motivoCierre,
        List<Item> preguntas,
        Integer nota,
        String comentario
) {
    /**
     * @param respuestaTexto  lo que escribió; nulo si no respondió o fue en audio
     * @param tieneAudio      si respondió con audio
     */
    public record Item(
            Long preguntaId,
            int orden,
            String enunciado,
            String tipoRespuesta,
            String respuestaTexto,
            boolean tieneAudio,
            LocalDateTime enviadaEn
    ) {
    }
}
