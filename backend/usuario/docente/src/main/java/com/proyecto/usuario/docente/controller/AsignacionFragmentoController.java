package com.proyecto.usuario.docente.controller;

import com.proyecto.usuario.docente.dto.AsignacionFragmentoResponse;
import com.proyecto.usuario.docente.dto.AsignarFragmentoRequest;
import com.proyecto.usuario.docente.service.AsignacionFragmentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Biblioteca: POST /api/docente/aulas/{aulaId}/fragmentos/{fragmentoId}/asignaciones */
@RestController
@RequestMapping("/api/docente/aulas/{aulaId}/fragmentos/{fragmentoId}/asignaciones")
@Tag(name = "Mis fragmentos", description = "Fragmentos de libros guardados por el docente.")
@SecurityRequirement(name = "docenteId")
public class AsignacionFragmentoController {

    private final AsignacionFragmentoService service;

    public AsignacionFragmentoController(AsignacionFragmentoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Asigna un fragmento a un alumno, un grupo o un grado")
    public AsignacionFragmentoResponse asignar(@RequestHeader("X-Docente-Id") Long docenteId,
                                               @PathVariable Long aulaId,
                                               @PathVariable Long fragmentoId,
                                               @Valid @RequestBody AsignarFragmentoRequest req) {
        return service.asignar(docenteId, aulaId, fragmentoId, req);
    }
}
