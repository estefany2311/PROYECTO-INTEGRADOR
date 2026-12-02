package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.AudioRecibidoResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.event.AudioRecibido;
import com.proyecto.usuario.estudiante.exception.AudioInvalidoException;
import com.proyecto.usuario.estudiante.exception.LecturaNoEncontradaException;
import com.proyecto.usuario.estudiante.exception.TareaCerradaException;
import com.proyecto.usuario.estudiante.exception.TareaNoEncontradaException;
import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.EvidenciaRepository;
import com.proyecto.usuario.estudiante.repository.LecturaRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

// T-413/T-414/T-416 (US-13): recibe la grabación, la guarda, crea la evidencia y la manda a transcribir
@Service
public class AudioService {

    public static final String PROCESANDO = "procesando";

    private final NivelService niveles;
    private final LecturaRepository lecturas;
    private final ValidadorWav validador;
    private final AlmacenAudios almacen;
    private final EvidenciaRepository evidencias;
    private final ApplicationEventPublisher eventos;
    private final Clock reloj;

    public AudioService(NivelService niveles, LecturaRepository lecturas, ValidadorWav validador,
                        AlmacenAudios almacen, EvidenciaRepository evidencias,
                        ApplicationEventPublisher eventos, Clock reloj) {
        this.niveles = niveles;
        this.lecturas = lecturas;
        this.validador = validador;
        this.almacen = almacen;
        this.evidencias = evidencias;
        this.eventos = eventos;
        this.reloj = reloj;
    }

    // Para quien la llamaba antes: el texto era siempre una lectura del catálogo
    public AudioRecibidoResponse recibir(long estudianteId, int nivelId, long lecturaId, byte[] audio) {
        return recibir(estudianteId, nivelId, TextoParaLeer.LECTURA, lecturaId, audio);
    }

    // origen: "lectura", "fragmento" o "base"; textoId es el id en esa tabla
    @Transactional
    public AudioRecibidoResponse recibir(long estudianteId, int nivelId, String origen, long textoId, byte[] audio) {
        return recibir(estudianteId, nivelId, origen, textoId, audio, null);
    }

    // tareaId: la tarea abierta desde la pestaña Tareas (null desde el mapa). Con tarea, el nivel puede
    // estar bloqueado: la grabación se guarda y se califica, pero completar no abre nada fuera de orden
    @Transactional
    public AudioRecibidoResponse recibir(long estudianteId, int nivelId, String origen, long textoId, byte[] audio,
                                         Long tareaId) {
        NivelDetalleResponse nivel = tareaId == null
                ? niveles.detalle(estudianteId, nivelId)              // 404 o 403 si no puede entrar
                : niveles.detalleParaTarea(estudianteId, nivelId);   // 404 si no existe
        if ("escritura".equals(nivel.tipoReto())) {
            throw new AudioInvalidoException("Este nivel es de escritura, no de lectura en voz alta");
        }
        boolean fragmento = TextoParaLeer.FRAGMENTO.equals(origen);
        boolean base = TextoParaLeer.BASE.equals(origen);
        if (!fragmento && !base && !TextoParaLeer.LECTURA.equals(origen)) {
            throw new AudioInvalidoException("El origen debe ser lectura, fragmento o base");
        }
        Lectura lectura;
        Long asignacionId;
        if (tareaId != null) {
            lectura = textoDeTarea(estudianteId, tareaId, origen, textoId, nivel.tipoReto());
            asignacionId = tareaId;
        } else {
            Optional<Lectura> texto = fragmento ? lecturas.fragmentoPorId(textoId)
                    : base ? lecturas.basePorId(textoId)
                    : lecturas.porId(estudianteId, textoId);
            lectura = texto.orElseThrow(LecturaNoEncontradaException::new);
            // Si era una tarea del docente, se guarda para devolverle el mismo asignacionId en el resultado
            asignacionId = lecturas.asignacionDe(estudianteId, origen, textoId).orElse(null);
        }
        long duracionMs = validador.validar(audio);

        // T-414: primero el archivo; si falla la base se borra para no dejar audios sueltos
        String clave = almacen.guardar(estudianteId, nivelId, audio);
        try {
            LocalDateTime ahora = LocalDateTime.now(reloj);
            long evidenciaId = evidencias.crearAudio(estudianteId, nivelId, clave, ahora);
            evidencias.registrarLectura(evidenciaId, fragmento || base ? null : textoId, fragmento ? textoId : null,
                    base ? textoId : null, asignacionId, lectura.texto(), duracionMs, audio.length, ahora);
            eventos.publishEvent(new AudioRecibido(evidenciaId, clave));   // T-416: Whisper empieza al confirmar
            return new AudioRecibidoResponse(evidenciaId, nivelId, textoId, duracionMs, PROCESANDO, origen);
        } catch (RuntimeException e) {
            almacen.borrar(clave);
            throw e;
        }
    }

    // La tarea es del alumno, su texto es el que grabó, es del mismo tipo que el nivel y no venció.
    // Se puede volver a grabar mientras no venza (por ejemplo, con "Intentar de nuevo")
    private Lectura textoDeTarea(long estudianteId, long tareaId, String origen, long textoId, String tipoNivel) {
        TextoParaLeer tarea = lecturas.tareaPorId(estudianteId, tareaId).orElseThrow(TareaNoEncontradaException::new);
        if (!tarea.origen().equals(origen) || tarea.lectura().id() != textoId) {
            throw new AudioInvalidoException("La grabación no es de esta tarea");
        }
        if (!tipoNivel.equals(tarea.lectura().tipoReto())) {
            throw new AudioInvalidoException("Este nivel no es del tipo de la tarea");
        }
        if (tarea.vencida(LocalDate.now(reloj.withZone(PERU)))) {
            throw new TareaCerradaException("Esta tarea ya venció");
        }
        return tarea.lectura();
    }

    private static final ZoneId PERU = ZoneId.of("America/Lima");
}
