package com.proyecto.usuario.estudiante.controller;

import com.proyecto.usuario.estudiante.dto.HabilidadResponse;
import com.proyecto.usuario.estudiante.dto.LeccionEjerciciosResponse;
import com.proyecto.usuario.estudiante.dto.ResultadoLeccionRequest;
import com.proyecto.usuario.estudiante.dto.ResultadoLeccionResponse;
import com.proyecto.usuario.estudiante.dto.UnidadResponse;
import com.proyecto.usuario.estudiante.service.AutenticadorTablet;
import com.proyecto.usuario.estudiante.service.HabilidadService;
import com.proyecto.usuario.estudiante.service.LeccionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Fase 3: unidades de práctica, sus lecciones y "Mis habilidades", con el token del alumno
@RestController
@RequestMapping("/api/estudiante")
public class LeccionController {

    private final AutenticadorTablet autenticador;
    private final LeccionService lecciones;
    private final HabilidadService habilidades;

    public LeccionController(AutenticadorTablet autenticador, LeccionService lecciones, HabilidadService habilidades) {
        this.autenticador = autenticador;
        this.lecciones = lecciones;
        this.habilidades = habilidades;
    }

    @GetMapping("/unidades")
    public List<UnidadResponse> unidades(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return lecciones.unidades(autenticador.estudianteDe(authorization));
    }

    @GetMapping("/lecciones/{leccionId}/ejercicios")
    public LeccionEjerciciosResponse ejercicios(
            @PathVariable long leccionId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return lecciones.ejercicios(autenticador.estudianteDe(authorization), leccionId);
    }

    @PostMapping("/lecciones/{leccionId}/resultado")
    public ResultadoLeccionResponse resultado(
            @PathVariable long leccionId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody ResultadoLeccionRequest request) {
        return lecciones.resultado(autenticador.estudianteDe(authorization), leccionId, request.aciertos());
    }

    @GetMapping("/habilidades")
    public List<HabilidadResponse> habilidades(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return habilidades.deAlumno(autenticador.estudianteDe(authorization));
    }
}
