package com.proyecto.usuario.estudiante.exception;

// 403: la lección todavía no se abrió (falta completar la anterior)
public class LeccionBloqueadaException extends RuntimeException {

    public LeccionBloqueadaException() {
        super("Esta lección todavía está cerrada. Termina la anterior para abrirla");
    }
}
