package com.proyecto.usuario.docente.repository;

import com.proyecto.usuario.docente.model.Evaluacion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * T-276: prueba la consulta REAL de promedios por competencia contra PostgreSQL.
 * Las notas salen de las evidencias revisadas (aprobadas o corregidas).
 * Inserta datos con ids negativos y la transaccion de @DataJpaTest hace rollback.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EvaluacionRepositoryTest {

    @Autowired EvaluacionRepository evaluacionRepository;
    @Autowired DataSource dataSource;

    private JdbcTemplate jdbc;

    @BeforeEach
    void insertarDatosDePrueba() {
        jdbc = new JdbcTemplate(dataSource);
        jdbc.update("""
                INSERT INTO aula (id, nombre, docente_id, codigo)
                VALUES (-2001, 'Aula de prueba T-276', 1, 'T276AA')
                """);
        jdbc.update("INSERT INTO aula_grado (aula_id, grado_id) VALUES (-2001, 1)");
        insertarEstudiante(-3001, "Ana", true);
        insertarEstudiante(-3002, "Beto", true);
        insertarEstudiante(-3003, "Inactivo", false);

        // lectura: 80 del docente y 90 corregida (la final gana sobre la de la IA)
        insertarEvidencia(-4001, -3001, "lectura", "aprobada", 80, 80, "2026-11-03 10:00");
        insertarEvidencia(-4002, -3001, "lectura", "corregida", 50, 90, "2026-11-02 10:00");
        // sin nota final se usa la de la IA
        insertarEvidencia(-4003, -3001, "escritura", "aprobada", 70, null, "2026-11-01 10:00");
        insertarEvidencia(-4004, -3002, "oralidad", "aprobada", 60, 60, "2026-11-01 10:00");
        // no cuentan: pendiente, rechazada, sin ninguna nota y alumno inactivo
        insertarEvidencia(-4005, -3001, "lectura", "pendiente", 10, null, null);
        insertarEvidencia(-4006, -3001, "lectura", "rechazada", 5, null, "2026-11-04 10:00");
        insertarEvidencia(-4007, -3002, "lectura", "aprobada", null, null, "2026-11-04 10:00");
        insertarEvidencia(-4008, -3003, "lectura", "aprobada", 100, 100, "2026-11-04 10:00");
    }

    private void insertarEstudiante(long id, String nombres, boolean activo) {
        jdbc.update("""
                INSERT INTO estudiante (id, nombres, apellidos, aula_id, grado_id, activo)
                VALUES (?, ?, 'Prueba', -2001, 1, ?)
                """, id, nombres, activo);
    }

    private void insertarEvidencia(long id, long estudianteId, String competencia, String estado,
                                   Integer puntajeIa, Integer calificacionFinal, String revisadoEn) {
        jdbc.update("""
                INSERT INTO evidencia (id, estudiante_id, nivel_id, tipo, texto, estado_revision,
                                       puntaje_ia, calificacion_final, revisado_en)
                VALUES (?, ?, (SELECT min(id) FROM nivel WHERE tipo_reto = ?), 'texto', 'prueba', ?,
                        ?, ?, CAST(? AS timestamp))
                """, id, estudianteId, competencia, estado, puntajeIa, calificacionFinal, revisadoEn);
    }

    @Test
    void promediaPorCompetenciaYSoloIncluyeAlumnosActivos() {
        List<PromedioCompetenciaProjection> promedios = evaluacionRepository.promediosPorAula(-2001L);

        assertEquals(3, promedios.size());

        // orden por estudiante_id ascendente: -3002 va antes que -3001
        assertEquals(-3002L, promedios.get(0).getEstudianteId());
        assertEquals("oralidad", promedios.get(0).getCompetencia());
        assertEquals(60.0, promedios.get(0).getPromedio(), 0.001);

        assertEquals(-3001L, promedios.get(1).getEstudianteId());
        assertEquals("escritura", promedios.get(1).getCompetencia());
        assertEquals(70.0, promedios.get(1).getPromedio(), 0.001);

        assertEquals(-3001L, promedios.get(2).getEstudianteId());
        assertEquals("lectura", promedios.get(2).getCompetencia());
        assertEquals(85.0, promedios.get(2).getPromedio(), 0.001);
    }

    @Test
    void devuelveElHistorialDelAlumnoDeLaEvaluacionMasRecienteALaMasAntigua() {
        List<Evaluacion> historial = evaluacionRepository
                .findByEstudianteIdOrderByEvaluadoEnDescIdDesc(-3001L);

        assertEquals(3, historial.size());
        assertEquals(-4001L, historial.get(0).getId());
        assertEquals("lectura", historial.get(0).getCompetencia());
        assertEquals(-4002L, historial.get(1).getId());
        assertEquals(-4003L, historial.get(2).getId());
        assertEquals("escritura", historial.get(2).getCompetencia());
    }
}
