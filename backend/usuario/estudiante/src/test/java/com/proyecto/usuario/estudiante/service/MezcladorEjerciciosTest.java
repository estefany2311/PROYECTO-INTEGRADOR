package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.service.GeneradorPorCiclo.Candidato;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

// La mezcla: tipos turnados, nunca dos seguidos del mismo tipo y lo visto al final
class MezcladorEjerciciosTest {

    private static Candidato c(String tipo, int n) {
        return new Candidato(tipo + ":" + n, new Ejercicio(0, "antes", tipo, tipo + " " + n, List.of("a", "b"), "a"));
    }

    private static List<Candidato> pool() {
        List<Candidato> lista = new ArrayList<>();
        for (String tipo : List.of("completa", "pares", "dictado", "clasifica")) {
            for (int i = 0; i < 3; i++) lista.add(c(tipo, i));
        }
        return lista;
    }

    @Test
    void turnaLosTiposSinRepetirSeguidos() {
        List<Candidato> elegidos = MezcladorEjercicios.elegir(pool(), Set.of(), 4, new Random(1));

        assertEquals(4, elegidos.size());
        assertEquals(4, elegidos.stream().map(e -> e.ejercicio().tipo()).distinct().count());
        assertFalse(MezcladorEjercicios.seguidosDelMismoTipo(elegidos));
    }

    @Test
    void lasMismaSemillaEligeLoMismo() {
        assertEquals(MezcladorEjercicios.elegir(pool(), Set.of(), 4, new Random(3)),
                MezcladorEjercicios.elegir(pool(), Set.of(), 4, new Random(3)));
    }

    @Test
    void noEligeLoVistoMientrasHayaOtros() {
        Set<String> vistos = new HashSet<>();
        for (String tipo : List.of("completa", "pares", "dictado", "clasifica")) vistos.add(tipo + ":0");

        List<Candidato> elegidos = MezcladorEjercicios.elegir(pool(), vistos, 4, new Random(1));

        assertTrue(elegidos.stream().noneMatch(e -> vistos.contains(e.clave())));
    }

    @Test
    void siTodoEstaVistoIgualArmaLaLeccion() {
        Set<String> vistos = new HashSet<>();
        pool().forEach(e -> vistos.add(e.clave()));

        List<Candidato> elegidos = MezcladorEjercicios.elegir(pool(), vistos, 4, new Random(1));

        assertEquals(4, elegidos.size());
        assertFalse(MezcladorEjercicios.seguidosDelMismoTipo(elegidos));
    }

    @Test
    void siLoNuevoEsDeUnSoloTipoCompletaConOtrosTiposYaVistos() {
        List<Candidato> lista = new ArrayList<>();
        for (int i = 0; i < 5; i++) lista.add(c("completa", i));
        lista.add(c("pares", 0));
        lista.add(c("dictado", 0));

        List<Candidato> elegidos = MezcladorEjercicios.elegir(lista, Set.of("pares:0", "dictado:0"), 4, new Random(2));

        assertTrue(elegidos.stream().map(e -> e.ejercicio().tipo()).distinct().count() >= 3, elegidos.toString());
        assertFalse(MezcladorEjercicios.seguidosDelMismoTipo(elegidos));
    }
}
