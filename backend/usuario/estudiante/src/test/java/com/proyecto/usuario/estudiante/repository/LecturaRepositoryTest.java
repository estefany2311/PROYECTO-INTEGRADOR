package com.proyecto.usuario.estudiante.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

// Filtro por docente: el catálogo y porId solo ven lecturas generales o del docente del aula del alumno
class LecturaRepositoryTest {

    private JdbcClient jdbc;
    private LecturaRepository repositorio;

    @BeforeEach
    void preparar() {
        jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
        repositorio = new LecturaRepository(jdbc);
    }

    private String sqlEnviado() {
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).sql(sql.capture());
        return sql.getValue().replaceAll("\\s+", " ");
    }

    @Test
    void elCatalogoFiltraPorElDocenteDelAula() {
        repositorio.catalogo(8L, "lectura");

        String sql = sqlEnviado();
        assertTrue(sql.contains("JOIN aula a ON a.id = e.aula_id"));
        assertTrue(sql.contains("(l.docente_id IS NULL OR l.docente_id = a.docente_id)"));
        assertTrue(sql.contains("ORDER BY CASE l.dificultad WHEN 'basica' THEN 1 WHEN 'intermedia' THEN 2 ELSE 3 END, l.id"));
    }

    @Test
    void porIdTambienFiltraPorElDocenteDelAula() {
        repositorio.porId(8L, 3L);

        String sql = sqlEnviado();
        assertTrue(sql.contains("JOIN aula a ON a.id = e.aula_id"));
        assertTrue(sql.contains("(l.docente_id IS NULL OR l.docente_id = a.docente_id)"));
    }

    @Test
    void laTareaPendienteDejaFueraLasEntregadasYLasVencidas() {
        repositorio.tareaPendiente(8L, "lectura", LocalDate.of(2026, 12, 1));

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc, atLeastOnce()).sql(sql.capture());
        String consulta = sql.getAllValues().get(sql.getAllValues().size() - 1).replaceAll("\\s+", " ");
        assertTrue(consulta.contains("NOT EXISTS (SELECT 1 FROM evidencia_lectura el WHERE el.asignacion_id = x.asignacion_id)"));
        assertTrue(consulta.contains("(x.fecha_limite IS NULL OR x.fecha_limite >= :hoy)"));
    }

    @Test
    void laBaseSaleDeLecturaBasePorGradoYOrden() {
        repositorio.base(8L, "oralidad");

        String sql = sqlEnviado();
        assertTrue(sql.contains("FROM lectura_base b"));
        assertTrue(sql.contains("ON e.grado_id = b.grado"));
        assertTrue(sql.contains("ORDER BY b.orden, b.id"));
    }
}
