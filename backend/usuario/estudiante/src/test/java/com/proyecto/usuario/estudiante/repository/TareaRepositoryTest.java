package com.proyecto.usuario.estudiante.repository;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.*;

// Si las tablas del docente (preguntas, notas, imágenes) no se pueden leer, la lista sigue con ceros
// y queda una advertencia en el log para no esconder un error real
class TareaRepositoryTest {

    private JdbcClient jdbc;
    private TareaRepository repositorio;
    private ListAppender<ILoggingEvent> avisos;
    private Logger logger;

    @BeforeEach
    void preparar() {
        jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
        repositorio = new TareaRepository(jdbc, mock(LecturaRepository.class));
        logger = (Logger) LoggerFactory.getLogger(TareaRepository.class);
        avisos = new ListAppender<>();
        avisos.start();
        logger.addAppender(avisos);
    }

    @AfterEach
    void limpiar() {
        logger.detachAppender(avisos);
    }

    private void fallaLaTabla(String tabla) {
        when(jdbc.sql(contains(tabla))).thenThrow(new RuntimeException("relation \"" + tabla + "\" does not exist"));
    }

    private void hayUnAviso(String sobre) {
        assertEquals(1, avisos.list.size());
        ILoggingEvent aviso = avisos.list.get(0);
        assertEquals(Level.WARN, aviso.getLevel());
        assertTrue(aviso.getFormattedMessage().contains(sobre), aviso.getFormattedMessage());
        assertTrue(aviso.getFormattedMessage().contains("does not exist"));
    }

    @Test
    void siFallanLasPreguntasDaCeroYAvisa() {
        fallaLaTabla("fragmento_pregunta");

        assertTrue(repositorio.preguntasPorFragmento(List.of(4L)).isEmpty());
        hayUnAviso("preguntas");
    }

    @Test
    void siFallanLasRespuestasDaCeroYAvisa() {
        fallaLaTabla("respuesta_pregunta");

        assertTrue(repositorio.respondidasPorTarea(List.of(11L)).isEmpty());
        hayUnAviso("respuestas");
    }

    @Test
    void siFallanLasNotasNoHayNotaYAvisa() {
        fallaLaTabla("calificacion_preguntas");

        assertTrue(repositorio.calificaciones(List.of(11L)).isEmpty());
        hayUnAviso("notas");
    }

    @Test
    void siFallanLasImagenesNoHayMiniaturaYAvisa() {
        fallaLaTabla("fragmento_imagen");

        assertTrue(repositorio.primerasImagenes(List.of(4L)).isEmpty());
        hayUnAviso("imágenes");
    }

    @Test
    void sinTareasNoConsultaNiAvisa() {
        assertTrue(repositorio.preguntasPorFragmento(List.of()).isEmpty());
        assertTrue(repositorio.calificaciones(List.of()).isEmpty());

        verify(jdbc, never()).sql(anyString());
        assertTrue(avisos.list.isEmpty());
    }
}
