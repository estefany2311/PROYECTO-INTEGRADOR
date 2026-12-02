package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.dto.FragmentoRequest;
import com.proyecto.usuario.docente.dto.FragmentoResponse;
import com.proyecto.usuario.docente.almacen.ImagenesDeLibro;
import com.proyecto.usuario.docente.dto.ImagenRequest;
import com.proyecto.usuario.docente.dto.ImagenResponse;
import com.proyecto.usuario.docente.model.FragmentoImagen;
import com.proyecto.usuario.docente.repository.FragmentoImagenRepository;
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

    private static final List<String> TIPOS_RETO = List.of("lectura", "escritura", "oralidad");

    private final FragmentoDocenteRepository fragmentoRepository;
    private final LibroRepository libroRepository;
    private final AsignacionRepository asignacionRepository;
    private final FragmentoPreguntaRepository preguntaRepository;

    private final FragmentoImagenRepository imagenRepository;
    private final BibliotecaService biblioteca;

    public FragmentoService(FragmentoDocenteRepository fragmentoRepository,
                            LibroRepository libroRepository,
                            AsignacionRepository asignacionRepository,
                            FragmentoPreguntaRepository preguntaRepository,
                            FragmentoImagenRepository imagenRepository,
                            BibliotecaService biblioteca) {
        this.imagenRepository = imagenRepository;
        this.biblioteca = biblioteca;
        this.preguntaRepository = preguntaRepository;
        this.asignacionRepository = asignacionRepository;
        this.fragmentoRepository = fragmentoRepository;
        this.libroRepository = libroRepository;
    }

    @Transactional
    public FragmentoResponse guardar(Long docenteId, FragmentoRequest req) {
        BibliotecaService.validarRango(req.paginaDesde(), req.paginaHasta());
        validarTipoReto(req.tipoReto());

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

        // los recortes salen del libro, antes de guardar nada: si uno falla, no queda a medias
        List<ImagenesDeLibro.Imagen> recortes = req.imagenes().stream()
                .map(i -> biblioteca.recorte(libro.id(), i.pagina(),
                        i.x(), i.y(), i.ancho(), i.alto()))
                .toList();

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
        List<ImagenResponse> imagenes = new ArrayList<>();
        for (int i = 0; i < recortes.size(); i++) {
            ImagenRequest pedida = req.imagenes().get(i);
            ImagenesDeLibro.Imagen recorte = recortes.get(i);
            FragmentoImagen imagen = imagenRepository.save(new FragmentoImagen(guardado.getId(),
                    (short) (i + 1), pedida.pagina(), pedida.tamano(),
                    recorte.ancho(), recorte.alto(), recorte.jpeg()));
            imagenes.add(new ImagenResponse(imagen.getId(), imagen.getOrden(), imagen.getPagina(),
                    imagen.getTamano(), imagen.getAncho(), imagen.getAlto()));
        }
        return respuesta(guardado, preguntas, imagenes);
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
        // de las imágenes solo los datos: el archivo se pide aparte
        Map<Long, List<ImagenResponse>> imagenes = fragmentos.isEmpty() ? Map.of()
                : imagenRepository
                        .findByFragmentoIdInOrderByOrdenAsc(
                                fragmentos.stream().map(FragmentoDocente::getId).toList())
                        .stream()
                        .collect(Collectors.groupingBy(FragmentoImagenRepository.Resumen::getFragmentoId,
                                Collectors.mapping(ImagenesFragmentoService::datos,
                                        Collectors.toList())));
        return fragmentos.stream()
                .map(f -> respuesta(f, preguntas.getOrDefault(f.getId(), List.of()),
                        imagenes.getOrDefault(f.getId(), List.of())))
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

    // no hay máximo de palabras: el portal solo recomienda según el grado
    static void validarTipoReto(String tipoReto) {
        if (!TIPOS_RETO.contains(tipoReto)) {
            throw new ReglaNegocioException(
                    "El tipo de reto debe ser lectura, escritura u oralidad", HttpStatus.BAD_REQUEST);
        }
    }

    private static FragmentoResponse respuesta(FragmentoDocente f, List<FragmentoPregunta> preguntas,
                                               List<ImagenResponse> imagenes) {
        return new FragmentoResponse(f.getId(), f.getLibroId(), f.getLibroTitulo(),
                f.getPaginaDesde(), f.getPaginaHasta(), f.getTitulo(), f.getTexto(),
                f.getTipoReto(), f.getGrado() == null ? null : f.getGrado().intValue(),
                f.getCreadoEn(),
                preguntas.stream()
                        .map(p -> new PreguntaResponse(p.getId(), p.getOrden(), p.getEnunciado(),
                                p.getTipoRespuesta()))
                        .toList(),
                imagenes);
    }
}
