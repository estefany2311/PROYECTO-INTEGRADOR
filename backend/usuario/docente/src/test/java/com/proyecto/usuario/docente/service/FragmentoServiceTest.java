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
    @Mock com.proyecto.usuario.docente.repository.FragmentoImagenRepository imagenRepository;
    @Mock BibliotecaService biblioteca;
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
    void unTipoDeRetoDesconocidoSeRechaza() {
        assertThrows(ReglaNegocioException.class,
                () -> FragmentoService.validarTipoReto("dibujo"));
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

    private static FragmentoRequest conImagenes(
            com.proyecto.usuario.docente.dto.ImagenRequest... imagenes) {
        return new FragmentoRequest(1L, 8, 8, "Conejo", "Mi conejo.", "lectura",
                List.of(), List.of(imagenes));
    }

    private static com.proyecto.usuario.docente.dto.ImagenRequest imagen(int pagina, String tamano) {
        return new com.proyecto.usuario.docente.dto.ImagenRequest(pagina, 0.1, 0.2, 0.5, 0.3, tamano);
    }

    @Test
    void recortaDelLibroYGuardaLasImagenesEnOrden() {
        when(libroRepository.listar(null)).thenReturn(List.of(LIBRO));
        when(fragmentoRepository.save(any(FragmentoDocente.class))).thenAnswer(i -> i.getArgument(0));
        when(biblioteca.recorte(org.mockito.ArgumentMatchers.eq(1L),
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.eq(0.1),
                org.mockito.ArgumentMatchers.eq(0.2), org.mockito.ArgumentMatchers.eq(0.5),
                org.mockito.ArgumentMatchers.eq(0.3)))
                .thenReturn(new com.proyecto.usuario.docente.almacen.ImagenesDeLibro.Imagen(
                        new byte[]{1, 2}, 400, 200));
        when(imagenRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        FragmentoResponse r = service.guardar(15L,
                conImagenes(imagen(8, "grande"), imagen(9, "pequena")));

        assertEquals(2, r.imagenes().size());
        assertEquals(1, r.imagenes().get(0).orden());
        assertEquals("grande", r.imagenes().get(0).tamano());
        assertEquals(9, r.imagenes().get(1).pagina());
        assertEquals(400, r.imagenes().get(1).ancho());
    }

    @Test
    void siUnRecorteFallaNoSeGuardaNada() {
        when(libroRepository.listar(null)).thenReturn(List.of(LIBRO));
        when(biblioteca.recorte(any(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyDouble(), org.mockito.ArgumentMatchers.anyDouble(),
                org.mockito.ArgumentMatchers.anyDouble(), org.mockito.ArgumentMatchers.anyDouble()))
                .thenThrow(new ReglaNegocioException("El recorte se sale de la hoja",
                        HttpStatus.BAD_REQUEST));

        assertThrows(ReglaNegocioException.class,
                () -> service.guardar(15L, conImagenes(imagen(8, "mediana"))));
        verify(fragmentoRepository, never()).save(any());
        verify(imagenRepository, never()).save(any());
    }
}
