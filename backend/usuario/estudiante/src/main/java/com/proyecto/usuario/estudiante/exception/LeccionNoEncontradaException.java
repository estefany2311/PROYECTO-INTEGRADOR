package com.proyecto.usuario.estudiante.exception;

// 404: la lección no existe o no es del grado del alumno
public class LeccionNoEncontradaException extends RuntimeException {

    public LeccionNoEncontradaException() {
        super("No encontramos esta lección");
    }
}
