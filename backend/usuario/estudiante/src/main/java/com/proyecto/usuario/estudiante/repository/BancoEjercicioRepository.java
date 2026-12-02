package com.proyecto.usuario.estudiante.repository;

import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.service.GeneradorPorCiclo.Candidato;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

// Banco de ejercicios por ciclo (V13) y lo que cada alumno ya vio (ejercicio_visto). Tablas propias
@Repository
public class BancoEjercicioRepository {

    private final JdbcClient jdbc;

    public BancoEjercicioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // Los ejercicios activos del ciclo, con su clave "banco:id"
    public List<Candidato> deCiclo(int ciclo) {
        return jdbc.sql("""
                        SELECT id, tipo, enunciado, opciones, respuesta FROM banco_ejercicio
                        WHERE ciclo = :ciclo AND activo ORDER BY id
                        """)
                .param("ciclo", ciclo)
                .query((rs, n) -> new Candidato("banco:" + rs.getLong("id"), new Ejercicio(0, Ejercicio.ANTES,
                        rs.getString("tipo"), rs.getString("enunciado"),
                        Arrays.asList(rs.getString("opciones").split("\\|")), rs.getString("respuesta"))))
                .list();
    }

    // Los del ciclo de ciertos temas (para las lecciones de práctica de una unidad)
    public List<Candidato> deTemas(int ciclo, Collection<String> temas) {
        if (temas.isEmpty()) return List.of();
        return jdbc.sql("""
                        SELECT id, tipo, enunciado, opciones, respuesta FROM banco_ejercicio
                        WHERE ciclo = :ciclo AND activo AND tema IN (:temas) ORDER BY id
                        """)
                .param("ciclo", ciclo)
                .param("temas", temas)
                .query((rs, n) -> new Candidato("banco:" + rs.getLong("id"), new Ejercicio(0, Ejercicio.ANTES,
                        rs.getString("tipo"), rs.getString("enunciado"),
                        Arrays.asList(rs.getString("opciones").split("\\|")), rs.getString("respuesta"))))
                .list();
    }

    public Optional<Integer> gradoDe(long estudianteId) {
        return jdbc.sql("SELECT grado_id FROM estudiante WHERE id = :e")
                .param("e", estudianteId)
                .query(Integer.class)
                .optional();
    }

    // Cuántas veces grabó el alumno en ese nivel: cambia la semilla en cada intento
    public int intentos(long estudianteId, int nivelId) {
        return jdbc.sql("SELECT count(*) FROM evidencia WHERE estudiante_id = :e AND nivel_id = :n")
                .param("e", estudianteId)
                .param("n", nivelId)
                .query(Integer.class)
                .single();
    }

    public Set<String> vistosDesde(long estudianteId, LocalDateTime desde) {
        return new HashSet<>(jdbc.sql("SELECT clave FROM ejercicio_visto WHERE estudiante_id = :e AND visto_en >= :desde")
                .param("e", estudianteId)
                .param("desde", desde)
                .query(String.class)
                .list());
    }

    public void registrarVistos(long estudianteId, Collection<String> claves, LocalDateTime ahora) {
        for (String clave : claves) {
            jdbc.sql("""
                            INSERT INTO ejercicio_visto (estudiante_id, clave, visto_en) VALUES (:e, :c, :ahora)
                            ON CONFLICT (estudiante_id, clave) DO UPDATE SET visto_en = EXCLUDED.visto_en
                            """)
                    .param("e", estudianteId)
                    .param("c", clave.length() > 200 ? clave.substring(0, 200) : clave)
                    .param("ahora", ahora)
                    .update();
        }
    }
}
