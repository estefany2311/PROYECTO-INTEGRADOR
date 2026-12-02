package com.proyecto.usuario.estudiante.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

// Premios del alumno (V15, tabla propia) y lo que hizo hoy (lee evidencia, evidencia_lectura,
// leccion_progreso y, del módulo docente, respuesta_pregunta)
@Repository
public class PremioRepository {

    private static final Logger log = LoggerFactory.getLogger(PremioRepository.class);

    public record Premio(String tipo, String clave, int hojas, LocalDateTime creadoEn) {}

    // Lo que hizo el alumno en un día, para los desafíos
    public record Actividad(int lecturas, int estrellas, int textos, int lecciones, int preguntas) {}

    private final JdbcClient jdbc;

    public PremioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Premio> premios(long estudianteId) {
        return jdbc.sql("SELECT tipo, clave, hojas, creado_en FROM premio_estudiante WHERE estudiante_id = :e ORDER BY id")
                .param("e", estudianteId)
                .query((rs, n) -> new Premio(rs.getString("tipo"), rs.getString("clave"), rs.getInt("hojas"),
                        rs.getObject("creado_en", LocalDateTime.class)))
                .list();
    }

    // Entrega el premio solo si no lo tenía (la clave es única por alumno). true si es nuevo
    public boolean otorgar(long estudianteId, String tipo, String clave, int hojas, LocalDateTime ahora) {
        return jdbc.sql("""
                        INSERT INTO premio_estudiante (estudiante_id, tipo, clave, hojas, creado_en)
                        VALUES (:e, :tipo, :clave, :hojas, :ahora)
                        ON CONFLICT (estudiante_id, clave) DO NOTHING
                        """)
                .param("e", estudianteId)
                .param("tipo", tipo)
                .param("clave", clave)
                .param("hojas", hojas)
                .param("ahora", ahora)
                .update() > 0;
    }

    public Actividad actividad(long estudianteId, LocalDateTime desde, LocalDateTime hasta) {
        Actividad base = jdbc.sql("""
                        SELECT
                          (SELECT count(*) FROM evidencia e WHERE e.estudiante_id = :e AND e.tipo = 'audio'
                             AND e.creado_en >= :desde AND e.creado_en < :hasta) AS lecturas,
                          (SELECT COALESCE(SUM(el.estrellas), 0) FROM evidencia_lectura el JOIN evidencia e ON e.id = el.evidencia_id
                             WHERE e.estudiante_id = :e AND e.creado_en >= :desde AND e.creado_en < :hasta) AS estrellas,
                          (SELECT count(*) FROM evidencia e WHERE e.estudiante_id = :e AND e.tipo = 'texto'
                             AND e.creado_en >= :desde AND e.creado_en < :hasta) AS textos,
                          (SELECT count(*) FROM leccion_progreso p WHERE p.estudiante_id = :e AND p.estrellas >= 1
                             AND p.actualizado_en >= :desde AND p.actualizado_en < :hasta) AS lecciones
                        """)
                .param("e", estudianteId)
                .param("desde", desde)
                .param("hasta", hasta)
                .query((rs, n) -> new Actividad(rs.getInt("lecturas"), rs.getInt("estrellas"), rs.getInt("textos"),
                        rs.getInt("lecciones"), 0))
                .single();
        return new Actividad(base.lecturas(), base.estrellas(), base.textos(), base.lecciones(),
                preguntasRespondidas(estudianteId, desde, hasta));
    }

    // Tabla del módulo docente: si no se puede leer, cero con aviso en el log
    private int preguntasRespondidas(long estudianteId, LocalDateTime desde, LocalDateTime hasta) {
        try {
            return jdbc.sql("""
                            SELECT count(DISTINCT rp.asignacion_id) FROM respuesta_pregunta rp
                            JOIN asignacion a ON a.id = rp.asignacion_id
                            WHERE a.estudiante_id = :e AND rp.enviada_en >= :desde AND rp.enviada_en < :hasta
                            """)
                    .param("e", estudianteId)
                    .param("desde", desde)
                    .param("hasta", hasta)
                    .query(Integer.class)
                    .single();
        } catch (RuntimeException e) {
            log.warn("No se pudieron leer las respuestas de las tareas; se cuentan en cero: {}", e.getMessage());
            return 0;
        }
    }

    // Fecha de una clave "tipo:AAAA-MM-DD"
    public static Optional<LocalDate> fechaDe(String clave) {
        int i = clave.lastIndexOf(':');
        if (i < 0) return Optional.empty();
        try {
            return Optional.of(LocalDate.parse(clave.substring(i + 1)));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }
}
