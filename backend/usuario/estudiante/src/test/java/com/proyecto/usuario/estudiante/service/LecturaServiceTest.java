package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.LecturaNoDisponibleException;
import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.LecturaRepository;
import com.proyecto.usuario.estudiante.service.NivelService.EstadoNivel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Qué texto ve el alumno en cada nivel: la tarea del docente solo en el nivel que toca jugar,
// si no el catálogo (nivel k del tipo = lectura k), y si el catálogo está vacío la lectura base
class LecturaServiceTest {

    private static final String DESBLOQUEADO = NivelService.DESBLOQUEADO;
    private static final String COMPLETADO = NivelService.COMPLETADO;
    private static final String BLOQUEADO = NivelService.BLOQUEADO;
    // En UTC ya es 2 de diciembre, pero en Perú todavía es 1 de diciembre a las 10 de la noche
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-02T03:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);

    private final Lectura basica = new Lectura(3, "El cóndor", "Había una vez un cóndor.", "lectura", 2, "basica");
    private final Lectura intermedia = new Lectura(4, "El río", "El río baja de los Andes.", "lectura", 2, "intermedia");
    private final Lectura fragmento = new Lectura(12, "El zorro y el cuy", "El zorro corría por el campo.", "lectura", 2, null);
    private final Lectura base1 = new Lectura(21, "Adivina quién soy", "Tengo cuatro patas.", "lectura", 2, "basica");
    private final Lectura base2 = new Lectura(22, "Una limonada", "Para preparar una limonada.", "lectura", 2, "intermedia");

    private NivelService niveles;
    private LecturaRepository lecturas;
    private LecturaService service;

    @BeforeEach
    void preparar() {
        niveles = mock(NivelService.class);
        lecturas = mock(LecturaRepository.class);
        service = new LecturaService(niveles, lecturas, RELOJ);
        // Niveles 1 y 4 son de lectura; 3 y 6 de oralidad (como en la base)
        when(niveles.detalle(eq(7L), anyInt())).thenAnswer(i -> {
            int id = i.getArgument(1);
            String tipo = (id == 3 || id == 6) ? "oralidad" : "lectura";
            return new NivelDetalleResponse(id, id, "Nivel " + id, tipo, "", DESBLOQUEADO, 0);
        });
        when(lecturas.tareaPendiente(anyLong(), anyString(), any())).thenReturn(Optional.empty());
        when(lecturas.catalogo(anyLong(), anyString())).thenReturn(List.of());
        when(lecturas.base(anyLong(), anyString())).thenReturn(List.of());
    }

    private void lecturaConEstados(String nivel1, String nivel4) {
        when(niveles.delTipo(7L, "lectura")).thenReturn(List.of(
                new EstadoNivel(1, 1, nivel1), new EstadoNivel(4, 4, nivel4)));
    }

    @Test
    void nivelesDistintosDanTextosDistintos() {
        lecturaConEstados(COMPLETADO, DESBLOQUEADO);
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(basica, intermedia));

        LecturaNivelResponse nivel1 = service.lecturaDelNivel(7L, 1);
        LecturaNivelResponse nivel4 = service.lecturaDelNivel(7L, 4);

        assertEquals(3L, nivel1.lecturaId());
        assertEquals(4L, nivel4.lecturaId());
        assertNotEquals(nivel1.texto(), nivel4.texto());
        assertEquals("lectura", nivel1.origen());
        assertFalse(nivel1.asignadaPorDocente());
    }

    @Test
    void siFaltanLecturasSeRepitenEnCiclo() {
        lecturaConEstados(COMPLETADO, DESBLOQUEADO);
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(basica));

        assertEquals(3L, service.lecturaDelNivel(7L, 1).lecturaId());
        assertEquals(3L, service.lecturaDelNivel(7L, 4).lecturaId());
    }

    @Test
    void laTareaApareceSoloEnElNivelQueTocaJugar() {
        lecturaConEstados(COMPLETADO, DESBLOQUEADO);
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(basica, intermedia));
        when(lecturas.tareaPendiente(7L, "lectura", HOY)).thenReturn(Optional.of(new TextoParaLeer("fragmento", fragmento, 40L)));

        LecturaNivelResponse actual = service.lecturaDelNivel(7L, 4);
        LecturaNivelResponse completado = service.lecturaDelNivel(7L, 1);

        assertEquals(12L, actual.lecturaId());
        assertEquals("fragmento", actual.origen());
        assertEquals(40L, actual.asignacionId());
        assertTrue(actual.asignadaPorDocente());
        // El nivel ya completado sigue con su texto del catálogo
        assertEquals(3L, completado.lecturaId());
        assertFalse(completado.asignadaPorDocente());
        assertNull(completado.asignacionId());
    }

    @Test
    void unaLecturaAsignadaTambienTraeSuTarea() {
        lecturaConEstados(DESBLOQUEADO, BLOQUEADO);
        when(lecturas.tareaPendiente(7L, "lectura", HOY)).thenReturn(Optional.of(new TextoParaLeer("lectura", basica, 33L)));

        LecturaNivelResponse r = service.lecturaDelNivel(7L, 1);

        assertEquals("lectura", r.origen());
        assertEquals(33L, r.asignacionId());
        assertTrue(r.asignadaPorDocente());
    }

    @Test
    void despuesDeEntregarlaElNivelVuelveASuTexto() {
        lecturaConEstados(COMPLETADO, DESBLOQUEADO);
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(basica, intermedia));
        // tareaPendiente ya no la devuelve: existe una evidencia con su asignacion_id
        when(lecturas.tareaPendiente(7L, "lectura", HOY)).thenReturn(Optional.empty());

        LecturaNivelResponse r = service.lecturaDelNivel(7L, 4);

        assertEquals(4L, r.lecturaId());
        assertEquals("lectura", r.origen());
        assertFalse(r.asignadaPorDocente());
        assertNull(r.asignacionId());
    }

    @Test
    void siTodoElTipoEstaCompletadoLaTareaVaEnElUltimoNivel() {
        lecturaConEstados(COMPLETADO, COMPLETADO);
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(basica, intermedia));
        when(lecturas.tareaPendiente(7L, "lectura", HOY)).thenReturn(Optional.of(new TextoParaLeer("fragmento", fragmento, 40L)));

        assertEquals(12L, service.lecturaDelNivel(7L, 4).lecturaId());
        assertEquals(3L, service.lecturaDelNivel(7L, 1).lecturaId());
    }

    // Plazo de la tarea: vencida si su fecha límite es anterior a hoy (hora de Perú)
    @Test
    void unaTareaVencidaNoSeMuestraYElNivelUsaSuTexto() {
        lecturaConEstados(COMPLETADO, DESBLOQUEADO);
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(basica, intermedia));
        when(lecturas.tareaPendiente(7L, "lectura", HOY)).thenReturn(Optional.of(
                new TextoParaLeer("fragmento", fragmento, 40L, LocalDate.of(2026, 11, 30))));

        LecturaNivelResponse r = service.lecturaDelNivel(7L, 4);

        assertEquals(4L, r.lecturaId());
        assertEquals("lectura", r.origen());
        assertFalse(r.asignadaPorDocente());
        assertNull(r.fechaLimite());
    }

    @Test
    void unaTareaVencidaConCatalogoVacioUsaLaBase() {
        lecturaConEstados(COMPLETADO, DESBLOQUEADO);
        when(lecturas.base(7L, "lectura")).thenReturn(List.of(base1, base2));
        when(lecturas.tareaPendiente(7L, "lectura", HOY)).thenReturn(Optional.of(
                new TextoParaLeer("fragmento", fragmento, 40L, LocalDate.of(2026, 11, 30))));

        LecturaNivelResponse r = service.lecturaDelNivel(7L, 4);

        assertEquals(22L, r.lecturaId());
        assertEquals("base", r.origen());
    }

    @Test
    void unaTareaQueVenceHoySiSeMuestraConSuFechaLimite() {
        lecturaConEstados(COMPLETADO, DESBLOQUEADO);
        when(lecturas.tareaPendiente(7L, "lectura", HOY)).thenReturn(Optional.of(
                new TextoParaLeer("fragmento", fragmento, 40L, HOY)));

        LecturaNivelResponse r = service.lecturaDelNivel(7L, 4);

        assertTrue(r.asignadaPorDocente());
        assertEquals(12L, r.lecturaId());
        assertEquals(HOY, r.fechaLimite());
    }

    @Test
    void elPlazoSeCalculaConLaFechaDePeru() {
        lecturaConEstados(DESBLOQUEADO, BLOQUEADO);
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(basica));

        service.lecturaDelNivel(7L, 1);

        verify(lecturas).tareaPendiente(7L, "lectura", HOY);
    }

    @Test
    void conElCatalogoVacioSeUsaLaBase() {
        lecturaConEstados(COMPLETADO, DESBLOQUEADO);
        when(lecturas.base(7L, "lectura")).thenReturn(List.of(base1, base2));

        LecturaNivelResponse nivel1 = service.lecturaDelNivel(7L, 1);
        LecturaNivelResponse nivel4 = service.lecturaDelNivel(7L, 4);

        assertEquals(21L, nivel1.lecturaId());
        assertEquals(22L, nivel4.lecturaId());
        assertEquals("base", nivel1.origen());
        assertEquals("base", nivel4.origen());
        assertFalse(nivel4.asignadaPorDocente());
        assertNull(nivel4.asignacionId());
    }

    @Test
    void siHayCatalogoNoSeUsaLaBase() {
        lecturaConEstados(DESBLOQUEADO, BLOQUEADO);
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(basica));
        when(lecturas.base(7L, "lectura")).thenReturn(List.of(base1));

        assertEquals("lectura", service.lecturaDelNivel(7L, 1).origen());
        verify(lecturas, never()).base(anyLong(), anyString());
    }

    // Demo de 2.º grado: lectura básica → nivel 1, intermedia → nivel 4; oralidad básica → nivel 3, intermedia → nivel 6
    @Test
    void casoDeLaDemoDeSegundoGrado() {
        Lectura primerosPasos = new Lectura(101, "Lectura básica", "Texto básico de lectura.", "lectura", 2, "basica");
        Lectura ideaPrincipal = new Lectura(102, "Lectura intermedia", "Texto intermedio de lectura.", "lectura", 2, "intermedia");
        Lectura cuentoCorto = new Lectura(103, "Oralidad básica", "Texto básico de oralidad.", "oralidad", 2, "basica");
        Lectura miExposicion = new Lectura(104, "Oralidad intermedia", "Texto intermedio de oralidad.", "oralidad", 2, "intermedia");
        lecturaConEstados(COMPLETADO, COMPLETADO);
        when(niveles.delTipo(7L, "oralidad")).thenReturn(List.of(
                new EstadoNivel(3, 3, COMPLETADO), new EstadoNivel(6, 6, COMPLETADO)));
        // El repositorio ya las devuelve ordenadas por dificultad
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(primerosPasos, ideaPrincipal));
        when(lecturas.catalogo(7L, "oralidad")).thenReturn(List.of(cuentoCorto, miExposicion));

        assertEquals(101L, service.lecturaDelNivel(7L, 1).lecturaId());
        assertEquals(103L, service.lecturaDelNivel(7L, 3).lecturaId());
        assertEquals(102L, service.lecturaDelNivel(7L, 4).lecturaId());
        assertEquals(104L, service.lecturaDelNivel(7L, 6).lecturaId());
    }

    // Filtro por docente: el texto sale solo del catálogo del alumno (generales o de su docente),
    // que arma LecturaRepository.catalogo con su estudianteId
    @Test
    void elCatalogoSeAsumeDelDocenteDelAlumno() {
        Lectura delDocente = new Lectura(50, "Del docente", "Texto del docente del aula.", "lectura", 2, "basica");
        lecturaConEstados(DESBLOQUEADO, BLOQUEADO);
        when(lecturas.catalogo(7L, "lectura")).thenReturn(List.of(delDocente));

        assertEquals(50L, service.lecturaDelNivel(7L, 1).lecturaId());
        verify(lecturas).catalogo(7L, "lectura");
    }

    @Test
    void sinCatalogoNiBaseResponde404() {
        lecturaConEstados(DESBLOQUEADO, BLOQUEADO);

        assertThrows(LecturaNoDisponibleException.class, () -> service.lecturaDelNivel(7L, 1));
    }

    @Test
    void elNivelQueTocaJugarEsElPrimeroAbiertoYNoCompletado() {
        assertEquals(Optional.of(4), LecturaService.nivelQueTocaJugar(List.of(
                new EstadoNivel(1, 1, COMPLETADO), new EstadoNivel(4, 4, DESBLOQUEADO))));
        assertEquals(Optional.of(4), LecturaService.nivelQueTocaJugar(List.of(
                new EstadoNivel(1, 1, COMPLETADO), new EstadoNivel(4, 4, COMPLETADO))));
        assertEquals(Optional.empty(), LecturaService.nivelQueTocaJugar(List.of(
                new EstadoNivel(3, 3, BLOQUEADO), new EstadoNivel(6, 6, BLOQUEADO))));
        assertEquals(Optional.empty(), LecturaService.nivelQueTocaJugar(List.of()));
    }
}
