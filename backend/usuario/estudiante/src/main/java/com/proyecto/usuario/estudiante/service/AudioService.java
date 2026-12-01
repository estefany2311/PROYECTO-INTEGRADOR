package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.AudioRecibidoResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.event.AudioRecibido;
import com.proyecto.usuario.estudiante.exception.AudioInvalidoException;
import com.proyecto.usuario.estudiante.exception.LecturaNoEncontradaException;
import com.proyecto.usuario.estudiante.model.Lectura;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.EvidenciaRepository;
import com.proyecto.usuario.estudiante.repository.LecturaRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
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
        NivelDetalleResponse nivel = niveles.detalle(estudianteId, nivelId);   // 404 o 403 si no puede entrar
        if ("escritura".equals(nivel.tipoReto())) {
            throw new AudioInvalidoException("Este nivel es de escritura, no de lectura en voz alta");
        }
        boolean fragmento = TextoParaLeer.FRAGMENTO.equals(origen);
        boolean base = TextoParaLeer.BASE.equals(origen);
        if (!fragmento && !base && !TextoParaLeer.LECTURA.equals(origen)) {
            throw new AudioInvalidoException("El origen debe ser lectura, fragmento o base");
        }
        Optional<Lectura> texto = fragmento ? lecturas.fragmentoPorId(textoId)
                : base ? lecturas.basePorId(textoId)
                : lecturas.porId(estudianteId, textoId);
        Lectura lectura = texto.orElseThrow(LecturaNoEncontradaException::new);
        long duracionMs = validador.validar(audio);
        // Si era una tarea del docente, se guarda para devolverle el mismo asignacionId en el resultado
        Long asignacionId = lecturas.asignacionDe(estudianteId, origen, textoId).orElse(null);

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
}
