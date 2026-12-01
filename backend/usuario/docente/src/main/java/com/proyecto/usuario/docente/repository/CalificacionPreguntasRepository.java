package com.proyecto.usuario.docente.repository;

import com.proyecto.usuario.docente.model.CalificacionPreguntas;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CalificacionPreguntasRepository extends JpaRepository<CalificacionPreguntas, Long> {

    Optional<CalificacionPreguntas> findByAsignacionId(Long asignacionId);

    List<CalificacionPreguntas> findByAsignacionIdIn(Collection<Long> asignacionIds);
}
