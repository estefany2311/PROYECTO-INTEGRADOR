package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.CompraPremioResponse;
import com.proyecto.usuario.estudiante.dto.PremiosResponse;
import com.proyecto.usuario.estudiante.dto.RachaResponse;
import com.proyecto.usuario.estudiante.dto.TareaResponse;
import com.proyecto.usuario.estudiante.exception.PremioNoDisponibleException;
import com.proyecto.usuario.estudiante.repository.PremioRepository;
import com.proyecto.usuario.estudiante.repository.PremioRepository.Actividad;
import com.proyecto.usuario.estudiante.repository.PremioRepository.Premio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.ToIntFunction;

// Fase 4: hojitas de eucalipto (moneda propia, aparte de los puntos y estrellas del docente),
// insignias por racha, 3 desafíos del día con su cofre y el protector de racha. Fechas en hora de Perú.
// Ningún premio se entrega dos veces: la clave de cada uno es única por alumno
@Service
public class PremioService {

    private static final Logger log = LoggerFactory.getLogger(PremioService.class);
    private static final ZoneId PERU = ZoneId.of("America/Lima");

    public static final int PRECIO_PROTECTOR = 30;
    public static final int HOJAS_COFRE = 15;

    record Meta(int dias, String titulo, int hojas) {}

    static final List<Meta> METAS = List.of(
            new Meta(3, "3 días seguidos", 10),
            new Meta(7, "Una semana", 25),
            new Meta(15, "15 días seguidos", 50),
            new Meta(30, "Un mes", 100));

    record Desafio(String clave, String titulo, int meta, ToIntFunction<Actividad> avance) {}

    static final Desafio LEER = new Desafio("leer", "Lee 1 lectura en voz alta", 1, Actividad::lecturas);
    static final Desafio ESTRELLAS = new Desafio("estrellas", "Gana 3 estrellas", 3, Actividad::estrellas);
    static final Desafio LECCION = new Desafio("leccion", "Completa 1 lección de práctica", 1, Actividad::lecciones);
    static final Desafio PREGUNTAS = new Desafio("preguntas", "Responde las preguntas de una tarea", 1, Actividad::preguntas);
    static final Desafio ESCRIBIR = new Desafio("escribir", "Escribe un texto", 1, Actividad::textos);
    static final Desafio LEER_DOS = new Desafio("leer_dos", "Lee 2 lecturas en voz alta", 2, Actividad::lecturas);
    private static final List<String> ORDEN = List.of("leer", "leer_dos", "estrellas", "leccion", "preguntas", "escribir");

    private final PremioRepository premios;
    private final RachaService rachas;
    private final LeccionService lecciones;
    private final NivelService niveles;
    private final TareaService tareas;
    private final Clock reloj;

    public PremioService(PremioRepository premios, RachaService rachas, LeccionService lecciones,
                         NivelService niveles, TareaService tareas, Clock reloj) {
        this.premios = premios;
        this.rachas = rachas;
        this.lecciones = lecciones;
        this.niveles = niveles;
        this.tareas = tareas;
        this.reloj = reloj;
    }

    public PremiosResponse de(long estudianteId) {
        LocalDate hoy = hoy();
        LocalDateTime ahora = LocalDateTime.now(reloj);
        RachaResponse racha = rachas.de(estudianteId);

        // Insignias que ya alcanzó con su racha (si ya las tenía, no se entregan de nuevo)
        List<String> nuevas = new ArrayList<>();
        for (Meta m : METAS) {
            if (racha.dias() >= m.dias() && premios.otorgar(estudianteId, "insignia", "racha:" + m.dias(), m.hojas(), ahora)) {
                nuevas.add("racha:" + m.dias());
            }
        }

        List<Premio> lista = premios.premios(estudianteId);
        Map<String, Premio> porClave = new HashMap<>();
        lista.forEach(p -> porClave.put(p.clave(), p));
        List<PremiosResponse.Desafio> desafios = desafios(estudianteId, hoy);
        boolean completos = desafios.stream().allMatch(PremiosResponse.Desafio::completo);

        List<PremiosResponse.Insignia> insignias = METAS.stream().map(m -> {
            Premio p = porClave.get("racha:" + m.dias());
            return new PremiosResponse.Insignia("racha:" + m.dias(), m.titulo(), m.dias(), m.hojas(), p != null,
                    p == null || p.creadoEn() == null ? null : p.creadoEn().toLocalDate());
        }).toList();

        return new PremiosResponse(saldo(lista), racha.dias(), racha.practicoHoy(), protectores(lista), PRECIO_PROTECTOR,
                desafios, new PremiosResponse.Cofre(completos, porClave.containsKey("cofre:" + hoy), HOJAS_COFRE),
                insignias, nuevas);
    }

    // El cofre se abre una vez por día, con los 3 desafíos cumplidos
    public CompraPremioResponse abrirCofre(long estudianteId) {
        LocalDate hoy = hoy();
        boolean completos = desafios(estudianteId, hoy).stream().allMatch(PremiosResponse.Desafio::completo);
        if (!completos) throw new PremioNoDisponibleException("Todavía te faltan desafíos de hoy para abrir el cofre");
        boolean nuevo = premios.otorgar(estudianteId, "cofre", "cofre:" + hoy, HOJAS_COFRE, LocalDateTime.now(reloj));
        List<Premio> lista = premios.premios(estudianteId);
        return new CompraPremioResponse(nuevo, nuevo ? HOJAS_COFRE : 0, saldo(lista), protectores(lista));
    }

    // Se compra con hojitas; se puede tener uno guardado a la vez
    public CompraPremioResponse comprarProtector(long estudianteId) {
        List<Premio> lista = premios.premios(estudianteId);
        if (protectores(lista) > 0) throw new PremioNoDisponibleException("Ya tienes un protector guardado");
        if (saldo(lista) < PRECIO_PROTECTOR) {
            throw new PremioNoDisponibleException("Te faltan hojitas: el protector cuesta " + PRECIO_PROTECTOR);
        }
        boolean nuevo = premios.otorgar(estudianteId, "protector", "protector:" + hoy(), -PRECIO_PROTECTOR, LocalDateTime.now(reloj));
        if (!nuevo) throw new PremioNoDisponibleException("Ya compraste un protector hoy");
        List<Premio> despues = premios.premios(estudianteId);
        return new CompraPremioResponse(true, 0, saldo(despues), protectores(despues));
    }

    // 3 desafíos que puede cumplir hoy, elegidos con una semilla de alumno y fecha (iguales todo el día)
    List<PremiosResponse.Desafio> desafios(long estudianteId, LocalDate hoy) {
        List<Desafio> posibles = new ArrayList<>(List.of(LEER, ESTRELLAS));
        if (puede("las lecciones", () -> lecciones.unidades(estudianteId).stream()
                .flatMap(u -> u.lecciones().stream()).anyMatch(l -> !LeccionService.BLOQUEADO.equals(l.estado())))) {
            posibles.add(LECCION);
        }
        if (puede("las tareas", () -> tareas.delAlumno(estudianteId).stream()
                .anyMatch(t -> TareaResponse.PENDIENTE.equals(t.estado()) && t.preguntasTotal() > t.preguntasRespondidas()))) {
            posibles.add(PREGUNTAS);
        }
        if (puede("la escritura", () -> niveles.delTipo(estudianteId, "escritura").stream()
                .anyMatch(n -> !NivelService.BLOQUEADO.equals(n.estado())))) {
            posibles.add(ESCRIBIR);
        }
        Collections.shuffle(posibles, new Random(Objects.hash(estudianteId, hoy.toString())));
        List<Desafio> elegidos = new ArrayList<>(posibles.subList(0, Math.min(3, posibles.size())));
        if (elegidos.size() < 3) elegidos.add(LEER_DOS);
        elegidos.sort(Comparator.comparing(d -> ORDEN.indexOf(d.clave())));

        Actividad hecho = actividad(estudianteId, hoy);
        return elegidos.stream().map(d -> {
            int avance = Math.min(d.avance().applyAsInt(hecho), d.meta());
            return new PremiosResponse.Desafio(d.clave(), d.titulo(), avance, d.meta(), avance >= d.meta());
        }).toList();
    }

    private Actividad actividad(long estudianteId, LocalDate hoy) {
        try {
            return premios.actividad(estudianteId, hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay());
        } catch (RuntimeException e) {
            log.warn("No se pudo leer lo que hizo hoy el alumno {}: {}", estudianteId, e.getMessage());
            return new Actividad(0, 0, 0, 0, 0);
        }
    }

    static int saldo(List<Premio> lista) {
        return Math.max(0, lista.stream().mapToInt(Premio::hojas).sum());
    }

    static int protectores(List<Premio> lista) {
        long comprados = lista.stream().filter(p -> "protector".equals(p.tipo())).count();
        long usados = lista.stream().filter(p -> "protector_usado".equals(p.tipo())).count();
        return (int) Math.max(0, comprados - usados);
    }

    private LocalDate hoy() {
        return LocalDate.now(reloj.withZone(PERU));
    }

    private static boolean puede(String que, BooleanSupplier consulta) {
        try {
            return consulta.getAsBoolean();
        } catch (RuntimeException e) {
            log.warn("No se pudo revisar {} para los desafíos: {}", que, e.getMessage());
            return false;
        }
    }
}
