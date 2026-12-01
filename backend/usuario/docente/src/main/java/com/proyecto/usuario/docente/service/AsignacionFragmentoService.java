package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.dto.AsignacionFragmentoResponse;
import com.proyecto.usuario.docente.dto.AsignarFragmentoRequest;
import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.model.Asignacion;
import com.proyecto.usuario.docente.model.Aula;
import com.proyecto.usuario.docente.model.Estudiante;
import com.proyecto.usuario.docente.model.FragmentoDocente;
import com.proyecto.usuario.docente.model.Grupo;
import com.proyecto.usuario.docente.repository.AsignacionRepository;
import com.proyecto.usuario.docente.repository.AulaRepository;
import com.proyecto.usuario.docente.repository.EstudianteRepository;
import com.proyecto.usuario.docente.repository.FragmentoDocenteRepository;
import com.proyecto.usuario.docente.repository.GrupoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/**
 * Biblioteca: asigna un fragmento a un alumno, a un grupo o a un grado del aula.
 * Siempre se crea una tarea por alumno en {@code asignacion}, así que la fecha
 * límite, el seguimiento y la entrega funcionan igual que con las lecturas.
 *
 * <p>Reglas: el aula y el fragmento deben ser del docente; el fragmento debe
 * estar activo y, si es de lectura u oralidad, no pasar de
 * {@value FragmentoService#MAXIMO_PALABRAS} palabras. Solo se asigna a alumnos
 * activos, y quien ya lo tiene se omite.</p>
 */
@Service
public class AsignacionFragmentoService {

    private final AulaRepository aulaRepository;
    private final FragmentoDocenteRepository fragmentoRepository;
    private final EstudianteRepository estudianteRepository;
    private final GrupoRepository grupoRepository;
    private final AsignacionRepository asignacionRepository;

    public AsignacionFragmentoService(AulaRepository aulaRepository,
                                      FragmentoDocenteRepository fragmentoRepository,
                                      EstudianteRepository estudianteRepository,
                                      GrupoRepository grupoRepository,
                                      AsignacionRepository asignacionRepository) {
        this.aulaRepository = aulaRepository;
        this.fragmentoRepository = fragmentoRepository;
        this.estudianteRepository = estudianteRepository;
        this.grupoRepository = grupoRepository;
        this.asignacionRepository = asignacionRepository;
    }

    @Transactional
    public AsignacionFragmentoResponse asignar(Long docenteId, Long aulaId, Long fragmentoId,
                                               AsignarFragmentoRequest req) {
        buscarAulaDelDocente(docenteId, aulaId);
        FragmentoDocente fragmento = fragmentoRepository
                .findByIdAndDocenteId(fragmentoId, docenteId)
                .filter(FragmentoDocente::isActivo)
                .orElseThrow(() -> new ReglaNegocioException(
                        "El fragmento no existe", HttpStatus.NOT_FOUND));
        FragmentoService.validarAsignable(fragmento.getTipoReto(), fragmento.getTexto());

        List<Asignacion> nuevas = new ArrayList<>();
        int yaLoTenian = 0;
        for (Estudiante alumno : destinatarios(aulaId, req)) {
            if (asignacionRepository.existsByEstudianteIdAndFragmentoId(alumno.getId(), fragmentoId)) {
                yaLoTenian++;
            } else {
                nuevas.add(Asignacion.deFragmento(fragmentoId, alumno, req.fechaLimite()));
            }
        }

        if (!nuevas.isEmpty()) {
            try {
                // flush: si dos peticiones simultáneas chocan, el índice único decide
                asignacionRepository.saveAllAndFlush(nuevas);
            } catch (DataIntegrityViolationException e) {
                throw new ReglaNegocioException(
                        "Algún alumno ya tenía este fragmento", HttpStatus.CONFLICT);
            }
        }
        return new AsignacionFragmentoResponse(fragmentoId, nuevas.size(), yaLoTenian);
    }

    private List<Estudiante> destinatarios(Long aulaId, AsignarFragmentoRequest req) {
        long elegidos = Stream.of(req.estudianteId(), req.grupoId(), req.gradoId())
                .filter(valor -> valor != null)
                .count();
        if (elegidos != 1) {
            throw new ReglaNegocioException(
                    "Elige un alumno, un grupo o un grado", HttpStatus.BAD_REQUEST);
        }

        if (req.estudianteId() != null) {
            Estudiante alumno = estudianteRepository
                    .findByIdAndAulaId(req.estudianteId(), aulaId)
                    .orElseThrow(() -> new ReglaNegocioException(
                            "El alumno no existe en esta aula", HttpStatus.NOT_FOUND));
            return soloActivos(List.of(alumno), "El alumno está desactivado");
        }
        if (req.grupoId() != null) {
            Grupo grupo = grupoRepository.findByIdAndAulaId(req.grupoId(), aulaId)
                    .orElseThrow(() -> new ReglaNegocioException(
                            "El grupo no existe en esta aula", HttpStatus.NOT_FOUND));
            return soloActivos(grupo.getAlumnos(), "El grupo no tiene alumnos activos");
        }
        List<Estudiante> delGrado = estudianteRepository
                .findByAulaIdAndActivoTrueOrderByApellidosAscNombresAsc(aulaId).stream()
                .filter(e -> e.getGrado() != null && req.gradoId().equals(e.getGrado().getId()))
                .toList();
        return soloActivos(delGrado, "No hay alumnos activos de ese grado en el aula");
    }

    private static List<Estudiante> soloActivos(Collection<Estudiante> alumnos, String siNoHay) {
        List<Estudiante> activos = alumnos.stream().filter(Estudiante::isActivo).toList();
        if (activos.isEmpty()) {
            throw new ReglaNegocioException(siNoHay, HttpStatus.BAD_REQUEST);
        }
        return activos;
    }

    private Aula buscarAulaDelDocente(Long docenteId, Long aulaId) {
        Aula aula = aulaRepository.findById(aulaId)
                .orElseThrow(() -> new ReglaNegocioException(
                        "El aula no existe", HttpStatus.NOT_FOUND));
        if (!aula.getDocenteId().equals(docenteId)) {
            throw new ReglaNegocioException(
                    "El aula no pertenece al docente", HttpStatus.FORBIDDEN);
        }
        return aula;
    }
}
