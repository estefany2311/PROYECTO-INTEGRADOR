package com.proyecto.usuario.estudiante.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// Separa una palabra en sílabas con las reglas del español: ch, ll y rr van juntas; qu y gu (antes de e, i)
// son una sola consonante; los grupos como pl, br o tr no se separan; diptongos y hiatos según las vocales
public final class SilabasEspanol {

    private static final String VOCALES = "aeiouáéíóúü";
    private static final String FUERTES = "aeoáéóíú";      // las débiles con tilde (í, ú) forman hiato
    private static final Set<String> GRUPOS = Set.of(
            "pl", "bl", "fl", "cl", "gl", "kl", "pr", "br", "fr", "cr", "gr", "kr", "tr", "dr");

    private SilabasEspanol() {}

    public static List<String> separar(String palabra) {
        String p = palabra.toLowerCase(Locale.ROOT);
        List<String> unidades = unidades(p);
        if (unidades.isEmpty()) return List.of();

        // Núcleos: grupos de vocales seguidas, cortados donde hay hiato
        List<int[]> nucleos = new ArrayList<>();          // [inicio, fin) en unidades
        int i = 0;
        while (i < unidades.size()) {
            if (!esVocal(unidades, i)) { i++; continue; }
            int inicio = i;
            i++;
            while (i < unidades.size() && esVocal(unidades, i) && !hiato(unidades.get(i - 1), unidades.get(i))) i++;
            nucleos.add(new int[]{inicio, i});
        }
        if (nucleos.isEmpty()) return List.of(palabra);

        // Dónde empieza cada sílaba, según las consonantes entre dos núcleos
        List<Integer> cortes = new ArrayList<>();
        cortes.add(0);
        for (int n = 1; n < nucleos.size(); n++) {
            int finAnterior = nucleos.get(n - 1)[1];
            int inicioSiguiente = nucleos.get(n)[0];
            int consonantes = inicioSiguiente - finAnterior;
            int corte;
            if (consonantes <= 1) {
                corte = finAnterior;                                   // V-CV y V-V
            } else {
                String ultimas = unidades.get(inicioSiguiente - 2) + unidades.get(inicioSiguiente - 1);
                corte = GRUPOS.contains(ultimas) ? inicioSiguiente - 2 : inicioSiguiente - 1;
            }
            cortes.add(corte);
        }

        List<String> silabas = new ArrayList<>();
        for (int c = 0; c < cortes.size(); c++) {
            int desde = cortes.get(c);
            int hasta = c + 1 < cortes.size() ? cortes.get(c + 1) : unidades.size();
            silabas.add(String.join("", unidades.subList(desde, hasta)));
        }
        return silabas;
    }

    // Letras agrupadas: ch, ll, rr, qu y gu (antes de e, i) cuentan como una consonante
    private static List<String> unidades(String p) {
        List<String> u = new ArrayList<>();
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (!Character.isLetter(c)) continue;
            char sig = i + 1 < p.length() ? p.charAt(i + 1) : ' ';
            char despues = i + 2 < p.length() ? p.charAt(i + 2) : ' ';
            if ((c == 'c' && sig == 'h') || (c == 'l' && sig == 'l') || (c == 'r' && sig == 'r')
                    || (c == 'q' && sig == 'u')
                    || (c == 'g' && sig == 'u' && "eéií".indexOf(despues) >= 0)) {
                u.add("" + c + sig);
                i++;
            } else {
                u.add(String.valueOf(c));
            }
        }
        return u;
    }

    // La y es vocal solo si no va seguida de vocal (rey, hoy, y)
    private static boolean esVocal(List<String> u, int i) {
        String s = u.get(i);
        if (s.length() != 1) return false;
        char c = s.charAt(0);
        if (c == 'y') return i + 1 >= u.size() || !esVocalSimple(u.get(i + 1));
        return VOCALES.indexOf(c) >= 0;
    }

    private static boolean esVocalSimple(String s) {
        return s.length() == 1 && VOCALES.indexOf(s.charAt(0)) >= 0;
    }

    // Dos fuertes seguidas, o una débil con tilde junto a otra vocal, van en sílabas distintas
    private static boolean hiato(String a, String b) {
        char x = a.charAt(0), y = b.charAt(0);
        boolean fuerteX = FUERTES.indexOf(x) >= 0, fuerteY = FUERTES.indexOf(y) >= 0;
        return (fuerteX && fuerteY) || x == y;
    }
}
