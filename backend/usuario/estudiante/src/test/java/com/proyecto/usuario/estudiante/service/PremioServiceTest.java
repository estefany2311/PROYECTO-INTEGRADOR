package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.CompraPremioResponse;
import com.proyecto.usuario.estudiante.dto.PremiosResponse;
import com.proyecto.usuario.estudiante.dto.RachaResponse;
import com.proyecto.usuario.estudiante.dto.TareaResponse;
import com.proyecto.usuario.estudiante.dto.UnidadResponse;
import com.proyecto.usuario.estudiante.exception.PremioNoDisponibleException;
import com.proyecto.usuario.estudiante.repository.PremioRepository;
import com.proyecto.usuario.estudiante.service.NivelService.EstadoNivel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Fase 4: hojitas, insignias, desafíos del día, cofre y protector, sin premios repetidos
class PremioServiceTest {

    // En UTC ya es 2 de diciembre; en Perú, 1 de diciembre a las 10 de la noche
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-02T03:00:00Z"), ZoneOffset.UTC);

    // La tabla premio_estudiante en memoria, con la clave única por alumno
    private static class PremiosEnMemoria extends PremioRepository {
        final Map<String, Premio> filas = new LinkedHashMap<>();
        Actividad hoy = new Actividad(0, 0, 0, 0, 0);
        LocalDateTime pedidaDesde;

        PremiosEnMemoria() {
            super(null);
        }

        @Override
        public List<Premio> premios(long estudianteId) {
            return new ArrayList<>(filas.values());
        }

        @Override
        public boolean otorgar(long estudianteId, String tipo, String clave, int hojas, LocalDateTime ahora) {
            if (filas.containsKey(clave)) return false;
            filas.put(clave, new Premio(tipo, clave, hojas, ahora));
            return true;
        }

        @Override
        public Actividad actividad(long estudianteId, LocalDateTime desde, LocalDateTime hasta) {
            pedidaDesde = desde;
            return hoy;
        }
    }

    private PremiosEnMemoria premios;
    private RachaService rachas;
    private LeccionService lecciones;
    private NivelService niveles;
    private TareaService tareas;
    private PremioService service;

    @BeforeEach
    void preparar() {
        premios = new PremiosEnMemoria();
        rachas = mock(RachaService.class);
        lecciones = mock(LeccionService.class);
        niveles = mock(NivelService.class);
        tareas = mock(TareaService.class);
        service = new PremioService(premios, rachas, lecciones, niveles, tareas, RELOJ);
        when(rachas.de(8L)).thenReturn(new RachaResponse(0, false));
        // Como Luana: lecciones cerradas, sin tareas con preguntas y la escritura bloqueada
        when(lecciones.unidades(8L)).thenReturn(List.of(new UnidadResponse(1, 2, "Sílabas", "silabas",
                List.of(new UnidadResponse.Leccion(1, 1, "Práctica 1", "bloqueado", 0)))));
        when(tareas.delAlumno(8L)).thenReturn(List.of());
        when(niveles.delTipo(8L, "escritura")).thenReturn(List.of(new EstadoNivel(2, 2, "bloqueado")));
    }

    private void todoDisponible() {
        when(lecciones.unidades(8L)).thenReturn(List.of(new UnidadResponse(1, 2, "Verbos", "verbos",
                List.of(new UnidadResponse.Leccion(1, 1, "Práctica 1", "desbloqueado", 0)))));
        when(tareas.delAlumno(8L)).thenReturn(List.of(new TareaResponse(11, "Tarea", "lectura", "fragmento", null,
                "pendiente", 3, 1, null, null, null, null, null)));
        when(niveles.delTipo(8L, "escritura")).thenReturn(List.of(new EstadoNivel(2, 2, "desbloqueado")));
    }

    private static List<String> claves(PremiosResponse r) {
        return r.desafios().stream().map(PremiosResponse.Desafio::clave).toList();
    }

    @Test
    void siempreHayTresDesafiosQuePuedeCumplir() {
        PremiosResponse r = service.de(8L);

        assertEquals(List.of("leer", "leer_dos", "estrellas"), claves(r));
        assertTrue(r.desafios().stream().noneMatch(PremiosResponse.Desafio::completo));
        assertEquals(LocalDate.of(2026, 12, 1).atStartOfDay(), premios.pedidaDesde);   // hoy en hora de Perú
    }

    @Test
    void conTodoDisponibleEligeTresDeLosPosiblesYSonLosMismosTodoElDia() {
        todoDisponible();

        List<String> primero = claves(service.de(8L));
        assertEquals(3, primero.size());
        assertEquals(3, new HashSet<>(primero).size());
        assertFalse(primero.contains("leer_dos"));
        assertEquals(primero, claves(service.de(8L)));
    }

    @Test
    void elAvanceSaleDeLoQueHizoHoy() {
        premios.hoy = new PremioRepository.Actividad(1, 2, 0, 0, 0);

        Map<String, PremiosResponse.Desafio> d = new HashMap<>();
        service.de(8L).desafios().forEach(x -> d.put(x.clave(), x));

        assertTrue(d.get("leer").completo());
        assertEquals(1, d.get("leer_dos").avance());
        assertEquals(2, d.get("estrellas").avance());
        assertFalse(d.get("estrellas").completo());
    }

    @Test
    void lasInsigniasDeRachaSeGananUnaSolaVez() {
        when(rachas.de(8L)).thenReturn(new RachaResponse(7, true));

        PremiosResponse primera = service.de(8L);
        PremiosResponse segunda = service.de(8L);

        assertEquals(List.of("racha:3", "racha:7"), primera.nuevas());
        assertEquals(List.of(), segunda.nuevas());
        assertEquals(35, segunda.hojas());                       // 10 + 25, sin repetir
        assertEquals(List.of(true, true, false, false),
                segunda.insignias().stream().map(PremiosResponse.Insignia::ganada).toList());
        assertEquals(LocalDate.of(2026, 12, 2), segunda.insignias().get(0).ganadaEl());
    }

    @Test
    void elCofreNoSeAbreSinLosTresDesafios() {
        assertFalse(service.de(8L).cofre().disponible());
        assertThrows(PremioNoDisponibleException.class, () -> service.abrirCofre(8L));
        assertTrue(premios.filas.isEmpty());
    }

    @Test
    void elCofreSeAbreUnaVezPorDia() {
        premios.hoy = new PremioRepository.Actividad(2, 3, 0, 0, 0);
        assertTrue(service.de(8L).cofre().disponible());

        CompraPremioResponse primera = service.abrirCofre(8L);
        CompraPremioResponse segunda = service.abrirCofre(8L);

        assertTrue(primera.nuevo());
        assertEquals(15, primera.hojasGanadas());
        assertFalse(segunda.nuevo());
        assertEquals(0, segunda.hojasGanadas());
        assertEquals(15, segunda.hojas());
        assertTrue(premios.filas.containsKey("cofre:2026-12-01"));
        assertTrue(service.de(8L).cofre().abierto());
    }

    @Test
    void elProtectorCuestaHojitasYSoloSeTieneUno() {
        assertThrows(PremioNoDisponibleException.class, () -> service.comprarProtector(8L));   // sin hojitas

        premios.otorgar(8L, "insignia", "racha:7", 25, LocalDateTime.now(RELOJ));
        premios.otorgar(8L, "insignia", "racha:3", 10, LocalDateTime.now(RELOJ));
        CompraPremioResponse compra = service.comprarProtector(8L);

        assertEquals(5, compra.hojas());
        assertEquals(1, compra.protectores());
        PremioNoDisponibleException otra = assertThrows(PremioNoDisponibleException.class, () -> service.comprarProtector(8L));
        assertEquals("Ya tienes un protector guardado", otra.getMessage());
        assertEquals(5, service.de(8L).hojas());
    }

    @Test
    void unProtectorUsadoDejaComprarOtro() {
        premios.otorgar(8L, "insignia", "racha:15", 50, LocalDateTime.now(RELOJ));
        premios.otorgar(8L, "protector", "protector:2026-11-20", -30, LocalDateTime.now(RELOJ));
        premios.otorgar(8L, "protector_usado", "protector_usado:2026-11-25", 0, LocalDateTime.now(RELOJ));

        assertEquals(0, service.de(8L).protectores());
        assertThrows(PremioNoDisponibleException.class, () -> service.comprarProtector(8L));    // quedan 20
    }

    @Test
    void siFallanLasConsultasIgualHayDesafios() {
        when(lecciones.unidades(8L)).thenThrow(new RuntimeException("sin grado"));
        when(tareas.delAlumno(8L)).thenThrow(new RuntimeException("sin tablas"));

        assertEquals(3, service.de(8L).desafios().size());
    }

    @Test
    void lasCuentasDeHojitasYProtectores() {
        List<PremioRepository.Premio> lista = List.of(
                new PremioRepository.Premio("insignia", "racha:3", 10, null),
                new PremioRepository.Premio("cofre", "cofre:2026-12-01", 15, null),
                new PremioRepository.Premio("protector", "protector:2026-12-01", -30, null));

        assertEquals(0, PremioService.saldo(lista));      // nunca negativo
        assertEquals(1, PremioService.protectores(lista));
    }
}
