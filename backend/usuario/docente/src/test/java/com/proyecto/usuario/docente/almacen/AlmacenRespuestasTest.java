package com.proyecto.usuario.docente.almacen;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Biblioteca: solo se guardan audios WAV de tamaño razonable, con nombre del servidor
class AlmacenRespuestasTest {

    @TempDir Path carpeta;

    private AlmacenRespuestas almacen() {
        return new AlmacenRespuestas(carpeta.toString());
    }

    static byte[] wav(int tamanio) {
        byte[] audio = new byte[tamanio];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, audio, 0, 4);
        System.arraycopy("WAVE".getBytes(StandardCharsets.US_ASCII), 0, audio, 8, 4);
        return audio;
    }

    @Test
    void guardaUnWavYLoVuelveAEncontrar() {
        String nombre = almacen().guardar(wav(100));

        assertTrue(Files.isRegularFile(almacen().ruta(nombre)));
        almacen().borrar(nombre);
        assertFalse(Files.exists(carpeta.resolve(nombre)));
    }

    @Test
    void rechazaLoQueNoEsWavOEsDemasiadoGrande() {
        for (byte[] malo : new byte[][]{null, new byte[0], new byte[200],
                "esto no es un audio, solo texto de prueba largo".getBytes(StandardCharsets.UTF_8),
                wav(AlmacenRespuestas.TAMANIO_MAXIMO + 1)}) {
            assertThrows(ReglaNegocioException.class, () -> almacen().guardar(malo));
        }
    }

    @Test
    void noSirveArchivosConOtrosNombres() throws Exception {
        Files.writeString(carpeta.resolve("secreto.wav"), "x");

        for (String nombre : new String[]{"secreto.wav", "../secreto.wav", "", null}) {
            assertThrows(ReglaNegocioException.class, () -> almacen().ruta(nombre));
        }
    }
}
