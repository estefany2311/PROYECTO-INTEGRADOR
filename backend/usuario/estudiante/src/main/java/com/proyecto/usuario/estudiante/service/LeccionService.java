package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.LeccionEjerciciosResponse;
import com.proyecto.usuario.estudiante.dto.ResultadoLeccionResponse;
import com.proyecto.usuario.estudiante.dto.UnidadResponse;
import com.proyecto.usuario.estudiante.exception.LeccionBloqueadaException;
import com.proyecto.usuario.estudiante.exception.LeccionNoEncontradaException;
import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.repository.BancoEjercicioRepository;
import com.proyecto.usuario.estudiante.repository.LeccionRepository;
import com.proyecto.usuario.estudiante.repository.LeccionRepository.Fila;
import com.proyecto.usuario.estudiante.repository.NivelRepository;
import com.proyecto.usuario.estudiante.service.GeneradorPorCiclo.Candidato;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Supplier;

// Unidades de práctica (secciones 2 en adelante del camino). Se abren en orden: la primera lección
// cuando el alumno completa los niveles del mapa (Unidad 1) y cada lección al completar la anterior.
// Cada lección mezcla ejercicios del tema de su unidad con repaso del ciclo, sin repetir lo visto
@Service
public class LeccionService {

    private static final Logger log = LoggerFactory.getLogger(LeccionService.class);

    public static final String BLOQUEADO = "bloqueado";
    public static final String DESBLOQUEADO = "desbloqueado";
    public static final String COMPLETADO = "completado";
    static final int DEL_TEMA = 3;

    private final LeccionRepository lecciones;
    private final NivelRepository niveles;
    private final BancoEjercicioRepository banco;
    private final GeneradorPorCiclo generador;
    private final Clock reloj;

    public LeccionService(LeccionRepository lecciones, NivelRepository niveles, BancoEjercicioRepository banco,
                          GeneradorPorCiclo generador, Clock reloj) {
        this.lecciones = lecciones;
        this.niveles = niveles;
        this.banco = banco;
        this.generador = generador;
        this.reloj = reloj;
    }

    public List<UnidadResponse> unidades(long estudianteId) {
        List<Fila> filas = lecciones.delGrado(estudianteId, grado(estudianteId));
        Map<Long, String> estados = estados(filas, niveles.mapaCompleto(estudianteId));
        Map<Long, List<UnidadResponse.Leccion>> porUnidad = new LinkedHashMap<>();
        Map<Long, Fila> primeraDeUnidad = new LinkedHashMap<>();
        for (Fila f : filas) {
            primeraDeUnidad.putIfAbsent(f.unidadId(), f);
            porUnidad.computeIfAbsent(f.unidadId(), k -> new ArrayList<>()).add(new UnidadResponse.Leccion(
                    f.leccionId(), f.orden(), f.titulo(), estados.get(f.leccionId()), f.estrellas() == null ? 0 : f.estrellas()));
        }
        return primeraDeUnidad.values().stream()
                .map(f -> new UnidadResponse(f.unidadId(), f.unidadOrden(), f.unidadTitulo(), f.tema(), porUnidad.get(f.unidadId())))
                .toList();
    }

    // En orden: completada, la siguiente desbloqueada y las demás bloqueadas. La primera necesita el mapa completo
    static Map<Long, String> estados(List<Fila> filas, boolean mapaCompleto) {
        Map<Long, String> estados = new LinkedHashMap<>();
        boolean abierta = mapaCompleto;
        for (Fila f : filas) {
            if (f.completada()) {
                estados.put(f.leccionId(), COMPLETADO);
                abierta = true;
            } else if (abierta) {
                estados.put(f.leccionId(), DESBLOQUEADO);
                abierta = false;
            } else {
                estados.put(f.leccionId(), BLOQUEADO);
            }
        }
        return estados;
    }

    public LeccionEjerciciosResponse ejercicios(long estudianteId, long leccionId) {
        int grado = grado(estudianteId);
        Fila leccion = abierta(estudianteId, grado, leccionId).leccion();
        int ciclo = GeneradorPorCiclo.cicloDe(grado);
        String texto = String.join(" ", leer("los textos base", () -> lecciones.textosBase(grado), List.of()));
        Random azar = new Random(Objects.hash(estudianteId, "leccion", leccionId, leccion.intentos()));

        List<Candidato> tema = delTema(leccion.tema(), ciclo, grado, texto, azar);
        List<Candidato> repaso = new ArrayList<>(generador.candidatos(texto, ciclo, azar));
        repaso.addAll(leer("el banco", () -> banco.deCiclo(ciclo), List.of()));
        LocalDateTime ahora = LocalDateTime.now(reloj);
        Set<String> vistos = leer("lo visto", () -> banco.vistosDesde(estudianteId, ahora.minusDays(7)), Set.of());

        List<Candidato> elegidos = MezcladorEjercicios.leccion(tema, repaso, vistos, leccion.cantidad(), DEL_TEMA, azar);
        try {
            banco.registrarVistos(estudianteId, elegidos.stream().map(Candidato::clave).toList(), ahora);
        } catch (RuntimeException e) {
            log.warn("No se pudo guardar lo que vio el alumno {}: {}", estudianteId, e.getMessage());
        }
        List<Ejercicio> ejercicios = new ArrayList<>();
        for (int i = 0; i < elegidos.size(); i++) ejercicios.add(elegidos.get(i).ejercicio().conOrden(i + 1));
        return new LeccionEjerciciosResponse(leccionId, leccion.titulo(), leccion.unidadTitulo(), ejercicios);
    }

    // Lo que trabaja cada unidad: del banco del ciclo y, cuando se puede, armado con las lecturas base del grado
    List<Candidato> delTema(String tema, int ciclo, int grado, String texto, Random azar) {
        List<String> oraciones = GeneradorPorCiclo.oraciones(texto);
        List<Candidato> lista = new ArrayList<>();
        switch (tema) {
            case "silabas" -> lista.addAll(generador.formaLaPalabra(texto, 2, 3, azar));
            case "escucha" -> {
                lista.addAll(generador.escuchaYElige(texto, azar));
                lista.addAll(generador.dictado(oraciones, texto, 3, 6, azar));
            }
            case "mayuscula_punto" -> {
                lista.addAll(delBanco(ciclo, "mayuscula_punto"));
                lista.addAll(generador.mayusculaYPunto(oraciones, azar));
                lista.addAll(generador.paresMayuscula(texto, azar));
            }
            case "rima" -> lista.addAll(delBanco(ciclo, "rima"));
            case "plural_genero" -> lista.addAll(delBanco(ciclo, "singular_plural", "masculino_femenino"));
            case "sinonimos" -> lista.addAll(delBanco(ciclo, "sinonimos_antonimos"));
            case "signos" -> lista.addAll(delBanco(ciclo, "signos"));
            case "conectores" -> {
                lista.addAll(delBanco(ciclo, "conectores"));
                if (ciclo == 4) lista.addAll(generador.completaConector(oraciones, azar));
            }
            case "verbos" -> {
                lista.addAll(delBanco(ciclo, "verbos"));
                lista.addAll(generador.conjugacion(azar));
                lista.addAll(generador.paresVerbos(azar));
            }
            case "tildes" -> {
                lista.addAll(delBanco(ciclo, "tildes"));
                lista.addAll(generador.clasificaAcento(texto, azar));
                lista.addAll(generador.paresAcento(texto, azar));
            }
            case "palabras" -> lista.addAll(delBanco(ciclo, "categorias", "comparacion_metafora"));
            case "comprension" -> {
                lista.addAll(leer("las preguntas base", () -> lecciones.preguntasBase(grado), List.of()));
                if (ciclo == 3) lista.addAll(generador.completa(oraciones, texto, azar));
                if (ciclo == 4) lista.addAll(delBanco(ciclo, "causa_efecto"));
                if (ciclo == 5) lista.addAll(delBanco(ciclo, "hecho_opinion", "idea_principal"));
            }
            default -> log.warn("Tema de lección desconocido: {}", tema);
        }
        return lista;
    }

    public ResultadoLeccionResponse resultado(long estudianteId, long leccionId, int aciertos) {
        int grado = grado(estudianteId);
        Abierta abierta = abierta(estudianteId, grado, leccionId);
        Fila leccion = abierta.leccion();
        int total = leccion.cantidad();
        int bien = Math.max(0, Math.min(aciertos, total));
        int estrellas = estrellasPara(bien, total);
        lecciones.guardarResultado(estudianteId, leccionId, bien, estrellas, LocalDateTime.now(reloj));

        boolean completada = estrellas >= 1;
        // Se abre la siguiente solo la primera vez que la completa
        Fila siguiente = null;
        if (completada && !leccion.completada()) {
            int i = abierta.filas().indexOf(leccion);
            if (i + 1 < abierta.filas().size()) siguiente = abierta.filas().get(i + 1);
        }
        int mejores = Math.max(leccion.estrellas() == null ? 0 : leccion.estrellas(), estrellas);
        return new ResultadoLeccionResponse(leccionId, bien, total, estrellas, completada || leccion.completada(), mejores,
                siguiente == null ? null : siguiente.leccionId(), siguiente == null ? null : siguiente.titulo());
    }

    // 3 estrellas desde el 90 %, 2 desde el 70 % y 1 desde la mitad; con 1 o más se completa
    static int estrellasPara(int aciertos, int total) {
        if (total <= 0) return 0;
        double nota = (double) aciertos / total;
        if (nota >= 0.9) return 3;
        if (nota >= 0.7) return 2;
        if (nota >= 0.5) return 1;
        return 0;
    }

    private record Abierta(Fila leccion, List<Fila> filas) {}

    // La lección del grado del alumno y que ya se abrió; si no, 404 o 403
    private Abierta abierta(long estudianteId, int grado, long leccionId) {
        List<Fila> filas = lecciones.delGrado(estudianteId, grado);
        Fila leccion = filas.stream().filter(f -> f.leccionId() == leccionId).findFirst()
                .orElseThrow(LeccionNoEncontradaException::new);
        if (BLOQUEADO.equals(estados(filas, niveles.mapaCompleto(estudianteId)).get(leccionId))) {
            throw new LeccionBloqueadaException();
        }
        return new Abierta(leccion, filas);
    }

    private int grado(long estudianteId) {
        return banco.gradoDe(estudianteId).orElseThrow(LeccionNoEncontradaException::new);
    }

    private List<Candidato> delBanco(int ciclo, String... temas) {
        return leer("el banco", () -> banco.deTemas(ciclo, List.of(temas)), List.of());
    }

    private static <T> T leer(String que, Supplier<T> lectura, T siFalla) {
        try {
            return lectura.get();
        } catch (RuntimeException e) {
            log.warn("No se pudo leer {} para la lección: {}", que, e.getMessage());
            return siFalla;
        }
    }
}
