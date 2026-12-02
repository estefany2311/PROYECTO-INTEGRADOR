package com.proyecto.usuario.estudiante.migracion;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

// V12: las adivinanzas de las lecturas base no dicen la respuesta en el texto
class MigracionLecturaBaseTest {

    private static String leer(String archivo) throws IOException {
        try (InputStream entrada = MigracionLecturaBaseTest.class.getResourceAsStream("/db/migration/" + archivo)) {
            assertNotNull(entrada, "No existe " + archivo);
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String textoAdivinanza() throws IOException {
        Matcher m = Pattern.compile("SET texto = '([^']*)'\\s*WHERE grado = 2 AND tipo_reto = 'lectura' AND orden = 1")
                .matcher(leer("V12__lectura_base_ejercicios.sql"));
        assertTrue(m.find(), "V12 debe actualizar la adivinanza de 2.º grado");
        return m.group(1);
    }

    @Test
    void laAdivinanzaYaNoDiceLasRespuestas() throws IOException {
        String texto = textoAdivinanza();

        assertFalse(texto.contains("Soy la llama"));
        assertFalse(texto.contains("Soy el sol"));
        assertTrue(texto.endsWith("¿Quién soy?"));
        assertEquals(2, texto.split("¿Quién soy\\?", -1).length - 1);
    }

    @Test
    void laAdivinanzaSigueEnElLargoDeSegundoGrado() throws IOException {
        int palabras = textoAdivinanza().trim().split("\\s+").length;

        assertTrue(palabras >= 60 && palabras <= 90, "tiene " + palabras + " palabras");
    }

    // Paso B: cada una de las 24 lecturas base tiene 2 o 3 preguntas, y la respuesta es una de las opciones
    @Test
    void cadaLecturaBaseTieneSusPreguntasConRespuestaValida() throws IOException {
        Matcher m = Pattern.compile("\\((\\d), '(\\w+)', (\\d), (\\d), '([^']*)', '([^']*)', '([^']*)'\\)")
                .matcher(leer("V12__lectura_base_ejercicios.sql"));
        java.util.Map<String, Integer> porLectura = new java.util.TreeMap<>();
        while (m.find()) {
            String lectura = m.group(1) + "-" + m.group(2) + "-" + m.group(3);
            porLectura.merge(lectura, 1, Integer::sum);
            java.util.List<String> opciones = java.util.List.of(m.group(6).split("\\|"));
            assertTrue(opciones.size() >= 3, lectura + ": " + m.group(5));
            assertEquals(opciones.size(), new java.util.HashSet<>(opciones).size(), "opciones repetidas en " + lectura);
            assertTrue(opciones.contains(m.group(7)), lectura + ": la respuesta no está en las opciones");
            assertFalse(m.group(5).isBlank());
        }
        assertEquals(24, porLectura.size());
        porLectura.forEach((lectura, n) -> assertTrue(n >= 2 && n <= 3, lectura + " tiene " + n));
    }

    // La V11 ya está aplicada en Neon: no se edita, se corrige con V12
    @Test
    void laV11NoSeTocó() throws IOException {
        assertTrue(leer("V11__lectura_base.sql").contains("¿Quién soy? Soy la llama."));
    }
}
