package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.RachaResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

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

    // ---- Fase 4: protector de racha ----

    @Test
    void unProtectorCubreUnDiaSinPracticarYLaRachaSigue() {
        RachaService.Calculo c = RachaService.calcular(List.of(HOY, antes(2), antes(3)), HOY, List.of(antes(5)), Set.of());

        assertEquals(new RachaResponse(3, true), c.racha());          // el día cubierto no suma, pero no corta
        assertEquals(List.of(antes(1)), c.cubiertosAhora());
    }

    @Test
    void unDiaYaCubiertoNoGastaOtroProtector() {
        RachaService.Calculo c = RachaService.calcular(List.of(HOY, antes(2), antes(3)), HOY, List.of(antes(5)), Set.of(antes(1)));

        assertEquals(new RachaResponse(3, true), c.racha());
        assertEquals(List.of(), c.cubiertosAhora());
    }

    @Test
    void unProtectorCompradoDespuesDelDiaPerdidoNoLoRecupera() {
        RachaService.Calculo c = RachaService.calcular(List.of(HOY, antes(2), antes(3)), HOY, List.of(HOY), Set.of());

        assertEquals(new RachaResponse(1, true), c.racha());
        assertEquals(List.of(), c.cubiertosAhora());
    }

    @Test
    void unProtectorSoloCubreUnDia() {
        // Faltó dos días seguidos: con un protector no alcanza
        RachaService.Calculo c = RachaService.calcular(List.of(HOY, antes(3), antes(4)), HOY, List.of(antes(6)), Set.of());

        assertEquals(new RachaResponse(1, true), c.racha());
        assertEquals(List.of(), c.cubiertosAhora());
    }

    @Test
    void siAyerNoPracticoYTieneProtectorLaRachaDeAntesSigueViva() {
        RachaService.Calculo c = RachaService.calcular(List.of(antes(2), antes(3)), HOY, List.of(antes(4)), Set.of());

        assertEquals(new RachaResponse(2, false), c.racha());
        assertEquals(List.of(antes(1)), c.cubiertosAhora());
    }

    @Test
    void sinProtectorAlgunoEsComoAntes() {
        RachaService.Calculo c = RachaService.calcular(List.of(HOY, antes(2)), HOY, List.of(), Set.of());

        assertEquals(new RachaResponse(1, true), c.racha());
    }
}
