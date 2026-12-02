package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.LeccionEjerciciosResponse;
import com.proyecto.usuario.estudiante.dto.ResultadoLeccionResponse;
import com.proyecto.usuario.estudiante.dto.UnidadResponse;
import com.proyecto.usuario.estudiante.exception.LeccionBloqueadaException;
import com.proyecto.usuario.estudiante.exception.LeccionNoEncontradaException;
import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.repository.BancoEjercicioRepository;
import com.proyecto.usuario.estudiante.repository.LeccionRepository;
import com.proyecto.usuario.estudiante.repository.LeccionRepository.Fila;
import com.proyecto.usuario.estudiante.repository.NivelRepository;
import com.proyecto.usuario.estudiante.service.GeneradorPorCiclo.Candidato;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Unidades de práctica: se abren en orden, cada lección mezcla su tema con repaso y las estrellas salen de los aciertos
class LeccionServiceTest {

    private static final String TEXTO_6 = "Hace miles de años, los pueblos andinos descubrieron que una pequeña planta "
            + "de las alturas producía granos muy nutritivos. Esa planta es la quinua, que todavía hoy se cultiva en el "
            + "Perú. La quinua resiste condiciones difíciles: crece en suelos pobres, soporta heladas y puede vivir con "
            + "poca agua. Sus granos contienen proteínas de buena calidad, fibra y minerales como el hierro. Con la "
            + "quinua se preparan sopas, guisos, ensaladas, panes y hasta postres.";

    private LeccionRepository lecciones;
    private NivelRepository niveles;
    private BancoEjercicioRepository banco;
    private LeccionService service;

    @BeforeEach
    void preparar() {
        lecciones = mock(LeccionRepository.class);
        niveles = mock(NivelRepository.class);
        banco = mock(BancoEjercicioRepository.class);
        service = new LeccionService(lecciones, niveles, banco, new GeneradorPorCiclo(),
                Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZoneId.of("America/Lima")));
        when(banco.gradoDe(8L)).thenReturn(Optional.of(6));
        when(banco.vistosDesde(anyLong(), any())).thenReturn(Set.of());
        when(banco.deCiclo(anyInt())).thenReturn(List.of());
        when(banco.deTemas(anyInt(), any())).thenReturn(List.of());
        when(lecciones.textosBase(6)).thenReturn(List.of(TEXTO_6));
        when(lecciones.preguntasBase(6)).thenReturn(List.of());
    }

    // Dos unidades de 2 lecciones: 101, 102 (Verbos) y 201, 202 (Tildes)
    private static List<Fila> camino(boolean... completadas) {
        long[] ids = {101, 102, 201, 202};
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) {
            boolean hecha = i < completadas.length && completadas[i];
            boolean verbos = i < 2;
            filas.add(new Fila(ids[i], verbos ? 1 : 2, verbos ? 2 : 3, verbos ? "Verbos" : "Tildes", verbos ? "verbos" : "tildes",
                    i % 2 + 1, "Práctica " + (i % 2 + 1), 5, hecha ? 2 : null, hecha ? 4 : null, hecha ? 1 : 0, hecha));
        }
        return filas;
    }

    private void conCamino(boolean mapaCompleto, boolean... completadas) {
        when(niveles.mapaCompleto(8L)).thenReturn(mapaCompleto);
        when(lecciones.delGrado(8L, 6)).thenReturn(camino(completadas));
    }

    private static List<String> estados(List<UnidadResponse> unidades) {
        return unidades.stream().flatMap(u -> u.lecciones().stream()).map(UnidadResponse.Leccion::estado).toList();
    }

    @Test
    void sinTerminarElMapaTodasLasLeccionesEstanBloqueadas() {
        conCamino(false);

        assertEquals(List.of("bloqueado", "bloqueado", "bloqueado", "bloqueado"), estados(service.unidades(8L)));
    }

    @Test
    void conElMapaCompletoSeAbreLaPrimera() {
        conCamino(true);

        List<UnidadResponse> unidades = service.unidades(8L);

        assertEquals(List.of("desbloqueado", "bloqueado", "bloqueado", "bloqueado"), estados(unidades));
        assertEquals(List.of(2, 3), unidades.stream().map(UnidadResponse::orden).toList());
        assertEquals("Verbos", unidades.get(0).titulo());
    }

    @Test
    void cadaLeccionCompletadaAbreLaSiguienteAunqueSeaDeOtraUnidad() {
        conCamino(true, true, true);

        List<UnidadResponse> unidades = service.unidades(8L);

        assertEquals(List.of("completado", "completado", "desbloqueado", "bloqueado"), estados(unidades));
        assertEquals(2, unidades.get(0).lecciones().get(0).estrellas());
    }

    @Test
    void unaLeccionBloqueadaNoDaEjerciciosNiResultado() {
        conCamino(true);

        assertThrows(LeccionBloqueadaException.class, () -> service.ejercicios(8L, 102));
        assertThrows(LeccionBloqueadaException.class, () -> service.resultado(8L, 102, 5));
        verify(lecciones, never()).guardarResultado(anyLong(), anyLong(), anyInt(), anyInt(), any());
    }

    @Test
    void unaLeccionDeOtroGradoNoSeEncuentra() {
        conCamino(true);

        assertThrows(LeccionNoEncontradaException.class, () -> service.ejercicios(8L, 999));
    }

    @Test
    void lasEstrellasSalenDeLosAciertos() {
        assertEquals(3, LeccionService.estrellasPara(5, 5));
        assertEquals(2, LeccionService.estrellasPara(4, 5));
        assertEquals(1, LeccionService.estrellasPara(3, 5));
        assertEquals(0, LeccionService.estrellasPara(2, 5));
        assertEquals(0, LeccionService.estrellasPara(0, 0));
    }

    @Test
    void alCompletarLaLeccionSeGuardaYSeAbreLaSiguiente() {
        conCamino(true);

        ResultadoLeccionResponse r = service.resultado(8L, 101, 4);

        verify(lecciones).guardarResultado(eq(8L), eq(101L), eq(4), eq(2), any());
        assertEquals(2, r.estrellas());
        assertTrue(r.completada());
        assertEquals(102L, r.siguienteLeccionId());
        assertEquals("Práctica 2", r.siguienteTitulo());
    }

    @Test
    void sinEstrellasNoSeCompletaNiAbreNada() {
        conCamino(true);

        ResultadoLeccionResponse r = service.resultado(8L, 101, 1);

        assertEquals(0, r.estrellas());
        assertFalse(r.completada());
        assertNull(r.siguienteLeccionId());
    }

    @Test
    void repetirUnaCompletadaConservaLasMejoresEstrellasYNoAbreDeNuevo() {
        conCamino(true, true);

        ResultadoLeccionResponse r = service.resultado(8L, 101, 3);

        assertEquals(1, r.estrellas());
        assertEquals(2, r.mejoresEstrellas());
        assertTrue(r.completada());
        assertNull(r.siguienteLeccionId());
    }

    @Test
    void losAciertosSeAcotanAlTotal() {
        conCamino(true);

        assertEquals(5, service.resultado(8L, 101, 40).aciertos());
    }

    @Test
    void laLeccionTraeCincoEjerciciosDelTemaYRepasoMezclados() {
        conCamino(true);

        LeccionEjerciciosResponse r = service.ejercicios(8L, 101);

        List<Ejercicio> ejercicios = r.ejercicios();
        assertEquals(5, ejercicios.size());
        assertEquals(List.of(1, 2, 3, 4, 5), ejercicios.stream().map(Ejercicio::orden).toList());
        List<String> tipos = ejercicios.stream().map(Ejercicio::tipo).toList();
        assertTrue(new HashSet<>(tipos).size() >= 3, tipos.toString());
        for (int i = 1; i < tipos.size(); i++) assertNotEquals(tipos.get(i - 1), tipos.get(i), tipos.toString());
        // El tema de la unidad (verbos): conjugación o pares de presente y pasado
        assertTrue(ejercicios.stream().anyMatch(e -> e.tipo().equals(Ejercicio.ELIGE_FORMA) || e.enunciado().contains("presente")), tipos.toString());
        assertEquals("Verbos", r.unidad());
    }

    @Test
    void laLeccionUsaElBancoDeSuTema() {
        conCamino(true);
        when(banco.deTemas(eq(5), eq(List.of("verbos")))).thenReturn(List.of(new Candidato("banco:300",
                new Ejercicio(0, "antes", Ejercicio.OPCION_MULTIPLE, "¿Cuál es el verbo? Los niños corren.", List.of("corren", "niños"), "corren"))));

        boolean salio = false;
        for (int intento = 0; intento < 8 && !salio; intento++) {
            Fila base = camino().get(0);
            Fila conIntento = new Fila(base.leccionId(), base.unidadId(), base.unidadOrden(), base.unidadTitulo(), base.tema(),
                    base.orden(), base.titulo(), base.cantidad(), null, null, intento, false);
            List<Fila> filas = new ArrayList<>(camino());
            filas.set(0, conIntento);
            when(lecciones.delGrado(8L, 6)).thenReturn(filas);
            salio = service.ejercicios(8L, 101).ejercicios().stream().anyMatch(e -> e.enunciado().startsWith("¿Cuál es el verbo?"));
        }
        assertTrue(salio);
    }

    @Test
    void laMismaLeccionYElMismoIntentoDanLoMismoYOtroIntentoCambia() {
        conCamino(true);
        List<Ejercicio> primero = service.ejercicios(8L, 101).ejercicios();
        assertEquals(primero, service.ejercicios(8L, 101).ejercicios());

        List<Fila> filas = new ArrayList<>(camino());
        Fila f = filas.get(0);
        filas.set(0, new Fila(f.leccionId(), f.unidadId(), f.unidadOrden(), f.unidadTitulo(), f.tema(), f.orden(), f.titulo(),
                f.cantidad(), null, null, 1, false));
        when(lecciones.delGrado(8L, 6)).thenReturn(filas);

        assertNotEquals(primero, service.ejercicios(8L, 101).ejercicios());
    }

    @Test
    void registraLoQueVio() {
        conCamino(true);

        service.ejercicios(8L, 101);

        verify(banco).registrarVistos(eq(8L), argThat(c -> c.size() == 5), any());
    }

    @Test
    void sinGradoNoHayLecciones() {
        when(banco.gradoDe(8L)).thenReturn(Optional.empty());

        assertThrows(LeccionNoEncontradaException.class, () -> service.unidades(8L));
    }
}
