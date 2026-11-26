package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.LecturaNoDisponibleException;
import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.LecturaRepository;
import org.springframework.stereotype.Service;

@Service
public class LecturaService {

    private final NivelService niveles;
    private final LecturaRepository lecturas;

    public LecturaService(NivelService niveles, LecturaRepository lecturas) {
        this.niveles = niveles;
        this.lecturas = lecturas;
    }

    // Primero lo que asignó el docente (lectura o fragmento, el más reciente); si no hay, una del catálogo
    public LecturaNivelResponse lecturaDelNivel(long estudianteId, int nivelId) {
        NivelDetalleResponse nivel = niveles.detalle(estudianteId, nivelId);
        String tipo = nivel.tipoReto();

        return lecturas.asignada(estudianteId, tipo)
                .map(t -> respuesta(nivelId, t.lectura(), true, t.origen(), t.asignacionId()))
                .or(() -> lecturas.delCatalogo(estudianteId, tipo)
                        .map(l -> respuesta(nivelId, l, false, TextoParaLeer.LECTURA, null)))
                .orElseThrow(LecturaNoDisponibleException::new);
    }

    private static LecturaNivelResponse respuesta(int nivelId, Lectura l, boolean asignada, String origen, Long asignacionId) {
        return new LecturaNivelResponse(nivelId, l.id(), l.titulo(), l.texto(), l.grado(), l.dificultad(),
                asignada, origen, asignacionId);
    }
}
