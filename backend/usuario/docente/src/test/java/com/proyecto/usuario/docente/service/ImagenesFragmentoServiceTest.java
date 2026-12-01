package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.model.Asignacion;
import com.proyecto.usuario.docente.model.FragmentoDocente;
import com.proyecto.usuario.docente.model.FragmentoImagen;
import com.proyecto.usuario.docente.repository.AsignacionRepository;
import com.proyecto.usuario.docente.repository.FragmentoDocenteRepository;
import com.proyecto.usuario.docente.repository.FragmentoImagenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Biblioteca: cada uno ve solo las imágenes que le tocan
@ExtendWith(MockitoExtension.class)
class ImagenesFragmentoServiceTest {

    @Mock FragmentoDocenteRepository fragmentoRepository;
    @Mock FragmentoImagenRepository imagenRepository;
    @Mock AsignacionRepository asignacionRepository;
    @InjectMocks ImagenesFragmentoService service;

    private static final FragmentoImagen IMAGEN =
            new FragmentoImagen(30L, (short) 1, 8, "mediana", 400, 200, new byte[]{7, 8});

    private static Asignacion tarea(Long fragmentoId) {
        Asignacion tarea = mock(Asignacion.class);
        when(tarea.getFragmentoId()).thenReturn(fragmentoId);
        return tarea;
    }

    @Test
    void elDocenteVeLaImagenDeSuFragmento() {
        when(fragmentoRepository.findByIdAndDocenteId(30L, 15L))
                .thenReturn(Optional.of(mock(FragmentoDocente.class)));
        when(imagenRepository.findByIdAndFragmentoId(4L, 30L)).thenReturn(Optional.of(IMAGEN));

        assertArrayEquals(new byte[]{7, 8}, service.delDocente(15L, 30L, 4L));
    }

    @Test
    void elFragmentoDeOtroDocenteDa404() {
        when(fragmentoRepository.findByIdAndDocenteId(30L, 16L)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ReglaNegocioException.class,
                () -> service.delDocente(16L, 30L, 4L)).getEstado());
        verifyNoInteractions(imagenRepository);
    }

    @Test
    void elAlumnoVeLaImagenDeSuTarea() {
        Asignacion tarea = tarea(30L);
        when(asignacionRepository.findByIdAndEstudianteId(40L, 5L)).thenReturn(Optional.of(tarea));
        when(imagenRepository.findByIdAndFragmentoId(4L, 30L)).thenReturn(Optional.of(IMAGEN));

        assertArrayEquals(new byte[]{7, 8}, service.delAlumno(5L, 40L, 4L));
    }

    @Test
    void laTareaDeOtroAlumnoDa404() {
        when(asignacionRepository.findByIdAndEstudianteId(40L, 6L)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ReglaNegocioException.class,
                () -> service.delAlumno(6L, 40L, 4L)).getEstado());
        verifyNoInteractions(imagenRepository);
    }

    @Test
    void unaImagenDeOtroFragmentoDa404() {
        Asignacion tarea = tarea(31L);
        when(asignacionRepository.findByIdAndEstudianteId(40L, 5L)).thenReturn(Optional.of(tarea));
        when(imagenRepository.findByIdAndFragmentoId(4L, 31L)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ReglaNegocioException.class,
                () -> service.delAlumno(5L, 40L, 4L)).getEstado());
    }
}
