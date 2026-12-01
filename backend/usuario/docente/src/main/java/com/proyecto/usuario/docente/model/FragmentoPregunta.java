package com.proyecto.usuario.docente.model;

import jakarta.persistence.*;

/** Biblioteca: una pregunta sobre un fragmento (V25). */
@Entity
@Table(name = "fragmento_pregunta")
public class FragmentoPregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fragmento_id", nullable = false, updatable = false)
    private Long fragmentoId;

    @Column(nullable = false)
    private short orden;

    @Column(nullable = false, length = 500)
    private String enunciado;

    // "texto" o "audio": cómo responde el alumno
    @Column(name = "tipo_respuesta", nullable = false, length = 10)
    private String tipoRespuesta;

    protected FragmentoPregunta() {
    }

    public FragmentoPregunta(Long fragmentoId, short orden, String enunciado, String tipoRespuesta) {
        this.fragmentoId = fragmentoId;
        this.orden = orden;
        this.enunciado = enunciado;
        this.tipoRespuesta = tipoRespuesta;
    }

    public Long getId() { return id; }
    public Long getFragmentoId() { return fragmentoId; }
    public short getOrden() { return orden; }
    public String getEnunciado() { return enunciado; }
    public String getTipoRespuesta() { return tipoRespuesta; }
}
