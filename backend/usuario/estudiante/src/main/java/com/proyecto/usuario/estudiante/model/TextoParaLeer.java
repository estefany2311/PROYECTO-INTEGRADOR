package com.proyecto.usuario.estudiante.model;

import java.time.LocalDate;

// Lo que el alumno lee en un nivel: una lectura del catálogo, un fragmento que asignó el docente
// o una lectura base del módulo estudiante. asignacionId es null cuando nadie se la asignó.
// fechaLimite: plazo de la tarea (null si no tiene)
public record TextoParaLeer(String origen, Lectura lectura, Long asignacionId, LocalDate fechaLimite) {

    public static final String LECTURA = "lectura";
    public static final String FRAGMENTO = "fragmento";
    public static final String BASE = "base";

    public TextoParaLeer(String origen, Lectura lectura, Long asignacionId) {
        this(origen, lectura, asignacionId, null);
    }

    // Vencida = su fecha límite ya pasó; sin fecha límite nunca vence
    public boolean vencida(LocalDate hoy) {
        return fechaLimite != null && fechaLimite.isBefore(hoy);
    }

    public boolean esFragmento() {
        return FRAGMENTO.equals(origen);
    }
}
