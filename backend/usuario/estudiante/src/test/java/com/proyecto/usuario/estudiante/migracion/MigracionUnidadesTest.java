package com.proyecto.usuario.estudiante.migracion;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

// V14: 5 unidades por ciclo (desde la sección 2), con temas que el servicio sabe armar, y 4 lecciones cada una
class MigracionUnidadesTest {

    private static final Set<String> TEMAS_CONOCIDOS = Set.of("silabas", "escucha", "mayuscula_punto", "rima", "comprension",
            "plural_genero", "sinonimos", "signos", "conectores", "verbos", "tildes", "palabras");

    private static String sql() throws IOException {
        try (InputStream in = MigracionUnidadesTest.class.getResourceAsStream("/db/migration/V14__unidades_y_lecciones.sql")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void cincoUnidadesPorCicloDesdeLaSeccionDos() throws IOException {
        Matcher m = Pattern.compile("\\((\\d), (\\d), '([^']+)', '(\\w+)'\\)").matcher(sql());
        Map<Integer, List<Integer>> ordenes = new TreeMap<>();
        while (m.find()) {
            ordenes.computeIfAbsent(Integer.parseInt(m.group(1)), k -> new ArrayList<>()).add(Integer.parseInt(m.group(2)));
            assertTrue(TEMAS_CONOCIDOS.contains(m.group(4)), m.group(4));
        }
        assertEquals(Set.of(3, 4, 5), ordenes.keySet());
        ordenes.values().forEach(o -> assertEquals(List.of(2, 3, 4, 5, 6), o));
    }

    @Test
    void cuatroLeccionesPorUnidadConCincoEjercicios() throws IOException {
        String sql = sql();
        assertTrue(sql.contains("(1, 'Práctica 1'), (2, 'Práctica 2'), (3, 'Práctica 3'), (4, 'Repaso')"));
        assertTrue(sql.contains("SELECT un.id, l.orden, l.titulo, un.tema, 5"));
        assertTrue(sql.contains("generate_series(1, 6)"));
    }
}
