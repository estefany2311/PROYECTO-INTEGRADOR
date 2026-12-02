package com.proyecto.usuario.docente.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Biblioteca: fragmento de un libro guardado en el catálogo de un docente (V23). */
@Entity
@Table(name = "fragmento_docente")
public class FragmentoDocente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "docente_id", nullable = false, updatable = false)
    private Long docenteId;

    @Column(name = "libro_id", nullable = false)
    private Long libroId;

    @Column(name = "libro_titulo", nullable = false, length = 300)
    private String libroTitulo;

    @Column(name = "pagina_desde", nullable = false)
    private int paginaDesde;

    @Column(name = "pagina_hasta", nullable = false)
    private int paginaHasta;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String texto;

    @Column(name = "tipo_reto", nullable = false, length = 20)
    private String tipoReto;

    private Short grado;

    // V24: un fragmento ya asignado no se borra, se desactiva
    @Column(nullable = false)
    private boolean activo = true;

    // se fija al crearlo; la BD conserva DEFAULT now() como respaldo
    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    protected FragmentoDocente() {
    }

    public FragmentoDocente(Long docenteId, Long libroId, String libroTitulo, int paginaDesde,
                            int paginaHasta, String titulo, String texto, String tipoReto,
                            Short grado) {
        this.docenteId = docenteId;
        this.libroId = libroId;
        this.libroTitulo = libroTitulo;
        this.paginaDesde = paginaDesde;
        this.paginaHasta = paginaHasta;
        this.titulo = titulo;
        this.texto = texto;
        this.tipoReto = tipoReto;
        this.grado = grado;
        this.creadoEn = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public boolean isActivo() { return activo; }
    public void desactivar() { this.activo = false; }
    public Long getDocenteId() { return docenteId; }
    public Long getLibroId() { return libroId; }
    public String getLibroTitulo() { return libroTitulo; }
    public int getPaginaDesde() { return paginaDesde; }
    public int getPaginaHasta() { return paginaHasta; }
    public String getTitulo() { return titulo; }
    public String getTexto() { return texto; }
    public String getTipoReto() { return tipoReto; }
    public Short getGrado() { return grado; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
