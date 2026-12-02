package com.proyecto.usuario.estudiante.controller;

import com.proyecto.usuario.estudiante.dto.CompraPremioResponse;
import com.proyecto.usuario.estudiante.dto.PremiosResponse;
import com.proyecto.usuario.estudiante.service.AutenticadorTablet;
import com.proyecto.usuario.estudiante.service.PremioService;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

// Fase 4: hojitas, desafíos, cofre, insignias y protector de racha, con el token del alumno.
// Llamar dos veces no entrega premios repetidos
@RestController
@RequestMapping("/api/estudiante/premios")
public class PremioController {

    private final AutenticadorTablet autenticador;
    private final PremioService premios;

    public PremioController(AutenticadorTablet autenticador, PremioService premios) {
        this.autenticador = autenticador;
        this.premios = premios;
    }

    @GetMapping
    public PremiosResponse premios(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return premios.de(autenticador.estudianteDe(authorization));
    }

    @PostMapping("/cofre")
    public CompraPremioResponse cofre(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return premios.abrirCofre(autenticador.estudianteDe(authorization));
    }

    @PostMapping("/protector")
    public CompraPremioResponse protector(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return premios.comprarProtector(autenticador.estudianteDe(authorization));
    }
}
