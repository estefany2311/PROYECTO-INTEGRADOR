package com.proyecto.usuario.estudiante.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// Tareas del alumno, solo lectura: asignacion, lecturas y fragmento_docente, y para los datos extra
// las tablas de preguntas, notas e imágenes del módulo docente (Noemí). No escribe en ninguna
@Repository
public class TareaRepository {

    private static final Logger log = LoggerFactory.getLogger(TareaRepository.class);

    // Una tarea tal como está en la base. textoId es el id en lecturas o en fragmento_docente
    public record Fila(long asignacionId, String origen, long textoId, String titulo, String tipoReto,
                       LocalDateTime fechaAsignacion, LocalDate fechaLimite, String estado,
                       boolean activo, boolean conEvidencia) {
        public boolean esFragmento() {
            return "fragmento".equals(origen);
        }
    }

    public record Calificacion(int nota, String comentario) {}

    public record Miniatura(long imagenId, Integer ancho, Integer alto) {}

    private final JdbcClient jdbc;
    private final LecturaRepository lecturas;

    public TareaRepository(JdbcClient jdbc, LecturaRepository lecturas) {
        this.jdbc = jdbc;
        this.lecturas = lecturas;
    }

    // Todas las tareas del alumno, las más recientes primero
    public List<Fila> delAlumno(long estudianteId) {
        boolean fragmentos = lecturas.hayFragmentos();
        String sql = fragmentos ? """
                SELECT a.id AS asignacion_id, a.fecha_asignacion, a.fecha_limite, a.estado,
                       CASE WHEN a.fragmento_id IS NOT NULL THEN 'fragmento' ELSE 'lectura' END AS origen,
                       COALESCE(a.fragmento_id, a.lectura_id) AS texto_id,
                       COALESCE(f.titulo, l.titulo) AS titulo,
                       COALESCE(f.tipo_reto, l.tipo_reto) AS tipo_reto,
                       COALESCE(f.activo, l.activo, false) AS activo,
                       EXISTS (SELECT 1 FROM evidencia_lectura el WHERE el.asignacion_id = a.id) AS con_evidencia
                FROM asignacion a
                LEFT JOIN lecturas l ON l.id = a.lectura_id
                LEFT JOIN fragmento_docente f ON f.id = a.fragmento_id
                WHERE a.estudiante_id = :e
                ORDER BY a.fecha_asignacion DESC, a.id DESC
                """ : """
                SELECT a.id AS asignacion_id, a.fecha_asignacion, a.fecha_limite, a.estado,
                       'lectura' AS origen, a.lectura_id AS texto_id, l.titulo, l.tipo_reto, l.activo,
                       EXISTS (SELECT 1 FROM evidencia_lectura el WHERE el.asignacion_id = a.id) AS con_evidencia
                FROM asignacion a
                JOIN lecturas l ON l.id = a.lectura_id
                WHERE a.estudiante_id = :e
                ORDER BY a.fecha_asignacion DESC, a.id DESC
                """;
        return jdbc.sql(sql)
                .param("e", estudianteId)
                .query((rs, n) -> new Fila(
                        rs.getLong("asignacion_id"), rs.getString("origen"), rs.getLong("texto_id"),
                        rs.getString("titulo"), rs.getString("tipo_reto"),
                        rs.getObject("fecha_asignacion", LocalDateTime.class),
                        rs.getObject("fecha_limite", LocalDate.class), rs.getString("estado"),
                        rs.getBoolean("activo"), rs.getBoolean("con_evidencia")))
                .list();
    }

    // Cuántas preguntas tiene cada fragmento
    public Map<Long, Integer> preguntasPorFragmento(Collection<Long> fragmentoIds) {
        return leerExtra("las preguntas de los fragmentos", fragmentoIds, () -> conteo("""
                SELECT fragmento_id AS id, count(*) AS n FROM fragmento_pregunta
                WHERE fragmento_id IN (:ids) GROUP BY fragmento_id
                """, fragmentoIds));
    }

    // Cuántas respondió el alumno en cada tarea
    public Map<Long, Integer> respondidasPorTarea(Collection<Long> asignacionIds) {
        return leerExtra("las respuestas de las tareas", asignacionIds, () -> conteo("""
                SELECT asignacion_id AS id, count(*) AS n FROM respuesta_pregunta
                WHERE asignacion_id IN (:ids) GROUP BY asignacion_id
                """, asignacionIds));
    }

    // Nota de 0 a 20 y comentario del docente, de las tareas ya calificadas
    public Map<Long, Calificacion> calificaciones(Collection<Long> asignacionIds) {
        return leerExtra("las notas de las tareas", asignacionIds, () -> {
            Map<Long, Calificacion> notas = new HashMap<>();
            jdbc.sql("SELECT asignacion_id, nota, comentario FROM calificacion_preguntas WHERE asignacion_id IN (:ids)")
                    .param("ids", asignacionIds)
                    .query(rs -> {
                        notas.put(rs.getLong("asignacion_id"), new Calificacion(rs.getInt("nota"), rs.getString("comentario")));
                    });
            return notas;
        });
    }

    // La primera imagen (por orden) de cada fragmento, para la miniatura
    public Map<Long, Miniatura> primerasImagenes(Collection<Long> fragmentoIds) {
        return leerExtra("las imágenes de los fragmentos", fragmentoIds, () -> {
            Map<Long, Miniatura> primeras = new HashMap<>();
            jdbc.sql("""
                            SELECT DISTINCT ON (fragmento_id) fragmento_id, id, ancho, alto
                            FROM fragmento_imagen WHERE fragmento_id IN (:ids)
                            ORDER BY fragmento_id, orden, id
                            """)
                    .param("ids", fragmentoIds)
                    .query(rs -> {
                        primeras.put(rs.getLong("fragmento_id"), new Miniatura(rs.getLong("id"),
                                rs.getObject("ancho", Integer.class), rs.getObject("alto", Integer.class)));
                    });
            return primeras;
        });
    }

    private Map<Long, Integer> conteo(String sql, Collection<Long> ids) {
        Map<Long, Integer> conteo = new HashMap<>();
        jdbc.sql(sql).param("ids", ids).query(rs -> {
            conteo.put(rs.getLong("id"), rs.getInt("n"));
        });
        return conteo;
    }

    // Las tablas de Noemí pueden no existir en otra base: se sigue con ceros, pero queda el aviso en el log
    private <T> Map<Long, T> leerExtra(String que, Collection<Long> ids, Supplier<Map<Long, T>> lectura) {
        if (ids == null || ids.isEmpty()) return Map.of();
        try {
            return lectura.get();
        } catch (RuntimeException e) {
            log.warn("No se pudieron leer {}; se muestran en cero: {}", que, e.getMessage());
            return Map.of();
        }
    }
}
