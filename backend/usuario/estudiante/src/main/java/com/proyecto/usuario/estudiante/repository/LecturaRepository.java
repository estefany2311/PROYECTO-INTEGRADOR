package com.proyecto.usuario.estudiante.repository;

import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// Lee lecturas (módulo Admin), fragmentos (fragmento_docente, módulo docente) y asignaciones; no escribe en ellas
@Repository
public class LecturaRepository {

    private static final RowMapper<Lectura> LECTURA = (rs, n) -> new Lectura(
            rs.getLong("id"), rs.getString("titulo"), rs.getString("texto"),
            rs.getString("tipo_reto"), rs.getInt("grado"), rs.getString("dificultad"));

    private static final RowMapper<TextoParaLeer> ASIGNADA = (rs, n) -> new TextoParaLeer(
            rs.getString("origen"), LECTURA.mapRow(rs, n), rs.getObject("asignacion_id", Long.class));

    private final JdbcClient jdbc;

    // Se pone en true cuando el módulo docente ya creó fragmento_docente y asignacion.fragmento_id
    private volatile boolean hayFragmentos;

    public LecturaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // Lo último que el docente le asignó al alumno para este tipo de reto: lectura o fragmento, el más reciente
    public Optional<TextoParaLeer> asignada(long estudianteId, String tipoReto) {
        String lecturas = """
                SELECT 'lectura' AS origen, l.id, l.titulo, l.texto, l.tipo_reto, l.grado, l.dificultad,
                       a.id AS asignacion_id, a.fecha_asignacion
                FROM asignacion a
                JOIN lecturas l ON l.id = a.lectura_id
                WHERE a.estudiante_id = :e AND l.activo AND l.tipo_reto = :tipo
                """;
        String fragmentos = """
                UNION ALL
                SELECT 'fragmento' AS origen, f.id, f.titulo, f.texto, f.tipo_reto, f.grado, NULL AS dificultad,
                       a.id AS asignacion_id, a.fecha_asignacion
                FROM asignacion a
                JOIN fragmento_docente f ON f.id = a.fragmento_id
                WHERE a.estudiante_id = :e AND f.activo AND f.tipo_reto = :tipo
                """;
        String sql = "SELECT * FROM (" + lecturas + (hayFragmentos() ? fragmentos : "") + ") x "
                + "ORDER BY x.fecha_asignacion DESC, x.asignacion_id DESC LIMIT 1";
        return jdbc.sql(sql)
                .param("e", estudianteId)
                .param("tipo", tipoReto)
                .query(ASIGNADA)
                .optional();
    }

    // Si no hay asignación: una lectura activa del grado del alumno, empezando por las más fáciles
    public Optional<Lectura> delCatalogo(long estudianteId, String tipoReto) {
        return jdbc.sql("""
                        SELECT l.id, l.titulo, l.texto, l.tipo_reto, l.grado, l.dificultad
                        FROM estudiante e
                        JOIN lecturas l ON l.grado = e.grado_id
                        WHERE e.id = :e AND l.activo AND l.tipo_reto = :tipo
                        ORDER BY CASE l.dificultad WHEN 'basica' THEN 1 WHEN 'intermedia' THEN 2 ELSE 3 END, l.id
                        LIMIT 1
                        """)
                .param("e", estudianteId)
                .param("tipo", tipoReto)
                .query(LECTURA)
                .optional();
    }

    // T-413: la lectura que el alumno tenía en pantalla cuando grabó
    public Optional<Lectura> porId(long lecturaId) {
        return jdbc.sql("SELECT id, titulo, texto, tipo_reto, grado, dificultad FROM lecturas WHERE id = :id")
                .param("id", lecturaId)
                .query(LECTURA)
                .optional();
    }

    // El fragmento que el alumno tenía en pantalla cuando grabó
    public Optional<Lectura> fragmentoPorId(long fragmentoId) {
        if (!hayFragmentos()) return Optional.empty();
        return jdbc.sql("""
                        SELECT id, titulo, texto, tipo_reto, grado, NULL AS dificultad
                        FROM fragmento_docente WHERE id = :id
                        """)
                .param("id", fragmentoId)
                .query(LECTURA)
                .optional();
    }

    // La tarea más reciente del alumno con ese texto, para devolverle al docente su asignacionId
    public Optional<Long> asignacionDe(long estudianteId, String origen, long textoId) {
        boolean fragmento = TextoParaLeer.FRAGMENTO.equals(origen);
        if (fragmento && !hayFragmentos()) return Optional.empty();
        String columna = fragmento ? "fragmento_id" : "lectura_id";
        return jdbc.sql("SELECT a.id FROM asignacion a WHERE a.estudiante_id = :e AND a." + columna + " = :id "
                        + "ORDER BY a.fecha_asignacion DESC, a.id DESC LIMIT 1")
                .param("e", estudianteId)
                .param("id", textoId)
                .query(Long.class)
                .optional();
    }

    // Mientras el módulo docente no tenga los fragmentos, se sigue leyendo solo de lecturas (no se cae)
    boolean hayFragmentos() {
        if (hayFragmentos) return true;
        Boolean existe = jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM information_schema.columns
                                       WHERE table_schema = current_schema() AND table_name = 'asignacion'
                                         AND column_name = 'fragmento_id')
                           AND EXISTS (SELECT 1 FROM information_schema.columns
                                       WHERE table_schema = current_schema() AND table_name = 'fragmento_docente'
                                         AND column_name = 'activo')
                        """)
                .query(Boolean.class)
                .single();
        hayFragmentos = Boolean.TRUE.equals(existe);
        return hayFragmentos;
    }
}
