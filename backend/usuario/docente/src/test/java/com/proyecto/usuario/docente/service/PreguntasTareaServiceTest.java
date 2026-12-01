package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.almacen.AlmacenRespuestas;
import com.proyecto.usuario.docente.dto.CalificarPreguntasRequest;
import com.proyecto.usuario.docente.dto.PreguntasTareaResponse;
import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.model.*;
import com.proyecto.usuario.docente.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Biblioteca: cuándo se puede responder, quién puede ver y cómo se califica
class PreguntasTareaServiceTest {

    // 1 de diciembre de 2026, 23:30 en Perú
    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-12-02T04:30:00Z"), ZoneId.of("America/Lima"));
    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);

    private final AsignacionRepository asignaciones = mock(AsignacionRepository.class);
    private final AulaRepository aulas = mock(AulaRepository.class);
    private final FragmentoDocenteRepository fragmentos = mock(FragmentoDocenteRepository.class);
    private final FragmentoPreguntaRepository preguntas = mock(FragmentoPreguntaRepository.class);
    private final RespuestaPreguntaRepository respuestas = mock(RespuestaPreguntaRepository.class);
    private final CalificacionPreguntasRepository calificaciones =
            mock(CalificacionPreguntasRepository.class);
    private final AlmacenRespuestas almacen = mock(AlmacenRespuestas.class);

    private PreguntasTareaService service;
    private Aula aula;
    private Estudiante ana;

    @BeforeEach
    void preparar() {
        service = new PreguntasTareaService(asignaciones, aulas, fragmentos, preguntas,
                respuestas, calificaciones, almacen, RELOJ);
        aula = new Aula();
        aula.setDocenteId(15L);
        ReflectionTestUtils.setField(aula, "id", 10L);
        ana = new Estudiante();
        ana.setNombres("Ana");
        ana.setApellidos("Quispe");
        ana.setAula(aula);

        FragmentoDocente fragmento = new FragmentoDocente(15L, 1L, "Libro", 8, 8, "Conejo",
                "Mi conejo.", "lectura", (short) 1);
        ReflectionTestUtils.setField(fragmento, "id", 30L);
        when(fragmentos.findById(30L)).thenReturn(Optional.of(fragmento));
        when(preguntas.findById(1L)).thenReturn(Optional.of(pregunta(1L, 30L, "texto")));
        when(preguntas.findById(2L)).thenReturn(Optional.of(pregunta(2L, 30L, "audio")));
        when(preguntas.findById(9L)).thenReturn(Optional.of(pregunta(9L, 99L, "texto")));
        when(preguntas.findByFragmentoIdOrderByOrdenAsc(30L))
                .thenReturn(List.of(pregunta(1L, 30L, "texto"), pregunta(2L, 30L, "audio")));
        when(aulas.findById(10L)).thenReturn(Optional.of(aula));
    }

    private static FragmentoPregunta pregunta(Long id, Long fragmento, String tipo) {
        FragmentoPregunta p = new FragmentoPregunta(fragmento, id.shortValue(), "¿Pregunta?", tipo);
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    private Asignacion tarea(LocalDate limite) {
        Asignacion a = Asignacion.deFragmento(30L, ana, limite);
        ReflectionTestUtils.setField(a, "id", 40L);
        when(asignaciones.findByIdAndEstudianteId(40L, 5L)).thenReturn(Optional.of(a));
        when(asignaciones.findById(40L)).thenReturn(Optional.of(a));
        return a;
    }

    private static HttpStatus estado(Runnable accion) {
        return (HttpStatus) assertThrows(ReglaNegocioException.class, accion::run).getEstado();
    }

    @Test
    void elMismoDiaDeLaFechaLimiteTodaviaSePuedeResponder() {
        tarea(HOY);

        service.responderTexto(5L, 40L, 1L, "  Copito ");

        ArgumentCaptor<RespuestaPregunta> guardada = ArgumentCaptor.forClass(RespuestaPregunta.class);
        verify(respuestas).save(guardada.capture());
        assertEquals("Copito", guardada.getValue().getTexto());
    }

    @Test
    void pasadaLaFechaLimiteSeCierra() {
        tarea(HOY.minusDays(1));

        assertEquals(HttpStatus.CONFLICT, estado(() -> service.responderTexto(5L, 40L, 1L, "x")));
        assertEquals(HttpStatus.CONFLICT,
                estado(() -> service.responderAudio(5L, 40L, 2L, new byte[10])));
        verify(respuestas, never()).save(any());
        verifyNoInteractions(almacen);
        assertFalse(service.delAlumno(5L, 40L).abierta());
    }

    @Test
    void unaTareaCalificadaYaNoSeCambia() {
        tarea(HOY.plusDays(3));
        CalificacionPreguntas nota = new CalificacionPreguntas(40L);
        nota.calificar((short) 18, "Bien", java.time.LocalDateTime.now());
        when(calificaciones.findByAsignacionId(40L)).thenReturn(Optional.of(nota));

        assertEquals(HttpStatus.CONFLICT, estado(() -> service.responderTexto(5L, 40L, 1L, "x")));
        PreguntasTareaResponse r = service.delAlumno(5L, 40L);
        assertEquals(18, r.nota());
        assertEquals("El docente ya calificó las respuestas", r.motivoCierre());
    }

    @Test
    void cadaPreguntaSeRespondeComoSePidio() {
        tarea(null);

        assertEquals(HttpStatus.BAD_REQUEST, estado(() -> service.responderTexto(5L, 40L, 2L, "x")));
        assertEquals(HttpStatus.BAD_REQUEST,
                estado(() -> service.responderAudio(5L, 40L, 1L, new byte[10])));
    }

    @Test
    void noSeRespondeUnaPreguntaDeOtroFragmentoNiLaTareaDeOtroAlumno() {
        tarea(null);
        when(asignaciones.findByIdAndEstudianteId(40L, 6L)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND, estado(() -> service.responderTexto(5L, 40L, 9L, "x")));
        assertEquals(HttpStatus.NOT_FOUND, estado(() -> service.delAlumno(6L, 40L)));
    }

    @Test
    void alReemplazarUnAudioSeBorraElAnterior() {
        tarea(null);
        RespuestaPregunta anterior = new RespuestaPregunta(40L, 2L);
        anterior.responderAudio("viejo.wav", java.time.LocalDateTime.now());
        when(respuestas.findByAsignacionIdAndPreguntaId(40L, 2L)).thenReturn(Optional.of(anterior));
        when(almacen.guardar(any())).thenReturn("nuevo.wav");

        service.responderAudio(5L, 40L, 2L, new byte[10]);

        assertEquals("nuevo.wav", anterior.getAudioRuta());
        verify(almacen).borrar("viejo.wav");
    }

    @Test
    void otroDocenteNoVeNiCalifica() {
        tarea(null);

        assertEquals(HttpStatus.FORBIDDEN, estado(() -> service.delDocente(16L, 10L, 40L)));
        assertEquals(HttpStatus.FORBIDDEN, estado(() -> service.calificar(16L, 10L, 40L,
                new CalificarPreguntasRequest((short) 20, null))));
        verify(calificaciones, never()).saveAndFlush(any());
    }

    @Test
    void noSeCalificaSiNoRespondioYAunTieneTiempo() {
        tarea(HOY.plusDays(1));

        assertEquals(HttpStatus.CONFLICT, estado(() -> service.calificar(15L, 10L, 40L,
                new CalificarPreguntasRequest((short) 10, null))));
    }

    @Test
    void vencidaSinRespuestasSePuedeCalificar() {
        tarea(HOY.minusDays(1));

        service.calificar(15L, 10L, 40L, new CalificarPreguntasRequest((short) 0, "  "));

        ArgumentCaptor<CalificacionPreguntas> nota =
                ArgumentCaptor.forClass(CalificacionPreguntas.class);
        verify(calificaciones).saveAndFlush(nota.capture());
        assertEquals(0, nota.getValue().getNota());
        assertNull(nota.getValue().getComentario());
    }

    @Test
    void unaTareaDeLecturaDelCatalogoNoTienePreguntas() {
        Asignacion lectura = new Asignacion(7L, ana);
        when(asignaciones.findByIdAndEstudianteId(41L, 5L)).thenReturn(Optional.of(lectura));

        assertEquals(HttpStatus.NOT_FOUND, estado(() -> service.delAlumno(5L, 41L)));
    }
}
