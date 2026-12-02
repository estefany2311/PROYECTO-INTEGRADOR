package com.proyecto.usuario.docente.repository;

import com.proyecto.usuario.docente.model.RespuestaPregunta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RespuestaPreguntaRepository extends JpaRepository<RespuestaPregunta, Long> {

    List<RespuestaPregunta> findByAsignacionId(Long asignacionId);

    List<RespuestaPregunta> findByAsignacionIdIn(Collection<Long> asignacionIds);

    Optional<RespuestaPregunta> findByAsignacionIdAndPreguntaId(Long asignacionId, Long preguntaId);
}
