package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.almacen.AlmacenRespuestas;
import com.proyecto.usuario.docente.dto.CalificarPreguntasRequest;
import com.proyecto.usuario.docente.dto.PreguntasTareaResponse;
import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.model.Asignacion;
import com.proyecto.usuario.docente.model.Aula;
import com.proyecto.usuario.docente.model.CalificacionPreguntas;
import com.proyecto.usuario.docente.model.FragmentoDocente;
import com.proyecto.usuario.docente.model.FragmentoPregunta;
import com.proyecto.usuario.docente.model.RespuestaPregunta;
import com.proyecto.usuario.docente.repository.AsignacionRepository;
import com.proyecto.usuario.docente.repository.AulaRepository;
import com.proyecto.usuario.docente.repository.CalificacionPreguntasRepository;
import com.proyecto.usuario.docente.repository.FragmentoDocenteRepository;
import com.proyecto.usuario.docente.repository.FragmentoPreguntaRepository;
import com.proyecto.usuario.docente.repository.RespuestaPreguntaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Biblioteca: las preguntas de una tarea, las respuestas del alumno y la nota
 * del docente (0 a 20, una para todas las preguntas).
 *
 * <p>El alumno responde y corrige mientras la tarea está abierta: hasta el final
 * del día de la fecha límite (hora de Perú) y mientras no esté calificada. Si no
 * tiene fecha límite, hasta que se califique.</p>
 */
@Service
public class PreguntasTareaService {

    private static final ZoneId PERU = ZoneId.of("America/Lima");
    private static final String TEXTO = "texto";
    private static final String AUDIO = "audio";

    private final AsignacionRepository asignacionRepository;
    private final AulaRepository aulaRepository;
    private final FragmentoDocenteRepository fragmentoRepository;
    private final FragmentoPreguntaRepository preguntaRepository;
    private final RespuestaPreguntaRepository respuestaRepository;
    private final CalificacionPreguntasRepository calificacionRepository;
    private final AlmacenRespuestas almacen;
    private final Clock reloj;

    @Autowired
    public PreguntasTareaService(AsignacionRepository asignacionRepository,
                                 AulaRepository aulaRepository,
                                 FragmentoDocenteRepository fragmentoRepository,
                                 FragmentoPreguntaRepository preguntaRepository,
                                 RespuestaPreguntaRepository respuestaRepository,
                                 CalificacionPreguntasRepository calificacionRepository,
                                 AlmacenRespuestas almacen) {
        this(asignacionRepository, aulaRepository, fragmentoRepository, preguntaRepository,
                respuestaRepository, calificacionRepository, almacen, Clock.system(PERU));
    }

    PreguntasTareaService(AsignacionRepository asignacionRepository,
                          AulaRepository aulaRepository,
                          FragmentoDocenteRepository fragmentoRepository,
                          FragmentoPreguntaRepository preguntaRepository,
                          RespuestaPreguntaRepository respuestaRepository,
                          CalificacionPreguntasRepository calificacionRepository,
                          AlmacenRespuestas almacen, Clock reloj) {
        this.asignacionRepository = asignacionRepository;
        this.aulaRepository = aulaRepository;
        this.fragmentoRepository = fragmentoRepository;
        this.preguntaRepository = preguntaRepository;
        this.respuestaRepository = respuestaRepository;
        this.calificacionRepository = calificacionRepository;
        this.almacen = almacen;
        this.reloj = reloj;
    }

    // ---- alumno ----

    @Transactional(readOnly = true)
    public PreguntasTareaResponse delAlumno(Long estudianteId, Long asignacionId) {
        return respuesta(tareaDelAlumno(estudianteId, asignacionId));
    }

    @Transactional
    public PreguntasTareaResponse responderTexto(Long estudianteId, Long asignacionId,
                                                 Long preguntaId, String texto) {
        Asignacion tarea = tareaDelAlumno(estudianteId, asignacionId);
        exigirAbierta(tarea);
        preguntaDe(tarea, preguntaId, TEXTO);
        RespuestaPregunta respuesta = respuestaDe(asignacionId, preguntaId);
        respuesta.responderTexto(texto.trim(), LocalDateTime.now(reloj));
        respuestaRepository.save(respuesta);
        return respuesta(tarea);
    }

    @Transactional
    public PreguntasTareaResponse responderAudio(Long estudianteId, Long asignacionId,
                                                 Long preguntaId, byte[] audio) {
        Asignacion tarea = tareaDelAlumno(estudianteId, asignacionId);
        exigirAbierta(tarea);
        preguntaDe(tarea, preguntaId, AUDIO);
        RespuestaPregunta respuesta = respuestaDe(asignacionId, preguntaId);
        String anterior = respuesta.getAudioRuta();
        respuesta.responderAudio(almacen.guardar(audio), LocalDateTime.now(reloj));
        respuestaRepository.save(respuesta);
        almacen.borrar(anterior);
        return respuesta(tarea);
    }

    @Transactional(readOnly = true)
    public Path audioDelAlumno(Long estudianteId, Long asignacionId, Long preguntaId) {
        return audio(tareaDelAlumno(estudianteId, asignacionId), preguntaId);
    }

    // ---- docente ----

    @Transactional(readOnly = true)
    public PreguntasTareaResponse delDocente(Long docenteId, Long aulaId, Long asignacionId) {
        return respuesta(tareaDelDocente(docenteId, aulaId, asignacionId));
    }

    @Transactional(readOnly = true)
    public Path audioDelDocente(Long docenteId, Long aulaId, Long asignacionId, Long preguntaId) {
        return audio(tareaDelDocente(docenteId, aulaId, asignacionId), preguntaId);
    }

    @Transactional
    public PreguntasTareaResponse calificar(Long docenteId, Long aulaId, Long asignacionId,
                                            CalificarPreguntasRequest req) {
        Asignacion tarea = tareaDelDocente(docenteId, aulaId, asignacionId);
        // calificar cierra la tarea: no se hace antes de que haya algo que revisar
        if (respuestaRepository.findByAsignacionId(asignacionId).isEmpty() && !vencida(tarea)
                && calificacionRepository.findByAsignacionId(asignacionId).isEmpty()) {
            throw new ReglaNegocioException(
                    "El alumno todavía no respondió y aún tiene tiempo", HttpStatus.CONFLICT);
        }
        CalificacionPreguntas calificacion = calificacionRepository.findByAsignacionId(asignacionId)
                .orElseGet(() -> new CalificacionPreguntas(asignacionId));
        String comentario = req.comentario() == null || req.comentario().isBlank()
                ? null : req.comentario().trim();
        calificacion.calificar(req.nota(), comentario, LocalDateTime.now(reloj));
        calificacionRepository.saveAndFlush(calificacion);
        return respuesta(tarea);
    }

    // ---- comunes ----

    private Asignacion tareaDelAlumno(Long estudianteId, Long asignacionId) {
        return conPreguntas(asignacionRepository
                .findByIdAndEstudianteId(asignacionId, estudianteId)
                .orElseThrow(PreguntasTareaService::sinTarea));
    }

    private Asignacion tareaDelDocente(Long docenteId, Long aulaId, Long asignacionId) {
        Aula aula = aulaRepository.findById(aulaId)
                .orElseThrow(() -> new ReglaNegocioException("El aula no existe", HttpStatus.NOT_FOUND));
        if (!aula.getDocenteId().equals(docenteId)) {
            throw new ReglaNegocioException("El aula no pertenece al docente", HttpStatus.FORBIDDEN);
        }
        return conPreguntas(asignacionRepository.findById(asignacionId)
                .filter(a -> aulaId.equals(a.getEstudiante().getAula().getId()))
                .orElseThrow(PreguntasTareaService::sinTarea));
    }

    private static Asignacion conPreguntas(Asignacion tarea) {
        if (tarea.getFragmentoId() == null) {
            throw new ReglaNegocioException("Esta tarea no tiene preguntas", HttpStatus.NOT_FOUND);
        }
        return tarea;
    }

    private static ReglaNegocioException sinTarea() {
        return new ReglaNegocioException("La tarea no existe", HttpStatus.NOT_FOUND);
    }

    private FragmentoPregunta preguntaDe(Asignacion tarea, Long preguntaId, String tipo) {
        FragmentoPregunta pregunta = preguntaRepository.findById(preguntaId)
                .filter(p -> p.getFragmentoId().equals(tarea.getFragmentoId()))
                .orElseThrow(() -> new ReglaNegocioException(
                        "La pregunta no es de esta tarea", HttpStatus.NOT_FOUND));
        if (!pregunta.getTipoRespuesta().equals(tipo)) {
            throw new ReglaNegocioException(AUDIO.equals(tipo)
                    ? "Esta pregunta se responde escribiendo"
                    : "Esta pregunta se responde con audio", HttpStatus.BAD_REQUEST);
        }
        return pregunta;
    }

    private RespuestaPregunta respuestaDe(Long asignacionId, Long preguntaId) {
        return respuestaRepository.findByAsignacionIdAndPreguntaId(asignacionId, preguntaId)
                .orElseGet(() -> new RespuestaPregunta(asignacionId, preguntaId));
    }

    private Path audio(Asignacion tarea, Long preguntaId) {
        preguntaDe(tarea, preguntaId, AUDIO);
        String nombre = respuestaRepository
                .findByAsignacionIdAndPreguntaId(tarea.getId(), preguntaId)
                .map(RespuestaPregunta::getAudioRuta)
                .orElseThrow(() -> new ReglaNegocioException(
                        "Todavía no hay audio en esta pregunta", HttpStatus.NOT_FOUND));
        return almacen.ruta(nombre);
    }

    private boolean vencida(Asignacion tarea) {
        LocalDate limite = tarea.getFechaLimite();
        return limite != null && LocalDate.now(reloj).isAfter(limite);
    }

    private String motivoCierre(Asignacion tarea, boolean calificada) {
        if (calificada) {
            return "El docente ya calificó las respuestas";
        }
        return vencida(tarea) ? "Se terminó el plazo de esta tarea" : "";
    }

    private void exigirAbierta(Asignacion tarea) {
        String motivo = motivoCierre(tarea,
                calificacionRepository.findByAsignacionId(tarea.getId()).isPresent());
        if (!motivo.isEmpty()) {
            throw new ReglaNegocioException(motivo, HttpStatus.CONFLICT);
        }
    }

    private PreguntasTareaResponse respuesta(Asignacion tarea) {
        FragmentoDocente fragmento = fragmentoRepository.findById(tarea.getFragmentoId())
                .orElseThrow(PreguntasTareaService::sinTarea);
        Map<Long, RespuestaPregunta> respuestas = respuestaRepository
                .findByAsignacionId(tarea.getId()).stream()
                .collect(Collectors.toMap(RespuestaPregunta::getPreguntaId, Function.identity()));
        CalificacionPreguntas calificacion =
                calificacionRepository.findByAsignacionId(tarea.getId()).orElse(null);
        String motivo = motivoCierre(tarea, calificacion != null);

        List<PreguntasTareaResponse.Item> items = preguntaRepository
                .findByFragmentoIdOrderByOrdenAsc(fragmento.getId()).stream()
                .map(p -> {
                    RespuestaPregunta r = respuestas.get(p.getId());
                    return new PreguntasTareaResponse.Item(p.getId(), p.getOrden(), p.getEnunciado(),
                            p.getTipoRespuesta(), r == null ? null : r.getTexto(),
                            r != null && r.getAudioRuta() != null,
                            r == null ? null : r.getEnviadaEn());
                })
                .toList();

        var alumno = tarea.getEstudiante();
        return new PreguntasTareaResponse(tarea.getId(), fragmento.getTitulo(),
                (alumno.getNombres() + " " + alumno.getApellidos()).trim(), tarea.getFechaLimite(),
                motivo.isEmpty(), motivo, items,
                calificacion == null ? null : (int) calificacion.getNota(),
                calificacion == null ? null : calificacion.getComentario());
    }
}
