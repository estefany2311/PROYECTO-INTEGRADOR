package com.proyecto.usuario.estudiante.exception;

// 409: el cofre todavía no se abre, faltan hojitas o ya tiene un protector
public class PremioNoDisponibleException extends RuntimeException {

    public PremioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
