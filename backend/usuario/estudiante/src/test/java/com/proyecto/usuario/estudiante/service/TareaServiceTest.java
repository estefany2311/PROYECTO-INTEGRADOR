package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.TareaResponse;
import com.proyecto.usuario.estudiante.exception.TareaCerradaException;
import com.proyecto.usuario.estudiante.exception.TareaNoEncontradaException;
import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.LecturaRepository;
import com.proyecto.usuario.estudiante.repository.TareaRepository;
import com.proyecto.usuario.estudiante.repository.TareaRepository.Fila;
import com.proyecto.usuario.estudiante.service.NivelService.EstadoNivel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Pestaña Tareas: estados, datos extra y el nivel donde se entrega una tarea abierta desde la lista
class TareaServiceTest {

    // En UTC ya es 2 de diciembre, pero en Perú es 1 de diciembre a las 11:30 de la noche
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-02T04:30:00Z"), ZoneOffset.UTC);
    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);
    private static final LocalDateTime ASIGNADA = LocalDateTime.of(2026, 11, 28, 9, 0);

    private TareaRepository tareas;
    private LecturaRepository lecturas;
    private NivelService niveles;
    private TareaService service;

    @BeforeEach
    void preparar() {
        tareas = mock(TareaRepository.class);
        lecturas = mock(LecturaRepository.class);
        niveles = mock(NivelService.class);
        service = new TareaService(tareas, lecturas, niveles, RELOJ);
        when(tareas.preguntasPorFragmento(any())).thenReturn(Map.of());
        when(tareas.respondidasPorTarea(any())).thenReturn(Map.of());
        when(tareas.calificaciones(any())).thenReturn(Map.of());
        when(tareas.primerasImagenes(any())).thenReturn(Map.of());
    }

    private static Fila fila(long id, LocalDate limite, String estado, boolean activo, boolean conEvidencia) {
        return new Fila(id, "fragmento", 100 + id, "Tarea " + id, "lectura", ASIGNADA, limite, estado, activo, conEvidencia);
    }

    private TareaResponse unica(Fila f) {
        when(tareas.delAlumno(8L)).thenReturn(List.of(f));
        return service.delAlumno(8L).get(0);
    }

    @Test
    void unaTareaQueVenceHoySiguePendienteHastaElFinalDelDiaEnPeru() {
        assertEquals("pendiente", unica(fila(1, HOY, "pendiente", true, false)).estado());
    }

    @Test
    void unaTareaQueVencioAyerEstaVencida() {
        assertEquals("vencida", unica(fila(1, HOY.minusDays(1), "pendiente", true, false)).estado());
    }

    @Test
    void sinFechaLimiteNoVence() {
        assertEquals("pendiente", unica(fila(1, null, "pendiente", true, false)).estado());
    }

    @Test
    void conLecturaGrabadaOMarcadaPorElDocenteEstaEntregada() {
        assertEquals("entregada", unica(fila(1, HOY.minusDays(3), "pendiente", true, true)).estado());
        assertEquals("entregada", unica(fila(2, HOY, "entregada", true, false)).estado());
    }

    // ---- Tareas de solo preguntas (escritura: no hay lectura para grabar) ----

    private static Fila escritura(long id, LocalDate limite) {
        return new Fila(id, "fragmento", 100 + id, "Tarea " + id, "escritura", ASIGNADA, limite, "pendiente", true, false);
    }

    private void preguntas(long asignacionId, int total, int respondidas) {
        when(tareas.preguntasPorFragmento(any())).thenReturn(Map.of(100 + asignacionId, total));
        when(tareas.respondidasPorTarea(any())).thenReturn(Map.of(asignacionId, respondidas));
    }

    @Test
    void sinLecturaParaGrabarYConTodasRespondidasEstaEntregada() {
        preguntas(1, 3, 3);

        TareaResponse t = unica(escritura(1, HOY));

        assertEquals("entregada", t.estado());
        assertEquals(3, t.preguntasRespondidas());
    }

    @Test
    void sinLecturaParaGrabarYConPreguntasPorResponderSiguePendiente() {
        preguntas(1, 3, 2);

        assertEquals("pendiente", unica(escritura(1, HOY)).estado());
    }

    // Ya respondió todo antes de que venciera: cuenta como entregada, no como vencida
    @Test
    void respondidaCompletaNoSeMuestraVencida() {
        preguntas(1, 2, 2);

        assertEquals("entregada", unica(escritura(1, HOY.minusDays(2))).estado());
    }

    @Test
    void sinLecturaParaGrabarYSinPreguntasNoSeDaPorEntregada() {
        assertEquals("pendiente", unica(escritura(1, HOY)).estado());
    }

    // Una de lectura sigue necesitando la grabación aunque haya respondido todas las preguntas
    @Test
    void unaDeLecturaConTodasRespondidasPeroSinGrabarSiguePendiente() {
        preguntas(1, 3, 3);

        assertEquals("pendiente", unica(fila(1, HOY, "pendiente", true, false)).estado());
    }

    @Test
    void conNotaEstaCalificadaYTraeNotaComentarioPreguntasEImagen() {
        when(tareas.calificaciones(any())).thenReturn(Map.of(1L, new TareaRepository.Calificacion(18, "Muy bien")));
        when(tareas.preguntasPorFragmento(any())).thenReturn(Map.of(101L, 3));
        when(tareas.respondidasPorTarea(any())).thenReturn(Map.of(1L, 2));
        when(tareas.primerasImagenes(any())).thenReturn(Map.of(101L, new TareaRepository.Miniatura(55L, 400, 300)));

        TareaResponse t = unica(fila(1, HOY.minusDays(5), "entregada", true, true));

        assertEquals("calificada", t.estado());
        assertEquals(18, t.nota());
        assertEquals("Muy bien", t.comentario());
        assertEquals(3, t.preguntasTotal());
        assertEquals(2, t.preguntasRespondidas());
        assertEquals(55L, t.imagenId());
        assertEquals(400, t.imagenAncho());
    }

    @Test
    void sinDatosExtraTodoEnCero() {
        TareaResponse t = unica(fila(1, HOY, "pendiente", true, false));

        assertEquals(0, t.preguntasTotal());
        assertEquals(0, t.preguntasRespondidas());
        assertNull(t.nota());
        assertNull(t.imagenId());
    }

    @Test
    void unaPendienteConElTextoDesactivadoNoSeMuestraPeroUnaCalificadaSi() {
        when(tareas.calificaciones(any())).thenReturn(Map.of(2L, new TareaRepository.Calificacion(15, null)));
        when(tareas.delAlumno(8L)).thenReturn(List.of(
                fila(1, HOY, "pendiente", false, false), fila(2, HOY.minusDays(9), "entregada", false, true)));

        List<TareaResponse> lista = service.delAlumno(8L);

        assertEquals(List.of(2L), lista.stream().map(TareaResponse::asignacionId).toList());
    }

    @Test
    void conservaElOrdenDelRepositorio() {
        when(tareas.delAlumno(8L)).thenReturn(List.of(fila(3, HOY, "pendiente", true, false), fila(1, HOY, "pendiente", true, false)));

        assertEquals(List.of(3L, 1L), service.delAlumno(8L).stream().map(TareaResponse::asignacionId).toList());
    }

    // ---- Abrir una tarea pendiente ----

    private static final Lectura FRAGMENTO = new Lectura(4, "Caminando por el campo", "El campo estaba verde.", "oralidad", 1, null);

    private void tarea(Lectura texto, LocalDate limite) {
        when(lecturas.tareaPorId(8L, 11L)).thenReturn(Optional.of(new TextoParaLeer("fragmento", texto, 11L, limite)));
    }

    @Test
    void seEntregaEnElNivelQueTocaJugarDeSuTipo() {
        tarea(FRAGMENTO, HOY);
        when(niveles.delTipo(8L, "oralidad")).thenReturn(List.of(new EstadoNivel(3, 3, "completado"), new EstadoNivel(6, 6, "desbloqueado")));

        LecturaNivelResponse r = service.lecturaDeTarea(8L, 11L);

        assertEquals(6, r.nivelId());
        assertEquals(4L, r.lecturaId());
        assertEquals("fragmento", r.origen());
        assertEquals(11L, r.asignacionId());
        assertTrue(r.asignadaPorDocente());
        assertEquals(HOY, r.fechaLimite());
    }

    @Test
    void siCompletoTodosLosDeSuTipoVaEnElUltimo() {
        tarea(FRAGMENTO, null);
        when(niveles.delTipo(8L, "oralidad")).thenReturn(List.of(new EstadoNivel(3, 3, "completado"), new EstadoNivel(6, 6, "completado")));

        assertEquals(6, service.lecturaDeTarea(8L, 11L).nivelId());
    }

    // Luana solo tiene abierto el nivel 1: una tarea de oralidad va al primer nivel de oralidad (bloqueado)
    @Test
    void siTodaviaNoLlegoANingunoVaEnElPrimeroDeSuTipo() {
        tarea(FRAGMENTO, HOY);
        when(niveles.delTipo(8L, "oralidad")).thenReturn(List.of(new EstadoNivel(3, 3, "bloqueado"), new EstadoNivel(6, 6, "bloqueado")));

        assertEquals(3, service.lecturaDeTarea(8L, 11L).nivelId());
    }

    @Test
    void unaTareaVencidaNoSeAbre() {
        tarea(FRAGMENTO, HOY.minusDays(1));

        assertThrows(TareaCerradaException.class, () -> service.lecturaDeTarea(8L, 11L));
    }

    @Test
    void unaTareaEntregadaNoSeAbre() {
        tarea(FRAGMENTO, HOY);
        when(lecturas.tareaEntregada(11L)).thenReturn(true);

        assertThrows(TareaCerradaException.class, () -> service.lecturaDeTarea(8L, 11L));
    }

    @Test
    void unaTareaDeEscrituraNoSeLeeEnVozAlta() {
        tarea(new Lectura(4, "Mi cuento", "Escribe un cuento.", "escritura", 1, null), HOY);

        assertThrows(TareaCerradaException.class, () -> service.lecturaDeTarea(8L, 11L));
    }

    @Test
    void unaTareaDeOtroAlumnoNoSeEncuentra() {
        when(lecturas.tareaPorId(8L, 99L)).thenReturn(Optional.empty());

        assertThrows(TareaNoEncontradaException.class, () -> service.lecturaDeTarea(8L, 99L));
    }
}
