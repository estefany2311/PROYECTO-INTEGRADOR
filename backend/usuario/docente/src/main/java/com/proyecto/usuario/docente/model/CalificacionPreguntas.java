package com.proyecto.usuario.docente.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Biblioteca: la nota (0 a 20) del docente para las preguntas de una tarea (V25). */
@Entity
@Table(name = "calificacion_preguntas")
public class CalificacionPreguntas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asignacion_id", nullable = false, updatable = false, unique = true)
    private Long asignacionId;

    @Column(nullable = false)
    private short nota;

    @Column(length = 500)
    private String comentario;

    @Column(name = "calificada_en", nullable = false)
    private LocalDateTime calificadaEn;

    protected CalificacionPreguntas() {
    }

    public CalificacionPreguntas(Long asignacionId) {
        this.asignacionId = asignacionId;
    }

    public void calificar(short nota, String comentario, LocalDateTime momento) {
        this.nota = nota;
        this.comentario = comentario;
        this.calificadaEn = momento;
    }

    public Long getAsignacionId() { return asignacionId; }
    public short getNota() { return nota; }
    public String getComentario() { return comentario; }
    public LocalDateTime getCalificadaEn() { return calificadaEn; }
}
