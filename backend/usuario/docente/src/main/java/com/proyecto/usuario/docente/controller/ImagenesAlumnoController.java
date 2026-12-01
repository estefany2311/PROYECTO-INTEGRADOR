package com.proyecto.usuario.docente.controller;

import com.proyecto.usuario.docente.config.InterceptorTokenEstudiante;
import com.proyecto.usuario.docente.dto.ImagenResponse;
import com.proyecto.usuario.docente.service.ImagenesFragmentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/**
 * Biblioteca: las imágenes que la app del alumno muestra junto al texto de una
 * tarea (Authorization: Bearer token; el id del alumno sale del token).
 */
@RestController
@RequestMapping("/api/estudiante/asignaciones/{asignacionId}/imagenes")
@Tag(name = "Imágenes del alumno", description = "Imágenes de una tarea (token del alumno).")
@SecurityRequirement(name = "tokenEstudiante")
public class ImagenesAlumnoController {

    private final ImagenesFragmentoService service;

    public ImagenesAlumnoController(ImagenesFragmentoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Imágenes de la tarea, en el orden en que van")
    public List<ImagenResponse> listar(
            @RequestAttribute(InterceptorTokenEstudiante.ATRIBUTO_ESTUDIANTE) Long estudianteId,
            @PathVariable Long asignacionId) {
        return service.deLaTarea(estudianteId, asignacionId);
    }

    @GetMapping("/{imagenId}")
    @Operation(summary = "Una imagen de la tarea (JPEG)")
    public ResponseEntity<byte[]> ver(
            @RequestAttribute(InterceptorTokenEstudiante.ATRIBUTO_ESTUDIANTE) Long estudianteId,
            @PathVariable Long asignacionId,
            @PathVariable Long imagenId) {
        // una imagen guardada no cambia: la tablet puede quedarse con ella
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePrivate())
                .body(service.delAlumno(estudianteId, asignacionId, imagenId));
    }
}
