package com.proyecto.usuario.estudiante.service;

import java.util.List;
import java.util.Locale;

// Clasifica una palabra por su sílaba tónica: aguda, grave, esdrújula o sobresdrújula.
// Con tilde manda la tilde; sin tilde, las que terminan en vocal, n o s son graves y las demás, agudas
public final class Acentuacion {

    public enum Tipo {
        MONOSILABA("monosílaba"), AGUDA("aguda"), GRAVE("grave"), ESDRUJULA("esdrújula"), SOBRESDRUJULA("sobresdrújula");

        public final String nombre;

        Tipo(String nombre) {
            this.nombre = nombre;
        }
    }

    private static final String CON_TILDE = "áéíóú";

    private Acentuacion() {}

    public static Tipo clasificar(String palabra) {
        String p = palabra.toLowerCase(Locale.ROOT);
        List<String> silabas = SilabasEspanol.separar(p);
        int n = silabas.size();
        if (n <= 1) return Tipo.MONOSILABA;
        int tonica = -1;
        for (int i = 0; i < n; i++) {
            if (silabas.get(i).chars().anyMatch(c -> CON_TILDE.indexOf(c) >= 0)) tonica = i;
        }
        int desdeElFinal;
        if (tonica >= 0) {
            desdeElFinal = n - 1 - tonica;
        } else {
            char ultima = p.charAt(p.length() - 1);
            desdeElFinal = "aeiouns".indexOf(ultima) >= 0 ? 1 : 0;
        }
        return switch (desdeElFinal) {
            case 0 -> Tipo.AGUDA;
            case 1 -> Tipo.GRAVE;
            case 2 -> Tipo.ESDRUJULA;
            default -> Tipo.SOBRESDRUJULA;
        };
    }
}
