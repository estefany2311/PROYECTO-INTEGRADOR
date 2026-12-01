package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.EjerciciosNivelResponse;
import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.LecturaNoDisponibleException;
import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.model.TextoParaLeer;
import com.proyecto.usuario.estudiante.repository.EjercicioRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

// Lección del nivel: ejercicios del mismo texto que muestra /lectura.
// Antes de leer: los guardados de la lectura base y los generados del texto (máximo 3).
// Después de leer: las preguntas de comprensión guardadas (máximo 3). La escritura no tiene lección
@Service
public class EjercicioService {

    static final int MAXIMO_POR_MOMENTO = 3;

    private final NivelService niveles;
    private final LecturaService lecturas;
    private final EjercicioRepository guardados;
    private final GeneradorEjercicios generador;

    public EjercicioService(NivelService niveles, LecturaService lecturas, EjercicioRepository guardados,
                            GeneradorEjercicios generador) {
        this.niveles = niveles;
        this.lecturas = lecturas;
        this.guardados = guardados;
        this.generador = generador;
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
        List<Ejercicio> antes = Stream.concat(
                deTabla.stream().filter(e -> Ejercicio.ANTES.equals(e.momento())),
                generador.generar(lectura.texto()).stream()).toList();
        List<Ejercicio> despues = deTabla.stream().filter(e -> Ejercicio.DESPUES.equals(e.momento())).toList();

        List<Ejercicio> ejercicios = new ArrayList<>(numerar(antes));
        ejercicios.addAll(numerar(despues));
        return new EjerciciosNivelResponse(nivelId, lectura.origen(), lectura.lecturaId(), ejercicios);
    }

    private static List<Ejercicio> numerar(List<Ejercicio> lista) {
        List<Ejercicio> numerados = new ArrayList<>();
        for (int i = 0; i < Math.min(lista.size(), MAXIMO_POR_MOMENTO); i++) {
            numerados.add(lista.get(i).conOrden(i + 1));
        }
        return numerados;
    }
}
