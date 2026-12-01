package com.proyecto.usuario.docente.controller;

import com.proyecto.usuario.docente.almacen.ImagenesDeLibro;
import com.proyecto.usuario.docente.dto.LibroResponse;
import com.proyecto.usuario.docente.dto.TextoLibroResponse;
import com.proyecto.usuario.docente.service.BibliotecaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/** Biblioteca: GET /api/docente/libros?grado=3 (el grado es opcional). */
@RestController
@RequestMapping("/api/docente/libros")
@Tag(name = "Biblioteca", description = "Libros oficiales del Minedu.")
@SecurityRequirement(name = "docenteId")
public class BibliotecaController {

    private final BibliotecaService service;

    public BibliotecaController(BibliotecaService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista los libros oficiales (filtro opcional: grado)")
    public List<LibroResponse> listar(@RequestHeader("X-Docente-Id") Long docenteId,
                                      @RequestParam(required = false) Integer grado) {
        return service.libros(grado);
    }

    @GetMapping("/{libroId}/texto")
    @Operation(summary = "Texto de unas páginas (máximo 10), para revisarlo antes de guardar")
    public TextoLibroResponse texto(@RequestHeader("X-Docente-Id") Long docenteId,
                                    @PathVariable Long libroId,
                                    @RequestParam int desde,
                                    @RequestParam int hasta) {
        return service.texto(libroId, desde, hasta);
    }

    @GetMapping("/{libroId}/paginas/{pagina}/imagen")
    @Operation(summary = "Una hoja del libro como imagen, para marcar lo que se recorta")
    public ResponseEntity<byte[]> hoja(@RequestHeader("X-Docente-Id") Long docenteId,
                                       @PathVariable Long libroId,
                                       @PathVariable int pagina) {
        return imagen(service.hoja(libroId, pagina));
    }

    @GetMapping("/{libroId}/paginas/{pagina}/recorte")
    @Operation(summary = "Vista previa de un recorte (x, y, ancho, alto: fracciones de la hoja)")
    public ResponseEntity<byte[]> recorte(@RequestHeader("X-Docente-Id") Long docenteId,
                                          @PathVariable Long libroId,
                                          @PathVariable int pagina,
                                          @RequestParam double x,
                                          @RequestParam double y,
                                          @RequestParam double ancho,
                                          @RequestParam double alto) {
        return imagen(service.recorte(libroId, pagina, x, y, ancho, alto));
    }

    private static ResponseEntity<byte[]> imagen(ImagenesDeLibro.Imagen imagen) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(imagen.jpeg());
    }

    // el PDF se entrega "inline": se lee en el portal en lugar de descargarse
    @GetMapping("/{libroId}/pdf")
    @Operation(summary = "PDF de un libro, para leerlo dentro del portal")
    public ResponseEntity<Resource> pdf(@RequestHeader("X-Docente-Id") Long docenteId,
                                        @PathVariable Long libroId) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(new FileSystemResource(service.pdf(libroId)));
    }
}
