package com.proyecto.usuario.estudiante.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Palabras agudas, graves y esdrújulas para los ejercicios de tildes del ciclo V
class AcentuacionTest {

    @ParameterizedTest
    @CsvSource({
            "canción, AGUDA",
            "camión, AGUDA",
            "reloj, AGUDA",
            "pared, AGUDA",
            "maíz, AGUDA",
            "estoy, AGUDA",
            "árbol, GRAVE",
            "lápiz, GRAVE",
            "casa, GRAVE",
            "examen, GRAVE",
            "día, GRAVE",
            "lunes, GRAVE",
            "murciélago, ESDRUJULA",
            "pájaro, ESDRUJULA",
            "música, ESDRUJULA",
            "cuéntamelo, SOBRESDRUJULA",
            "sol, MONOSILABA",
            "Perú, AGUDA"
    })
    void clasifica(String palabra, Acentuacion.Tipo esperado) {
        assertEquals(esperado, Acentuacion.clasificar(palabra));
    }
}
