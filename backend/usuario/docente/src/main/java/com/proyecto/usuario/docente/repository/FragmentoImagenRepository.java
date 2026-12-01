package com.proyecto.usuario.docente.repository;

import com.proyecto.usuario.docente.model.FragmentoImagen;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Biblioteca: imágenes de los fragmentos. */
public interface FragmentoImagenRepository extends JpaRepository<FragmentoImagen, Long> {

    /** Datos de una imagen sin el archivo, para que las listas no pesen. */
    interface Resumen {
        Long getId();
        Long getFragmentoId();
        short getOrden();
        int getPagina();
        String getTamano();
        int getAncho();
        int getAlto();
    }

    List<Resumen> findByFragmentoIdInOrderByOrdenAsc(List<Long> fragmentoIds);

    Optional<FragmentoImagen> findByIdAndFragmentoId(Long id, Long fragmentoId);
}
