package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.ConsignaNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.ConsignaNoDisponibleException;
import org.springframework.stereotype.Service;

@Service
public class ConsignaService {

    private static final String ESCRITURA = "escritura";

    private final NivelService niveles;
    private final ConsignaPorGrado consignas;   // según el grado del alumno; V4 como respaldo

    public ConsignaService(NivelService niveles, ConsignaPorGrado consignas) {
        this.niveles = niveles;
        this.consignas = consignas;
    }

    public ConsignaNivelResponse consignaDelNivel(long estudianteId, int nivelId) {
        NivelDetalleResponse nivel = niveles.detalle(estudianteId, nivelId);
        if (!ESCRITURA.equals(nivel.tipoReto())) {
            throw ConsignaNoDisponibleException.noEsDeEscritura();
        }
        return consignas.para(estudianteId, nivelId)
                .map(c -> new ConsignaNivelResponse(
                        nivelId, nivel.nombre(), c.consigna(), c.pista(), c.ilustracion(), c.palabrasMinimas()))
                .orElseThrow(ConsignaNoDisponibleException::sinConsigna);
    }
}
