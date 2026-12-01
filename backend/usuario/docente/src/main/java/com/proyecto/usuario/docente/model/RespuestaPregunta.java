package com.proyecto.usuario.docente.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Biblioteca: la respuesta de un alumno a una pregunta, escrita o en audio (V25). */
@Entity
@Table(name = "respuesta_pregunta")
public class RespuestaPregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asignacion_id", nullable = false, updatable = false)
    private Long asignacionId;

    @Column(name = "pregunta_id", nullable = false, updatable = false)
    private Long preguntaId;

    @Column(length = 2000)
    private String texto;

    @Column(name = "audio_ruta", length = 200)
    private String audioRuta;

    @Column(name = "enviada_en", nullable = false)
    private LocalDateTime enviadaEn;

    protected RespuestaPregunta() {
    }

    public RespuestaPregunta(Long asignacionId, Long preguntaId) {
        this.asignacionId = asignacionId;
        this.preguntaId = preguntaId;
    }

    public void responderTexto(String texto, LocalDateTime momento) {
        this.texto = texto;
        this.audioRuta = null;
        this.enviadaEn = momento;
    }

    public void responderAudio(String ruta, LocalDateTime momento) {
        this.audioRuta = ruta;
        this.texto = null;
        this.enviadaEn = momento;
    }

    public Long getAsignacionId() { return asignacionId; }
    public Long getPreguntaId() { return preguntaId; }
    public String getTexto() { return texto; }
    public String getAudioRuta() { return audioRuta; }
    public LocalDateTime getEnviadaEn() { return enviadaEn; }
}
