package com.proyecto.usuario.estudiante.model;

// Lo que necesita el alumno en un nivel para completarlo y desbloquear el siguiente (reglas_desbloqueo de Daniela)
public record ReglaDesbloqueo(int estrellasMinimas, int puntajeMinimo) {

    // Tiene que cumplir las dos condiciones
    public boolean aprueba(int estrellas, int puntos) {
        return estrellas >= estrellasMinimas && puntos >= puntajeMinimo;
    }
}
