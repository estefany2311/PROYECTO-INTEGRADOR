package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.LecturaNoDisponibleException;
import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.LecturaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Qué texto ve el alumno en un nivel: lo asignado por el docente (lectura o fragmento) o, si no hay, el catálogo
class LecturaServiceTest {

    private final Lectura lectura = new Lectura(3, "El cóndor", "Había una vez un cóndor.", "lectura", 2, "basica");
    private final Lectura fragmento = new Lectura(12, "El zorro y el cuy", "El zorro corría por el campo.", "lectura", 2, null);

    private NivelService niveles;
    private LecturaRepository lecturas;
    private LecturaService service;

    @BeforeEach
    void preparar() {
        niveles = mock(NivelService.class);
        lecturas = mock(LecturaRepository.class);
        service = new LecturaService(niveles, lecturas);
        when(niveles.detalle(7L, 1)).thenReturn(new NivelDetalleResponse(1, 1, "Primeros pasos", "lectura", "Lee en voz alta", "desbloqueado", 0));
    }

    @Test
    void unFragmentoAsignadoSeMuestraConSuOrigenYTarea() {
        when(lecturas.asignada(7L, "lectura")).thenReturn(Optional.of(new TextoParaLeer("fragmento", fragmento, 40L)));

        LecturaNivelResponse r = service.lecturaDelNivel(7L, 1);

        assertEquals(12L, r.lecturaId());
        assertEquals("El zorro corría por el campo.", r.texto());
        assertEquals("fragmento", r.origen());
        assertEquals(40L, r.asignacionId());
        assertTrue(r.asignadaPorDocente());
        verify(lecturas, never()).delCatalogo(anyLong(), anyString());
    }

    @Test
    void unaLecturaAsignadaTambienTraeSuTarea() {
        when(lecturas.asignada(7L, "lectura")).thenReturn(Optional.of(new TextoParaLeer("lectura", lectura, 33L)));

        LecturaNivelResponse r = service.lecturaDelNivel(7L, 1);

        assertEquals("lectura", r.origen());
        assertEquals(33L, r.asignacionId());
    }

    @Test
    void sinAsignacionSeUsaElCatalogoSinTarea() {
        when(lecturas.asignada(7L, "lectura")).thenReturn(Optional.empty());
        when(lecturas.delCatalogo(7L, "lectura")).thenReturn(Optional.of(lectura));

        LecturaNivelResponse r = service.lecturaDelNivel(7L, 1);

        assertEquals(3L, r.lecturaId());
        assertEquals("lectura", r.origen());
        assertNull(r.asignacionId());
        assertFalse(r.asignadaPorDocente());
    }

    @Test
    void sinNadaQueLeerResponde404() {
        when(lecturas.asignada(7L, "lectura")).thenReturn(Optional.empty());
        when(lecturas.delCatalogo(7L, "lectura")).thenReturn(Optional.empty());

        assertThrows(LecturaNoDisponibleException.class, () -> service.lecturaDelNivel(7L, 1));
    }
}
