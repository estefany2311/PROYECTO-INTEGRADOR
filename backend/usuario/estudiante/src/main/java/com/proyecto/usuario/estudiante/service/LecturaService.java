package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.LecturaNoDisponibleException;
import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.LecturaRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

// Cada nivel tiene su propio texto, como en un camino de niveles:
// 1) la tarea del docente, solo en el nivel que toca jugar de ese tipo, mientras no esté entregada
//    ni vencida (fecha límite anterior a hoy, hora de Perú);
// 2) el catálogo (lecturas): el nivel k del tipo usa la lectura k por dificultad, en ciclo si faltan;
// 3) si el catálogo está vacío, la lectura base del módulo (lectura_base), también en ciclo;
// 4) si tampoco hay base, LecturaNoDisponible
@Service
public class LecturaService {

    private static final ZoneId PERU = ZoneId.of("America/Lima");

    private final NivelService niveles;
    private final LecturaRepository lecturas;
    private final Clock reloj;

    public LecturaService(NivelService niveles, LecturaRepository lecturas, Clock reloj) {
        this.niveles = niveles;
        this.lecturas = lecturas;
        this.reloj = reloj;
    }

    public LecturaNivelResponse lecturaDelNivel(long estudianteId, int nivelId) {
        NivelDetalleResponse nivel = niveles.detalle(estudianteId, nivelId);   // 404 o 403 si no puede entrar
        String tipo = nivel.tipoReto();
        List<NivelService.EstadoNivel> delTipo = niveles.delTipo(estudianteId, tipo);

        if (nivelQueTocaJugar(delTipo).filter(id -> id == nivelId).isPresent()) {
            LocalDate hoy = LocalDate.now(reloj.withZone(PERU));
            Optional<TextoParaLeer> tarea = lecturas.tareaPendiente(estudianteId, tipo, hoy)
                    .filter(t -> !t.vencida(hoy));
            if (tarea.isPresent()) {
                TextoParaLeer t = tarea.get();
                Lectura l = t.lectura();
                return new LecturaNivelResponse(nivelId, l.id(), l.titulo(), l.texto(), l.grado(), l.dificultad(),
                        true, t.origen(), t.asignacionId(), t.fechaLimite());
            }
        }

        int k = posicion(delTipo, nivelId);
        List<Lectura> catalogo = lecturas.catalogo(estudianteId, tipo);
        if (!catalogo.isEmpty()) {
            return respuesta(nivelId, catalogo.get(k % catalogo.size()), false, TextoParaLeer.LECTURA, null);
        }
        List<Lectura> base = lecturas.base(estudianteId, tipo);
        if (!base.isEmpty()) {
            return respuesta(nivelId, base.get(k % base.size()), false, TextoParaLeer.BASE, null);
        }
        throw new LecturaNoDisponibleException();
    }

    // El primer nivel desbloqueado y no completado del tipo; si todos están completados, el último.
    // Vacío si los que faltan siguen bloqueados
    static Optional<Integer> nivelQueTocaJugar(List<NivelService.EstadoNivel> delTipo) {
        for (NivelService.EstadoNivel n : delTipo) {
            if (NivelService.DESBLOQUEADO.equals(n.estado())) return Optional.of(n.nivelId());
        }
        boolean todosCompletados = !delTipo.isEmpty()
                && delTipo.stream().allMatch(n -> NivelService.COMPLETADO.equals(n.estado()));
        return todosCompletados ? Optional.of(delTipo.get(delTipo.size() - 1).nivelId()) : Optional.empty();
    }

    // Qué número de nivel es dentro de su tipo, empezando en 0
    private static int posicion(List<NivelService.EstadoNivel> delTipo, int nivelId) {
        for (int i = 0; i < delTipo.size(); i++) {
            if (delTipo.get(i).nivelId() == nivelId) return i;
        }
        return 0;
    }

    private static LecturaNivelResponse respuesta(int nivelId, Lectura l, boolean asignada, String origen, Long asignacionId) {
        return new LecturaNivelResponse(nivelId, l.id(), l.titulo(), l.texto(), l.grado(), l.dificultad(),
                asignada, origen, asignacionId);
    }
}
