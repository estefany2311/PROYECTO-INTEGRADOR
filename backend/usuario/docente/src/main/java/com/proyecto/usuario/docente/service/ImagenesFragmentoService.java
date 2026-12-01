package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.dto.ImagenResponse;
import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.model.Asignacion;
import com.proyecto.usuario.docente.model.FragmentoImagen;
import com.proyecto.usuario.docente.repository.AsignacionRepository;
import com.proyecto.usuario.docente.repository.FragmentoDocenteRepository;
import com.proyecto.usuario.docente.repository.FragmentoImagenRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Biblioteca: entrega las imágenes ya guardadas. El docente ve las de sus
 * fragmentos y el alumno las de sus tareas.
 */
@Service
public class ImagenesFragmentoService {

    private final FragmentoDocenteRepository fragmentoRepository;
    private final FragmentoImagenRepository imagenRepository;
    private final AsignacionRepository asignacionRepository;

    public ImagenesFragmentoService(FragmentoDocenteRepository fragmentoRepository,
                                    FragmentoImagenRepository imagenRepository,
                                    AsignacionRepository asignacionRepository) {
        this.fragmentoRepository = fragmentoRepository;
        this.imagenRepository = imagenRepository;
        this.asignacionRepository = asignacionRepository;
    }

    @Transactional(readOnly = true)
    public byte[] delDocente(Long docenteId, Long fragmentoId, Long imagenId) {
        fragmentoRepository.findByIdAndDocenteId(fragmentoId, docenteId)
                .orElseThrow(() -> new ReglaNegocioException(
                        "El fragmento no existe", HttpStatus.NOT_FOUND));
        return archivo(fragmentoId, imagenId);
    }

    @Transactional(readOnly = true)
    public List<ImagenResponse> deLaTarea(Long estudianteId, Long asignacionId) {
        Long fragmentoId = fragmentoDeLaTarea(estudianteId, asignacionId);
        return imagenRepository.findByFragmentoIdInOrderByOrdenAsc(List.of(fragmentoId)).stream()
                .map(ImagenesFragmentoService::datos)
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] delAlumno(Long estudianteId, Long asignacionId, Long imagenId) {
        return archivo(fragmentoDeLaTarea(estudianteId, asignacionId), imagenId);
    }

    static ImagenResponse datos(FragmentoImagenRepository.Resumen i) {
        return new ImagenResponse(i.getId(), i.getOrden(), i.getPagina(), i.getTamano(),
                i.getAncho(), i.getAlto());
    }

    // una tarea que no es de un fragmento (una lectura del catálogo) no tiene imágenes
    private Long fragmentoDeLaTarea(Long estudianteId, Long asignacionId) {
        return asignacionRepository.findByIdAndEstudianteId(asignacionId, estudianteId)
                .map(Asignacion::getFragmentoId)
                .orElseThrow(() -> new ReglaNegocioException(
                        "La tarea no tiene imágenes", HttpStatus.NOT_FOUND));
    }

    private byte[] archivo(Long fragmentoId, Long imagenId) {
        return imagenRepository.findByIdAndFragmentoId(imagenId, fragmentoId)
                .map(FragmentoImagen::getDatos)
                .orElseThrow(() -> new ReglaNegocioException(
                        "La imagen no existe", HttpStatus.NOT_FOUND));
    }
}
