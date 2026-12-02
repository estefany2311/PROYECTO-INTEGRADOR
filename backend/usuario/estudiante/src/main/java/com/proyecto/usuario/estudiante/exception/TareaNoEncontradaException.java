package com.proyecto.usuario.estudiante.exception;

// 404: la tarea no existe, es de otro alumno o su texto ya no está activo
public class TareaNoEncontradaException extends RuntimeException {

    public TareaNoEncontradaException() {
        super("No encontramos esta tarea");
    }
}
