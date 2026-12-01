package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.RachaResponse;
import com.proyecto.usuario.estudiante.repository.RachaRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Racha: días seguidos practicando. Si hoy todavía no practicó, se cuenta desde ayer
@Service
public class RachaService {

    private final RachaRepository repositorio;
    private final Clock reloj;

    public RachaService(RachaRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    public RachaResponse de(long estudianteId) {
        return calcular(repositorio.diasConEvidencia(estudianteId), LocalDate.now(reloj));
    }

    // Separado para probarlo sin base de datos
    static RachaResponse calcular(List<LocalDate> dias, LocalDate hoy) {
        Set<LocalDate> practicados = new HashSet<>(dias);
        boolean practicoHoy = practicados.contains(hoy);
        LocalDate dia = practicoHoy ? hoy : hoy.minusDays(1);
        int seguidos = 0;
        while (practicados.contains(dia)) {
            seguidos++;
            dia = dia.minusDays(1);
        }
        return new RachaResponse(seguidos, practicoHoy);
    }
}
