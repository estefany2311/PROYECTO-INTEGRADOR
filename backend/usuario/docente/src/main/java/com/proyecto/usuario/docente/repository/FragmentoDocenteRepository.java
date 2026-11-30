package com.proyecto.usuario.docente.repository;

import com.proyecto.usuario.docente.model.FragmentoDocente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Biblioteca: los fragmentos siempre se buscan junto con su docente. */
public interface FragmentoDocenteRepository extends JpaRepository<FragmentoDocente, Long> {

    List<FragmentoDocente> findByDocenteIdAndActivoTrueOrderByCreadoEnDescIdDesc(Long docenteId);

    Optional<FragmentoDocente> findByIdAndDocenteId(Long id, Long docenteId);
}
