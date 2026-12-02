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

    // Lección de práctica: hasta delTema ejercicios del tema de la unidad (primero los no vistos) y el resto
    // del repaso del ciclo, intercalados para que no vayan dos seguidos del mismo tipo
    public static List<Candidato> leccion(List<Candidato> tema, List<Candidato> repaso, Set<String> vistos,
                                          int cantidad, int delTema, Random azar) {
        List<Candidato> delTemaMezclados = new ArrayList<>(tema);
        Collections.shuffle(delTemaMezclados, azar);
        delTemaMezclados.sort(Comparator.comparing(c -> vistos.contains(c.clave())));
        List<Candidato> elegidos = new ArrayList<>();
        Set<String> claves = new HashSet<>();
        for (Candidato c : delTemaMezclados) {
            if (elegidos.size() >= Math.min(delTema, cantidad)) break;
            if (claves.add(c.clave())) elegidos.add(c);
        }
        Set<String> evitar = new HashSet<>(vistos);
        evitar.addAll(claves);
        List<Candidato> otros = repaso.stream().filter(c -> !claves.contains(c.clave())).toList();
        elegidos.addAll(elegir(otros, evitar, cantidad - elegidos.size(), azar));
        // Si el repaso no alcanzó, se completa con más del tema
        for (Candidato c : delTemaMezclados) {
            if (elegidos.size() >= cantidad) break;
            if (claves.add(c.clave())) elegidos.add(c);
        }
        return intercalar(elegidos);
    }

    // Reordena para que no vayan dos seguidos del mismo tipo (si se puede), conservando el orden en lo posible
    static List<Candidato> intercalar(List<Candidato> lista) {
        List<Candidato> pendientes = new ArrayList<>(lista);
        List<Candidato> resultado = new ArrayList<>();
        while (!pendientes.isEmpty()) {
            String anterior = resultado.isEmpty() ? null : tipoDe(resultado.get(resultado.size() - 1));
            // Se prefiere el tipo que más queda, para no dejar varios iguales al final
            Map<String, Long> cuantos = new HashMap<>();
            pendientes.forEach(c -> cuantos.merge(tipoDe(c), 1L, Long::sum));
            Candidato siguiente = pendientes.stream()
                    .filter(c -> !tipoDe(c).equals(anterior))
                    .max(Comparator.comparing((Candidato c) -> cuantos.get(tipoDe(c))))
                    .orElse(pendientes.get(0));
            pendientes.remove(siguiente);
            resultado.add(siguiente);
        }
        return resultado;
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
