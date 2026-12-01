package com.proyecto.usuario.estudiante.model;

import java.util.List;

// Un ejercicio de la lección. momento: "antes" o "despues" de leer.
// tipo: opcion_multiple, forma_palabra, completa u ordena_oracion.
// respuesta: la opción correcta; en forma_palabra, la palabra completa; en ordena_oracion, las palabras en orden
// separadas por un espacio
public record Ejercicio(int orden, String momento, String tipo, String enunciado, List<String> opciones,
                        String respuesta) {

    public static final String ANTES = "antes";
    public static final String DESPUES = "despues";

    public static final String OPCION_MULTIPLE = "opcion_multiple";
    public static final String FORMA_PALABRA = "forma_palabra";
    public static final String COMPLETA = "completa";
    public static final String ORDENA_ORACION = "ordena_oracion";

    public Ejercicio conOrden(int nuevoOrden) {
        return new Ejercicio(nuevoOrden, momento, tipo, enunciado, opciones, respuesta);
    }
}
