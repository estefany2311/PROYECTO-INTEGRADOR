package com.proyecto.usuario.estudiante.controller;

import com.proyecto.usuario.estudiante.dto.EjerciciosNivelResponse;
import com.proyecto.usuario.estudiante.exception.ManejadorErrores;
import com.proyecto.usuario.estudiante.exception.NivelBloqueadoException;
import com.proyecto.usuario.estudiante.exception.SesionVencidaException;
import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.service.AutenticadorTablet;
import com.proyecto.usuario.estudiante.service.EjercicioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// GET /api/estudiante/niveles/{nivelId}/ejercicios
class EjercicioControllerTest {

    private static final String TOKEN = "Bearer token-de-ana";

    private AutenticadorTablet autenticador;
    private EjercicioService service;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        autenticador = mock(AutenticadorTablet.class);
        service = mock(EjercicioService.class);
        mvc = MockMvcBuilders.standaloneSetup(new EjercicioController(autenticador, service))
                .setControllerAdvice(new ManejadorErrores())
                .build();
        when(autenticador.estudianteDe(TOKEN)).thenReturn(8L);
    }

    @Test
    void devuelveLosEjerciciosDelNivel() throws Exception {
        when(service.delNivel(8L, 1)).thenReturn(new EjerciciosNivelResponse(1, "base", 5L, List.of(
                new Ejercicio(1, "antes", "forma_palabra", "Forma la palabra", List.of("ma", "lla"), "llama"),
                new Ejercicio(1, "despues", "opcion_multiple", "¿Quién soy?", List.of("el cóndor", "la llama"), "la llama"))));

        mvc.perform(get("/api/estudiante/niveles/1/ejercicios").header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nivelId").value(1))
                .andExpect(jsonPath("$.origen").value("base"))
                .andExpect(jsonPath("$.lecturaId").value(5))
                .andExpect(jsonPath("$.ejercicios[0].tipo").value("forma_palabra"))
                .andExpect(jsonPath("$.ejercicios[0].opciones[0]").value("ma"))
                .andExpect(jsonPath("$.ejercicios[0].respuesta").value("llama"))
                .andExpect(jsonPath("$.ejercicios[1].momento").value("despues"))
                .andExpect(jsonPath("$.ejercicios[1].enunciado").value("¿Quién soy?"));
    }

    @Test
    void sinTokenValidoResponde401() throws Exception {
        when(autenticador.estudianteDe(null)).thenThrow(new SesionVencidaException());

        mvc.perform(get("/api/estudiante/niveles/1/ejercicios"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void nivelBloqueadoResponde403() throws Exception {
        when(service.delNivel(8L, 4)).thenThrow(new NivelBloqueadoException("Primeros pasos"));

        mvc.perform(get("/api/estudiante/niveles/4/ejercicios").header("Authorization", TOKEN))
                .andExpect(status().isForbidden());
    }
}
