package com.proyecto.usuario.estudiante.controller;

import com.proyecto.usuario.estudiante.dto.CompraPremioResponse;
import com.proyecto.usuario.estudiante.dto.PremiosResponse;
import com.proyecto.usuario.estudiante.exception.ManejadorErrores;
import com.proyecto.usuario.estudiante.exception.PremioNoDisponibleException;
import com.proyecto.usuario.estudiante.service.AutenticadorTablet;
import com.proyecto.usuario.estudiante.service.PremioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// GET /premios, POST /premios/cofre y POST /premios/protector
class PremioControllerTest {

    private static final String TOKEN = "Bearer token-de-luana";

    private PremioService premios;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        AutenticadorTablet autenticador = mock(AutenticadorTablet.class);
        premios = mock(PremioService.class);
        mvc = MockMvcBuilders.standaloneSetup(new PremioController(autenticador, premios))
                .setControllerAdvice(new ManejadorErrores())
                .build();
        when(autenticador.estudianteDe(TOKEN)).thenReturn(8L);
    }

    @Test
    void devuelveHojitasDesafiosCofreEInsignias() throws Exception {
        when(premios.de(8L)).thenReturn(new PremiosResponse(35, 7, true, 0, 30,
                List.of(new PremiosResponse.Desafio("leer", "Lee 1 lectura en voz alta", 1, 1, true)),
                new PremiosResponse.Cofre(false, false, 15),
                List.of(new PremiosResponse.Insignia("racha:7", "Una semana", 7, 25, true, null)),
                List.of("racha:7")));

        mvc.perform(get("/api/estudiante/premios").header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hojas").value(35))
                .andExpect(jsonPath("$.desafios[0].completo").value(true))
                .andExpect(jsonPath("$.cofre.hojas").value(15))
                .andExpect(jsonPath("$.insignias[0].ganada").value(true))
                .andExpect(jsonPath("$.nuevas[0]").value("racha:7"));
    }

    @Test
    void abrirElCofre() throws Exception {
        when(premios.abrirCofre(8L)).thenReturn(new CompraPremioResponse(true, 15, 50, 0));

        mvc.perform(post("/api/estudiante/premios/cofre").header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hojasGanadas").value(15));
    }

    @Test
    void sinHojitasElProtectorResponde409ConElMotivo() throws Exception {
        when(premios.comprarProtector(8L)).thenThrow(new PremioNoDisponibleException("Te faltan hojitas: el protector cuesta 30"));

        mvc.perform(post("/api/estudiante/premios/protector").header("Authorization", TOKEN))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Te faltan hojitas: el protector cuesta 30"));
    }
}
