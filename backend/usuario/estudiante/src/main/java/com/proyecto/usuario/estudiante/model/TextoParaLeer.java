package com.proyecto.usuario.estudiante.model;

// Lo que el alumno lee en un nivel: una lectura del catálogo o un fragmento que asignó el docente.
// asignacionId es null cuando viene del catálogo (nadie se la asignó)
public record TextoParaLeer(String origen, Lectura lectura, Long asignacionId) {

    public static final String LECTURA = "lectura";
    public static final String FRAGMENTO = "fragmento";

    public boolean esFragmento() {
        return FRAGMENTO.equals(origen);
    }
}
