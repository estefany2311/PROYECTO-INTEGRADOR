package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.config.ReglasReto;
import com.proyecto.usuario.estudiante.repository.ReglaDesbloqueoRepository;
import com.proyecto.usuario.estudiante.model.DatosLectura;
import com.proyecto.usuario.estudiante.model.Nivel;
import com.proyecto.usuario.estudiante.model.ReglaPuntuacion;
import com.proyecto.usuario.estudiante.model.Transcripcion;
import com.proyecto.usuario.estudiante.repository.ConfiguracionEvaluacionRepository;
import com.proyecto.usuario.estudiante.repository.EvidenciaRepository;
import com.proyecto.usuario.estudiante.repository.IntentoRetoRepository;
import com.proyecto.usuario.estudiante.repository.NivelRepository;
import com.proyecto.usuario.estudiante.repository.ReglasPuntuacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Una tarea entregada desde la pestaña Tareas en un nivel bloqueado (Luana con una tarea de oralidad):
// la nota y las estrellas quedan en la evidencia, pero el mapa sigue igual. El mapa (backend docente)
// lee la tabla progreso: no se escribe nada en ella ni se desbloquea el siguiente nivel
class TareaEnNivelBloqueadoTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final String TEXTO = "El campo estaba verde y lleno de flores.";

    private NivelRepository nivelesRepo;
    private IntentoRetoRepository intentos;
    private EvidenciaRepository evidencias;
    private NivelService niveles;
    private CalificadorLectura calificador;

    @BeforeEach
    void preparar() {
        nivelesRepo = mock(NivelRepository.class);
        intentos = mock(IntentoRetoRepository.class);
        niveles = new NivelService(nivelesRepo, intentos, new ReglasReto(mock(ReglaDesbloqueoRepository.class), 1),
                Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZoneId.of("America/Lima")));
        // Mapa de Luana: solo el nivel 1 (lectura) está abierto; el 3 (oralidad) sigue bloqueado
        Nivel primerosPasos = new Nivel(1, 1, "Primeros pasos", "lectura", "");
        Nivel palabrasNuevas = new Nivel(2, 2, "Palabras nuevas", "escritura", "");
        Nivel cuentoCorto = new Nivel(3, 3, "Cuento corto", "oralidad", "");
        when(nivelesRepo.buscarActivo(3)).thenReturn(Optional.of(cuentoCorto));
        when(nivelesRepo.anterior(3)).thenReturn(Optional.of(palabrasNuevas));
        when(nivelesRepo.anterior(2)).thenReturn(Optional.of(primerosPasos));
        when(nivelesRepo.progreso(eq(8L), anyInt())).thenReturn(Optional.empty());

        evidencias = mock(EvidenciaRepository.class);
        when(evidencias.datosLectura(70L)).thenReturn(Optional.of(new DatosLectura(8L, 3, 0L, TEXTO, 8_000)));
        ConfiguracionEvaluacionRepository configuracion = mock(ConfiguracionEvaluacionRepository.class);
        when(configuracion.umbralPrecision(8L)).thenReturn(Optional.of(70));
        ReglasPuntuacionRepository reglas = mock(ReglasPuntuacionRepository.class);
        when(reglas.de("lectura")).thenReturn(new ReglaPuntuacion(10, 50, 70, 90));
        calificador = new CalificadorLectura(evidencias, new EvaluadorLectura(
                new NormalizadorTexto(), new AlineadorPalabras(), new CalculadorPrecision(), configuracion), reglas, niveles);
    }

    @Test
    void laTareaSeCalificaPeroElNivelSigueBloqueadoYSinEstrellas() {
        // Para la tarea, el nivel bloqueado sí se acepta
        assertEquals("bloqueado", niveles.detalleParaTarea(8L, 3).estado());

        calificador.calificar(70L, new Transcripcion(TEXTO, "es", 3.0, List.of(), "small"), AHORA);

        // La evidencia guarda sus 3 estrellas y 10 puntos, sin nivel desbloqueado
        verify(evidencias).guardarEstrellas(70L, 3, 10, null);
        // El mapa no cambia: ni progreso, ni intento, ni desbloqueo del siguiente
        verify(nivelesRepo, never()).marcarCompletado(anyLong(), anyInt(), anyInt(), any());
        verify(nivelesRepo, never()).desbloquear(anyLong(), anyInt(), any());
        verify(intentos, never()).registrar(anyLong(), anyInt(), anyInt(), anyInt(), any());
        // Y el nivel sigue bloqueado para el mapa
        assertEquals("bloqueado", niveles.detalleParaTarea(8L, 3).estado());
    }
}
