package com.proyecto.usuario.docente.almacen;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Biblioteca: descarga un PDF por HTTP. No sigue redirecciones: así una
 * dirección permitida no puede llevar a otro servidor.
 */
@Component
public class DescargadorPdfHttp implements DescargadorPdf {

    private final HttpClient cliente = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    @Override
    public InputStream abrir(URI direccion) throws IOException {
        HttpRequest peticion = HttpRequest.newBuilder(direccion)
                .timeout(Duration.ofSeconds(120))
                .header("User-Agent", "PlataformaEducativa-Docente/1.0")
                .GET()
                .build();
        try {
            HttpResponse<InputStream> respuesta =
                    cliente.send(peticion, HttpResponse.BodyHandlers.ofInputStream());
            if (respuesta.statusCode() != 200) {
                respuesta.body().close();
                throw new IOException("El servidor respondió " + respuesta.statusCode());
            }
            return respuesta.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Descarga interrumpida", e);
        }
    }
}
