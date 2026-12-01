package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.dto.FragmentoRequest;
import com.proyecto.usuario.docente.dto.FragmentoResponse;
import com.proyecto.usuario.docente.dto.LibroResponse;
import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.model.FragmentoDocente;
import com.proyecto.usuario.docente.repository.FragmentoDocenteRepository;
import com.proyecto.usuario.docente.repository.LibroRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Biblioteca: cada docente guarda y borra solo sus fragmentos
@ExtendWith(MockitoExtension.class)
class FragmentoServiceTest {

    @Mock FragmentoDocenteRepository fragmentoRepository;
    @Mock LibroRepository libroRepository;
    @Mock com.proyecto.usuario.docente.repository.AsignacionRepository asignacionRepository;
    @Mock com.proyecto.usuario.docente.repository.FragmentoPreguntaRepository preguntaRepository;
    @InjectMocks FragmentoService service;

    private static final LibroResponse LIBRO =
            new LibroResponse(1L, "Comunicación 1", "", 1, "", true);

    private static FragmentoRequest pedido(Long libro, int desde, int hasta) {
        return new FragmentoRequest(libro, desde, hasta, "  Tarjetas  ", "  El sol brilla.  ", "lectura");
    }

    @Test
    void guardaElFragmentoRevisadoConElDocenteYElGradoDelLibro() {
        when(libroRepository.listar(null)).thenReturn(List.of(LIBRO));
        when(fragmentoRepository.save(any(FragmentoDocente.class))).thenAnswer(i -> i.getArgument(0));

        FragmentoResponse r = service.guardar(15L, pedido(1L, 18, 18));

        assertEquals("Tarjetas", r.titulo());
        assertEquals("El sol brilla.", r.texto());
        assertEquals("Comunicación 1", r.libroTitulo());
        assertEquals(1, r.grado());
        org.mockito.ArgumentCaptor<FragmentoDocente> guardado =
                org.mockito.ArgumentCaptor.forClass(FragmentoDocente.class);
        verify(fragmentoRepository).save(guardado.capture());
        assertEquals(15L, guardado.getValue().getDocenteId());
    }

    @Test
    void unLibroQueNoExisteDa404() {
        when(libroRepository.listar(null)).thenReturn(List.of(LIBRO));

        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ReglaNegocioException.class,
                () -> service.guardar(15L, pedido(99L, 1, 1))).getEstado());
        verify(fragmentoRepository, never()).save(any());
    }

    @Test
    void rechazaPaginasAlRevesODemasiadas() {
        for (int[] rango : new int[][]{{5, 4}, {1, 11}}) {
            assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ReglaNegocioException.class,
                    () -> service.guardar(15L, pedido(1L, rango[0], rango[1]))).getEstado());
        }
    }

    @Test
    void listaSoloLosDelDocente() {
        when(fragmentoRepository.findByDocenteIdAndActivoTrueOrderByCreadoEnDescIdDesc(15L)).thenReturn(List.of(
                new FragmentoDocente(15L, 1L, "Comunicación 1", 18, 18, "A", "t", "lectura", (short) 1)));

        assertEquals(1, service.listar(15L).size());
    }

    @Test
    void noSePuedeBorrarElFragmentoDeOtroDocente() {
        when(fragmentoRepository.findByIdAndDocenteId(7L, 16L)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ReglaNegocioException.class,
                () -> service.eliminar(16L, 7L)).getEstado());
        verify(fragmentoRepository, never()).delete(any(FragmentoDocente.class));
    }

    private static FragmentoDocente guardado() {
        return new FragmentoDocente(15L, 1L, "Comunicación 1", 18, 18, "A", "t", "lectura", (short) 1);
    }

    @Test
    void siNuncaSeAsignoSeBorra() {
        FragmentoDocente f = guardado();
        when(fragmentoRepository.findByIdAndDocenteId(7L, 15L)).thenReturn(Optional.of(f));
        when(asignacionRepository.existsByFragmentoId(7L)).thenReturn(false);

        service.eliminar(15L, 7L);

        verify(fragmentoRepository).delete(f);
    }

    @Test
    void siYaSeAsignoSoloSeDesactiva() {
        FragmentoDocente f = guardado();
        when(fragmentoRepository.findByIdAndDocenteId(7L, 15L)).thenReturn(Optional.of(f));
        when(asignacionRepository.existsByFragmentoId(7L)).thenReturn(true);

        service.eliminar(15L, 7L);

        org.junit.jupiter.api.Assertions.assertFalse(f.isActivo());
        verify(fragmentoRepository, never()).delete(any(FragmentoDocente.class));
    }

    @Test
    void aceptaCienPalabrasPeroNoCientoUna() {
        FragmentoService.validarAsignable("lectura", "sol ".repeat(100));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> FragmentoService.validarAsignable("oralidad", "sol ".repeat(101)));
        assertEquals("El texto tiene 101 palabras: el máximo es 100", error.getMessage());
    }

    @Test
    void escrituraNoTieneElMaximoDeLasGrabaciones() {
        FragmentoService.validarAsignable("escritura", "sol ".repeat(150));
    }

    @Test
    void unTipoDeRetoDesconocidoSeRechaza() {
        assertThrows(ReglaNegocioException.class,
                () -> FragmentoService.validarAsignable("dibujo", "El sol."));
    }

    @Test
    void guardaLasPreguntasEnOrdenYSeparadasDelTexto() {
        when(libroRepository.listar(null)).thenReturn(List.of(LIBRO));
        when(fragmentoRepository.save(any(FragmentoDocente.class))).thenAnswer(i -> i.getArgument(0));
        when(preguntaRepository.saveAll(org.mockito.ArgumentMatchers.anyList()))
                .thenAnswer(i -> i.getArgument(0));

        FragmentoResponse r = service.guardar(15L, new FragmentoRequest(1L, 8, 8, "Conejo",
                "Mi conejo se llama Copito.", "lectura", List.of(
                new com.proyecto.usuario.docente.dto.PreguntaRequest("  ¿Cómo se llama? ", "texto"),
                new com.proyecto.usuario.docente.dto.PreguntaRequest("¿Dónde salta?", "audio"))));

        assertEquals("Mi conejo se llama Copito.", r.texto());
        assertEquals(2, r.preguntas().size());
        assertEquals("¿Cómo se llama?", r.preguntas().get(0).enunciado());
        assertEquals(2, r.preguntas().get(1).orden());
        assertEquals("audio", r.preguntas().get(1).tipoRespuesta());
    }
}
