package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.service.Conjugador.Persona;
import com.proyecto.usuario.estudiante.service.Conjugador.Tiempo;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// Ejercicios de calentamiento armados con el texto del nivel, según el ciclo del Minedu:
// III (1.º y 2.º): sílabas, escucha y elige, completa, ordena oraciones cortas, mayúscula y punto, dictado corto.
// IV (3.º y 4.º): palabras de 3 o más sílabas, ordena oraciones largas, conectores, dictado.
// V (5.º y 6.º): agudas, graves y esdrújulas, conjugación, pares de verbos y de acentuación, dictado largo.
// Devuelve varios candidatos por tipo; el azar (con semilla) decide cuáles, así se pueden probar
@Component
public class GeneradorPorCiclo {

    // Un ejercicio con su clave, para no repetirlo en 7 días
    public record Candidato(String clave, Ejercicio ejercicio) {}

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
    private static final List<String> CONECTORES_IV = List.of("y", "pero", "porque", "entonces");
    private static final int POR_TIPO = 3;

    public static int cicloDe(int grado) {
        return grado <= 2 ? 3 : grado <= 4 ? 4 : 5;
    }

    public List<Candidato> candidatos(String texto, int ciclo, Random azar) {
        List<Candidato> todos = new ArrayList<>();
        if (texto == null || texto.isBlank()) {
            if (ciclo == 5) todos.addAll(conjugacion(azar));
            return todos;
        }
        List<String> oraciones = oraciones(texto);
        switch (ciclo) {
            case 3 -> {
                List<Candidato> dictados = dictado(oraciones, texto, 3, 6, azar);
                todos.addAll(formaLaPalabra(texto, 2, 3, azar));
                todos.addAll(escuchaYElige(texto, azar));
                todos.addAll(completa(oraciones, texto, azar));
                todos.addAll(ordena(oraciones, 3, 6, azar, dictadas(dictados)));
                todos.addAll(mayusculaYPunto(oraciones, azar));
                todos.addAll(paresMayuscula(texto, azar));
                todos.addAll(dictados);
            }
            case 4 -> {
                List<Candidato> dictados = dictado(oraciones, texto, 5, 9, azar);
                todos.addAll(formaLaPalabra(texto, 3, 5, azar));
                todos.addAll(ordena(oraciones, 6, 10, azar, dictadas(dictados)));
                todos.addAll(completaConector(oraciones, azar));
                todos.addAll(dictados);
            }
            default -> {
                List<Candidato> dictados = dictado(oraciones, texto, 8, 12, azar);
                todos.addAll(clasificaAcento(texto, azar));
                todos.addAll(paresAcento(texto, azar));
                todos.addAll(conjugacion(azar));
                todos.addAll(paresVerbos(azar));
                todos.addAll(dictados);
                todos.addAll(ordena(oraciones, 8, 12, azar, dictadas(dictados)));
            }
        }
        return todos;
    }

    // Las oraciones que ya van en un dictado no se repiten en "ordena la oración"
    private static Set<String> dictadas(List<Candidato> dictados) {
        return dictados.stream().map(c -> c.ejercicio().respuesta()).collect(Collectors.toSet());
    }

    // ---------------- Ciclo III y IV ----------------

    // Una palabra del texto con sus sílabas desordenadas
    List<Candidato> formaLaPalabra(String texto, int minimo, int maximo, Random azar) {
        List<String> palabras = contenido(texto).stream().filter(p -> p.length() >= 4).filter(p -> {
            List<String> s = SilabasEspanol.separar(p);
            return s.size() >= minimo && s.size() <= maximo && new HashSet<>(s).size() == s.size();
        }).distinct().collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(palabras, azar);
        return palabras.stream().limit(POR_TIPO).map(p -> new Candidato("forma:" + p,
                ejercicio(Ejercicio.FORMA_PALABRA, "Forma la palabra", desordenar(SilabasEspanol.separar(p), azar), p))).toList();
    }

    // El koala dice una palabra y el niño la elige entre 4 del mismo texto
    List<Candidato> escuchaYElige(String texto, Random azar) {
        List<String> palabras = contenido(texto).stream().filter(p -> p.length() >= 4).distinct()
                .collect(Collectors.toCollection(ArrayList::new));
        if (palabras.size() < 4) return List.of();
        Collections.shuffle(palabras, azar);
        List<Candidato> lista = new ArrayList<>();
        for (int i = 0; i < Math.min(POR_TIPO, palabras.size()); i++) {
            String palabra = palabras.get(i);
            List<String> otras = new ArrayList<>(palabras);
            otras.remove(palabra);
            Collections.shuffle(otras, azar);
            List<String> opciones = new ArrayList<>(otras.subList(0, 3));
            opciones.add(palabra);
            Collections.shuffle(opciones, azar);
            lista.add(new Candidato("escucha:" + palabra,
                    ejercicio(Ejercicio.ESCUCHA_ELIGE, "Escucha y elige la palabra", opciones, palabra)));
        }
        return lista;
    }

    // Una oración con una palabra quitada y dos distractores del mismo texto
    List<Candidato> completa(List<String> oraciones, String texto, Random azar) {
        List<String> candidatas = oraciones.stream().filter(o -> {
            int n = palabras(o).size();
            return n >= 5 && n <= 16;
        }).collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(candidatas, azar);
        List<String> todas = contenido(texto).stream().filter(p -> p.length() >= 4).distinct().toList();
        List<Candidato> lista = new ArrayList<>();
        for (String oracion : candidatas) {
            if (lista.size() >= POR_TIPO) break;
            List<String> posibles = palabras(oracion).stream().filter(p -> esDeContenido(p) && p.length() >= 4).distinct().toList();
            if (posibles.isEmpty()) continue;
            String respuesta = posibles.get(azar.nextInt(posibles.size()));
            Set<String> enLaOracion = new HashSet<>(palabras(oracion));
            List<String> distractores = todas.stream().filter(p -> !enLaOracion.contains(p))
                    .collect(Collectors.toCollection(ArrayList::new));
            if (distractores.size() < 2) continue;
            Collections.shuffle(distractores, azar);
            List<String> opciones = new ArrayList<>(List.of(respuesta, distractores.get(0), distractores.get(1)));
            Collections.shuffle(opciones, azar);
            String conHueco = oracion.replaceFirst("(?<!\\p{L})" + Pattern.quote(respuesta) + "(?!\\p{L})", "____");
            lista.add(new Candidato("completa:" + conHueco, ejercicio(Ejercicio.COMPLETA, conHueco, opciones, respuesta)));
        }
        return lista;
    }

    // Una oración del texto (o una parte separada por comas) con sus palabras desordenadas
    List<Candidato> ordena(List<String> oraciones, int minimo, int maximo, Random azar, Set<String> evitar) {
        List<List<String>> trozos = trozos(oraciones, minimo, maximo);
        trozos.removeIf(ps -> evitar.contains(String.join(" ", ps)));
        Collections.shuffle(trozos, azar);
        return trozos.stream().limit(POR_TIPO).map(ps -> new Candidato("ordena:" + String.join(" ", ps),
                ejercicio(Ejercicio.ORDENA_ORACION, "Ordena la oración", desordenar(ps, azar), String.join(" ", ps)))).toList();
    }

    // Mayúscula al inicio y punto al final: la bien escrita entre tres
    List<Candidato> mayusculaYPunto(List<String> oraciones, Random azar) {
        List<String> buenas = oraciones.stream()
                .filter(o -> o.endsWith(".") && Character.isUpperCase(o.charAt(0)))
                .filter(o -> { int n = palabras(o).size(); return n >= 3 && n <= 8; })
                .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(buenas, azar);
        return buenas.stream().limit(POR_TIPO).map(o -> {
            String sinMayuscula = Character.toLowerCase(o.charAt(0)) + o.substring(1);
            String sinPunto = o.substring(0, o.length() - 1);
            List<String> opciones = new ArrayList<>(List.of(o, sinMayuscula, sinPunto));
            Collections.shuffle(opciones, azar);
            return new Candidato("corrige:" + o, ejercicio(Ejercicio.CORRIGE, "¿Cuál oración está bien escrita?", opciones, o));
        }).toList();
    }

    // Mayúscula con su minúscula, con letras de palabras del texto
    List<Candidato> paresMayuscula(String texto, Random azar) {
        List<String> letras = palabras(texto).stream().map(p -> p.substring(0, 1).toLowerCase())
                .filter(l -> l.matches("[a-zñ]")).distinct().collect(Collectors.toCollection(ArrayList::new));
        if (letras.size() < 4) return List.of();
        Collections.shuffle(letras, azar);
        List<String> pares = letras.subList(0, 4).stream().map(l -> l.toUpperCase() + "=" + l).toList();
        return List.of(new Candidato("pares:mayuscula:" + String.join("", letras.subList(0, 4)),
                pares("Une cada mayúscula con su minúscula", pares)));
    }

    // Dictado: el koala dice una oración del texto y el niño la arma, con palabras parecidas de distractores
    List<Candidato> dictado(List<String> oraciones, String texto, int minimo, int maximo, Random azar) {
        List<List<String>> trozos = trozos(oraciones, minimo, maximo);
        Collections.shuffle(trozos, azar);
        List<String> todas = contenido(texto).stream().distinct().toList();
        List<Candidato> lista = new ArrayList<>();
        for (List<String> ps : trozos) {
            if (lista.size() >= 2) break;
            List<String> distractores = parecidas(ps, todas, azar);
            if (distractores.isEmpty()) continue;
            List<String> fichas = new ArrayList<>(ps);
            fichas.addAll(distractores);
            Collections.shuffle(fichas, azar);
            String oracion = String.join(" ", ps);
            lista.add(new Candidato("dictado:" + oracion, ejercicio(Ejercicio.DICTADO, oracion, fichas, oracion)));
        }
        return lista;
    }

    // Conectores (y, pero, porque, entonces) quitados de una oración del texto
    List<Candidato> completaConector(List<String> oraciones, Random azar) {
        List<Candidato> lista = new ArrayList<>();
        List<String> mezcladas = new ArrayList<>(oraciones);
        Collections.shuffle(mezcladas, azar);
        for (String oracion : mezcladas) {
            if (lista.size() >= 2) break;
            for (String conector : CONECTORES_IV) {
                Matcher m = Pattern.compile("(?<!\\p{L})" + conector + "(?!\\p{L})").matcher(oracion);
                if (!m.find() || m.start() == 0) continue;
                List<String> otros = new ArrayList<>(CONECTORES_IV);
                otros.remove(conector);
                Collections.shuffle(otros, azar);
                List<String> opciones = new ArrayList<>(List.of(conector, otros.get(0), otros.get(1)));
                Collections.shuffle(opciones, azar);
                String conHueco = oracion.substring(0, m.start()) + "____" + oracion.substring(m.end());
                lista.add(new Candidato("conector:" + conHueco, ejercicio(Ejercicio.COMPLETA, conHueco, opciones, conector)));
                break;
            }
        }
        return lista;
    }

    // ---------------- Ciclo V ----------------

    // ¿Aguda, grave o esdrújula? con palabras del texto de 2 o más sílabas
    List<Candidato> clasificaAcento(String texto, Random azar) {
        List<String> palabras = palabras(texto).stream().map(String::toLowerCase).filter(p -> p.length() >= 4)
                .filter(p -> tipoAcento(p) != null).distinct().collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(palabras, azar);
        // Se prefieren las esdrújulas y las que llevan tilde: así no son todas graves
        palabras.sort(Comparator.comparing(p -> !p.matches(".*[áéíóú].*")));
        return palabras.stream().limit(POR_TIPO).map(p -> new Candidato("clasifica:" + p,
                ejercicio(Ejercicio.CLASIFICA, "¿La palabra " + p + " es aguda, grave o esdrújula?",
                        List.of("aguda", "grave", "esdrújula"), tipoAcento(p)))).toList();
    }

    // Palabra con su acentuación: una aguda, una grave y una esdrújula del texto
    List<Candidato> paresAcento(String texto, Random azar) {
        Map<String, List<String>> porTipo = new LinkedHashMap<>();
        for (String p : palabras(texto).stream().map(String::toLowerCase).filter(p -> p.length() >= 4).distinct().toList()) {
            String tipo = tipoAcento(p);
            if (tipo != null) porTipo.computeIfAbsent(tipo, k -> new ArrayList<>()).add(p);
        }
        if (porTipo.size() < 3) return List.of();
        List<String> pares = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : porTipo.entrySet()) {
            List<String> lista = e.getValue();
            pares.add(lista.get(azar.nextInt(lista.size())) + "=" + e.getKey());
        }
        Collections.shuffle(pares, azar);
        return List.of(new Candidato("pares:acento:" + String.join(",", pares),
                pares("Une cada palabra con su acentuación", pares)));
    }

    // Elige la forma correcta: el tiempo lo marca ayer, hoy o mañana
    List<Candidato> conjugacion(Random azar) {
        List<String> verbos = new ArrayList<>(Conjugador.REGULARES);
        verbos.addAll(Conjugador.IRREGULARES);
        Collections.shuffle(verbos, azar);
        List<Candidato> lista = new ArrayList<>();
        for (String verbo : verbos) {
            if (lista.size() >= POR_TIPO) break;
            Tiempo tiempo = Tiempo.values()[azar.nextInt(Tiempo.values().length)];
            Persona persona = Persona.values()[azar.nextInt(Persona.values().length)];
            String correcta = Conjugador.conjugar(verbo, tiempo, persona);
            Set<String> opciones = new LinkedHashSet<>();
            opciones.add(correcta);
            for (Tiempo otro : Tiempo.values()) opciones.add(Conjugador.conjugar(verbo, otro, persona));
            // Si dos tiempos se escriben igual (cantamos, vivimos) no sirve: se busca otro verbo
            if (opciones.size() < 3) continue;
            List<String> mezcladas = new ArrayList<>(opciones);
            Collections.shuffle(mezcladas, azar);
            String cuando = switch (tiempo) {
                case PASADO -> "Ayer";
                case PRESENTE -> "Hoy";
                case FUTURO -> "Mañana";
            };
            String enunciado = "Elige la forma correcta: " + cuando + " " + persona.pronombre + " ____ (" + verbo + ").";
            lista.add(new Candidato("conjuga:" + verbo + ":" + tiempo + ":" + persona,
                    ejercicio(Ejercicio.ELIGE_FORMA, enunciado, mezcladas, correcta)));
        }
        return lista;
    }

    // Verbo en presente con su pasado (él)
    List<Candidato> paresVerbos(Random azar) {
        List<String> verbos = new ArrayList<>(Conjugador.REGULARES);
        verbos.addAll(Conjugador.IRREGULARES);
        Collections.shuffle(verbos, azar);
        List<String> pares = new ArrayList<>();
        Set<String> usadas = new HashSet<>();
        for (String v : verbos) {
            if (pares.size() >= 4) break;
            String presente = Conjugador.conjugar(v, Tiempo.PRESENTE, Persona.EL);
            String pasado = Conjugador.conjugar(v, Tiempo.PASADO, Persona.EL);
            if (!usadas.add(presente) || !usadas.add(pasado)) continue;   // ir y ser comparten "fue"
            pares.add(presente + "=" + pasado);
        }
        return List.of(new Candidato("pares:verbos:" + String.join(",", pares),
                pares("Une cada verbo en presente con su pasado", pares)));
    }

    // ---------------- Ayudas ----------------

    static String tipoAcento(String palabra) {
        Acentuacion.Tipo t = Acentuacion.clasificar(palabra);
        return switch (t) {
            case AGUDA, GRAVE, ESDRUJULA -> t.nombre;
            default -> null;
        };
    }

    private static Ejercicio ejercicio(String tipo, String enunciado, List<String> opciones, String respuesta) {
        return new Ejercicio(0, Ejercicio.ANTES, tipo, enunciado, List.copyOf(opciones), respuesta);
    }

    private static Ejercicio pares(String enunciado, List<String> pares) {
        return ejercicio(Ejercicio.PARES, enunciado, pares, String.join("|", pares));
    }

    // Palabras del texto distintas de las de la oración; primero las que empiezan con la misma letra
    private static List<String> parecidas(List<String> oracion, List<String> todas, Random azar) {
        Set<String> enLaOracion = oracion.stream().map(String::toLowerCase).collect(Collectors.toSet());
        Set<Character> iniciales = oracion.stream().map(p -> Character.toLowerCase(p.charAt(0))).collect(Collectors.toSet());
        List<String> otras = todas.stream().filter(p -> !enLaOracion.contains(p.toLowerCase()))
                .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(otras, azar);
        otras.sort(Comparator.comparing(p -> !iniciales.contains(Character.toLowerCase(p.charAt(0)))));
        return otras.stream().limit(2).toList();
    }

    private static List<List<String>> trozos(List<String> oraciones, int minimo, int maximo) {
        List<List<String>> trozos = new ArrayList<>();
        for (String o : oraciones) agregarSiCabe(trozos, palabras(o), minimo, maximo);
        if (trozos.isEmpty()) {
            for (String o : oraciones) for (String parte : o.split("[,;:]")) agregarSiCabe(trozos, palabras(parte), minimo, maximo);
        }
        return trozos;
    }

    private static void agregarSiCabe(List<List<String>> trozos, List<String> ps, int minimo, int maximo) {
        if (ps.size() >= minimo && ps.size() <= maximo && new HashSet<>(ps).size() > 1) trozos.add(ps);
    }

    static List<String> oraciones(String texto) {
        List<String> oraciones = new ArrayList<>();
        for (String o : texto.trim().split("(?<=[.!?])\\s+")) if (!o.isBlank()) oraciones.add(o.trim());
        return oraciones;
    }

    private static List<String> palabras(String texto) {
        List<String> ps = new ArrayList<>();
        Matcher m = PALABRA.matcher(texto);
        while (m.find()) ps.add(m.group());
        return ps;
    }

    private static List<String> contenido(String texto) {
        return palabras(texto).stream().filter(GeneradorPorCiclo::esDeContenido).toList();
    }

    private static boolean esDeContenido(String palabra) {
        return Character.isLowerCase(palabra.charAt(0)) && !VACIAS.contains(palabra);
    }

    private static List<String> desordenar(List<String> original, Random azar) {
        List<String> copia = new ArrayList<>(original);
        Collections.shuffle(copia, azar);
        if (copia.equals(original) && copia.size() > 1) Collections.rotate(copia, 1);
        return copia;
    }
}
