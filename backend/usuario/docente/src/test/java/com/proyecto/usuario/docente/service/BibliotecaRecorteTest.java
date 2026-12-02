package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Biblioteca: las medidas de un recorte
class BibliotecaRecorteTest {

    @Test
    void laHojaEnteraYUnaParteSeAceptan() {
        assertDoesNotThrow(() -> BibliotecaService.validarRecorte(0, 0, 1, 1));
        assertDoesNotThrow(() -> BibliotecaService.validarRecorte(0.5, 0.25, 0.5, 0.1));
    }

    @ParameterizedTest
    @CsvSource({
            "-0.1, 0, 0.5, 0.5",
            "0.6, 0, 0.5, 0.5",
            "0, 0.9, 0.5, 0.2",
            "0, 0, 0.01, 0.5",
            "0, 0, 0.5, 0",
            "NaN, 0, 0.5, 0.5",
            "0, 0, Infinity, 0.5",
    })
    void rechazaRecortesFueraDeLaHojaODemasiadoPequenos(double x, double y,
                                                        double ancho, double alto) {
        assertThrows(ReglaNegocioException.class,
                () -> BibliotecaService.validarRecorte(x, y, ancho, alto));
    }
}
