package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.model.Consigna;
import com.proyecto.usuario.estudiante.repository.BancoEjercicioRepository;
import com.proyecto.usuario.estudiante.repository.ConsignaRepository;
import com.proyecto.usuario.estudiante.repository.RetoEscrituraRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// El reto de escritura depende del grado, cambia entre intentos y usa V4 como respaldo
class ConsignaPorGradoTest {

    private static final Consigna V4 = new Consigna(2, "Escribe tres oraciones sobre tu animal favorito.", null, "animal", 15);

    private RetoEscrituraRepository retos;
    private BancoEjercicioRepository banco;
    private ConsignaRepository respaldo;
    private ConsignaPorGrado servicio;

    private static List<Consigna> delCiclo(int ciclo, int minimas) {
        return IntStream.rangeClosed(1, 4)
                .mapToObj(i -> new Consigna(2, "Reto " + i + " del ciclo " + ciclo, "Pista", "lapiz", minimas))
                .toList();
    }

    @BeforeEach
    void preparar() {
        retos = mock(RetoEscrituraRepository.class);
        banco = mock(BancoEjercicioRepository.class);
        respaldo = mock(ConsignaRepository.class);
        servicio = new ConsignaPorGrado(retos, banco, respaldo);
        when(retos.deCiclo(eq(3), anyInt())).thenReturn(delCiclo(3, 15));
        when(retos.deCiclo(eq(4), anyInt())).thenReturn(delCiclo(4, 40));
        when(retos.deCiclo(eq(5), anyInt())).thenReturn(delCiclo(5, 80));
        when(respaldo.delNivel(2)).thenReturn(Optional.of(V4));
    }

    @Test
    void unAlumnoDeSextoRecibeUnRetoDelCicloV() {
        when(banco.gradoDe(11L)).thenReturn(Optional.of(6));

        Consigna c = servicio.para(11L, 2).orElseThrow();

        assertTrue(c.consigna().endsWith("del ciclo 5"), c.consigna());
        assertEquals(80, c.palabrasMinimas());
        verify(respaldo, never()).delNivel(anyInt());
    }

    @Test
    void cadaGradoVaASuCiclo() {
        int[][] casos = {{1, 15}, {2, 15}, {3, 40}, {4, 40}, {5, 80}, {6, 80}};
        for (int[] caso : casos) {
            when(banco.gradoDe(1L)).thenReturn(Optional.of(caso[0]));
            assertEquals(caso[1], servicio.para(1L, 2).orElseThrow().palabrasMinimas(), "grado " + caso[0]);
        }
    }

    @Test
    void enCadaIntentoSaleOtroReto() {
        when(banco.gradoDe(11L)).thenReturn(Optional.of(6));
        Set<String> vistos = new HashSet<>();
        String anterior = null;
        for (int intento = 0; intento < 4; intento++) {
            when(retos.textosEnviados(11L, 2)).thenReturn(intento);
            String reto = servicio.para(11L, 2).orElseThrow().consigna();
            assertNotEquals(anterior, reto);
            vistos.add(reto);
            anterior = reto;
        }
        assertEquals(4, vistos.size());   // recorre todos antes de repetir
    }

    @Test
    void elMismoIntentoDaElMismoReto() {
        when(banco.gradoDe(11L)).thenReturn(Optional.of(4));
        when(retos.textosEnviados(11L, 2)).thenReturn(2);

        // La consigna que ve y la que se valida al enviar son la misma
        assertEquals(servicio.para(11L, 2), servicio.para(11L, 2));
    }

    @Test
    void sinGradoSeUsaLaConsignaDelNivel() {
        when(banco.gradoDe(11L)).thenReturn(Optional.empty());

        assertEquals(Optional.of(V4), servicio.para(11L, 2));
    }

    @Test
    void siLaTablaNuevaFallaSeUsaLaConsignaDelNivel() {
        when(banco.gradoDe(11L)).thenReturn(Optional.of(6));
        when(retos.deCiclo(eq(5), anyInt())).thenThrow(new RuntimeException("relation reto_escritura does not exist"));

        assertEquals(Optional.of(V4), servicio.para(11L, 2));
    }

    @Test
    void siNoSePuedenContarLosIntentosIgualDaUnReto() {
        when(banco.gradoDe(11L)).thenReturn(Optional.of(6));
        when(retos.textosEnviados(11L, 2)).thenThrow(new RuntimeException("sin conexión"));

        assertEquals(80, servicio.para(11L, 2).orElseThrow().palabrasMinimas());
    }

    @Test
    void elIndiceSiempreEstaEnLaLista() {
        for (long alumno = -3; alumno < 50; alumno++) {
            int i = ConsignaPorGrado.indice(alumno, 5, 7, 6);
            assertTrue(i >= 0 && i < 6);
        }
    }
}
