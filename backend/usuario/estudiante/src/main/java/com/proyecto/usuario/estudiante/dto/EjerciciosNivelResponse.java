package com.proyecto.usuario.estudiante.dto;

import com.proyecto.usuario.estudiante.model.Ejercicio;

import java.util.List;

// Ejercicios del texto que muestra el nivel: primero los de "antes" y luego los de "despues".
// origen y lecturaId son los mismos que devuelve /lectura (null si el nivel no tiene texto que leer)
public record EjerciciosNivelResponse(int nivelId, String origen, Long lecturaId, List<Ejercicio> ejercicios) {

    public static EjerciciosNivelResponse vacio(int nivelId) {
        return new EjerciciosNivelResponse(nivelId, null, null, List.of());
    }
}
