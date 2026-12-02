package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.dto.AsignacionFragmentoResponse;
import com.proyecto.usuario.docente.dto.AsignarFragmentoRequest;
import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.model.Asignacion;
import com.proyecto.usuario.docente.model.Aula;
import com.proyecto.usuario.docente.model.Estudiante;
import com.proyecto.usuario.docente.model.FragmentoDocente;
import com.proyecto.usuario.docente.model.Grado;
import com.proyecto.usuario.docente.model.Grupo;
import com.proyecto.usuario.docente.repository.AsignacionRepository;
import com.proyecto.usuario.docente.repository.AulaRepository;
import com.proyecto.usuario.docente.repository.EstudianteRepository;
import com.proyecto.usuario.docente.repository.FragmentoDocenteRepository;
import com.proyecto.usuario.docente.repository.GrupoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Biblioteca: asignar un fragmento a un alumno, un grupo o un grado
@ExtendWith(MockitoExtension.class)
class AsignacionFragmentoServiceTest {

    @Mock AulaRepository aulaRepository;
    @Mock FragmentoDocenteRepository fragmentoRepository;
    @Mock EstudianteRepository estudianteRepository;
    @Mock GrupoRepository grupoRepository;
    @Mock AsignacionRepository asignacionRepository;
    @InjectMocks AsignacionFragmentoService service;

    private final Aula aula = new Aula();
    private Estudiante ana;
    private Estudiante luis;

    @BeforeEach
    void preparar() {
        aula.setDocenteId(15L);
        ana = alumno(5L, (short) 1, true);
        luis = alumno(6L, (short) 2, true);
    }

    private static Estudiante alumno(Long id, short grado, boolean activo) {
        Estudiante e = new Estudiante();
        ReflectionTestUtils.setField(e, "id", id);
        e.setGrado(new Grado(grado, grado + ".º", grado));
        ReflectionTestUtils.setField(e, "activo", activo);
        return e;
    }

    private FragmentoDocente fragmento(String texto) {
        FragmentoDocente f = new FragmentoDocente(15L, 1L, "Comunicación 1", 18, 18,
                "Tarjetas", texto, "lectura", (short) 1);
        ReflectionTestUtils.setField(f, "id", 30L);
        return f;
    }

    private void dado(FragmentoDocente f) {
        when(aulaRepository.findById(10L)).thenReturn(Optional.of(aula));
        when(fragmentoRepository.findByIdAndDocenteId(30L, 15L)).thenReturn(Optional.of(f));
    }

    @SuppressWarnings("unchecked")
    private List<Asignacion> guardadas() {
        ArgumentCaptor<List<Asignacion>> captor = ArgumentCaptor.forClass(List.class);
        verify(asignacionRepository).saveAllAndFlush(captor.capture());
        return captor.getValue();
    }

    private Object falla(Long docente, AsignarFragmentoRequest req) {
        return assertThrows(ReglaNegocioException.class,
                () -> service.asignar(docente, 10L, 30L, req)).getEstado();
    }

    @Test
    void aUnAlumnoCreaLaTareaConFechaYSinLectura() {
        dado(fragmento("El sol brilla."));
        when(estudianteRepository.findByIdAndAulaId(5L, 10L)).thenReturn(Optional.of(ana));

        AsignacionFragmentoResponse r = service.asignar(15L, 10L, 30L,
                new AsignarFragmentoRequest(5L, null, null, LocalDate.of(2099, 1, 1)));

        assertEquals(new AsignacionFragmentoResponse(30L, 1, 0), r);
        Asignacion tarea = guardadas().get(0);
        assertEquals(30L, tarea.getFragmentoId());
        assertNull(tarea.getLecturaId());
        assertEquals(LocalDate.of(2099, 1, 1), tarea.getFechaLimite());
        assertEquals("pendiente", tarea.getEstado());
        // la app del alumno usa esta fecha para saber cuál es la más reciente
        assertNotNull(tarea.getFechaAsignacion());
    }

    @Test
    void aUnGrupoOmiteALosQueYaLoTenianYALosInactivos() {
        dado(fragmento("El sol brilla."));
        Grupo grupo = mock(Grupo.class);
        Set<Estudiante> alumnos = new LinkedHashSet<>(List.of(ana, luis, alumno(7L, (short) 1, false)));
        when(grupo.getAlumnos()).thenReturn(alumnos);
        when(grupoRepository.findByIdAndAulaId(3L, 10L)).thenReturn(Optional.of(grupo));
        when(asignacionRepository.existsByEstudianteIdAndFragmentoId(5L, 30L)).thenReturn(true);
        when(asignacionRepository.existsByEstudianteIdAndFragmentoId(6L, 30L)).thenReturn(false);

        AsignacionFragmentoResponse r = service.asignar(15L, 10L, 30L,
                new AsignarFragmentoRequest(null, 3L, null, null));

        assertEquals(new AsignacionFragmentoResponse(30L, 1, 1), r);
        assertEquals(luis, guardadas().get(0).getEstudiante());
    }

    @Test
    void aUnGradoAsignaSoloAEseGrado() {
        dado(fragmento("El sol brilla."));
        when(estudianteRepository.findByAulaIdAndActivoTrueOrderByApellidosAscNombresAsc(10L))
                .thenReturn(List.of(ana, luis));

        service.asignar(15L, 10L, 30L, new AsignarFragmentoRequest(null, null, (short) 2, null));

        List<Asignacion> tareas = guardadas();
        assertEquals(1, tareas.size());
        assertEquals(luis, tareas.get(0).getEstudiante());
    }

    @Test
    void unGradoSinAlumnosDa400() {
        dado(fragmento("El sol brilla."));
        when(estudianteRepository.findByAulaIdAndActivoTrueOrderByApellidosAscNombresAsc(10L))
                .thenReturn(List.of(ana));

        assertEquals(HttpStatus.BAD_REQUEST,
                falla(15L, new AsignarFragmentoRequest(null, null, (short) 6, null)));
    }

    @Test
    void hayQueElegirExactamenteUnDestino() {
        dado(fragmento("El sol brilla."));

        assertEquals(HttpStatus.BAD_REQUEST,
                falla(15L, new AsignarFragmentoRequest(null, null, null, null)));
        assertEquals(HttpStatus.BAD_REQUEST,
                falla(15L, new AsignarFragmentoRequest(5L, 3L, null, null)));
        verify(asignacionRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void unTextoLargoTambienSeAsigna() {
        dado(fragmento("sol ".repeat(450)));
        when(estudianteRepository.findByIdAndAulaId(5L, 10L)).thenReturn(Optional.of(ana));

        assertEquals(1, service.asignar(15L, 10L, 30L,
                new AsignarFragmentoRequest(5L, null, null, null)).asignados());
    }

    @Test
    void unFragmentoDesactivadoNoSeAsigna() {
        FragmentoDocente f = fragmento("El sol.");
        f.desactivar();
        dado(f);

        assertEquals(HttpStatus.NOT_FOUND,
                falla(15L, new AsignarFragmentoRequest(5L, null, null, null)));
    }

    @Test
    void enElAulaDeOtroDocenteDa403() {
        when(aulaRepository.findById(10L)).thenReturn(Optional.of(aula));

        assertEquals(HttpStatus.FORBIDDEN,
                falla(16L, new AsignarFragmentoRequest(5L, null, null, null)));
    }

    @Test
    void elFragmentoDeOtroDocenteDa404() {
        when(aulaRepository.findById(10L)).thenReturn(Optional.of(aula));
        when(fragmentoRepository.findByIdAndDocenteId(30L, 15L)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND,
                falla(15L, new AsignarFragmentoRequest(5L, null, null, null)));
    }
}
