package com.proyecto.usuario.estudiante.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Separador de sílabas para el ejercicio "Forma la palabra"
class SilabasEspanolTest {

    @ParameterizedTest
    @CsvSource({
            "llama, lla-ma",
            "chocolate, cho-co-la-te",
            "árbol, ár-bol",
            "Lucho, lu-cho",
            "perro, pe-rro",
            "libro, li-bro",
            "cuatro, cua-tro",
            "queso, que-so",
            "guitarra, gui-ta-rra",
            "agua, a-gua",
            "día, dí-a",
            "poeta, po-e-ta",
            "instante, ins-tan-te",
            "construir, cons-truir",
            "cóndor, cón-dor",
            "pájaro, pá-ja-ro",
            "ahora, a-ho-ra",
            "playa, pla-ya",
            "hoy, hoy",
            "ciudad, ciu-dad",
            "pingüino, pin-güi-no",
            "leer, le-er"
    })
    void separaComoEnLaEscuela(String palabra, String esperado) {
        assertEquals(esperado, String.join("-", SilabasEspanol.separar(palabra)));
    }
}
