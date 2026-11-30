package com.proyecto.usuario.docente.service;

import com.proyecto.usuario.docente.almacen.AlmacenLibros;
import com.proyecto.usuario.docente.almacen.ExtractorTexto;
import com.proyecto.usuario.docente.dto.LibroResponse;
import com.proyecto.usuario.docente.dto.TextoLibroResponse;
import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import com.proyecto.usuario.docente.repository.LibroRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;

/** Biblioteca: libros oficiales del Minedu disponibles para el docente. */
@Service
public class BibliotecaService {

    private final LibroRepository libroRepository;

    static final int MAXIMO_PAGINAS = 10;

    private final AlmacenLibros almacen;
    private final ExtractorTexto extractor;

    public BibliotecaService(LibroRepository libroRepository, AlmacenLibros almacen,
                             ExtractorTexto extractor) {
        this.libroRepository = libroRepository;
        this.almacen = almacen;
        this.extractor = extractor;
    }

    /** Borrador del texto de unas páginas, para que el docente lo revise. */
    public TextoLibroResponse texto(Long libroId, int desde, int hasta) {
        validarRango(desde, hasta);
        var extraccion = extractor.extraer(pdf(libroId), desde, hasta);
        String aviso = extraccion.texto().isEmpty()
                ? "Estas páginas no tienen texto que se pueda copiar (pueden ser imágenes). Escríbelo a mano."
                : "";
        return new TextoLibroResponse(desde, hasta, extraccion.total(), extraccion.texto(), aviso);
    }

    static void validarRango(int desde, int hasta) {
        if (desde < 1 || hasta < desde) {
            throw new ReglaNegocioException(
                    "Revisa las páginas: la primera es la 1 y la última no puede ser menor",
                    HttpStatus.BAD_REQUEST);
        }
        if (hasta - desde + 1 > MAXIMO_PAGINAS) {
            throw new ReglaNegocioException(
                    "Puedes elegir hasta " + MAXIMO_PAGINAS + " páginas a la vez",
                    HttpStatus.BAD_REQUEST);
        }
    }

    /** Copia local del PDF de un libro, para leerlo dentro del portal. */
    public Path pdf(Long libroId) {
        String url = libroRepository.urlPdf(libroId)
                .orElseThrow(() -> new ReglaNegocioException(
                        "El libro no existe o no tiene PDF", HttpStatus.NOT_FOUND));
        return almacen.obtener(url);
    }

    public List<LibroResponse> libros(Integer grado) {
        if (grado != null && (grado < 1 || grado > 6)) {
            throw new ReglaNegocioException("El grado debe estar entre 1 y 6", HttpStatus.BAD_REQUEST);
        }
        return libroRepository.listar(grado);
    }
}
