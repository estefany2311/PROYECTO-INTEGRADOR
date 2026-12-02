package com.proyecto.usuario.estudiante.repository;

import com.proyecto.usuario.estudiante.model.Consigna;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

// Retos de escritura por ciclo (reto_escritura, V16, tabla propia) y cuántos textos ya envió el alumno
@Repository
public class RetoEscrituraRepository {

    private final JdbcClient jdbc;

    public RetoEscrituraRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // Los retos activos del ciclo, siempre en el mismo orden (el intento elige uno)
    public List<Consigna> deCiclo(int ciclo, int nivelId) {
        return jdbc.sql("""
                        SELECT consigna, pista, ilustracion, palabras_minimas FROM reto_escritura
                        WHERE ciclo = :ciclo AND activo ORDER BY id
                        """)
                .param("ciclo", ciclo)
                .query((rs, n) -> new Consigna(nivelId, rs.getString("consigna"), rs.getString("pista"),
                        rs.getString("ilustracion"), rs.getInt("palabras_minimas")))
                .list();
    }

    // Textos que envió en ese nivel (tabla evidencia de Noemí, solo lectura): es el número de intento
    public int textosEnviados(long estudianteId, int nivelId) {
        return jdbc.sql("""
                        SELECT count(*) FROM evidencia
                        WHERE estudiante_id = :e AND nivel_id = :n AND tipo = 'texto'
                        """)
                .param("e", estudianteId)
                .param("n", nivelId)
                .query(Integer.class)
                .single();
    }
}
