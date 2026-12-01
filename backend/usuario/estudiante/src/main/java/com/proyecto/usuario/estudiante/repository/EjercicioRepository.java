package com.proyecto.usuario.estudiante.repository;

import com.proyecto.usuario.estudiante.model.Ejercicio;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;

// Ejercicios guardados de las lecturas base (V12, tabla propia del módulo estudiante)
@Repository
public class EjercicioRepository {

    private final JdbcClient jdbc;

    public EjercicioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Ejercicio> deLecturaBase(long lecturaBaseId) {
        return jdbc.sql("""
                        SELECT orden, momento, tipo, enunciado, opciones, respuesta
                        FROM lectura_base_ejercicio
                        WHERE lectura_base_id = :id
                        ORDER BY momento, orden
                        """)
                .param("id", lecturaBaseId)
                .query((rs, n) -> new Ejercicio(rs.getInt("orden"), rs.getString("momento"), rs.getString("tipo"),
                        rs.getString("enunciado"), Arrays.asList(rs.getString("opciones").split("\\|")),
                        rs.getString("respuesta")))
                .list();
    }
}
