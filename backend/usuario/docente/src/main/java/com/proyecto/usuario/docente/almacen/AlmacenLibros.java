package com.proyecto.usuario.docente.almacen;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Biblioteca: guarda en este equipo una copia de los PDF de los libros.
 *
 * <p>El servidor del Minedu obliga a descargarlos y no deja mostrarlos dentro de
 * otra página, así que el backend los trae una sola vez y los entrega para
 * leerlos en el portal.</p>
 *
 * <p>La dirección viene de una tabla de otro módulo, así que solo se descarga por
 * HTTPS desde el servidor permitido ({@code app.biblioteca.servidor}), con un
 * tamaño máximo y comprobando que sea un PDF.</p>
 */
@Component
public class AlmacenLibros {

    private static final Logger log = LoggerFactory.getLogger(AlmacenLibros.class);
    private static final byte[] FIRMA_PDF = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    static final long TAMANIO_MAXIMO = 80L * 1024 * 1024;

    private final Path carpeta;
    private final String servidorPermitido;
    private final DescargadorPdf descargador;
    // un candado por archivo: dos peticiones no descargan el mismo libro a la vez
    private final Map<String, Object> candados = new ConcurrentHashMap<>();

    @Autowired
    public AlmacenLibros(
            @Value("${app.biblioteca.directorio:${user.home}/plataforma-educativa/libros}") String carpeta,
            @Value("${app.biblioteca.servidor:bibliotecaescolar.minedu.gob.pe}") String servidorPermitido,
            DescargadorPdf descargador) {
        this.carpeta = Path.of(carpeta).toAbsolutePath().normalize();
        this.servidorPermitido = servidorPermitido;
        this.descargador = descargador;
    }

    /** @return la copia local del PDF; la descarga si todavía no existe */
    public Path obtener(String urlPdf) {
        URI direccion = validar(urlPdf);
        String nombre = huellaDe(direccion.toString()) + ".pdf";
        Path destino = carpeta.resolve(nombre);
        synchronized (candados.computeIfAbsent(nombre, n -> new Object())) {
            if (!Files.isRegularFile(destino)) {
                descargar(direccion, destino);
            }
        }
        return destino;
    }

    private URI validar(String urlPdf) {
        try {
            URI direccion = URI.create(urlPdf == null ? "" : urlPdf.trim());
            if ("https".equalsIgnoreCase(direccion.getScheme())
                    && servidorPermitido.equalsIgnoreCase(direccion.getHost())
                    && direccion.getUserInfo() == null
                    && (direccion.getPort() == -1 || direccion.getPort() == 443)) {
                return direccion;
            }
        } catch (IllegalArgumentException e) {
            // dirección mal escrita: se trata igual que una no permitida
        }
        throw new ReglaNegocioException(
                "El enlace de este libro no está permitido", HttpStatus.BAD_GATEWAY);
    }

    private void descargar(URI direccion, Path destino) {
        Path temporal = null;
        try {
            Files.createDirectories(carpeta);
            temporal = Files.createTempFile(carpeta, "libro-", ".descargando");
            try (InputStream entrada = descargador.abrir(direccion);
                 OutputStream salida = Files.newOutputStream(temporal)) {
                copiarPdf(entrada, salida);
            }
            // se mueve al final: nunca queda un libro a medias con el nombre bueno
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.warn("No se pudo descargar un libro: {}", e.getMessage());
            throw new ReglaNegocioException(
                    "No se pudo traer el libro del Minedu. Inténtalo en unos minutos",
                    HttpStatus.BAD_GATEWAY);
        } finally {
            if (temporal != null) {
                try {
                    Files.deleteIfExists(temporal);
                } catch (IOException ignorado) {
                    // un temporal sobrante no impide usar la biblioteca
                }
            }
        }
    }

    private static void copiarPdf(InputStream entrada, OutputStream salida) throws IOException {
        byte[] inicio = entrada.readNBytes(FIRMA_PDF.length);
        if (!Arrays.equals(inicio, FIRMA_PDF)) {
            throw new IOException("El archivo recibido no es un PDF");
        }
        salida.write(inicio);
        byte[] bloque = new byte[64 * 1024];
        long total = inicio.length;
        int leidos;
        while ((leidos = entrada.read(bloque)) != -1) {
            total += leidos;
            if (total > TAMANIO_MAXIMO) {
                throw new IOException("El libro supera el tamaño máximo");
            }
            salida.write(bloque, 0, leidos);
        }
    }

    private static String huellaDe(String texto) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
