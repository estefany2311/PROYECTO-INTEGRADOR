package com.proyecto.usuario.docente.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.hibernate.annotations.Synchronize;

import java.time.LocalDateTime;

/**
 * T-275/T-276 (US-27): nota de una competencia.
 * El promedio por competencia alimenta el semaforo del dashboard docente.
 *
 * <p>Ya no se lee de la tabla {@code evaluacion} (solo tenia datos de ejemplo):
 * cada fila es una evidencia que el docente reviso (aprobada o corregida). La
 * nota es la que dejo el docente ({@code calificacion_final}) o, si no la
 * cambio, la de la IA; la competencia sale del tipo de reto del nivel. Las
 * pendientes y las rechazadas no cuentan. Es de solo lectura.</p>
 */
@Entity
@Immutable
@Subselect("""
        SELECT ev.id AS id,
               ev.estudiante_id AS estudiante_id,
               n.tipo_reto AS competencia,
               COALESCE(ev.calificacion_final, ev.puntaje_ia) AS puntaje,
               COALESCE(ev.revisado_en, ev.creado_en) AS evaluado_en
        FROM evidencia ev
        JOIN nivel n ON n.id = ev.nivel_id
        WHERE ev.estado_revision IN ('aprobada', 'corregida')
          AND COALESCE(ev.calificacion_final, ev.puntaje_ia) IS NOT NULL
        """)
@Synchronize({"evidencia", "nivel"})
public class Evaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudiante_id")
    private Estudiante estudiante;

    // 'lectura', 'escritura' u 'oralidad' (la base lo valida con un CHECK)
    @Column(nullable = false)
    private String competencia;

    // 0 a 100 (la base lo valida con un CHECK); SMALLINT para coincidir con la migracion
    @Column(nullable = false)
    private short puntaje;

    @Column(name = "evaluado_en", nullable = false, insertable = false, updatable = false)
    private LocalDateTime evaluadoEn;

    public Evaluacion() {
    }

    public Evaluacion(Estudiante estudiante, String competencia, short puntaje) {
        this.estudiante = estudiante;
        this.competencia = competencia;
        this.puntaje = puntaje;
    }

    public Long getId() { return id; }
    public Estudiante getEstudiante() { return estudiante; }
    public void setEstudiante(Estudiante estudiante) { this.estudiante = estudiante; }
    public String getCompetencia() { return competencia; }
    public void setCompetencia(String competencia) { this.competencia = competencia; }
    public short getPuntaje() { return puntaje; }
    public void setPuntaje(short puntaje) { this.puntaje = puntaje; }
    public LocalDateTime getEvaluadoEn() { return evaluadoEn; }
}
