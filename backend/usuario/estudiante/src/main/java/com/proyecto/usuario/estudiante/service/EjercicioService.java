package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.EjerciciosNivelResponse;
import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.LecturaNoDisponibleException;
import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.BancoEjercicioRepository;
import com.proyecto.usuario.estudiante.repository.EjercicioRepository;
import com.proyecto.usuario.estudiante.service.GeneradorPorCiclo.Candidato;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Supplier;

// Lección del nivel: ejercicios del mismo texto que muestra /lectura, según el ciclo del alumno.
// Antes de leer: 4 ejercicios mezclados (del texto y del banco del ciclo), distintos en cada intento
// y sin repetir lo que vio en 7 días. Después de leer: las preguntas de la lectura base (máximo 3).
// La escritura no tiene lección
@Service
public class EjercicioService {

    private static final Logger log = LoggerFactory.getLogger(EjercicioService.class);
    static final int ANTES = 4;
    static final int MAXIMO_DESPUES = 3;

    private final NivelService niveles;
    private final LecturaService lecturas;
    private final EjercicioRepository guardados;
    private final GeneradorPorCiclo generador;
    private final BancoEjercicioRepository banco;
    private final Clock reloj;

    public EjercicioService(NivelService niveles, LecturaService lecturas, EjercicioRepository guardados,
                            GeneradorPorCiclo generador, BancoEjercicioRepository banco, Clock reloj) {
        this.niveles = niveles;
        this.lecturas = lecturas;
        this.guardados = guardados;
        this.generador = generador;
        this.banco = banco;
        this.reloj = reloj;
    }

    public EjerciciosNivelResponse delNivel(long estudianteId, int nivelId) {
        NivelDetalleResponse nivel = niveles.detalle(estudianteId, nivelId);   // 404 o 403 si no puede entrar
        if ("escritura".equals(nivel.tipoReto())) return EjerciciosNivelResponse.vacio(nivelId);

        LecturaNivelResponse lectura;
        try {
            lectura = lecturas.lecturaDelNivel(estudianteId, nivelId);
        } catch (LecturaNoDisponibleException e) {
            return EjerciciosNivelResponse.vacio(nivelId);   // sin texto no hay lección; la app va a la lectura
        }

        List<Ejercicio> deTabla = TextoParaLeer.BASE.equals(lectura.origen())
                ? guardados.deLecturaBase(lectura.lecturaId()) : List.of();

        int grado = leer("el grado", () -> banco.gradoDe(estudianteId).orElse(lectura.grado()), lectura.grado());
        int ciclo = GeneradorPorCiclo.cicloDe(grado);
        int intento = leer("los intentos", () -> banco.intentos(estudianteId, nivelId), 0);
        Random azar = new Random(semilla(estudianteId, nivelId, intento));

        // Los del texto y los del banco se mezclan juntos: dentro de cada tipo cualquiera puede salir primero
        List<Candidato> candidatos = new ArrayList<>(generador.candidatos(lectura.texto(), ciclo, azar));
        candidatos.addAll(leer("el banco", () -> banco.deCiclo(ciclo), List.of()));
        Collections.shuffle(candidatos, azar);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        Set<String> vistos = leer("lo visto", () -> banco.vistosDesde(estudianteId, ahora.minusDays(7)), Set.of());

        List<Candidato> elegidos = MezcladorEjercicios.elegir(candidatos, vistos, ANTES, azar);
        try {
            banco.registrarVistos(estudianteId, elegidos.stream().map(Candidato::clave).toList(), ahora);
        } catch (RuntimeException e) {
            log.warn("No se pudo guardar lo que vio el alumno {}: {}", estudianteId, e.getMessage());
        }

        List<Ejercicio> antes = new ArrayList<>(deTabla.stream().filter(e -> Ejercicio.ANTES.equals(e.momento())).toList());
        elegidos.forEach(c -> antes.add(c.ejercicio()));
        List<Ejercicio> despues = deTabla.stream().filter(e -> Ejercicio.DESPUES.equals(e.momento())).toList();

        List<Ejercicio> ejercicios = new ArrayList<>(numerar(antes, ANTES));
        ejercicios.addAll(numerar(despues, MAXIMO_DESPUES));
        return new EjerciciosNivelResponse(nivelId, lectura.origen(), lectura.lecturaId(), ejercicios);
    }

    // Alumno + nivel + número de intento: cambia en cada intento, pero es fija para probarla
    static long semilla(long estudianteId, int nivelId, int intento) {
        return Objects.hash(estudianteId, nivelId, intento);
    }

    // Las tablas nuevas o las de Noemí pueden fallar: la lección sigue con lo que haya, con aviso en el log
    private static <T> T leer(String que, Supplier<T> lectura, T siFalla) {
        try {
            return lectura.get();
        } catch (RuntimeException e) {
            log.warn("No se pudo leer {} para la lección: {}", que, e.getMessage());
            return siFalla;
        }
    }

    private static List<Ejercicio> numerar(List<Ejercicio> lista, int maximo) {
        List<Ejercicio> numerados = new ArrayList<>();
        for (int i = 0; i < Math.min(lista.size(), maximo); i++) {
            numerados.add(lista.get(i).conOrden(i + 1));
        }
        return numerados;
    }
}
