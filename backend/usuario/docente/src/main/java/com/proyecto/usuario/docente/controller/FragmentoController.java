package com.proyecto.usuario.docente.controller;

import com.proyecto.usuario.docente.dto.FragmentoRequest;
import com.proyecto.usuario.docente.dto.FragmentoResponse;
import com.proyecto.usuario.docente.service.FragmentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Biblioteca: el catálogo propio del docente (/api/docente/fragmentos). */
@RestController
@RequestMapping("/api/docente/fragmentos")
@Tag(name = "Mis fragmentos", description = "Fragmentos de libros guardados por el docente.")
@SecurityRequirement(name = "docenteId")
public class FragmentoController {

    private final FragmentoService service;

    public FragmentoController(FragmentoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Guarda un fragmento revisado en el catálogo del docente")
    public FragmentoResponse guardar(@RequestHeader("X-Docente-Id") Long docenteId,
                                     @Valid @RequestBody FragmentoRequest req) {
        return service.guardar(docenteId, req);
    }

    @GetMapping
    @Operation(summary = "Lista los fragmentos del docente")
    public List<FragmentoResponse> listar(@RequestHeader("X-Docente-Id") Long docenteId) {
        return service.listar(docenteId);
    }

    @DeleteMapping("/{fragmentoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Elimina un fragmento del docente")
    public void eliminar(@RequestHeader("X-Docente-Id") Long docenteId,
                         @PathVariable Long fragmentoId) {
        service.eliminar(docenteId, fragmentoId);
    }
}
