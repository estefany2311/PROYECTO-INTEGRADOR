package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.TareaResponse;
import com.proyecto.usuario.estudiante.exception.NivelNoEncontradoException;
import com.proyecto.usuario.estudiante.exception.TareaCerradaException;
import com.proyecto.usuario.estudiante.exception.TareaNoEncontradaException;
import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.LecturaRepository;
import com.proyecto.usuario.estudiante.repository.TareaRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Pestaña Tareas: todas las tareas del alumno y la lectura de una tarea pendiente, aunque no sea
// el nivel que toca en el mapa. Solo lee las tablas del docente
@Service
public class TareaService {

    private static final ZoneId PERU = ZoneId.of("America/Lima");

    private final TareaRepository tareas;
    private final LecturaRepository lecturas;
    private final NivelService niveles;
    private final Clock reloj;

    public TareaService(TareaRepository tareas, LecturaRepository lecturas, NivelService niveles, Clock reloj) {
        this.tareas = tareas;
        this.lecturas = lecturas;
        this.niveles = niveles;
        this.reloj = reloj;
    }

    public List<TareaResponse> delAlumno(long estudianteId) {
        List<TareaRepository.Fila> filas = tareas.delAlumno(estudianteId);
        List<Long> asignaciones = filas.stream().map(TareaRepository.Fila::asignacionId).toList();
        List<Long> fragmentos = filas.stream().filter(TareaRepository.Fila::esFragmento)
                .map(TareaRepository.Fila::textoId).distinct().toList();

        Map<Long, Integer> preguntas = tareas.preguntasPorFragmento(fragmentos);
        Map<Long, Integer> respondidas = tareas.respondidasPorTarea(asignaciones);
        Map<Long, TareaRepository.Calificacion> notas = tareas.calificaciones(asignaciones);
        Map<Long, TareaRepository.Miniatura> imagenes = tareas.primerasImagenes(fragmentos);
        LocalDate hoy = hoy();

        return filas.stream()
                .map(f -> {
                    TareaRepository.Calificacion nota = notas.get(f.asignacionId());
                    TareaRepository.Miniatura imagen = f.esFragmento() ? imagenes.get(f.textoId()) : null;
                    int total = f.esFragmento() ? preguntas.getOrDefault(f.textoId(), 0) : 0;
                    int hechas = respondidas.getOrDefault(f.asignacionId(), 0);
                    return new TareaResponse(
                            f.asignacionId(), f.titulo(), f.tipoReto(), f.origen(), f.fechaLimite(),
                            estado(f, nota, total, hechas, hoy),
                            total,
                            hechas,
                            nota == null ? null : nota.nota(),
                            nota == null ? null : nota.comentario(),
                            imagen == null ? null : imagen.imagenId(),
                            imagen == null ? null : imagen.ancho(),
                            imagen == null ? null : imagen.alto());
                })
                // Una pendiente cuyo texto el docente desactivó ya no se puede hacer: no se muestra
                .filter(t -> !(TareaResponse.PENDIENTE.equals(t.estado()) && !activa(filas, t.asignacionId())))
                .toList();
    }

    // Calificada si tiene nota. Entregada si ya la grabó, si quedó entregada en asignacion o si no tiene
    // lectura para grabar (escritura) y ya respondió todas sus preguntas. Vencida si su fecha límite es
    // anterior a hoy en Perú (el mismo día límite todavía es pendiente)
    static String estado(TareaRepository.Fila f, TareaRepository.Calificacion nota,
                         int preguntasTotal, int respondidas, LocalDate hoy) {
        if (nota != null) return TareaResponse.CALIFICADA;
        if (f.conEvidencia() || TareaResponse.ENTREGADA.equals(f.estado())) return TareaResponse.ENTREGADA;
        if (!seGraba(f) && preguntasTotal > 0 && respondidas >= preguntasTotal) return TareaResponse.ENTREGADA;
        if (f.fechaLimite() != null && f.fechaLimite().isBefore(hoy)) return TareaResponse.VENCIDA;
        return TareaResponse.PENDIENTE;
    }

    // El texto de una tarea pendiente para leerla y grabarla desde la pestaña Tareas.
    // nivelId: el nivel de su tipo que toca jugar; si todos están completados, el último;
    // si todavía no llegó a ninguno, el primero (la nota se guarda, pero el mapa no cambia)
    public LecturaNivelResponse lecturaDeTarea(long estudianteId, long asignacionId) {
        TextoParaLeer tarea = lecturas.tareaPorId(estudianteId, asignacionId)
                .orElseThrow(TareaNoEncontradaException::new);
        Lectura l = tarea.lectura();
        if ("escritura".equals(l.tipoReto())) {
            throw new TareaCerradaException("Esta tarea es de escritura: responde sus preguntas");
        }
        if (tarea.vencida(hoy())) throw new TareaCerradaException("Esta tarea ya venció");
        if (lecturas.tareaEntregada(asignacionId)) throw new TareaCerradaException("Ya entregaste esta tarea");

        int nivelId = nivelParaTarea(estudianteId, l.tipoReto()).orElseThrow(NivelNoEncontradoException::new);
        return new LecturaNivelResponse(nivelId, l.id(), l.titulo(), l.texto(), l.grado(), l.dificultad(),
                true, tarea.origen(), asignacionId, tarea.fechaLimite());
    }

    Optional<Integer> nivelParaTarea(long estudianteId, String tipoReto) {
        List<NivelService.EstadoNivel> delTipo = niveles.delTipo(estudianteId, tipoReto);
        if (delTipo.isEmpty()) return Optional.empty();
        return LecturaService.nivelQueTocaJugar(delTipo).or(() -> Optional.of(delTipo.get(0).nivelId()));
    }

    // Las de escritura no tienen lectura para grabar (lecturaDeTarea las rechaza): solo preguntas
    static boolean seGraba(TareaRepository.Fila f) {
        return !"escritura".equals(f.tipoReto());
    }

    private static boolean activa(List<TareaRepository.Fila> filas, long asignacionId) {
        return filas.stream().filter(f -> f.asignacionId() == asignacionId).anyMatch(TareaRepository.Fila::activo);
    }

    private LocalDate hoy() {
        return LocalDate.now(reloj.withZone(PERU));
    }
}
