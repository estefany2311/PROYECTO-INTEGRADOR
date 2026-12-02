package com.proyecto.usuario.estudiante.controller;

import com.proyecto.usuario.estudiante.dto.HabilidadResponse;
import com.proyecto.usuario.estudiante.dto.LeccionEjerciciosResponse;
import com.proyecto.usuario.estudiante.dto.ResultadoLeccionResponse;
import com.proyecto.usuario.estudiante.dto.UnidadResponse;
import com.proyecto.usuario.estudiante.exception.LeccionBloqueadaException;
import com.proyecto.usuario.estudiante.exception.ManejadorErrores;
import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.service.AutenticadorTablet;
import com.proyecto.usuario.estudiante.service.HabilidadService;
import com.proyecto.usuario.estudiante.service.LeccionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// /unidades, /lecciones/{id}/ejercicios, /lecciones/{id}/resultado y /habilidades
class LeccionControllerTest {

    private static final String TOKEN = "Bearer token-de-luana";

    private LeccionService lecciones;
    private HabilidadService habilidades;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        AutenticadorTablet autenticador = mock(AutenticadorTablet.class);
        lecciones = mock(LeccionService.class);
        habilidades = mock(HabilidadService.class);
        mvc = MockMvcBuilders.standaloneSetup(new LeccionController(autenticador, lecciones, habilidades))
                .setControllerAdvice(new ManejadorErrores())
                .build();
        when(autenticador.estudianteDe(TOKEN)).thenReturn(8L);
    }

    @Test
    void unidadesConSusLecciones() throws Exception {
        when(lecciones.unidades(8L)).thenReturn(List.of(new UnidadResponse(1, 2, "Verbos", "verbos",
                List.of(new UnidadResponse.Leccion(101, 1, "Práctica 1", "desbloqueado", 0)))));

        mvc.perform(get("/api/estudiante/unidades").header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orden").value(2))
                .andExpect(jsonPath("$[0].titulo").value("Verbos"))
                .andExpect(jsonPath("$[0].lecciones[0].estado").value("desbloqueado"));
    }

    @Test
    void ejerciciosDeUnaLeccion() throws Exception {
        when(lecciones.ejercicios(8L, 101)).thenReturn(new LeccionEjerciciosResponse(101, "Práctica 1", "Verbos",
                List.of(new Ejercicio(1, "antes", "clasifica", "¿La palabra árbol es aguda, grave o esdrújula?",
                        List.of("aguda", "grave", "esdrújula"), "grave"))));

        mvc.perform(get("/api/estudiante/lecciones/101/ejercicios").header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ejercicios[0].tipo").value("clasifica"));
    }

    @Test
    void unaLeccionBloqueadaResponde403() throws Exception {
        when(lecciones.ejercicios(8L, 102)).thenThrow(new LeccionBloqueadaException());

        mvc.perform(get("/api/estudiante/lecciones/102/ejercicios").header("Authorization", TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void elResultadoGuardaLosAciertos() throws Exception {
        when(lecciones.resultado(8L, 101, 4)).thenReturn(new ResultadoLeccionResponse(101, 4, 5, 2, true, 2, 102L, "Práctica 2"));

        mvc.perform(post("/api/estudiante/lecciones/101/resultado").header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"aciertos\": 4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estrellas").value(2))
                .andExpect(jsonPath("$.siguienteLeccionId").value(102));
    }

    @Test
    void sinAciertosEsUnError400() throws Exception {
        mvc.perform(post("/api/estudiante/lecciones/101/resultado").header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(lecciones);
    }

    @Test
    void misHabilidades() throws Exception {
        when(habilidades.deAlumno(8L)).thenReturn(List.of(new HabilidadResponse("verbos", "Verbos", 0, false, "Desde 5.º grado")));

        mvc.perform(get("/api/estudiante/habilidades").header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].disponible").value(false))
                .andExpect(jsonPath("$[0].nota").value("Desde 5.º grado"));
    }
}
