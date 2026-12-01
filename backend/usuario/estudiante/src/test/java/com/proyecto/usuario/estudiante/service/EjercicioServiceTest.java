package com.proyecto.usuario.estudiante.service;

import com.proyecto.usuario.estudiante.dto.EjerciciosNivelResponse;
import com.proyecto.usuario.estudiante.dto.LecturaNivelResponse;
import com.proyecto.usuario.estudiante.dto.NivelDetalleResponse;
import com.proyecto.usuario.estudiante.exception.LecturaNoDisponibleException;
import com.proyecto.usuario.estudiante.exception.NivelBloqueadoException;
import com.proyecto.usuario.estudiante.model.Ejercicio;
import com.proyecto.usuario.estudiante.repository.BancoEjercicioRepository;
import com.proyecto.usuario.estudiante.repository.EjercicioRepository;
import com.proyecto.usuario.estudiante.service.GeneradorPorCiclo.Candidato;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Qué ejercicios recibe el alumno en cada nivel: según su ciclo, mezclados, distintos en cada intento y sin repetir
class EjercicioServiceTest {

    private static final String TEXTO_2 = "Para preparar una rica limonada necesitas cuatro limones, un litro de agua fría, "
            + "azúcar y una jarra. Primero, pide ayuda a un adulto para cortar los limones por la mitad. Luego, exprime "
            + "los limones dentro de la jarra con cuidado. Después, agrega el agua y dos cucharadas de azúcar. Mueve todo "
            + "con una cuchara grande hasta que el azúcar desaparezca. Por último, prueba la limonada.";
    private static final String TEXTO_4 = "El viernes pasado, los estudiantes de cuarto grado inauguraron una pequeña "
            + "biblioteca en el patio de la escuela. La idea nació porque muchos compañeros no tenían libros en casa. "
            + "Las familias donaron cuentos y revistas, pero faltaba un estante. Entonces algunos padres construyeron "
            + "un estante de madera con techo para protegerlo de la lluvia. Ahora cualquier estudiante puede tomar un "
            + "libro en el recreo y devolverlo al terminar la tarde.";
    private static final String TEXTO_6 = "Hace miles de años, los pueblos andinos descubrieron que una pequeña planta "
            + "de las alturas producía granos muy nutritivos. Esa planta es la quinua, que todavía hoy se cultiva en el "
            + "Perú. La quinua resiste condiciones difíciles: crece en suelos pobres, soporta heladas y puede vivir con "
            + "poca agua. Sus granos contienen proteínas de buena calidad, fibra y minerales como el hierro. Antes de "
            + "cocinarla, es necesario lavarla bien, porque sus granos están cubiertos por una sustancia amarga llamada "
            + "saponina. Con la quinua se preparan sopas, guisos, ensaladas, panes y hasta postres. Conocer su historia "
            + "nos ayuda a valorar el saber de nuestros antepasados.";

    private NivelService niveles;
    private LecturaService lecturas;
    private EjercicioRepository guardados;
    private BancoEjercicioRepository banco;
    private EjercicioService service;

    @BeforeEach
    void preparar() {
        niveles = mock(NivelService.class);
        lecturas = mock(LecturaService.class);
        guardados = mock(EjercicioRepository.class);
        banco = mock(BancoEjercicioRepository.class);
        service = new EjercicioService(niveles, lecturas, guardados, new GeneradorPorCiclo(), banco,
                Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZoneId.of("America/Lima")));
        when(niveles.detalle(7L, 1)).thenReturn(new NivelDetalleResponse(1, 1, "Primeros pasos", "lectura", "", "desbloqueado", 0));
        when(banco.vistosDesde(anyLong(), any())).thenReturn(Set.of());
        when(banco.deCiclo(anyInt())).thenReturn(List.of());
    }

    private void alumno(int grado, String texto, String origen, int intento) {
        when(banco.gradoDe(7L)).thenReturn(Optional.of(grado));
        when(banco.intentos(7L, 1)).thenReturn(intento);
        when(lecturas.lecturaDelNivel(7L, 1)).thenReturn(new LecturaNivelResponse(
                1, 21L, "Texto", texto, grado, "basica", false, origen, null));
    }

    private List<Ejercicio> antes(EjerciciosNivelResponse r) {
        return r.ejercicios().stream().filter(e -> "antes".equals(e.momento())).toList();
    }

    private static Ejercicio pregunta(int orden) {
        return new Ejercicio(orden, "despues", Ejercicio.OPCION_MULTIPLE, "¿Pregunta " + orden + "?", List.of("a", "b", "c"), "b");
    }

    @Test
    void unaLecturaBaseTraeCuatroAntesYSusPreguntasDespues() {
        alumno(2, TEXTO_2, "base", 0);
        when(guardados.deLecturaBase(21L)).thenReturn(List.of(pregunta(1), pregunta(2)));

        EjerciciosNivelResponse r = service.delNivel(7L, 1);

        assertEquals(4, antes(r).size());
        assertEquals(List.of(1, 2, 3, 4), antes(r).stream().map(Ejercicio::orden).toList());
        assertEquals(List.of("¿Pregunta 1?", "¿Pregunta 2?"),
                r.ejercicios().stream().filter(e -> "despues".equals(e.momento())).map(Ejercicio::enunciado).toList());
    }

    @Test
    void conLaMismaSemillaSalenLosMismosEjercicios() {
        alumno(6, TEXTO_6, "lectura", 2);

        assertEquals(service.delNivel(7L, 1), service.delNivel(7L, 1));
    }

    @Test
    void enIntentosDistintosSalenEjerciciosDistintos() {
        alumno(6, TEXTO_6, "lectura", 0);
        List<Ejercicio> primero = antes(service.delNivel(7L, 1));
        when(banco.intentos(7L, 1)).thenReturn(1);
        List<Ejercicio> segundo = antes(service.delNivel(7L, 1));

        assertNotEquals(primero, segundo);
    }

    // Un banco chico de ciclo IV (en la base son 90): con el texto alcanza para dos lecciones sin repetir
    private static List<Candidato> bancoCicloIV() {
        List<Candidato> lista = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            lista.add(new Candidato("banco:" + i, new Ejercicio(0, "antes", Ejercicio.PARES, "Une cada palabra con su plural " + i,
                    List.of("flor=flores", "pez=peces", "luz=luces"), "flor=flores|pez=peces|luz=luces")));
            lista.add(new Candidato("banco:" + (10 + i), new Ejercicio(0, "antes", Ejercicio.OPCION_MULTIPLE, "¿Cuál es la causa? " + i,
                    List.of("a", "b", "c"), "a")));
        }
        return lista;
    }

    @SuppressWarnings("unchecked")
    @Test
    void noRepiteLoQueYaVioMientrasHayaOtros() {
        alumno(4, TEXTO_4, "lectura", 0);
        when(banco.deCiclo(4)).thenReturn(bancoCicloIV());
        ArgumentCaptor<Collection<String>> claves = ArgumentCaptor.forClass(Collection.class);

        service.delNivel(7L, 1);
        verify(banco).registrarVistos(eq(7L), claves.capture(), any());
        Set<String> vistas = new HashSet<>(claves.getValue());
        assertEquals(4, vistas.size());

        when(banco.vistosDesde(anyLong(), any())).thenReturn(vistas);
        service.delNivel(7L, 1);
        verify(banco, times(2)).registrarVistos(eq(7L), claves.capture(), any());
        Set<String> nuevas = new HashSet<>(claves.getValue());

        assertTrue(Collections.disjoint(vistas, nuevas), "se repitió: " + nuevas);
    }

    @Test
    void cadaCalentamientoMezclaAlMenosTresTiposSinRepetirSeguidos() {
        for (Object[] caso : new Object[][]{{2, TEXTO_2}, {4, TEXTO_4}, {6, TEXTO_6}}) {
            for (int intento = 0; intento < 4; intento++) {
                alumno((int) caso[0], (String) caso[1], "lectura", intento);
                List<String> tipos = antes(service.delNivel(7L, 1)).stream().map(Ejercicio::tipo).toList();

                assertTrue(new HashSet<>(tipos).size() >= 3, "grado " + caso[0] + ": " + tipos);
                for (int i = 1; i < tipos.size(); i++) {
                    assertNotEquals(tipos.get(i - 1), tipos.get(i), "grado " + caso[0] + ": " + tipos);
                }
            }
        }
    }

    @Test
    void unAlumnoDeSextoNoRecibeSilabasSimples() {
        for (int intento = 0; intento < 6; intento++) {
            alumno(6, TEXTO_6, "lectura", intento);
            List<Ejercicio> ejercicios = antes(service.delNivel(7L, 1));

            assertTrue(ejercicios.stream().noneMatch(e -> Ejercicio.FORMA_PALABRA.equals(e.tipo())), ejercicios.toString());
            assertTrue(ejercicios.stream().noneMatch(e -> Ejercicio.ESCUCHA_ELIGE.equals(e.tipo())));
        }
    }

    @Test
    void desdeTerceroFormaLaPalabraUsaTresOMasSilabas() {
        for (int intento = 0; intento < 6; intento++) {
            alumno(4, TEXTO_4, "lectura", intento);
            antes(service.delNivel(7L, 1)).stream().filter(e -> Ejercicio.FORMA_PALABRA.equals(e.tipo()))
                    .forEach(e -> assertTrue(e.opciones().size() >= 3, e.toString()));
        }
    }

    @Test
    void usaElBancoDeSuCiclo() {
        alumno(6, TEXTO_6, "lectura", 0);

        service.delNivel(7L, 1);

        verify(banco).deCiclo(5);
    }

    @Test
    void siElBancoFallaIgualHayLeccionConElTexto() {
        alumno(4, TEXTO_4, "lectura", 0);
        when(banco.deCiclo(anyInt())).thenThrow(new RuntimeException("relation \"banco_ejercicio\" does not exist"));
        doThrow(new RuntimeException("sin tabla")).when(banco).registrarVistos(anyLong(), any(), any());

        assertFalse(antes(service.delNivel(7L, 1)).isEmpty());
    }

    @Test
    void elBancoEntraEnLaMezcla() {
        alumno(2, TEXTO_2, "lectura", 0);
        when(banco.deCiclo(3)).thenReturn(List.of(new Candidato("banco:1", new Ejercicio(0, "antes", Ejercicio.PARES,
                "Une las palabras que riman", List.of("gato=pato", "sol=col"), "gato=pato|sol=col"))));
        boolean salio = false;
        for (int intento = 0; intento < 10 && !salio; intento++) {
            when(banco.intentos(7L, 1)).thenReturn(intento);
            salio = antes(service.delNivel(7L, 1)).stream().anyMatch(e -> "Une las palabras que riman".equals(e.enunciado()));
        }
        assertTrue(salio);
    }

    @Test
    void laEscrituraNoTieneLeccion() {
        when(niveles.detalle(7L, 2)).thenReturn(new NivelDetalleResponse(2, 2, "Palabras nuevas", "escritura", "", "desbloqueado", 0));

        assertTrue(service.delNivel(7L, 2).ejercicios().isEmpty());
        verifyNoInteractions(lecturas);
    }

    @Test
    void sinTextoQueLeerNoHayEjercicios() {
        when(lecturas.lecturaDelNivel(7L, 1)).thenThrow(new LecturaNoDisponibleException());

        EjerciciosNivelResponse r = service.delNivel(7L, 1);

        assertTrue(r.ejercicios().isEmpty());
        assertNull(r.origen());
    }

    @Test
    void unNivelBloqueadoNoDaEjercicios() {
        when(niveles.detalle(7L, 4)).thenThrow(new NivelBloqueadoException("Primeros pasos"));

        assertThrows(NivelBloqueadoException.class, () -> service.delNivel(7L, 4));
    }
}
