package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.RachaResponse;
import com.proyecto.usuario.estudiante.repository.PremioRepository;
import com.proyecto.usuario.estudiante.repository.RachaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

// Racha: días seguidos practicando. Si hoy todavía no practicó, se cuenta desde ayer.
// Fase 4: un protector de racha (comprado con hojitas) cubre 1 día sin práctica: ese día no suma,
// pero la racha no se corta. Se usa solo si se compró antes de ese día y el día anterior sí practicó
@Service
public class RachaService {

    private static final Logger log = LoggerFactory.getLogger(RachaService.class);
    private static final ZoneId PERU = ZoneId.of("America/Lima");

    // Resultado con los días que se cubrieron ahora con un protector (para guardarlos)
    record Calculo(RachaResponse racha, List<LocalDate> cubiertosAhora) {}

    private final RachaRepository repositorio;
    private final PremioRepository premios;
    private final Clock reloj;

    public RachaService(RachaRepository repositorio, PremioRepository premios, Clock reloj) {
        this.repositorio = repositorio;
        this.premios = premios;
        this.reloj = reloj;
    }

    public RachaResponse de(long estudianteId) {
        LocalDate hoy = LocalDate.now(reloj.withZone(PERU));
        List<LocalDate> compras = new ArrayList<>();
        Set<LocalDate> cubiertos = new HashSet<>();
        try {
            for (PremioRepository.Premio p : premios.premios(estudianteId)) {
                if ("protector".equals(p.tipo())) PremioRepository.fechaDe(p.clave()).ifPresent(compras::add);
                if ("protector_usado".equals(p.tipo())) PremioRepository.fechaDe(p.clave()).ifPresent(cubiertos::add);
            }
        } catch (RuntimeException e) {
            log.warn("No se pudieron leer los protectores de racha: {}", e.getMessage());
        }
        Calculo c = calcular(repositorio.diasConEvidencia(estudianteId), hoy, compras, cubiertos);
        for (LocalDate dia : c.cubiertosAhora()) {
            try {
                premios.otorgar(estudianteId, "protector_usado", "protector_usado:" + dia, 0, LocalDateTime.now(reloj));
            } catch (RuntimeException e) {
                log.warn("No se pudo guardar el uso del protector del {}: {}", dia, e.getMessage());
            }
        }
        return c.racha();
    }

    // Sin protectores (como antes)
    static RachaResponse calcular(List<LocalDate> dias, LocalDate hoy) {
        return calcular(dias, hoy, List.of(), Set.of()).racha();
    }

    // compras: fechas de compra de protectores; cubiertos: días ya cubiertos antes con un protector
    static Calculo calcular(List<LocalDate> dias, LocalDate hoy, List<LocalDate> compras, Set<LocalDate> cubiertos) {
        Set<LocalDate> practicados = new HashSet<>(dias);
        // Protectores sin usar, del más antiguo al más nuevo (cada día cubierto gasta uno)
        List<LocalDate> libres = new ArrayList<>(compras.stream().sorted().toList());
        for (int i = 0; i < cubiertos.size() && !libres.isEmpty(); i++) libres.remove(0);

        boolean practicoHoy = practicados.contains(hoy);
        LocalDate dia = practicoHoy ? hoy : hoy.minusDays(1);
        int seguidos = 0;
        List<LocalDate> nuevos = new ArrayList<>();
        while (true) {
            if (practicados.contains(dia)) {
                seguidos++;
            } else if (cubiertos.contains(dia)) {
                // ya cubierto: la racha sigue
            } else {
                LocalDate antes = dia.minusDays(1);
                boolean sigueAntes = practicados.contains(antes);
                LocalDate libre = libreDesde(libres, dia);
                if (sigueAntes && libre != null) {
                    libres.remove(libre);
                    nuevos.add(dia);
                } else {
                    break;
                }
            }
            dia = dia.minusDays(1);
        }
        return new Calculo(new RachaResponse(seguidos, practicoHoy), nuevos);
    }

    // Un protector comprado antes o el mismo día que se quiere cubrir
    private static LocalDate libreDesde(List<LocalDate> libres, LocalDate dia) {
        for (LocalDate compra : libres) if (!compra.isAfter(dia)) return compra;
        return null;
    }
}
