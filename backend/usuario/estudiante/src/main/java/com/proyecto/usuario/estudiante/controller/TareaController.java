package com.proyecto.usuario.estudiante.controller;

import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.TareaResponse;
import com.proyecto.usuario.estudiante.service.AutenticadorTablet;
import com.proyecto.usuario.estudiante.service.TareaService;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Pestaña Tareas: las tareas del alumno del token y la lectura de una tarea pendiente
@RestController
@RequestMapping("/api/estudiante/tareas")
public class TareaController {

    private final AutenticadorTablet autenticador;
    private final TareaService tareas;

    public TareaController(AutenticadorTablet autenticador, TareaService tareas) {
        this.autenticador = autenticador;
        this.tareas = tareas;
    }

    @GetMapping
    public List<TareaResponse> delAlumno(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return tareas.delAlumno(autenticador.estudianteDe(authorization));
    }

    // Mismo contrato que /niveles/{id}/lectura; nivelId es el nivel donde se guardará la grabación
    @GetMapping("/{asignacionId}/lectura")
    public LecturaNivelResponse lectura(
            @PathVariable long asignacionId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return tareas.lecturaDeTarea(autenticador.estudianteDe(authorization), asignacionId);
    }
}
