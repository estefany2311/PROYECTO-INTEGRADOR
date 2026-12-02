package com.proyecto.usuario.docente.almacen;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Biblioteca: guarda en este equipo los audios con los que el alumno responde.
 * Solo acepta WAV (el formato que graba la app), de hasta 5 MB, y el nombre del
 * archivo lo pone el servidor.
 */
@Component
public class AlmacenRespuestas {

    static final int TAMANIO_MAXIMO = 5 * 1024 * 1024;
    private static final Pattern NOMBRE = Pattern.compile("[a-f0-9-]{36}[.]wav");
    private static final Logger log = LoggerFactory.getLogger(AlmacenRespuestas.class);

    private final Path carpeta;

    public AlmacenRespuestas(
            @Value("${app.respuestas.directorio:${user.home}/plataforma-educativa/respuestas}")
            String carpeta) {
        this.carpeta = Path.of(carpeta).toAbsolutePath().normalize();
    }

    /** @return el nombre con el que quedó guardado */
    public String guardar(byte[] audio) {
        if (audio == null || !esWav(audio)) {
            throw new ReglaNegocioException("El audio debe ser un archivo WAV", HttpStatus.BAD_REQUEST);
        }
        if (audio.length > TAMANIO_MAXIMO) {
            throw new ReglaNegocioException("El audio supera los 5 MB", HttpStatus.BAD_REQUEST);
        }
        String nombre = UUID.randomUUID() + ".wav";
        try {
            Files.createDirectories(carpeta);
            Files.write(carpeta.resolve(nombre), audio);
        } catch (IOException e) {
            log.warn("No se pudo guardar una respuesta en audio: {}", e.getMessage());
            throw new ReglaNegocioException(
                    "No se pudo guardar el audio. Inténtalo otra vez", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return nombre;
    }

    public Path ruta(String nombre) {
        if (nombre == null || !NOMBRE.matcher(nombre).matches()
                || !Files.isRegularFile(carpeta.resolve(nombre))) {
            throw new ReglaNegocioException("El audio no está disponible", HttpStatus.NOT_FOUND);
        }
        return carpeta.resolve(nombre);
    }

    // si no se puede borrar un audio reemplazado, la respuesta nueva vale igual
    public void borrar(String nombre) {
        if (nombre != null && NOMBRE.matcher(nombre).matches()) {
            try {
                Files.deleteIfExists(carpeta.resolve(nombre));
            } catch (IOException e) {
                log.warn("No se pudo borrar un audio reemplazado: {}", e.getMessage());
            }
        }
    }

    // cabecera RIFF....WAVE
    private static boolean esWav(byte[] audio) {
        return audio.length > 44
                && new String(audio, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                && new String(audio, 8, 4, StandardCharsets.US_ASCII).equals("WAVE");
    }
}
