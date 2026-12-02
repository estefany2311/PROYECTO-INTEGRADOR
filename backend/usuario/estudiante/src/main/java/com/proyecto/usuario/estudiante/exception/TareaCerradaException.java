package com.proyecto.usuario.estudiante.exception;

// 409: la tarea ya venció o ya se entregó (o es de escritura y no se lee en voz alta)
public class TareaCerradaException extends RuntimeException {

    public TareaCerradaException(String mensaje) {
        super(mensaje);
    }
}
