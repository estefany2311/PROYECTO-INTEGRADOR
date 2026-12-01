package com.proyecto.usuario.estudiante.repository;

import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.service.GeneradorPorCiclo.Candidato;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Unidades y lecciones de práctica (V14) con el progreso del alumno, y los datos para "Mis habilidades".
// Lee lectura_base y evidencia_lectura; solo escribe en leccion_progreso
@Repository
public class LeccionRepository {

    // Una lección con su unidad y el mejor resultado del alumno (estrellas null si nunca la hizo)
    public record Fila(long leccionId, long unidadId, int unidadOrden, String unidadTitulo, String tema,
                       int orden, String titulo, int cantidad, Integer estrellas, Integer aciertos,
                       int intentos, boolean completada) {}

    // Suma de las mejores estrellas y cuántas lecciones hay, por tema
    public record EstrellasTema(int estrellas, int lecciones) {}

    private final JdbcClient jdbc;

    public LeccionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // Todas las lecciones del grado, en el orden del camino (unidad y lección)
    public List<Fila> delGrado(long estudianteId, int grado) {
        return jdbc.sql("""
                        SELECT l.id AS leccion_id, u.id AS unidad_id, u.orden AS unidad_orden, u.titulo AS unidad_titulo,
                               l.tema, l.orden, l.titulo, l.cantidad_ejercicios,
                               p.estrellas, p.aciertos, COALESCE(p.intentos, 0) AS intentos,
                               p.completada_en IS NOT NULL AS completada
                        FROM unidad u
                        JOIN leccion l ON l.unidad_id = u.id
                        LEFT JOIN leccion_progreso p ON p.leccion_id = l.id AND p.estudiante_id = :e
                        WHERE u.grado = :g
                        ORDER BY u.orden, l.orden
                        """)
                .param("e", estudianteId)
                .param("g", grado)
                .query((rs, n) -> new Fila(rs.getLong("leccion_id"), rs.getLong("unidad_id"), rs.getInt("unidad_orden"),
                        rs.getString("unidad_titulo"), rs.getString("tema"), rs.getInt("orden"), rs.getString("titulo"),
                        rs.getInt("cantidad_ejercicios"), rs.getObject("estrellas", Integer.class),
                        rs.getObject("aciertos", Integer.class), rs.getInt("intentos"), rs.getBoolean("completada")))
                .list();
    }

    // Los textos de las lecturas base del grado: de ahí salen los ejercicios que se arman con un texto
    public List<String> textosBase(int grado) {
        return jdbc.sql("SELECT texto FROM lectura_base WHERE grado = :g AND activo ORDER BY tipo_reto, orden")
                .param("g", grado)
                .query(String.class)
                .list();
    }

    // Las preguntas de comprensión de las lecturas base del grado
    public List<Candidato> preguntasBase(int grado) {
        return jdbc.sql("""
                        SELECT e.id, e.tipo, e.enunciado, e.opciones, e.respuesta
                        FROM lectura_base_ejercicio e
                        JOIN lectura_base b ON b.id = e.lectura_base_id
                        WHERE b.grado = :g AND b.activo
                        ORDER BY e.id
                        """)
                .param("g", grado)
                .query((rs, n) -> new Candidato("base:" + rs.getLong("id"), new Ejercicio(0, Ejercicio.ANTES,
                        rs.getString("tipo"), rs.getString("enunciado"),
                        Arrays.asList(rs.getString("opciones").split("\\|")), rs.getString("respuesta"))))
                .list();
    }

    // Guarda el mejor resultado y suma un intento. completada_en queda con la primera vez que sacó 1 estrella o más
    public void guardarResultado(long estudianteId, long leccionId, int aciertos, int estrellas, LocalDateTime ahora) {
        jdbc.sql("""
                        INSERT INTO leccion_progreso (estudiante_id, leccion_id, aciertos, estrellas, intentos, completada_en, actualizado_en)
                        VALUES (:e, :l, :aciertos, :estrellas, 1, CASE WHEN :estrellas >= 1 THEN CAST(:ahora AS TIMESTAMP) END, :ahora)
                        ON CONFLICT (estudiante_id, leccion_id) DO UPDATE SET
                            aciertos = GREATEST(leccion_progreso.aciertos, EXCLUDED.aciertos),
                            estrellas = GREATEST(leccion_progreso.estrellas, EXCLUDED.estrellas),
                            intentos = leccion_progreso.intentos + 1,
                            completada_en = COALESCE(leccion_progreso.completada_en, EXCLUDED.completada_en),
                            actualizado_en = EXCLUDED.actualizado_en
                        """)
                .param("e", estudianteId)
                .param("l", leccionId)
                .param("aciertos", aciertos)
                .param("estrellas", estrellas)
                .param("ahora", ahora)
                .update();
    }

    public Map<String, EstrellasTema> estrellasPorTema(long estudianteId, int grado) {
        Map<String, EstrellasTema> porTema = new HashMap<>();
        jdbc.sql("""
                        SELECT l.tema, COALESCE(SUM(p.estrellas), 0) AS estrellas, COUNT(*) AS lecciones
                        FROM unidad u
                        JOIN leccion l ON l.unidad_id = u.id
                        LEFT JOIN leccion_progreso p ON p.leccion_id = l.id AND p.estudiante_id = :e
                        WHERE u.grado = :g
                        GROUP BY l.tema
                        """)
                .param("e", estudianteId)
                .param("g", grado)
                .query(rs -> {
                    porTema.put(rs.getString("tema"), new EstrellasTema(rs.getInt("estrellas"), rs.getInt("lecciones")));
                });
        return porTema;
    }

    // Precisión promedio de sus últimas 10 lecturas calificadas (null si todavía no tiene)
    public Optional<Integer> precisionLecturas(long estudianteId) {
        return Optional.ofNullable(jdbc.sql("""
                        SELECT ROUND(AVG(x.precision_pct)) FROM (
                            SELECT el.precision_pct FROM evidencia_lectura el
                            JOIN evidencia e ON e.id = el.evidencia_id
                            WHERE e.estudiante_id = :e AND el.estado_ia = 'listo' AND el.precision_pct IS NOT NULL
                            ORDER BY el.evidencia_id DESC LIMIT 10) x
                        """)
                .param("e", estudianteId)
                .query(Integer.class)
                .single());
    }

    // Niveles de escritura completados y totales del mapa
    public int[] escritura(long estudianteId) {
        return jdbc.sql("""
                        SELECT COUNT(*) FILTER (WHERE p.estado = 'completado') AS hechos, COUNT(*) AS total
                        FROM nivel n
                        LEFT JOIN progreso p ON p.nivel_id = n.id AND p.estudiante_id = :e
                        WHERE n.activo AND n.tipo_reto = 'escritura'
                        """)
                .param("e", estudianteId)
                .query((rs, n) -> new int[]{rs.getInt("hechos"), rs.getInt("total")})
                .single();
    }
}
