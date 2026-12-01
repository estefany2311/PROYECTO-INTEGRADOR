package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.model.Ejercicio;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

// Ejercicios de antes de leer, armados solo con el texto y siempre iguales para el mismo texto
class GeneradorEjerciciosTest {

    private static final String LUCHO = "Tengo un gato. Se llama Lucho. Lucho es gris y tiene ojos verdes. "
            + "Le gusta dormir al sol. En la mañana toma leche. En la tarde juega con una pelota de lana. "
            + "En la noche duerme a los pies de mi cama. Yo quiero mucho a mi gato.";

    private final GeneradorEjercicios generador = new GeneradorEjercicios();

    private static Ejercicio delTipo(List<Ejercicio> ejercicios, String tipo) {
        return ejercicios.stream().filter(e -> tipo.equals(e.tipo())).findFirst()
                .orElseThrow(() -> new AssertionError("Falta el ejercicio " + tipo));
    }

    private static String soloLetras(String s) {
        return s.toLowerCase().replaceAll("[^\\p{L}]+", " ").trim();
    }

    @Test
    void elMismoTextoDaLosMismosEjercicios() {
        assertEquals(generador.generar(LUCHO), generador.generar(LUCHO));
    }

    @Test
    void generaLosTresTiposAntesDeLeerNumerados() {
        List<Ejercicio> ejercicios = generador.generar(LUCHO);

        assertEquals(List.of(Ejercicio.FORMA_PALABRA, Ejercicio.COMPLETA, Ejercicio.ORDENA_ORACION),
                ejercicios.stream().map(Ejercicio::tipo).toList());
        assertEquals(List.of(1, 2, 3), ejercicios.stream().map(Ejercicio::orden).toList());
        assertTrue(ejercicios.stream().allMatch(e -> Ejercicio.ANTES.equals(e.momento())));
    }

    @Test
    void sinTextoNoHayEjercicios() {
        assertTrue(generador.generar("").isEmpty());
        assertTrue(generador.generar(null).isEmpty());
    }

    // Revisa que cada ejercicio sea válido y salga del texto
    private static void validar(String texto, List<Ejercicio> ejercicios) {
        String textoPlano = " " + soloLetras(texto) + " ";

        Ejercicio forma = delTipo(ejercicios, Ejercicio.FORMA_PALABRA);
        List<String> silabas = SilabasEspanol.separar(forma.respuesta());
        assertTrue(silabas.size() >= 2 && silabas.size() <= 3, forma.respuesta());
        assertEquals(new HashSet<>(silabas), new HashSet<>(forma.opciones()));
        assertNotEquals(silabas, forma.opciones(), "las sílabas deben ir desordenadas");
        assertTrue(textoPlano.contains(" " + forma.respuesta() + " "), forma.respuesta());

        Ejercicio completa = delTipo(ejercicios, Ejercicio.COMPLETA);
        assertTrue(completa.enunciado().contains("____"));
        assertEquals(3, new HashSet<>(completa.opciones()).size());
        assertTrue(completa.opciones().contains(completa.respuesta()));
        for (String opcion : completa.opciones()) {
            assertTrue(textoPlano.contains(" " + opcion.toLowerCase() + " "), opcion);
        }
        assertTrue(texto.contains(completa.enunciado().replace("____", completa.respuesta())));

        Ejercicio ordena = delTipo(ejercicios, Ejercicio.ORDENA_ORACION);
        List<String> enOrden = List.of(ordena.respuesta().split(" "));
        assertTrue(enOrden.size() >= 3 && enOrden.size() <= 7, ordena.respuesta());
        assertEquals(enOrden.stream().sorted().toList(), ordena.opciones().stream().sorted().toList());
        assertNotEquals(enOrden, ordena.opciones(), "las palabras deben ir desordenadas");
        assertTrue(textoPlano.contains(" " + soloLetras(ordena.respuesta()) + " "), ordena.respuesta());
    }

    @Test
    void conElTextoDeLuchoLosEjerciciosSonValidos() {
        validar(LUCHO, generador.generar(LUCHO));
    }

    // Los 24 textos de lectura_base (V11, con la adivinanza corregida en V12) dan sus 3 ejercicios válidos
    @Test
    void todasLasLecturasBaseTienenSusTresEjercicios() throws IOException {
        List<String> textos = textosBase();
        assertEquals(24, textos.size());
        for (String texto : textos) {
            List<Ejercicio> ejercicios = generador.generar(texto);
            assertEquals(3, ejercicios.size(), texto);
            validar(texto, ejercicios);
        }
    }

    // Los ejercicios de antes de leer no revelan las respuestas de las adivinanzas
    @Test
    void laAdivinanzaNoSeRevelaEnLosEjercicios() throws IOException {
        String adivinanza = textosBase().stream().filter(t -> t.contains("¿Quién soy?")).findFirst().orElseThrow();

        for (Ejercicio e : generador.generar(adivinanza)) {
            String todo = (e.enunciado() + " " + e.opciones() + " " + e.respuesta()).toLowerCase();
            assertFalse(todo.contains("llama"), todo);
            assertFalse(todo.matches(".*\\bsol\\b.*"), todo);
        }
    }

    private static String leer(String archivo) throws IOException {
        try (InputStream entrada = GeneradorEjerciciosTest.class.getResourceAsStream("/db/migration/" + archivo)) {
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> textosBase() throws IOException {
        Matcher corregida = Pattern.compile("SET texto = '([^']*)'").matcher(leer("V12__lectura_base_ejercicios.sql"));
        assertTrue(corregida.find());
        List<String> textos = new ArrayList<>();
        Matcher m = Pattern.compile("\\(\\d, '\\w+', \\d, '[^']*',\\s*'([^']*)'\\)").matcher(leer("V11__lectura_base.sql"));
        while (m.find()) textos.add(m.group(1).contains("Soy la llama") ? corregida.group(1) : m.group(1));
        return textos;
    }
}
