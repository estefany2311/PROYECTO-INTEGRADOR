package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.model.Asignacion;
import com.proyecto.usuario.docente.model.CalificacionPreguntas;
import com.proyecto.usuario.docente.model.FragmentoPregunta;
import com.proyecto.usuario.docente.model.RespuestaPregunta;
import com.proyecto.usuario.docente.repository.CalificacionPreguntasRepository;
import com.proyecto.usuario.docente.repository.FragmentoPreguntaRepository;
import com.proyecto.usuario.docente.repository.RespuestaPreguntaRepository;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Biblioteca: para el seguimiento, cuántas preguntas tiene y respondió cada tarea. */
@Component
public class ResumenPreguntas {

    public record Resumen(int total, int respondidas, Integer nota) {
    }

    private final FragmentoPreguntaRepository preguntaRepository;
    private final RespuestaPreguntaRepository respuestaRepository;
    private final CalificacionPreguntasRepository calificacionRepository;

    public ResumenPreguntas(FragmentoPreguntaRepository preguntaRepository,
                            RespuestaPreguntaRepository respuestaRepository,
                            CalificacionPreguntasRepository calificacionRepository) {
        this.preguntaRepository = preguntaRepository;
        this.respuestaRepository = respuestaRepository;
        this.calificacionRepository = calificacionRepository;
    }

    /** @return solo las tareas que tienen preguntas, por id de asignación */
    public Map<Long, Resumen> de(List<Asignacion> tareas) {
        List<Asignacion> deFragmento = tareas.stream()
                .filter(t -> t.getFragmentoId() != null)
                .toList();
        if (deFragmento.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = deFragmento.stream().map(Asignacion::getId).toList();
        Map<Long, Long> preguntas = preguntaRepository
                .findByFragmentoIdInOrderByOrdenAsc(
                        deFragmento.stream().map(Asignacion::getFragmentoId).distinct().toList())
                .stream()
                .collect(Collectors.groupingBy(FragmentoPregunta::getFragmentoId, Collectors.counting()));
        Map<Long, Long> respondidas = respuestaRepository.findByAsignacionIdIn(ids).stream()
                .collect(Collectors.groupingBy(RespuestaPregunta::getAsignacionId, Collectors.counting()));
        Map<Long, CalificacionPreguntas> notas = calificacionRepository.findByAsignacionIdIn(ids).stream()
                .collect(Collectors.toMap(CalificacionPreguntas::getAsignacionId, Function.identity()));

        Map<Long, Resumen> resumen = new HashMap<>();
        for (Asignacion tarea : deFragmento) {
            int total = preguntas.getOrDefault(tarea.getFragmentoId(), 0L).intValue();
            if (total > 0) {
                CalificacionPreguntas nota = notas.get(tarea.getId());
                resumen.put(tarea.getId(), new Resumen(total,
                        respondidas.getOrDefault(tarea.getId(), 0L).intValue(),
                        nota == null ? null : (int) nota.getNota()));
            }
        }
        return resumen;
    }
}
