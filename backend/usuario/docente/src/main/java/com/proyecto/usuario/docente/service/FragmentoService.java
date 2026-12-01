package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.dto.FragmentoRequest;
import com.proyecto.usuario.docente.dto.FragmentoResponse;
import com.proyecto.usuario.docente.dto.LibroResponse;
import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.dto.PreguntaRequest;
import com.proyecto.usuario.docente.dto.PreguntaResponse;
import com.proyecto.usuario.docente.model.FragmentoDocente;
import com.proyecto.usuario.docente.model.FragmentoPregunta;
import com.proyecto.usuario.docente.repository.FragmentoPreguntaRepository;
import com.proyecto.usuario.docente.repository.AsignacionRepository;
import com.proyecto.usuario.docente.repository.FragmentoDocenteRepository;
import com.proyecto.usuario.docente.repository.LibroRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Biblioteca: el catálogo propio de cada docente con fragmentos de los libros.
 * Un docente solo ve y borra los suyos.
 */
@Service
public class FragmentoService {

    // acordado con el módulo estudiante: el audio dura como máximo 2 minutos
    static final int MAXIMO_PALABRAS = 100;
    private static final String ESCRITURA = "escritura";
    private static final List<String> TIPOS_RETO = List.of("lectura", ESCRITURA, "oralidad");

    private final FragmentoDocenteRepository fragmentoRepository;
    private final LibroRepository libroRepository;
    private final AsignacionRepository asignacionRepository;
    private final FragmentoPreguntaRepository preguntaRepository;

    public FragmentoService(FragmentoDocenteRepository fragmentoRepository,
                            LibroRepository libroRepository,
                            AsignacionRepository asignacionRepository,
                            FragmentoPreguntaRepository preguntaRepository) {
        this.preguntaRepository = preguntaRepository;
        this.asignacionRepository = asignacionRepository;
        this.fragmentoRepository = fragmentoRepository;
        this.libroRepository = libroRepository;
    }

    @Transactional
    public FragmentoResponse guardar(Long docenteId, FragmentoRequest req) {
        BibliotecaService.validarRango(req.paginaDesde(), req.paginaHasta());
        validarAsignable(req.tipoReto(), req.texto());

        LibroResponse libro = libroRepository.listar(null).stream()
                .filter(l -> l.id().equals(req.libroId()))
                .findFirst()
                .orElseThrow(() -> new ReglaNegocioException(
                        "El libro no existe", HttpStatus.NOT_FOUND));
        if (libro.grado() == null) {
            // la app del alumno necesita el grado del fragmento
            throw new ReglaNegocioException(
                    "Este libro no indica su grado: pide al administrador que lo complete",
                    HttpStatus.BAD_REQUEST);
        }

        FragmentoDocente fragmento = new FragmentoDocente(docenteId, libro.id(), libro.titulo(),
                req.paginaDesde(), req.paginaHasta(), req.titulo().trim(), req.texto().trim(),
                req.tipoReto(), libro.grado().shortValue());

        FragmentoDocente guardado = fragmentoRepository.save(fragmento);

        List<FragmentoPregunta> preguntas = new ArrayList<>();
        for (PreguntaRequest pregunta : req.preguntas()) {
            preguntas.add(new FragmentoPregunta(guardado.getId(), (short) (preguntas.size() + 1),
                    pregunta.enunciado().trim(), pregunta.tipoRespuesta()));
        }
        if (!preguntas.isEmpty()) {
            preguntas = preguntaRepository.saveAll(preguntas);
        }
        return respuesta(guardado, preguntas);
    }

    @Transactional(readOnly = true)
    public List<FragmentoResponse> listar(Long docenteId) {
        List<FragmentoDocente> fragmentos = fragmentoRepository
                .findByDocenteIdAndActivoTrueOrderByCreadoEnDescIdDesc(docenteId);
        // una sola consulta para las preguntas de todos
        Map<Long, List<FragmentoPregunta>> preguntas = fragmentos.isEmpty() ? Map.of()
                : preguntaRepository
                        .findByFragmentoIdInOrderByOrdenAsc(
                                fragmentos.stream().map(FragmentoDocente::getId).toList())
                        .stream()
                        .collect(Collectors.groupingBy(FragmentoPregunta::getFragmentoId));
        return fragmentos.stream()
                .map(f -> respuesta(f, preguntas.getOrDefault(f.getId(), List.of())))
                .toList();
    }

    @Transactional
    public void eliminar(Long docenteId, Long fragmentoId) {
        FragmentoDocente fragmento = fragmentoRepository
                .findByIdAndDocenteId(fragmentoId, docenteId)
                .orElseThrow(() -> new ReglaNegocioException(
                        "El fragmento no existe", HttpStatus.NOT_FOUND));
        // si ya se asignó, se conserva para no perder las tareas ni lo que hizo el alumno
        if (asignacionRepository.existsByFragmentoId(fragmentoId)) {
            fragmento.desactivar();
        } else {
            fragmentoRepository.delete(fragmento);
        }
    }

    // tipos de reto válidos; el máximo de palabras es solo para los que se graban
    static void validarAsignable(String tipoReto, String texto) {
        if (!TIPOS_RETO.contains(tipoReto)) {
            throw new ReglaNegocioException(
                    "El tipo de reto debe ser lectura, escritura u oralidad", HttpStatus.BAD_REQUEST);
        }
        if (ESCRITURA.equals(tipoReto)) {
            return; // el alumno escribe: no hay grabación que limitar
        }
        int palabras = FormulaEscritura.contarPalabras(texto);
        if (palabras > MAXIMO_PALABRAS) {
            throw new ReglaNegocioException(
                    "El texto tiene " + palabras + " palabras: el máximo es " + MAXIMO_PALABRAS,
                    HttpStatus.BAD_REQUEST);
        }
    }

    private static FragmentoResponse respuesta(FragmentoDocente f, List<FragmentoPregunta> preguntas) {
        return new FragmentoResponse(f.getId(), f.getLibroId(), f.getLibroTitulo(),
                f.getPaginaDesde(), f.getPaginaHasta(), f.getTitulo(), f.getTexto(),
                f.getTipoReto(), f.getGrado() == null ? null : f.getGrado().intValue(),
                f.getCreadoEn(),
                preguntas.stream()
                        .map(p -> new PreguntaResponse(p.getId(), p.getOrden(), p.getEnunciado(),
                                p.getTipoRespuesta()))
                        .toList());
    }
}
