package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.EjerciciosNivelResponse;
import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.LecturaNoDisponibleException;
import com.proyecto.usuario.estudiante.exception.NivelBloqueadoException;
import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.repository.EjercicioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Qué ejercicios recibe el alumno en cada nivel
class EjercicioServiceTest {

    private static final String TEXTO = "Tengo un gato. Se llama Lucho. Lucho es gris y tiene ojos verdes. "
            + "Le gusta dormir al sol. En la mañana toma leche.";

    private NivelService niveles;
    private LecturaService lecturas;
    private EjercicioRepository guardados;
    private EjercicioService service;

    @BeforeEach
    void preparar() {
        niveles = mock(NivelService.class);
        lecturas = mock(LecturaService.class);
        guardados = mock(EjercicioRepository.class);
        service = new EjercicioService(niveles, lecturas, guardados, new GeneradorEjercicios());
        when(niveles.detalle(7L, 1)).thenReturn(new NivelDetalleResponse(1, 1, "Primeros pasos", "lectura", "", "desbloqueado", 0));
    }

    private void textoDelNivel(String origen, long id) {
        when(lecturas.lecturaDelNivel(7L, 1)).thenReturn(new LecturaNivelResponse(
                1, id, "Mi gato", TEXTO, 1, "basica", false, origen, null));
    }

    private static Ejercicio pregunta(int orden, String momento) {
        return new Ejercicio(orden, momento, Ejercicio.OPCION_MULTIPLE, "¿Pregunta " + orden + "?",
                List.of("a", "b", "c"), "b");
    }

    @Test
    void unaLecturaBaseTraeLosGeneradosAntesYSusPreguntasDespues() {
        textoDelNivel("base", 21L);
        when(guardados.deLecturaBase(21L)).thenReturn(List.of(pregunta(1, "despues"), pregunta(2, "despues")));

        EjerciciosNivelResponse r = service.delNivel(7L, 1);

        assertEquals("base", r.origen());
        assertEquals(21L, r.lecturaId());
        List<String> momentos = r.ejercicios().stream().map(Ejercicio::momento).toList();
        assertEquals(List.of("antes", "antes", "antes", "despues", "despues"), momentos);
        assertEquals(List.of(1, 2, 3, 1, 2), r.ejercicios().stream().map(Ejercicio::orden).toList());
        assertEquals("¿Pregunta 1?", r.ejercicios().get(3).enunciado());
    }

    @Test
    void delCatalogoOFragmentoSoloHayGeneradosAntes() {
        textoDelNivel("fragmento", 12L);

        EjerciciosNivelResponse r = service.delNivel(7L, 1);

        assertEquals(3, r.ejercicios().size());
        assertTrue(r.ejercicios().stream().allMatch(e -> "antes".equals(e.momento())));
        verifyNoInteractions(guardados);
    }

    @Test
    void comoMaximoTresAntesYTresDespues() {
        textoDelNivel("base", 21L);
        when(guardados.deLecturaBase(21L)).thenReturn(List.of(
                pregunta(1, "antes"), pregunta(1, "despues"), pregunta(2, "despues"),
                pregunta(3, "despues"), pregunta(4, "despues")));

        EjerciciosNivelResponse r = service.delNivel(7L, 1);

        assertEquals(3, r.ejercicios().stream().filter(e -> "antes".equals(e.momento())).count());
        assertEquals(3, r.ejercicios().stream().filter(e -> "despues".equals(e.momento())).count());
        // Los guardados de "antes" van primero
        assertEquals(Ejercicio.OPCION_MULTIPLE, r.ejercicios().get(0).tipo());
    }

    @Test
    void elMismoNivelDaLosMismosEjercicios() {
        textoDelNivel("lectura", 3L);

        assertEquals(service.delNivel(7L, 1), service.delNivel(7L, 1));
    }

    @Test
    void laEscrituraNoTieneLeccion() {
        when(niveles.detalle(7L, 2)).thenReturn(new NivelDetalleResponse(2, 2, "Palabras nuevas", "escritura", "", "desbloqueado", 0));

        assertTrue(service.delNivel(7L, 2).ejercicios().isEmpty());
        verifyNoInteractions(lecturas);
    }

    @Test
    void sinTextoQueLeerNoHayEjercicios() {
        when(lecturas.lecturaDelNivel(7L, 1)).thenThrow(new LecturaNoDisponibleException());

        EjerciciosNivelResponse r = service.delNivel(7L, 1);

        assertTrue(r.ejercicios().isEmpty());
        assertNull(r.origen());
    }

    @Test
    void unNivelBloqueadoNoDaEjercicios() {
        when(niveles.detalle(7L, 4)).thenThrow(new NivelBloqueadoException("Primeros pasos"));

        assertThrows(NivelBloqueadoException.class, () -> service.delNivel(7L, 4));
    }
}
