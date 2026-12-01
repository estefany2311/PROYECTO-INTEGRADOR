package com.proyecto.usuario.estudiante.controller;

import com.proyecto.usuario.estudiante.dto.EjerciciosNivelResponse;
import com.proyecto.usuario.estudiante.service.AutenticadorTablet;
import com.proyecto.usuario.estudiante.service.EjercicioService;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

// Lección interactiva del nivel (Parte 3): ejercicios antes y después de leer, con el token del alumno
@RestController
@RequestMapping("/api/estudiante/niveles")
public class EjercicioController {

    private final AutenticadorTablet autenticador;
    private final EjercicioService ejercicios;

    public EjercicioController(AutenticadorTablet autenticador, EjercicioService ejercicios) {
        this.autenticador = autenticador;
        this.ejercicios = ejercicios;
    }

    @GetMapping("/{nivelId}/ejercicios")
    public EjerciciosNivelResponse ejercicios(
            @PathVariable int nivelId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        long estudianteId = autenticador.estudianteDe(authorization);
        return ejercicios.delNivel(estudianteId, nivelId);
    }
}
