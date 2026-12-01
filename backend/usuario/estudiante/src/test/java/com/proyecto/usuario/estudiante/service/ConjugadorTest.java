package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.service.Conjugador.Persona;
import com.proyecto.usuario.estudiante.service.Conjugador.Tiempo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

// Conjugación para los ejercicios de verbos del ciclo V
class ConjugadorTest {

    @ParameterizedTest
    @CsvSource({
            "cantar, PRESENTE, YO, canto",
            "cantar, PASADO, EL, cantó",
            "cantar, FUTURO, NOSOTROS, cantaremos",
            "comer, PRESENTE, TU, comes",
            "comer, PASADO, ELLOS, comieron",
            "comer, FUTURO, YO, comeré",
            "vivir, PRESENTE, NOSOTROS, vivimos",
            "vivir, PASADO, YO, viví",
            "escribir, PASADO, TU, escribiste",
            "caminar, PASADO, ELLOS, caminaron",
            "ser, PRESENTE, YO, soy",
            "ser, PASADO, EL, fue",
            "ser, FUTURO, ELLOS, serán",
            "ir, PRESENTE, NOSOTROS, vamos",
            "ir, FUTURO, TU, irás",
            "tener, PRESENTE, YO, tengo",
            "tener, FUTURO, EL, tendrá",
            "hacer, PASADO, EL, hizo",
            "decir, PASADO, ELLOS, dijeron",
            "poder, PRESENTE, TU, puedes",
            "querer, FUTURO, YO, querré",
            "venir, PRESENTE, EL, viene",
            "estar, PRESENTE, YO, estoy",
            "estar, PASADO, NOSOTROS, estuvimos",
            "estar, FUTURO, ELLOS, estarán"
    })
    void conjuga(String verbo, Tiempo tiempo, Persona persona, String esperado) {
        assertEquals(esperado, Conjugador.conjugar(verbo, tiempo, persona));
    }

    @Test
    void todosLosVerbosDeLaListaSeConjuganEnTodo() {
        for (String verbo : Conjugador.REGULARES) {
            for (Tiempo t : Tiempo.values()) {
                for (Persona p : Persona.values()) {
                    assertFalse(Conjugador.conjugar(verbo, t, p).isBlank());
                }
            }
        }
        for (String verbo : Conjugador.IRREGULARES) {
            for (Tiempo t : Tiempo.values()) {
                for (Persona p : Persona.values()) {
                    assertFalse(Conjugador.conjugar(verbo, t, p).isBlank(), verbo);
                }
            }
        }
    }

    @Test
    void algoQueNoEsInfinitivoEsUnError() {
        assertThrows(IllegalArgumentException.class, () -> Conjugador.conjugar("casa", Tiempo.PASADO, Persona.YO));
    }
}
