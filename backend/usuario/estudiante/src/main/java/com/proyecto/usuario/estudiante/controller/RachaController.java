package com.proyecto.usuario.estudiante.controller;

import com.proyecto.usuario.estudiante.dto.RachaResponse;
import com.proyecto.usuario.estudiante.service.AutenticadorTablet;
import com.proyecto.usuario.estudiante.service.RachaService;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

// GET /api/estudiante/racha · días seguidos practicando del alumno del token · 200 · 401
@RestController
@RequestMapping("/api/estudiante/racha")
public class RachaController {

    private final AutenticadorTablet autenticador;
    private final RachaService racha;

    public RachaController(AutenticadorTablet autenticador, RachaService racha) {
        this.autenticador = autenticador;
        this.racha = racha;
    }

    @GetMapping
    public RachaResponse consultar(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return racha.de(autenticador.estudianteDe(authorization));
    }
}
