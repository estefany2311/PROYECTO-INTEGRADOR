package com.proyecto.usuario.estudiante.model;

// Lo que el alumno lee en un nivel: una lectura del catálogo, un fragmento que asignó el docente
// o una lectura base del módulo estudiante. asignacionId es null cuando nadie se la asignó
public record TextoParaLeer(String origen, Lectura lectura, Long asignacionId) {

    public static final String LECTURA = "lectura";
    public static final String FRAGMENTO = "fragmento";
    public static final String BASE = "base";

    public boolean esFragmento() {
        return FRAGMENTO.equals(origen);
    }
}
