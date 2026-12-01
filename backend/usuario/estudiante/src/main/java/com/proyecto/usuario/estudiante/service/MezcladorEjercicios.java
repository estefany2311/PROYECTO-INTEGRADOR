package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.service.GeneradorPorCiclo.Candidato;

import java.util.*;

// Elige los ejercicios de un calentamiento: primero los que el alumno no vio en 7 días,
// turnando los tipos (al menos 3 distintos si hay) y nunca dos seguidos del mismo tipo
public final class MezcladorEjercicios {

    private MezcladorEjercicios() {}

    public static List<Candidato> elegir(List<Candidato> candidatos, Set<String> vistos, int cantidad, Random azar) {
        Map<String, Deque<Candidato>> nuevos = agrupar(candidatos.stream().filter(c -> !vistos.contains(c.clave())).toList());
        Map<String, Deque<Candidato>> repetidos = agrupar(candidatos.stream().filter(c -> vistos.contains(c.clave())).toList());

        List<String> tipos = new ArrayList<>(nuevos.keySet());
        Collections.shuffle(tipos, azar);
        List<Candidato> elegidos = new ArrayList<>();
        turnar(tipos, nuevos, elegidos, cantidad);

        // Si faltan ejercicios o tipos, se completa con ya vistos: primero de tipos que todavía no salieron
        if (elegidos.size() < cantidad || tiposDe(elegidos).size() < 3) {
            List<String> otros = new ArrayList<>(repetidos.keySet());
            Collections.shuffle(otros, azar);
            Set<String> usados = tiposDe(elegidos);
            otros.sort(Comparator.comparing(usados::contains));
            int objetivo = Math.max(cantidad, elegidos.size());
            if (elegidos.size() >= cantidad) {
                // Ya hay suficientes, pero con menos de 3 tipos: se cambia el último por uno de otro tipo
                for (String tipo : otros) {
                    if (usados.contains(tipo) || repetidos.get(tipo).isEmpty()) continue;
                    Candidato nuevo = repetidos.get(tipo).poll();
                    elegidos.set(elegidos.size() - 1, nuevo);
                    if (seguidosDelMismoTipo(elegidos)) elegidos.add(0, elegidos.remove(elegidos.size() - 1));
                    usados = tiposDe(elegidos);
                    if (usados.size() >= 3) break;
                }
            } else {
                turnar(otros, repetidos, elegidos, objetivo);
            }
        }
        return elegidos;
    }

    // Toma uno de cada tipo por vuelta, sin repetir el tipo del anterior
    private static void turnar(List<String> tipos, Map<String, Deque<Candidato>> grupos, List<Candidato> elegidos, int cantidad) {
        boolean agrego = true;
        while (elegidos.size() < cantidad && agrego) {
            agrego = false;
            for (String tipo : tipos) {
                if (elegidos.size() >= cantidad) break;
                Deque<Candidato> cola = grupos.get(tipo);
                if (cola.isEmpty()) continue;
                if (!elegidos.isEmpty() && tipoDe(elegidos.get(elegidos.size() - 1)).equals(tipo)) continue;
                elegidos.add(cola.poll());
                agrego = true;
            }
        }
    }

    private static Map<String, Deque<Candidato>> agrupar(List<Candidato> candidatos) {
        Map<String, Deque<Candidato>> grupos = new LinkedHashMap<>();
        for (Candidato c : candidatos) grupos.computeIfAbsent(tipoDe(c), k -> new ArrayDeque<>()).add(c);
        return grupos;
    }

    private static Set<String> tiposDe(List<Candidato> lista) {
        Set<String> tipos = new HashSet<>();
        for (Candidato c : lista) tipos.add(tipoDe(c));
        return tipos;
    }

    static boolean seguidosDelMismoTipo(List<Candidato> lista) {
        for (int i = 1; i < lista.size(); i++) {
            if (tipoDe(lista.get(i)).equals(tipoDe(lista.get(i - 1)))) return true;
        }
        return false;
    }

    private static String tipoDe(Candidato c) {
        return c.ejercicio().tipo();
    }
}
