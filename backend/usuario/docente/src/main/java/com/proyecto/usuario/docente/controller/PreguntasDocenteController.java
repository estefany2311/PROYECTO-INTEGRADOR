package com.proyecto.usuario.docente.controller;

import com.proyecto.usuario.docente.dto.CalificarPreguntasRequest;
import com.proyecto.usuario.docente.dto.PreguntasTareaResponse;
import com.proyecto.usuario.docente.service.PreguntasTareaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Biblioteca: el docente revisa las respuestas de una tarea y pone la nota. */
@RestController
@RequestMapping("/api/docente/aulas/{aulaId}/asignaciones/{asignacionId}")
@Tag(name = "Respuestas", description = "Respuestas a las preguntas y su nota (0 a 20).")
@SecurityRequirement(name = "docenteId")
public class PreguntasDocenteController {

    private final PreguntasTareaService service;

    public PreguntasDocenteController(PreguntasTareaService service) {
        this.service = service;
    }

    @GetMapping("/preguntas")
    @Operation(summary = "Respuestas del alumno a las preguntas de la tarea")
    public PreguntasTareaResponse ver(@RequestHeader("X-Docente-Id") Long docenteId,
                                      @PathVariable Long aulaId,
                                      @PathVariable Long asignacionId) {
        return service.delDocente(docenteId, aulaId, asignacionId);
    }

    @GetMapping("/preguntas/{preguntaId}/audio")
    @Operation(summary = "Audio de una respuesta")
    public ResponseEntity<Resource> audio(@RequestHeader("X-Docente-Id") Long docenteId,
                                          @PathVariable Long aulaId,
                                          @PathVariable Long asignacionId,
                                          @PathVariable Long preguntaId) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/wav"))
                .body(new FileSystemResource(
                        service.audioDelDocente(docenteId, aulaId, asignacionId, preguntaId)));
    }

    @PutMapping("/calificacion-preguntas")
    @Operation(summary = "Nota de 0 a 20 y comentario para las preguntas")
    public PreguntasTareaResponse calificar(@RequestHeader("X-Docente-Id") Long docenteId,
                                            @PathVariable Long aulaId,
                                            @PathVariable Long asignacionId,
                                            @Valid @RequestBody CalificarPreguntasRequest req) {
        return service.calificar(docenteId, aulaId, asignacionId, req);
    }
}
