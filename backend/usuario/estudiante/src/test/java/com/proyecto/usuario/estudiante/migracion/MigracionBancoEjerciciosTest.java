package com.proyecto.usuario.estudiante.migracion;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

// V13: al menos 15 ejercicios por tema y ciclo, con respuestas válidas y sin voseo
class MigracionBancoEjerciciosTest {

    private record Fila(int ciclo, String tema, String tipo, String enunciado, List<String> opciones, String respuesta) {}

    private static List<Fila> filas() throws IOException {
        String sql;
        try (InputStream in = MigracionBancoEjerciciosTest.class.getResourceAsStream("/db/migration/V13__banco_ejercicios.sql")) {
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Matcher m = Pattern.compile("\\((\\d), '(\\w+)', '(\\w+)', '([^']*)', '([^']*)', (NULL|'[^']*')\\)").matcher(sql);
        List<Fila> filas = new ArrayList<>();
        while (m.find()) {
            String respuesta = m.group(6).equals("NULL") ? m.group(5) : m.group(6).substring(1, m.group(6).length() - 1);
            filas.add(new Fila(Integer.parseInt(m.group(1)), m.group(2), m.group(3), m.group(4),
                    List.of(m.group(5).split("\\|")), respuesta));
        }
        return filas;
    }

    @Test
    void cadaTemaDeCadaCicloTieneAlMenos15() throws IOException {
        Map<String, Integer> conteo = new TreeMap<>();
        filas().forEach(f -> conteo.merge(f.ciclo() + ":" + f.tema(), 1, Integer::sum));

        assertEquals(Set.of("3:mayuscula_punto", "3:rima",
                "4:singular_plural", "4:masculino_femenino", "4:sinonimos_antonimos", "4:signos", "4:conectores", "4:causa_efecto",
                "5:verbos", "5:tildes", "5:categorias", "5:conectores", "5:comparacion_metafora", "5:hecho_opinion",
                "5:idea_principal"), conteo.keySet());
        conteo.forEach((tema, n) -> assertTrue(n >= 15, tema + " tiene " + n));
    }

    @Test
    void lasRespuestasSonValidas() throws IOException {
        for (Fila f : filas()) {
            switch (f.tipo()) {
                case "pares" -> {
                    assertTrue(f.opciones().size() >= 3, f.toString());
                    assertTrue(f.opciones().stream().allMatch(o -> o.split("=").length == 2), f.toString());
                    assertEquals(String.join("|", f.opciones()), f.respuesta());
                    assertEquals(f.opciones().size(), f.opciones().stream().map(o -> o.split("=")[1]).distinct().count(), f.toString());
                }
                case "arma_oracion" -> {
                    List<String> fichas = new ArrayList<>(f.opciones());
                    for (String palabra : f.respuesta().split(" ")) assertTrue(fichas.remove(palabra), f + " sin ficha " + palabra);
                    assertTrue(fichas.size() >= 1 && fichas.size() <= 2, "1 o 2 distractores: " + f);
                }
                default -> {
                    assertTrue(f.opciones().contains(f.respuesta()), f.toString());
                    assertEquals(f.opciones().size(), new HashSet<>(f.opciones()).size(), f.toString());
                }
            }
        }
    }

    @Test
    void sinVoseo() throws IOException {
        Pattern voseo = Pattern.compile("(?i)\\b(vos|tenés|podés|querés|sabés|sos|elegí|escribí|tocá|mirá|uní|completá|ordená)\\b");
        for (Fila f : filas()) {
            assertFalse(voseo.matcher(f.enunciado()).find(), f.enunciado());
        }
    }
}
