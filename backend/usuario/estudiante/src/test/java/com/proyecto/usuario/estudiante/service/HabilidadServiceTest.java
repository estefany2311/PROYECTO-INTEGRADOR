package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.HabilidadResponse;
import com.proyecto.usuario.estudiante.repository.BancoEjercicioRepository;
import com.proyecto.usuario.estudiante.repository.LeccionRepository;
import com.proyecto.usuario.estudiante.repository.LeccionRepository.EstrellasTema;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// "Mis habilidades": seis barras calculadas con lecturas, escrituras y lecciones
class HabilidadServiceTest {

    private LeccionRepository lecciones;
    private BancoEjercicioRepository banco;
    private HabilidadService service;

    @BeforeEach
    void preparar() {
        lecciones = mock(LeccionRepository.class);
        banco = mock(BancoEjercicioRepository.class);
        service = new HabilidadService(lecciones, banco);
        when(lecciones.precisionLecturas(8L)).thenReturn(Optional.of(82));
        when(lecciones.escritura(8L)).thenReturn(new int[]{1, 2});
    }

    private Map<String, HabilidadResponse> barras(int grado, Map<String, EstrellasTema> temas) {
        when(banco.gradoDe(8L)).thenReturn(Optional.of(grado));
        when(lecciones.estrellasPorTema(8L, grado)).thenReturn(temas);
        return service.deAlumno(8L).stream().collect(Collectors.toMap(HabilidadResponse::clave, h -> h));
    }

    @Test
    void sonLasSeisCompetencias() {
        assertEquals(List.of("lectura", "comprension", "verbos", "ortografia", "vocabulario", "escritura"),
                service.deAlumno(8L).stream().map(HabilidadResponse::clave).toList());
    }

    @Test
    void calculaCadaBarraConSusFuentes() {
        Map<String, HabilidadResponse> b = barras(6, Map.of(
                "verbos", new EstrellasTema(6, 4),             // 6 de 12 estrellas
                "comprension", new EstrellasTema(12, 4),       // todas
                "tildes", new EstrellasTema(3, 4),             // 3 de 12
                "palabras", new EstrellasTema(0, 4),
                "conectores", new EstrellasTema(6, 4)));       // 50 %

        assertEquals(82, b.get("lectura").porcentaje());
        assertEquals(100, b.get("comprension").porcentaje());
        assertEquals(50, b.get("verbos").porcentaje());
        assertEquals(25, b.get("ortografia").porcentaje());
        assertEquals(0, b.get("vocabulario").porcentaje());
        assertEquals(50, b.get("escritura").porcentaje());   // 1 de 2 niveles y 50 % de conectores
        assertTrue(b.values().stream().allMatch(HabilidadResponse::disponible));
    }

    @Test
    void antesDeQuintoLosVerbosNoEstanDisponibles() {
        HabilidadResponse verbos = barras(2, Map.of()).get("verbos");

        assertFalse(verbos.disponible());
        assertEquals("Desde 5.º grado", verbos.nota());
    }

    @Test
    void sinNadaHechoTodoEnCero() {
        when(lecciones.precisionLecturas(8L)).thenReturn(Optional.empty());
        when(lecciones.escritura(8L)).thenReturn(new int[]{0, 2});

        Map<String, HabilidadResponse> b = barras(4, Map.of("comprension", new EstrellasTema(0, 4)));

        assertTrue(b.values().stream().allMatch(h -> h.porcentaje() == 0));
    }

    @Test
    void siFallaLaBaseIgualDevuelveLasBarras() {
        when(banco.gradoDe(8L)).thenThrow(new RuntimeException("sin conexión"));
        when(lecciones.estrellasPorTema(8L, 1)).thenThrow(new RuntimeException("sin tabla"));

        assertEquals(6, service.deAlumno(8L).size());
    }
}
