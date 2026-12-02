package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.model.Consigna;
import com.proyecto.usuario.estudiante.repository.BancoEjercicioRepository;
import com.proyecto.usuario.estudiante.repository.ConsignaRepository;
import com.proyecto.usuario.estudiante.repository.RetoEscrituraRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

// El reto de escritura según el grado: sale de reto_escritura (V16) por ciclo y cambia en cada intento.
// El intento es la cantidad de textos que ya envió en el nivel, así la consigna que ve y la que se valida
// al enviar son la misma. Sin grado o sin retos del ciclo, se usa consigna_nivel (V4) como respaldo
@Service
public class ConsignaPorGrado {

    private static final Logger log = LoggerFactory.getLogger(ConsignaPorGrado.class);

    private final RetoEscrituraRepository retos;
    private final BancoEjercicioRepository banco;
    private final ConsignaRepository respaldo;

    public ConsignaPorGrado(RetoEscrituraRepository retos, BancoEjercicioRepository banco, ConsignaRepository respaldo) {
        this.retos = retos;
        this.banco = banco;
        this.respaldo = respaldo;
    }

    public Optional<Consigna> para(long estudianteId, int nivelId) {
        Optional<Integer> grado = leer("el grado", () -> banco.gradoDe(estudianteId), Optional.empty());
        if (grado.isPresent()) {
            int ciclo = GeneradorPorCiclo.cicloDe(grado.get());
            List<Consigna> delCiclo = leer("los retos de escritura", () -> retos.deCiclo(ciclo, nivelId), List.of());
            if (!delCiclo.isEmpty()) {
                int intento = leer("los intentos", () -> retos.textosEnviados(estudianteId, nivelId), 0);
                return Optional.of(delCiclo.get(indice(estudianteId, nivelId, intento, delCiclo.size())));
            }
        }
        return respaldo.delNivel(nivelId);
    }

    // Cada alumno empieza en un reto distinto, cada nivel también, y avanza uno por intento
    static int indice(long estudianteId, int nivelId, int intento, int cantidad) {
        return Math.floorMod(Objects.hash(estudianteId) + nivelId * 3 + intento, cantidad);
    }

    // Si una tabla falla se sigue con el respaldo, con aviso en el log
    private static <T> T leer(String que, Supplier<T> lectura, T siFalla) {
        try {
            return lectura.get();
        } catch (RuntimeException e) {
            log.warn("No se pudo leer {} para la consigna: {}", que, e.getMessage());
            return siFalla;
        }
    }
}
