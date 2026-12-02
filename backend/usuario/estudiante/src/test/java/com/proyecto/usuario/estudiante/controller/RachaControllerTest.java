package com.proyecto.usuario.estudiante.controller;

import com.proyecto.usuario.estudiante.dto.RachaResponse;
import com.proyecto.usuario.estudiante.exception.ManejadorErrores;
import com.proyecto.usuario.estudiante.exception.TokenFaltanteException;
import com.proyecto.usuario.estudiante.service.AutenticadorTablet;
import com.proyecto.usuario.estudiante.service.RachaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// GET /api/estudiante/racha
class RachaControllerTest {

    private static final String TOKEN = "Bearer token-de-ana";

    private AutenticadorTablet autenticador;
    private RachaService racha;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        autenticador = mock(AutenticadorTablet.class);
        racha = mock(RachaService.class);
        mvc = MockMvcBuilders.standaloneSetup(new RachaController(autenticador, racha))
                .setControllerAdvice(new ManejadorErrores())
                .build();
    }

    @Test
    void devuelveLaRachaDelAlumnoDelToken() throws Exception {
        when(autenticador.estudianteDe(TOKEN)).thenReturn(7L);
        when(racha.de(7L)).thenReturn(new RachaResponse(4, true));

        mvc.perform(get("/api/estudiante/racha").header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dias").value(4))
                .andExpect(jsonPath("$.practicoHoy").value(true));
    }

    @Test
    void sinTokenResponde401() throws Exception {
        when(autenticador.estudianteDe(null)).thenThrow(new TokenFaltanteException());

        mvc.perform(get("/api/estudiante/racha"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(racha);
    }
}
