package com.proyecto.usuario.estudiante.dto;

import com.proyecto.usuario.estudiante.model.Ejercicio;

import java.util.List;

// Los ejercicios de una lección de práctica (todos con momento "antes")
public record LeccionEjerciciosResponse(long leccionId, String titulo, String unidad, List<Ejercicio> ejercicios) {}
