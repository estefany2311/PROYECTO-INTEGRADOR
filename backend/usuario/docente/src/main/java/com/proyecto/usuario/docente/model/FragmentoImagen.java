package com.proyecto.usuario.docente.model;

import jakarta.persistence.*;

/** Biblioteca: una imagen recortada del libro que acompaña a un fragmento (V26). */
@Entity
@Table(name = "fragmento_imagen")
public class FragmentoImagen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fragmento_id", nullable = false, updatable = false)
    private Long fragmentoId;

    @Column(nullable = false)
    private short orden;

    @Column(nullable = false)
    private int pagina;

    // "pequena", "mediana" o "grande": cuánto ocupa en la pantalla del alumno
    @Column(nullable = false, length = 10)
    private String tamano;

    @Column(nullable = false)
    private int ancho;

    @Column(nullable = false)
    private int alto;

    // la imagen en JPEG
    @Column(nullable = false)
    private byte[] datos;

    protected FragmentoImagen() {
    }

    public FragmentoImagen(Long fragmentoId, short orden, int pagina, String tamano,
                           int ancho, int alto, byte[] datos) {
        this.fragmentoId = fragmentoId;
        this.orden = orden;
        this.pagina = pagina;
        this.tamano = tamano;
        this.ancho = ancho;
        this.alto = alto;
        this.datos = datos;
    }

    public Long getId() { return id; }
    public Long getFragmentoId() { return fragmentoId; }
    public short getOrden() { return orden; }
    public int getPagina() { return pagina; }
    public String getTamano() { return tamano; }
    public int getAncho() { return ancho; }
    public int getAlto() { return alto; }
    public byte[] getDatos() { return datos; }
}
