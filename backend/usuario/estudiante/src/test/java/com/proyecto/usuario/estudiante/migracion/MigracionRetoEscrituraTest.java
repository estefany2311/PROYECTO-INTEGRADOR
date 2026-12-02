package com.proyecto.usuario.estudiante.migracion;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

// V16: al menos 3 retos por ciclo, con el mínimo de palabras y los tipos que pide cada ciclo, sin voseo
class MigracionRetoEscrituraTest {

    private record Fila(int ciclo, String tipo, String consigna, String pista, String ilustracion, int minimas) {}

    private static String leer(String archivo) throws IOException {
        try (InputStream in = MigracionRetoEscrituraTest.class.getResourceAsStream("/db/migration/" + archivo)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    // Las filas de V16 con la pista que corrige V17
    private static List<Fila> filas() throws IOException {
        Matcher m = Pattern.compile("\\((\\d), '(\\w+)', '([^']*)', '([^']*)', '(\\w+)', (\\d+)\\)")
                .matcher(leer("V16__reto_escritura.sql"));
        Matcher v17 = Pattern.compile("SET pista = '([^']*)'\\s+WHERE .*consigna LIKE '([^'%]*)%'")
                .matcher(leer("V17__reto_escritura_conectores.sql"));
        assertTrue(v17.find(), "V17 no tiene el UPDATE esperado");
        List<Fila> filas = new ArrayList<>();
        while (m.find()) {
            String pista = m.group(3).startsWith(v17.group(2)) ? v17.group(1) : m.group(4);
            filas.add(new Fila(Integer.parseInt(m.group(1)), m.group(2), m.group(3), pista, m.group(5),
                    Integer.parseInt(m.group(6))));
        }
        return filas;
    }

    @Test
    void v17CorrigeUnaSolaFila() throws IOException {
        Matcher v17 = Pattern.compile("LIKE '([^'%]*)%'").matcher(leer("V17__reto_escritura_conectores.sql"));
        assertTrue(v17.find());
        assertEquals(1, filas().stream().filter(f -> f.consigna().startsWith(v17.group(1))).count());
    }

    @Test
    void cadaCicloTieneAlMenosTresRetos() throws IOException {
        Map<Integer, Long> conteo = new TreeMap<>();
        filas().forEach(f -> conteo.merge(f.ciclo(), 1L, Long::sum));

        assertEquals(Set.of(3, 4, 5), conteo.keySet());
        conteo.forEach((ciclo, n) -> assertTrue(n >= 3, "ciclo " + ciclo + " tiene " + n));
    }

    @Test
    void elMinimoDePalabrasVaSegunElCiclo() throws IOException {
        Map<Integer, Integer> minimo = Map.of(3, 15, 4, 40, 5, 80);
        for (Fila f : filas()) {
            assertEquals(minimo.get(f.ciclo()), f.minimas(), f.consigna());
        }
    }

    @Test
    void cadaCicloTieneSusTiposDeTexto() throws IOException {
        Map<Integer, Set<String>> tipos = new HashMap<>();
        filas().forEach(f -> tipos.computeIfAbsent(f.ciclo(), c -> new HashSet<>()).add(f.tipo()));

        assertEquals(Set.of("oraciones"), tipos.get(3));
        assertEquals(Set.of("descripcion", "experiencia", "carta"), tipos.get(4));
        assertEquals(Set.of("opinion", "noticia", "carta_formal", "cuento"), tipos.get(5));
    }

    @Test
    void losRetosMayoresPidenConectoresYTildes() throws IOException {
        for (Fila f : filas()) {
            if (f.ciclo() >= 4) assertTrue(f.pista().toLowerCase().contains("conector")
                    || f.pista().matches(".*(primero|luego|además|porque|sin embargo|de pronto).*"), f.consigna());
            if (f.ciclo() == 5) assertTrue(f.pista().contains("tildes"), f.consigna());
        }
    }

    @Test
    void textosValidosParaLaTablaYLaApp() throws IOException {
        Set<String> consignas = new HashSet<>();
        for (Fila f : filas()) {
            assertTrue(f.consigna().length() <= 300 && f.pista().length() <= 300, f.consigna());
            assertTrue(Set.of("animal", "libro", "lapiz").contains(f.ilustracion()), f.consigna());
            assertTrue(consignas.add(f.consigna()), "repetida: " + f.consigna());
        }
    }

    @Test
    void sinVoseo() throws IOException {
        Pattern voseo = Pattern.compile("(?i)\\b(vos|tenés|podés|querés|sabés|sos|escribí|contá|describí|usá|revisá|pensá|empezá|ponele)\\b");
        for (Fila f : filas()) {
            assertFalse(voseo.matcher(f.consigna() + " " + f.pista()).find(), f.consigna());
        }
    }
}
