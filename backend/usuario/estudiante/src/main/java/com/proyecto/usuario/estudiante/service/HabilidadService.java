package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.HabilidadResponse;
import com.proyecto.usuario.estudiante.repository.BancoEjercicioRepository;
import com.proyecto.usuario.estudiante.repository.LeccionRepository;
import com.proyecto.usuario.estudiante.repository.LeccionRepository.EstrellasTema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// "Mis habilidades" en Logros: una barra por competencia de Comunicación, de 0 a 100.
// Lectura en voz alta: precisión promedio de sus últimas lecturas. Las demás: estrellas de las lecciones
// de sus temas (sobre 3 por lección). Escritura: niveles de escritura del mapa y lecciones de conectores
@Service
public class HabilidadService {

    private static final Logger log = LoggerFactory.getLogger(HabilidadService.class);

    private final LeccionRepository lecciones;
    private final BancoEjercicioRepository banco;

    public HabilidadService(LeccionRepository lecciones, BancoEjercicioRepository banco) {
        this.lecciones = lecciones;
        this.banco = banco;
    }

    public List<HabilidadResponse> deAlumno(long estudianteId) {
        int grado = leer("el grado", () -> banco.gradoDe(estudianteId).orElse(1), 1);
        int ciclo = GeneradorPorCiclo.cicloDe(grado);
        Map<String, EstrellasTema> temas = leer("las lecciones", () -> lecciones.estrellasPorTema(estudianteId, grado), Map.of());
        int lectura = leer("las lecturas", () -> lecciones.precisionLecturas(estudianteId).orElse(0), 0);
        int[] escritura = leer("la escritura", () -> lecciones.escritura(estudianteId), new int[]{0, 0});

        List<HabilidadResponse> barras = new ArrayList<>();
        barras.add(new HabilidadResponse("lectura", "Lectura en voz alta", acotar(lectura), true, null));
        barras.add(new HabilidadResponse("comprension", "Comprensión", porcentaje(temas, "comprension"), true, null));
        barras.add(ciclo == 5
                ? new HabilidadResponse("verbos", "Verbos", porcentaje(temas, "verbos"), true, null)
                : new HabilidadResponse("verbos", "Verbos", 0, false, "Desde 5.º grado"));
        barras.add(new HabilidadResponse("ortografia", "Ortografía y tildes",
                porcentaje(temas, "tildes", "mayuscula_punto", "signos"), true, null));
        barras.add(new HabilidadResponse("vocabulario", "Vocabulario",
                porcentaje(temas, "silabas", "rima", "sinonimos", "plural_genero", "palabras", "escucha"), true, null));
        barras.add(new HabilidadResponse("escritura", "Escritura", escritura(escritura, temas), true, null));
        return barras;
    }

    // Estrellas ganadas sobre las posibles (3 por lección) en esos temas
    static int porcentaje(Map<String, EstrellasTema> temas, String... claves) {
        int estrellas = 0;
        int lecciones = 0;
        for (String clave : claves) {
            EstrellasTema t = temas.get(clave);
            if (t == null) continue;
            estrellas += t.estrellas();
            lecciones += t.lecciones();
        }
        return lecciones == 0 ? 0 : acotar(Math.round(estrellas * 100f / (3f * lecciones)));
    }

    // Mitad niveles de escritura completados y mitad lecciones de conectores (si las dos existen)
    static int escritura(int[] niveles, Map<String, EstrellasTema> temas) {
        List<Integer> partes = new ArrayList<>();
        if (niveles[1] > 0) partes.add(Math.round(niveles[0] * 100f / niveles[1]));
        if (temas.containsKey("conectores")) partes.add(porcentaje(temas, "conectores"));
        return partes.isEmpty() ? 0 : acotar((int) Math.round(partes.stream().mapToInt(Integer::intValue).average().orElse(0)));
    }

    private static int acotar(int valor) {
        return Math.max(0, Math.min(100, valor));
    }

    private static <T> T leer(String que, Supplier<T> lectura, T siFalla) {
        try {
            return lectura.get();
        } catch (RuntimeException e) {
            log.warn("No se pudo leer {} para Mis habilidades: {}", que, e.getMessage());
            return siFalla;
        }
    }
}
