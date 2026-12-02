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
    // Fase 2: opciones "izquierda=derecha" en pares; en dictado el enunciado es la oración que dice el koala
    public static final String ESCUCHA_ELIGE = "escucha_elige";
    public static final String PARES = "pares";
    public static final String ARMA_ORACION = "arma_oracion";
    public static final String DICTADO = "dictado";
    public static final String ELIGE_FORMA = "elige_forma";
    public static final String CLASIFICA = "clasifica";
    public static final String CORRIGE = "corrige";

    public Ejercicio conOrden(int nuevoOrden) {
        return new Ejercicio(nuevoOrden, momento, tipo, enunciado, opciones, respuesta);
    }
}
