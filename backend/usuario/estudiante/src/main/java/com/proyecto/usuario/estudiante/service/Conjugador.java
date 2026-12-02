package com.proyecto.usuario.estudiante.service;

import java.util.List;
import java.util.Map;

// Conjuga verbos en pasado (pretérito), presente y futuro para yo, tú, él, nosotros y ellos.
// Los regulares (-ar, -er, -ir) van por reglas; los irregulares comunes, con su tabla
public final class Conjugador {

    public enum Tiempo { PASADO, PRESENTE, FUTURO }

    public enum Persona {
        YO("yo"), TU("tú"), EL("él"), NOSOTROS("nosotros"), ELLOS("ellos");

        public final String pronombre;

        Persona(String pronombre) {
            this.pronombre = pronombre;
        }
    }

    // Regulares sin cambios de escritura en el pasado (no buscar, llegar, leer...), para los ejercicios
    public static final List<String> REGULARES = List.of(
            "cantar", "caminar", "saltar", "mirar", "bailar", "cocinar", "estudiar", "nadar", "ayudar", "escuchar",
            "comer", "beber", "correr", "aprender", "vender", "escribir", "vivir", "abrir", "subir", "compartir", "recibir");

    public static final List<String> IRREGULARES = List.of(
            "ser", "ir", "tener", "hacer", "decir", "poder", "querer", "venir", "estar");

    // presente, pasado y futuro, en el orden de Persona
    private static final Map<String, String[][]> TABLA = Map.of(
            "ser", new String[][]{
                    {"soy", "eres", "es", "somos", "son"},
                    {"fui", "fuiste", "fue", "fuimos", "fueron"}, null},
            "ir", new String[][]{
                    {"voy", "vas", "va", "vamos", "van"},
                    {"fui", "fuiste", "fue", "fuimos", "fueron"}, null},
            "tener", new String[][]{
                    {"tengo", "tienes", "tiene", "tenemos", "tienen"},
                    {"tuve", "tuviste", "tuvo", "tuvimos", "tuvieron"},
                    {"tendré", "tendrás", "tendrá", "tendremos", "tendrán"}},
            "hacer", new String[][]{
                    {"hago", "haces", "hace", "hacemos", "hacen"},
                    {"hice", "hiciste", "hizo", "hicimos", "hicieron"},
                    {"haré", "harás", "hará", "haremos", "harán"}},
            "decir", new String[][]{
                    {"digo", "dices", "dice", "decimos", "dicen"},
                    {"dije", "dijiste", "dijo", "dijimos", "dijeron"},
                    {"diré", "dirás", "dirá", "diremos", "dirán"}},
            "poder", new String[][]{
                    {"puedo", "puedes", "puede", "podemos", "pueden"},
                    {"pude", "pudiste", "pudo", "pudimos", "pudieron"},
                    {"podré", "podrás", "podrá", "podremos", "podrán"}},
            "querer", new String[][]{
                    {"quiero", "quieres", "quiere", "queremos", "quieren"},
                    {"quise", "quisiste", "quiso", "quisimos", "quisieron"},
                    {"querré", "querrás", "querrá", "querremos", "querrán"}},
            "venir", new String[][]{
                    {"vengo", "vienes", "viene", "venimos", "vienen"},
                    {"vine", "viniste", "vino", "vinimos", "vinieron"},
                    {"vendré", "vendrás", "vendrá", "vendremos", "vendrán"}},
            "estar", new String[][]{
                    {"estoy", "estás", "está", "estamos", "están"},
                    {"estuve", "estuviste", "estuvo", "estuvimos", "estuvieron"}, null});

    private static final String[] PRESENTE_AR = {"o", "as", "a", "amos", "an"};
    private static final String[] PRESENTE_ER = {"o", "es", "e", "emos", "en"};
    private static final String[] PRESENTE_IR = {"o", "es", "e", "imos", "en"};
    private static final String[] PASADO_AR = {"é", "aste", "ó", "amos", "aron"};
    private static final String[] PASADO_ER_IR = {"í", "iste", "ió", "imos", "ieron"};
    private static final String[] FUTURO = {"é", "ás", "á", "emos", "án"};

    private Conjugador() {}

    public static String conjugar(String infinitivo, Tiempo tiempo, Persona persona) {
        String verbo = infinitivo.toLowerCase();
        int p = persona.ordinal();
        String[][] irregular = TABLA.get(verbo);
        if (irregular != null) {
            String[] formas = switch (tiempo) {
                case PRESENTE -> irregular[0];
                case PASADO -> irregular[1];
                case FUTURO -> irregular[2];
            };
            if (formas != null) return formas[p];
        }
        if (tiempo == Tiempo.FUTURO) return verbo + FUTURO[p];
        if (verbo.length() < 3) throw new IllegalArgumentException("No es un infinitivo: " + infinitivo);
        String raiz = verbo.substring(0, verbo.length() - 2);
        String terminacion = verbo.substring(verbo.length() - 2);
        String[] finales = switch (terminacion) {
            case "ar" -> tiempo == Tiempo.PRESENTE ? PRESENTE_AR : PASADO_AR;
            case "er" -> tiempo == Tiempo.PRESENTE ? PRESENTE_ER : PASADO_ER_IR;
            case "ir" -> tiempo == Tiempo.PRESENTE ? PRESENTE_IR : PASADO_ER_IR;
            default -> throw new IllegalArgumentException("No es un infinitivo: " + infinitivo);
        };
        return raiz + finales[p];
    }
}
