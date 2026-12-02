package com.proyecto.usuario.docente.controller;

import com.proyecto.usuario.docente.config.InterceptorTokenEstudiante;
import com.proyecto.usuario.docente.dto.PreguntasTareaResponse;
import com.proyecto.usuario.docente.dto.RespuestaTextoRequest;
import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.service.PreguntasTareaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Biblioteca: lo que usa la app del alumno para responder las preguntas de una
 * tarea (Authorization: Bearer token; el id del alumno sale del token).
 */
@RestController
@RequestMapping("/api/estudiante/asignaciones/{asignacionId}/preguntas")
@Tag(name = "Preguntas del alumno", description = "Preguntas de una tarea (token del alumno).")
@SecurityRequirement(name = "tokenEstudiante")
public class PreguntasAlumnoController {

    private final PreguntasTareaService service;

    public PreguntasAlumnoController(PreguntasTareaService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Preguntas de la tarea, con lo respondido y la nota")
    public PreguntasTareaResponse ver(
            @RequestAttribute(InterceptorTokenEstudiante.ATRIBUTO_ESTUDIANTE) Long estudianteId,
            @PathVariable Long asignacionId) {
        return service.delAlumno(estudianteId, asignacionId);
    }

    @PutMapping("/{preguntaId}/texto")
    @Operation(summary = "Responde (o corrige) una pregunta escrita")
    public PreguntasTareaResponse responderTexto(
            @RequestAttribute(InterceptorTokenEstudiante.ATRIBUTO_ESTUDIANTE) Long estudianteId,
            @PathVariable Long asignacionId,
            @PathVariable Long preguntaId,
            @Valid @RequestBody RespuestaTextoRequest req) {
        return service.responderTexto(estudianteId, asignacionId, preguntaId, req.texto());
    }

    @PostMapping(value = "/{preguntaId}/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Responde (o corrige) una pregunta con un audio WAV (campo 'audio')")
    public PreguntasTareaResponse responderAudio(
            @RequestAttribute(InterceptorTokenEstudiante.ATRIBUTO_ESTUDIANTE) Long estudianteId,
            @PathVariable Long asignacionId,
            @PathVariable Long preguntaId,
            @RequestParam("audio") MultipartFile audio) {
        try {
            return service.responderAudio(estudianteId, asignacionId, preguntaId, audio.getBytes());
        } catch (IOException e) {
            throw new ReglaNegocioException("No se pudo recibir el audio", HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/{preguntaId}/audio")
    @Operation(summary = "El audio que envió el alumno")
    public ResponseEntity<Resource> audio(
            @RequestAttribute(InterceptorTokenEstudiante.ATRIBUTO_ESTUDIANTE) Long estudianteId,
            @PathVariable Long asignacionId,
            @PathVariable Long preguntaId) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/wav"))
                .body(new FileSystemResource(
                        service.audioDelAlumno(estudianteId, asignacionId, preguntaId)));
    }
}
