package com.proyecto.usuario.docente.controller;

import com.proyecto.usuario.docente.almacen.AlmacenLibros;
import com.proyecto.usuario.docente.dto.LibroResponse;
import com.proyecto.usuario.docente.exception.ManejadorErrores;
import com.proyecto.usuario.docente.repository.LibroRepository;
import com.proyecto.usuario.docente.service.BibliotecaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Biblioteca: lista de libros y filtro por grado
class BibliotecaControllerTest {

    private LibroRepository repositorio;
    private AlmacenLibros almacen;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        repositorio = mock(LibroRepository.class);
        almacen = mock(AlmacenLibros.class);
        mvc = MockMvcBuilders
                .standaloneSetup(new BibliotecaController(new BibliotecaService(repositorio, almacen,
                        new com.proyecto.usuario.docente.almacen.ExtractorTexto(),
                        new com.proyecto.usuario.docente.almacen.ImagenesDeLibro())))
                .setControllerAdvice(new ManejadorErrores())
                .build();
    }

    @Test
    void listaTodosLosLibros() throws Exception {
        when(repositorio.listar(null)).thenReturn(List.of(
                new LibroResponse(1L, "Libro de prueba", "Cuentos", 3, "lectura", true),
                new LibroResponse(2L, "Sin grado", "", null, "", false)));

        mvc.perform(get("/api/docente/libros").header("X-Docente-Id", 15))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titulo").value("Libro de prueba"))
                .andExpect(jsonPath("$[0].grado").value(3))
                .andExpect(jsonPath("$[0].tienePdf").value(true))
                .andExpect(jsonPath("$[1].grado").doesNotExist())
                .andExpect(jsonPath("$[1].tienePdf").value(false));
    }

    @Test
    void filtraPorGrado() throws Exception {
        when(repositorio.listar(3)).thenReturn(List.of());

        mvc.perform(get("/api/docente/libros").header("X-Docente-Id", 15).param("grado", "3"))
                .andExpect(status().isOk());
        verify(repositorio).listar(3);
    }

    @Test
    void unGradoFueraDeRangoDa400() throws Exception {
        mvc.perform(get("/api/docente/libros").header("X-Docente-Id", 15).param("grado", "7"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El grado debe estar entre 1 y 6"));
        verifyNoInteractions(repositorio);
    }

    @Test
    void entregaElPdfParaLeerloEnElPortal(@TempDir Path carpeta) throws Exception {
        Path pdf = Files.writeString(carpeta.resolve("libro.pdf"), "%PDF-1.7 prueba");
        when(repositorio.urlPdf(1L)).thenReturn(Optional.of("https://servidor/libro"));
        when(almacen.obtener("https://servidor/libro")).thenReturn(pdf);

        mvc.perform(get("/api/docente/libros/1/pdf").header("X-Docente-Id", 15))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", "inline"))
                .andExpect(content().string("%PDF-1.7 prueba"));
    }

    @Test
    void unLibroSinPdfDa404() throws Exception {
        when(repositorio.urlPdf(9L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/docente/libros/9/pdf").header("X-Docente-Id", 15))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("El libro no existe o no tiene PDF"));
        verifyNoInteractions(almacen);
    }
}
