package com.proyecto.usuario.estudiante.repository;

import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// Lee lecturas (módulo Admin), fragmentos (fragmento_docente, módulo docente), asignaciones
// y lectura_base (propia, V11); no escribe en ellas
@Repository
public class LecturaRepository {

    private static final RowMapper<Lectura> LECTURA = (rs, n) -> new Lectura(
            rs.getLong("id"), rs.getString("titulo"), rs.getString("texto"),
            rs.getString("tipo_reto"), rs.getInt("grado"), rs.getString("dificultad"));

    private static final RowMapper<TextoParaLeer> ASIGNADA = (rs, n) -> new TextoParaLeer(
            rs.getString("origen"), LECTURA.mapRow(rs, n), rs.getObject("asignacion_id", Long.class),
            rs.getObject("fecha_limite", LocalDate.class));

    private final JdbcClient jdbc;

    // Se pone en true cuando el módulo docente ya creó fragmento_docente y asignacion.fragmento_id
    private volatile boolean hayFragmentos;

    public LecturaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // La tarea más reciente del docente para este tipo de reto (lectura o fragmento) que el alumno
    // todavía no entregó y cuyo plazo no venció; entregada = ya hay una evidencia_lectura con ese asignacion_id.
    // hoy es la fecha de Perú; sin fecha límite la tarea no vence
    public Optional<TextoParaLeer> tareaPendiente(long estudianteId, String tipoReto, LocalDate hoy) {
        String lecturas = """
                SELECT 'lectura' AS origen, l.id, l.titulo, l.texto, l.tipo_reto, l.grado, l.dificultad,
                       a.id AS asignacion_id, a.fecha_asignacion, a.fecha_limite
                FROM asignacion a
                JOIN lecturas l ON l.id = a.lectura_id
                WHERE a.estudiante_id = :e AND l.activo AND l.tipo_reto = :tipo
                """;
        String fragmentos = """
                UNION ALL
                SELECT 'fragmento' AS origen, f.id, f.titulo, f.texto, f.tipo_reto, f.grado, NULL AS dificultad,
                       a.id AS asignacion_id, a.fecha_asignacion, a.fecha_limite
                FROM asignacion a
                JOIN fragmento_docente f ON f.id = a.fragmento_id
                WHERE a.estudiante_id = :e AND f.activo AND f.tipo_reto = :tipo
                """;
        String sql = "SELECT * FROM (" + lecturas + (hayFragmentos() ? fragmentos : "") + ") x "
                + "WHERE NOT EXISTS (SELECT 1 FROM evidencia_lectura el WHERE el.asignacion_id = x.asignacion_id) "
                + "AND (x.fecha_limite IS NULL OR x.fecha_limite >= :hoy) "
                + "ORDER BY x.fecha_asignacion DESC, x.asignacion_id DESC LIMIT 1";
        return jdbc.sql(sql)
                .param("e", estudianteId)
                .param("tipo", tipoReto)
                .param("hoy", hoy)
                .query(ASIGNADA)
                .optional();
    }

    // Una tarea concreta del alumno (abierta desde la pestaña Tareas), con su texto activo y su plazo
    public Optional<TextoParaLeer> tareaPorId(long estudianteId, long asignacionId) {
        String lecturas = """
                SELECT 'lectura' AS origen, l.id, l.titulo, l.texto, l.tipo_reto, l.grado, l.dificultad,
                       a.id AS asignacion_id, a.fecha_limite
                FROM asignacion a
                JOIN lecturas l ON l.id = a.lectura_id
                WHERE a.id = :a AND a.estudiante_id = :e AND l.activo
                """;
        String fragmentos = """
                UNION ALL
                SELECT 'fragmento' AS origen, f.id, f.titulo, f.texto, f.tipo_reto, f.grado, NULL AS dificultad,
                       a.id AS asignacion_id, a.fecha_limite
                FROM asignacion a
                JOIN fragmento_docente f ON f.id = a.fragmento_id
                WHERE a.id = :a AND a.estudiante_id = :e AND f.activo
                """;
        return jdbc.sql("SELECT * FROM (" + lecturas + (hayFragmentos() ? fragmentos : "") + ") x LIMIT 1")
                .param("a", asignacionId)
                .param("e", estudianteId)
                .query(ASIGNADA)
                .optional();
    }

    // Entregada: ya hay una lectura grabada con esa tarea, o el docente la tiene como entregada
    public boolean tareaEntregada(long asignacionId) {
        return Boolean.TRUE.equals(jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM evidencia_lectura WHERE asignacion_id = :a)
                            OR EXISTS (SELECT 1 FROM asignacion WHERE id = :a AND estado = 'entregada')
                        """)
                .param("a", asignacionId)
                .query(Boolean.class)
                .single());
    }

    // Catálogo del alumno: lecturas activas de su grado y tipo, generales o del docente de su aula,
    // de la más fácil a la más difícil. El nivel k del tipo usa la lectura k
    public List<Lectura> catalogo(long estudianteId, String tipoReto) {
        return jdbc.sql("""
                        SELECT l.id, l.titulo, l.texto, l.tipo_reto, l.grado, l.dificultad
                        FROM estudiante e
                        JOIN aula a ON a.id = e.aula_id
                        JOIN lecturas l ON l.grado = e.grado_id
                        WHERE e.id = :e AND l.activo AND l.tipo_reto = :tipo
                          AND (l.docente_id IS NULL OR l.docente_id = a.docente_id)
                        ORDER BY CASE l.dificultad WHEN 'basica' THEN 1 WHEN 'intermedia' THEN 2 ELSE 3 END, l.id
                        """)
                .param("e", estudianteId)
                .param("tipo", tipoReto)
                .query(LECTURA)
                .list();
    }

    // Lecturas base propias del módulo (V11) para el grado del alumno, por orden
    public List<Lectura> base(long estudianteId, String tipoReto) {
        return jdbc.sql(SELECT_BASE + """
                        JOIN estudiante e ON e.grado_id = b.grado
                        WHERE e.id = :e AND b.activo AND b.tipo_reto = :tipo
                        ORDER BY b.orden, b.id
                        """)
                .param("e", estudianteId)
                .param("tipo", tipoReto)
                .query(LECTURA)
                .list();
    }

    // T-413: la lectura del catálogo que el alumno tenía en pantalla cuando grabó.
    // Solo si es general o del docente de su aula, para que nadie grabe una lectura de otra aula
    public Optional<Lectura> porId(long estudianteId, long lecturaId) {
        return jdbc.sql("""
                        SELECT l.id, l.titulo, l.texto, l.tipo_reto, l.grado, l.dificultad
                        FROM lecturas l
                        JOIN estudiante e ON e.id = :e
                        JOIN aula a ON a.id = e.aula_id
                        WHERE l.id = :id AND (l.docente_id IS NULL OR l.docente_id = a.docente_id)
                        """)
                .param("e", estudianteId)
                .param("id", lecturaId)
                .query(LECTURA)
                .optional();
    }

    // La lectura base que el alumno tenía en pantalla cuando grabó
    public Optional<Lectura> basePorId(long lecturaBaseId) {
        return jdbc.sql(SELECT_BASE + "WHERE b.id = :id")
                .param("id", lecturaBaseId)
                .query(LECTURA)
                .optional();
    }

    // La dificultad de la base sale de su orden, para que la app la muestre igual que en el catálogo
    private static final String SELECT_BASE = """
            SELECT b.id, b.titulo, b.texto, b.tipo_reto, b.grado,
                   CASE b.orden WHEN 1 THEN 'basica' WHEN 2 THEN 'intermedia' ELSE 'avanzada' END AS dificultad
            FROM lectura_base b
            """;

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
        if (TextoParaLeer.BASE.equals(origen)) return Optional.empty();   // la base nunca es tarea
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
