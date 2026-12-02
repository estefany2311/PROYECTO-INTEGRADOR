package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.config.ReglasReto;
import com.proyecto.usuario.estudiante.dto.CompletarNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.NivelBloqueadoException;
import com.proyecto.usuario.estudiante.exception.NivelNoEncontradoException;
import com.proyecto.usuario.estudiante.model.Nivel;
import com.proyecto.usuario.estudiante.model.ReglaDesbloqueo;
import com.proyecto.usuario.estudiante.repository.IntentoRetoRepository;
import com.proyecto.usuario.estudiante.repository.NivelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class NivelService {

    public static final String BLOQUEADO = "bloqueado";
    public static final String DESBLOQUEADO = "desbloqueado";
    public static final String COMPLETADO = "completado";

    private final NivelRepository niveles;
    private final IntentoRetoRepository intentos;
    private final ReglasReto reglas;
    private final Clock reloj;

    public NivelService(NivelRepository niveles, IntentoRetoRepository intentos, ReglasReto reglas, Clock reloj) {
        this.niveles = niveles;
        this.intentos = intentos;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    // Un nivel de un tipo de reto y su estado para el alumno (sin lanzar error si está bloqueado)
    public record EstadoNivel(int nivelId, int orden, String estado) {}

    public NivelDetalleResponse detalle(long estudianteId, int nivelId) {
        ConAnterior r = calcular(estudianteId, nivelId);
        if (BLOQUEADO.equals(r.detalle().estado())) {
            throw new NivelBloqueadoException(r.anterior().map(Nivel::nombre).orElse(null));
        }
        return r.detalle();
    }

    // Igual que detalle, pero un nivel bloqueado no da error: una tarea del docente se puede entregar
    // en un nivel al que el alumno todavía no llegó (el mapa no cambia: completar sigue rechazándolo)
    public NivelDetalleResponse detalleParaTarea(long estudianteId, int nivelId) {
        return calcular(estudianteId, nivelId).detalle();
    }

    private record ConAnterior(NivelDetalleResponse detalle, Optional<Nivel> anterior) {}

    private ConAnterior calcular(long estudianteId, int nivelId) {
        Nivel nivel = niveles.buscarActivo(nivelId).orElseThrow(NivelNoEncontradoException::new);
        Optional<NivelRepository.Progreso> progreso = niveles.progreso(estudianteId, nivelId);
        Optional<Nivel> anterior = niveles.anterior(nivel.orden());

        String estado = progreso.map(NivelRepository.Progreso::estado)
                .orElseGet(() -> estadoSinProgreso(estudianteId, anterior));

        int puntos = progreso.map(NivelRepository.Progreso::puntos).orElse(0);
        return new ConAnterior(new NivelDetalleResponse(nivel.id(), nivel.orden(), nivel.nombre(), nivel.tipoReto(),
                nivel.descripcion(), estado, puntos), anterior);
    }

    @Transactional
    public CompletarNivelResponse completar(long estudianteId, int nivelId, int puntos, int estrellas) {
        NivelDetalleResponse nivel = detalle(estudianteId, nivelId);    // 404 si no existe, 403 si está bloqueado
        LocalDateTime ahora = LocalDateTime.now(reloj);

        intentos.registrar(estudianteId, nivelId, puntos, estrellas, ahora);

        // T-309: sin las estrellas y los puntos de la regla del nivel (reglas_desbloqueo) no se completa
        // ni se desbloquea nada. T-310: si ya lo había completado antes, sigue completado y con su mejor puntaje.
        ReglaDesbloqueo regla = reglas.de(nivelId);
        if (!regla.aprueba(estrellas, puntos)) {
            int guardados = niveles.progreso(estudianteId, nivelId).map(NivelRepository.Progreso::puntos).orElse(0);
            return new CompletarNivelResponse(nivelId, nivel.estado(), puntos, guardados, estrellas, false,
                    regla.estrellasMinimas(), null, null, false);
        }

        int mejoresPuntos = niveles.marcarCompletado(estudianteId, nivelId, puntos, ahora);

        Optional<Nivel> siguiente = niveles.siguiente(nivel.orden());
        // T-310: al repetir un reto el siguiente ya estaba abierto; solo es "nuevo" la primera vez
        boolean recienDesbloqueado = siguiente.map(s -> niveles.desbloquear(estudianteId, s.id(), ahora)).orElse(false);

        return new CompletarNivelResponse(nivelId, COMPLETADO, puntos, mejoresPuntos, estrellas, true,
                regla.estrellasMinimas(),
                siguiente.map(Nivel::id).orElse(null),
                siguiente.map(Nivel::nombre).orElse(null),
                recienDesbloqueado);
    }

    // Los niveles de un tipo, en orden, con su estado: sirve para saber qué número de nivel es y cuál toca jugar
    public List<EstadoNivel> delTipo(long estudianteId, String tipoReto) {
        return niveles.activosDelTipo(tipoReto).stream()
                .map(n -> new EstadoNivel(n.id(), n.orden(), niveles.progreso(estudianteId, n.id())
                        .map(NivelRepository.Progreso::estado)
                        .orElseGet(() -> estadoSinProgreso(estudianteId, niveles.anterior(n.orden())))))
                .toList();
    }

    private String estadoSinProgreso(long estudianteId, Optional<Nivel> anterior) {
        if (anterior.isEmpty()) {
            return DESBLOQUEADO;                          // primer nivel del mapa
        }
        boolean anteriorCompletado = niveles.progreso(estudianteId, anterior.get().id())
                .map(p -> COMPLETADO.equals(p.estado()))
                .orElse(false);
        return anteriorCompletado ? DESBLOQUEADO : BLOQUEADO;
    }
}
