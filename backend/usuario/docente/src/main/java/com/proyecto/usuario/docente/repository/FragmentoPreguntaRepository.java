package com.proyecto.usuario.docente.repository;

import com.proyecto.usuario.docente.model.FragmentoPregunta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface FragmentoPreguntaRepository extends JpaRepository<FragmentoPregunta, Long> {

    List<FragmentoPregunta> findByFragmentoIdOrderByOrdenAsc(Long fragmentoId);

    List<FragmentoPregunta> findByFragmentoIdInOrderByOrdenAsc(Collection<Long> fragmentoIds);
}
