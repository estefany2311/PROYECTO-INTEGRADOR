package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.service.GeneradorPorCiclo.Candidato;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

// Ejercicios del texto según el ciclo: cada tipo nuevo es válido y sale del texto
class GeneradorPorCicloTest {

    private static final String TEXTO = "Hace miles de años, los pueblos andinos descubrieron que una pequeña planta "
            + "de las alturas producía granos muy nutritivos. Esa planta es la quinua, que todavía hoy se cultiva en el "
            + "Perú. Los niños comen quinua en el desayuno y también en la cena. La quinua resiste heladas y vive con poca "
            + "agua, pero necesita mucho sol. Entonces los agricultores la siembran en lugares altos y despejados. "
            + "Sus granos son pequeños. Mi abuela prepara una sopa rica. El sol brilla en el campo.";

    private final GeneradorPorCiclo generador = new GeneradorPorCiclo();

    private Map<String, List<Ejercicio>> porTipo(int ciclo, long semilla) {
        return generador.candidatos(TEXTO, ciclo, new Random(semilla)).stream().map(Candidato::ejercicio)
                .collect(Collectors.groupingBy(Ejercicio::tipo));
    }

    private static String soloLetras(String s) {
        return " " + s.toLowerCase().replaceAll("[^\\p{L}]+", " ").trim() + " ";
    }

    @Test
    void elCicloDependeDelGrado() {
        assertEquals(3, GeneradorPorCiclo.cicloDe(1));
        assertEquals(3, GeneradorPorCiclo.cicloDe(2));
        assertEquals(4, GeneradorPorCiclo.cicloDe(3));
        assertEquals(4, GeneradorPorCiclo.cicloDe(4));
        assertEquals(5, GeneradorPorCiclo.cicloDe(5));
        assertEquals(5, GeneradorPorCiclo.cicloDe(6));
    }

    @Test
    void laMismaSemillaDaLosMismosCandidatos() {
        assertEquals(generador.candidatos(TEXTO, 5, new Random(9)), generador.candidatos(TEXTO, 5, new Random(9)));
    }

    @Test
    void cicloTresTieneSusTemas() {
        Set<String> tipos = porTipo(3, 1).keySet();

        assertTrue(tipos.containsAll(Set.of(Ejercicio.FORMA_PALABRA, Ejercicio.ESCUCHA_ELIGE, Ejercicio.COMPLETA,
                Ejercicio.ORDENA_ORACION, Ejercicio.CORRIGE, Ejercicio.PARES, Ejercicio.DICTADO)), tipos.toString());
        porTipo(3, 1).get(Ejercicio.FORMA_PALABRA).forEach(e -> assertTrue(e.opciones().size() <= 3));
    }

    @Test
    void cicloCincoNoTieneSilabasSimplesNiEscucha() {
        Set<String> tipos = porTipo(5, 1).keySet();

        assertFalse(tipos.contains(Ejercicio.FORMA_PALABRA));
        assertFalse(tipos.contains(Ejercicio.ESCUCHA_ELIGE));
        assertTrue(tipos.containsAll(Set.of(Ejercicio.CLASIFICA, Ejercicio.ELIGE_FORMA, Ejercicio.PARES, Ejercicio.DICTADO)), tipos.toString());
    }

    @Test
    void cicloCuatroUsaPalabrasDeTresOMasSilabasYConectores() {
        Map<String, List<Ejercicio>> tipos = porTipo(4, 1);

        tipos.getOrDefault(Ejercicio.FORMA_PALABRA, List.of()).forEach(e -> assertTrue(e.opciones().size() >= 3));
        Ejercicio conector = tipos.get(Ejercicio.COMPLETA).get(0);
        assertTrue(List.of("y", "pero", "porque", "entonces").contains(conector.respuesta()));
        assertTrue(conector.opciones().contains(conector.respuesta()));
    }

    @Test
    void elDictadoSeArmaConLaOracionYTieneDistractoresParecidos() {
        for (int ciclo = 3; ciclo <= 5; ciclo++) {
            for (Ejercicio d : porTipo(ciclo, 2).get(Ejercicio.DICTADO)) {
                List<String> palabras = List.of(d.respuesta().split(" "));
                assertEquals(d.enunciado(), d.respuesta());          // el koala dice lo que hay que armar
                assertTrue(d.opciones().containsAll(palabras));
                int distractores = d.opciones().size() - palabras.size();
                assertTrue(distractores >= 1 && distractores <= 2, d.toString());
                assertTrue(soloLetras(TEXTO).contains(soloLetras(d.respuesta())));
            }
        }
    }

    @Test
    void elDictadoCreceConElGrado() {
        int largoIII = porTipo(3, 3).get(Ejercicio.DICTADO).get(0).respuesta().split(" ").length;
        int largoV = porTipo(5, 3).get(Ejercicio.DICTADO).get(0).respuesta().split(" ").length;

        assertTrue(largoIII <= 6);
        assertTrue(largoV >= 8);
    }

    @Test
    void losParesSonValidos() {
        for (int ciclo : new int[]{3, 5}) {
            for (Ejercicio p : porTipo(ciclo, 4).get(Ejercicio.PARES)) {
                assertTrue(p.opciones().size() >= 3, p.toString());
                assertTrue(p.opciones().stream().allMatch(o -> o.split("=").length == 2), p.toString());
                Set<String> derechas = p.opciones().stream().map(o -> o.split("=")[1]).collect(Collectors.toSet());
                assertEquals(p.opciones().size(), derechas.size(), "cada pareja es única: " + p);
            }
        }
    }

    @Test
    void laConjugacionTieneLaRespuestaEntreOpcionesDistintas() {
        for (Ejercicio e : porTipo(5, 5).get(Ejercicio.ELIGE_FORMA)) {
            assertEquals(3, new HashSet<>(e.opciones()).size(), e.toString());
            assertTrue(e.opciones().contains(e.respuesta()));
            assertTrue(e.enunciado().matches("Elige la forma correcta: (Ayer|Hoy|Mañana) .+ ____ \\(\\p{L}+\\)\\."), e.enunciado());
        }
    }

    @Test
    void clasificarUsaPalabrasDelTextoConSuAcento() {
        for (Ejercicio e : porTipo(5, 6).get(Ejercicio.CLASIFICA)) {
            String palabra = e.enunciado().replace("¿La palabra ", "").replace(" es aguda, grave o esdrújula?", "");
            assertTrue(soloLetras(TEXTO).contains(" " + palabra + " "), palabra);
            assertEquals(Acentuacion.clasificar(palabra).nombre, e.respuesta());
        }
    }

    @Test
    void mayusculaYPuntoTieneUnaSolaBienEscrita() {
        for (Ejercicio e : porTipo(3, 7).get(Ejercicio.CORRIGE)) {
            assertEquals(1, e.opciones().stream().filter(o -> Character.isUpperCase(o.charAt(0)) && o.endsWith(".")).count());
            assertTrue(e.opciones().contains(e.respuesta()));
        }
    }

    @Test
    void ordenaNoRepiteLaOracionDelDictado() {
        for (int ciclo = 3; ciclo <= 5; ciclo++) {
            Map<String, List<Ejercicio>> tipos = porTipo(ciclo, 11);
            Set<String> dictadas = new HashSet<>();
            tipos.getOrDefault(Ejercicio.DICTADO, List.of()).forEach(d -> dictadas.add(d.respuesta()));
            tipos.getOrDefault(Ejercicio.ORDENA_ORACION, List.of()).forEach(o -> assertFalse(dictadas.contains(o.respuesta())));
        }
    }

    @Test
    void lasClavesSonUnicas() {
        List<String> claves = generador.candidatos(TEXTO, 5, new Random(8)).stream().map(Candidato::clave).toList();

        assertEquals(claves.size(), new HashSet<>(claves).size());
    }
}
