package com.proyecto.usuario.estudiante.repository;

import com.proyecto.usuario.estudiante.model.ReglaDesbloqueo;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

// reglas_desbloqueo la crea y la cambia el módulo Admin (Django, configuracion/0009): aquí solo se lee
@Repository
public class ReglaDesbloqueoRepository {

    private final JdbcClient jdbc;

    public ReglaDesbloqueoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // Fuera de la transacción de completar: si esta tabla falla, Postgres no aborta el guardado del progreso
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Optional<ReglaDesbloqueo> delNivel(int nivelId) {
        return jdbc.sql("SELECT estrellas_minimas, puntaje_minimo FROM reglas_desbloqueo WHERE nivel_id = :nivel")
                .param("nivel", nivelId)
                .query((rs, n) -> new ReglaDesbloqueo(rs.getInt("estrellas_minimas"), rs.getInt("puntaje_minimo")))
                .optional();
    }
}
