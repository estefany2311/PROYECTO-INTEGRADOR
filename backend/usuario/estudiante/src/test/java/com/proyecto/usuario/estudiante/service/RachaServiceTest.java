package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.RachaResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Días seguidos practicando
class RachaServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 30);

    private static LocalDate antes(int dias) {
        return HOY.minusDays(dias);
    }

    @Test
    void cuentaLosDiasSeguidosHastaHoy() {
        assertEquals(new RachaResponse(3, true), RachaService.calcular(List.of(HOY, antes(1), antes(2)), HOY));
    }

    @Test
    void siHoyNoPracticoSigueDesdeAyer() {
        assertEquals(new RachaResponse(2, false), RachaService.calcular(List.of(antes(1), antes(2)), HOY));
    }

    @Test
    void unDiaSinPracticarCortaLaRacha() {
        assertEquals(new RachaResponse(1, true), RachaService.calcular(List.of(HOY, antes(2), antes(3)), HOY));
    }

    @Test
    void siNoPracticoNiHoyNiAyerEsCero() {
        assertEquals(new RachaResponse(0, false), RachaService.calcular(List.of(antes(2), antes(3)), HOY));
    }

    @Test
    void sinNadaEnviadoEsCero() {
        assertEquals(new RachaResponse(0, false), RachaService.calcular(List.of(), HOY));
    }
}
