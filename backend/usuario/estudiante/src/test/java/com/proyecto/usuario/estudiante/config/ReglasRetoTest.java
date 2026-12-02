package com.proyecto.usuario.estudiante.config;

import com.proyecto.usuario.estudiante.model.ReglaDesbloqueo;
import com.proyecto.usuario.estudiante.repository.ReglaDesbloqueoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// La regla de cada nivel sale de reglas_desbloqueo (Daniela); sin fila o con error, 1 estrella y 0 puntos
class ReglasRetoTest {

    private ReglaDesbloqueoRepository repositorio;
    private ReglasReto reglas;

    @BeforeEach
    void preparar() {
        repositorio = mock(ReglaDesbloqueoRepository.class);
        reglas = new ReglasReto(repositorio, 1);
    }

    @Test
    void leeLaReglaDelNivel() {
        when(repositorio.delNivel(3)).thenReturn(Optional.of(new ReglaDesbloqueo(2, 15)));

        assertEquals(new ReglaDesbloqueo(2, 15), reglas.de(3));
    }

    @Test
    void sinFilaUsaUnaEstrellaYCeroPuntos() {
        when(repositorio.delNivel(3)).thenReturn(Optional.empty());

        assertEquals(new ReglaDesbloqueo(1, 0), reglas.de(3));
    }

    @Test
    void siLaConsultaFallaUsaUnaEstrellaYCeroPuntos() {
        when(repositorio.delNivel(3)).thenThrow(new RuntimeException("sin conexión"));

        assertEquals(new ReglaDesbloqueo(1, 0), reglas.de(3));
    }

    @Test
    void elRespaldoRespetaLaConfiguracion() {
        ReglasReto conDos = new ReglasReto(repositorio, 2);
        when(repositorio.delNivel(3)).thenReturn(Optional.empty());

        assertEquals(new ReglaDesbloqueo(2, 0), conDos.de(3));
    }

    @Test
    void apruebaExigeLasDosCondiciones() {
        when(repositorio.delNivel(3)).thenReturn(Optional.of(new ReglaDesbloqueo(2, 10)));

        assertTrue(reglas.aprueba(3, 2, 10));     // justo en el límite
        assertTrue(reglas.aprueba(3, 3, 25));
        assertFalse(reglas.aprueba(3, 1, 25));    // le faltan estrellas
        assertFalse(reglas.aprueba(3, 3, 9));     // le faltan puntos
        assertFalse(reglas.aprueba(3, 0, 0));
    }
}
