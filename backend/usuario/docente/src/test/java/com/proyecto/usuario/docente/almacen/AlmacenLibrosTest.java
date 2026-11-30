package com.proyecto.usuario.docente.almacen;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Biblioteca: solo se descargan PDF del servidor permitido, una vez y completos
class AlmacenLibrosTest {

    private static final String URL = "https://libros.example/server/libro/content";

    @TempDir Path carpeta;
    private final DescargadorPdf descargador = mock(DescargadorPdf.class);
    private AlmacenLibros almacen;

    @BeforeEach
    void preparar() {
        almacen = new AlmacenLibros(carpeta.toString(), "libros.example", descargador);
    }

    private void respondeCon(String contenido) throws IOException {
        when(descargador.abrir(any())).thenAnswer(i ->
                new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)));
    }

    private long archivos() throws IOException {
        try (Stream<Path> lista = Files.list(carpeta)) {
            return lista.count();
        }
    }

    @Test
    void descargaElLibroUnaSolaVez() throws IOException {
        respondeCon("%PDF-1.7 contenido");

        Path primero = almacen.obtener(URL);
        Path segundo = almacen.obtener(URL);

        assertEquals(primero, segundo);
        assertEquals("%PDF-1.7 contenido", Files.readString(primero));
        assertEquals(1, archivos());
        verify(descargador, times(1)).abrir(any());
    }

    @Test
    void rechazaDireccionesDeOtroServidorOSinHttps() {
        for (String url : new String[]{
                "http://libros.example/libro", "https://otro.example/libro",
                "https://libros.example.otro.com/libro", "https://libros.example@otro.com/libro",
                "https://usuario@libros.example/libro", "https://libros.example:8080/libro",
                "https://localhost/libro", "file:///etc/passwd", "no es una dirección", "", null}) {
            ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                    () -> almacen.obtener(url), String.valueOf(url));
            assertEquals(HttpStatus.BAD_GATEWAY, error.getEstado());
        }
        verifyNoInteractions(descargador);
    }

    @Test
    void siNoEsUnPdfNoSeGuardaNada() throws IOException {
        respondeCon("<html>error</html>");

        assertThrows(ReglaNegocioException.class, () -> almacen.obtener(URL));

        assertEquals(0, archivos());
    }

    @Test
    void siFallaLaDescargaSePuedeVolverAIntentar() throws IOException {
        when(descargador.abrir(any()))
                .thenThrow(new IOException("sin conexión"))
                .thenAnswer(i -> new ByteArrayInputStream("%PDF-ok".getBytes(StandardCharsets.UTF_8)));

        assertThrows(ReglaNegocioException.class, () -> almacen.obtener(URL));

        assertEquals("%PDF-ok", Files.readString(almacen.obtener(URL)));
        assertEquals(1, archivos());
    }
}
