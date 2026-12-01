package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.model.Ejercicio;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Arma ejercicios rápidos para antes de leer, solo con palabras y oraciones del mismo texto.
// Es determinista: el mismo texto da siempre los mismos ejercicios (la semilla sale del texto)
@Component
public class GeneradorEjercicios {

    private static final Pattern PALABRA = Pattern.compile("\\p{L}+");
    private static final Set<String> VACIAS = Set.of(
            "el", "la", "los", "las", "un", "una", "unos", "unas", "y", "o", "u", "e", "de", "del", "al", "a",
            "en", "con", "por", "para", "sin", "sobre", "entre", "que", "se", "su", "sus", "mi", "mis", "tu",
            "tus", "le", "les", "lo", "me", "te", "nos", "es", "son", "fue", "era", "muy", "más", "pero",
            "como", "cuando", "donde", "también", "hasta", "desde", "este", "esta", "estos", "estas", "ese",
            "esa", "eso", "esos", "esas", "porque", "cada", "todo", "todos", "toda", "todas", "otro", "otra",
            "otros", "otras", "hay", "ya", "no", "si", "sí", "yo", "él", "ella", "ellos", "ellas", "aunque",
            "algunos", "algunas", "mucho", "mucha", "muchos", "muchas", "allí", "aquí", "así", "quien",
            "quién", "quienes", "cual", "cuál", "cuales", "qué", "cómo", "dónde", "cuándo", "mientras",
            "entonces", "sino", "tan", "tanto", "tanta", "solo", "ni", "nunca", "luego", "después", "antes",
            "ahora", "hacia", "según", "nada", "algo", "nuestro", "nuestra", "nuestros", "nuestras");

    public List<Ejercicio> generar(String texto) {
        if (texto == null || texto.isBlank()) return List.of();
        long semilla = texto.hashCode();
        List<String> oraciones = oraciones(texto);

        List<Ejercicio> ejercicios = new ArrayList<>();
        formaLaPalabra(texto, new Random(semilla)).ifPresent(ejercicios::add);
        Optional<Ejercicio> completa = completa(texto, oraciones, new Random(semilla + 1));
        completa.ifPresent(ejercicios::add);
        String usada = completa.map(Ejercicio::enunciado).orElse(null);
        ordenaLaOracion(texto, oraciones, usada, new Random(semilla + 2)).ifPresent(ejercicios::add);

        List<Ejercicio> numerados = new ArrayList<>();
        for (int i = 0; i < ejercicios.size(); i++) numerados.add(ejercicios.get(i).conOrden(i + 1));
        return numerados;
    }

    // Una palabra de 2 o 3 sílabas del texto, con sus sílabas desordenadas
    Optional<Ejercicio> formaLaPalabra(String texto, Random azar) {
        List<String> candidatas = new ArrayList<>();
        for (String p : palabras(texto)) {
            if (!esDeContenido(p) || p.length() < 4 || candidatas.contains(p)) continue;
            List<String> silabas = SilabasEspanol.separar(p);
            if (silabas.size() >= 2 && silabas.size() <= 3 && new HashSet<>(silabas).size() == silabas.size()) {
                candidatas.add(p);
            }
        }
        if (candidatas.isEmpty()) return Optional.empty();
        String palabra = candidatas.get(azar.nextInt(candidatas.size()));
        List<String> silabas = SilabasEspanol.separar(palabra);
        return Optional.of(new Ejercicio(0, Ejercicio.ANTES, Ejercicio.FORMA_PALABRA, "Forma la palabra",
                desordenar(silabas, azar), palabra));
    }

    // Una oración del texto con una palabra quitada y dos distractores del mismo texto
    Optional<Ejercicio> completa(String texto, List<String> oraciones, Random azar) {
        List<String> candidatas = oraciones.stream()
                .filter(o -> { int n = palabras(o).size(); return n >= 5 && n <= 16; })
                .filter(o -> palabras(o).stream().anyMatch(p -> esDeContenido(p) && p.length() >= 4))
                .toList();
        if (candidatas.isEmpty()) return Optional.empty();
        String oracion = candidatas.get(azar.nextInt(candidatas.size()));

        List<String> posibles = palabras(oracion).stream()
                .filter(p -> esDeContenido(p) && p.length() >= 4).distinct().toList();
        String respuesta = posibles.get(azar.nextInt(posibles.size()));

        Set<String> enLaOracion = new HashSet<>(palabras(oracion));
        List<String> distractores = new ArrayList<>(palabras(texto).stream()
                .filter(p -> esDeContenido(p) && p.length() >= 4 && !enLaOracion.contains(p))
                .distinct().toList());
        if (distractores.size() < 2) return Optional.empty();
        Collections.shuffle(distractores, azar);

        List<String> opciones = new ArrayList<>(List.of(respuesta, distractores.get(0), distractores.get(1)));
        Collections.shuffle(opciones, azar);
        String conHueco = oracion.replaceFirst("(?<!\\p{L})" + Pattern.quote(respuesta) + "(?!\\p{L})", "____");
        return Optional.of(new Ejercicio(0, Ejercicio.ANTES, Ejercicio.COMPLETA, conHueco, opciones, respuesta));
    }

    // Una oración corta del texto (de 3 a 7 palabras) con sus palabras desordenadas.
    // Si no hay oraciones cortas, se usa una parte de oración separada por comas
    Optional<Ejercicio> ordenaLaOracion(String texto, List<String> oraciones, String evitar, Random azar) {
        List<List<String>> cortas = cortas(oraciones, evitar);
        if (cortas.isEmpty()) {
            List<String> partes = new ArrayList<>();
            for (String o : oraciones) partes.addAll(Arrays.asList(o.split("[,;:]")));
            cortas = cortas(partes, evitar);
        }
        if (cortas.isEmpty()) return Optional.empty();
        List<String> orden = cortas.get(azar.nextInt(cortas.size()));
        return Optional.of(new Ejercicio(0, Ejercicio.ANTES, Ejercicio.ORDENA_ORACION, "Ordena la oración",
                desordenar(orden, azar), String.join(" ", orden)));
    }

    private static List<List<String>> cortas(List<String> trozos, String evitar) {
        List<List<String>> cortas = new ArrayList<>();
        for (String t : trozos) {
            List<String> ps = palabras(t);
            boolean distintas = new HashSet<>(ps).size() > 1;
            if (ps.size() >= 3 && ps.size() <= 7 && distintas && (evitar == null || !mismaOracion(t, evitar))) {
                cortas.add(ps);
            }
        }
        return cortas;
    }

    // La oración que ya se usó en "completa" (su enunciado es la misma oración con un hueco)
    private static boolean mismaOracion(String oracion, String conHueco) {
        String[] partes = conHueco.split("____", -1);
        StringBuilder patron = new StringBuilder();
        for (int i = 0; i < partes.length; i++) {
            if (i > 0) patron.append("\\p{L}+");
            patron.append(Pattern.quote(partes[i]));
        }
        return oracion.trim().matches(patron.toString());
    }

    static List<String> oraciones(String texto) {
        List<String> oraciones = new ArrayList<>();
        for (String o : texto.trim().split("(?<=[.!?])\\s+")) {
            if (!o.isBlank()) oraciones.add(o.trim());
        }
        return oraciones;
    }

    // Palabras tal como están escritas (con mayúscula inicial si la tienen), sin signos
    private static List<String> palabras(String texto) {
        List<String> ps = new ArrayList<>();
        Matcher m = PALABRA.matcher(texto);
        while (m.find()) ps.add(m.group());
        return ps;
    }

    // Sin palabras vacías (artículos, preposiciones...) ni nombres propios (empiezan con mayúscula)
    private static boolean esDeContenido(String palabra) {
        return Character.isLowerCase(palabra.charAt(0)) && !VACIAS.contains(palabra);
    }

    // Desordena con la semilla; si por azar queda igual, se rota una posición
    private static List<String> desordenar(List<String> original, Random azar) {
        List<String> copia = new ArrayList<>(original);
        Collections.shuffle(copia, azar);
        if (copia.equals(original) && copia.size() > 1) Collections.rotate(copia, 1);
        return copia;
    }
}
