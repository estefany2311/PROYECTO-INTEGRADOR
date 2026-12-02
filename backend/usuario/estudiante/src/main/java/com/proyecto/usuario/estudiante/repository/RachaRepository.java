package com.proyecto.usuario.estudiante.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

// Lee la tabla evidencia del módulo docente (cada lectura o texto enviado es una fila); no escribe nada
@Repository
public class RachaRepository {

    // Más de un año de racha no hace falta contarlo
    static final int MAXIMO_DIAS = 400;

    private final JdbcClient jdbc;

    public RachaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // Días distintos en que el alumno envió algo, del más reciente al más antiguo
    public List<LocalDate> diasConEvidencia(long estudianteId) {
        return jdbc.sql("""
                        SELECT DISTINCT CAST(creado_en AS DATE) AS dia
                        FROM evidencia
                        WHERE estudiante_id = :e
                        ORDER BY dia DESC
                        LIMIT :maximo
                        """)
                .param("e", estudianteId)
                .param("maximo", MAXIMO_DIAS)
                .query((rs, n) -> rs.getObject("dia", LocalDate.class))
                .list();
    }
}
