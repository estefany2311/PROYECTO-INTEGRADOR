package com.proyecto.usuario.docente.almacen;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Biblioteca: la hoja como imagen y sus recortes
class ImagenesDeLibroTest {

    private final ImagenesDeLibro imagenes = new ImagenesDeLibro();
    private Path pdf;

    // una hoja de 500 x 700 puntos, blanca, con la mitad izquierda pintada de rojo
    @BeforeEach
    void crearPdf(@TempDir Path carpeta) throws IOException {
        pdf = carpeta.resolve("libro.pdf");
        try (PDDocument documento = new PDDocument()) {
            PDPage hoja = new PDPage(new PDRectangle(500, 700));
            documento.addPage(hoja);
            try (PDPageContentStream dibujo = new PDPageContentStream(documento, hoja)) {
                dibujo.setNonStrokingColor(Color.RED);
                dibujo.addRect(0, 0, 250, 700);
                dibujo.fill();
            }
            documento.save(pdf.toFile());
        }
    }

    private static BufferedImage leer(ImagenesDeLibro.Imagen imagen) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(imagen.jpeg()));
    }

    private static Color centro(BufferedImage imagen) {
        return new Color(imagen.getRGB(imagen.getWidth() / 2, imagen.getHeight() / 2));
    }

    @Test
    void laHojaSaleComoImagenConLaMismaForma() throws IOException {
        ImagenesDeLibro.Imagen hoja = imagenes.hoja(pdf, 1);

        BufferedImage leida = leer(hoja);
        assertEquals(hoja.ancho(), leida.getWidth());
        assertEquals(500.0 / 700.0, hoja.ancho() / (double) hoja.alto(), 0.01);
    }

    @Test
    void elRecorteTraeSoloLaParteMarcada() throws IOException {
        Color izquierda = centro(leer(imagenes.recorte(pdf, 1, 0.1, 0.1, 0.3, 0.3)));
        Color derecha = centro(leer(imagenes.recorte(pdf, 1, 0.6, 0.1, 0.3, 0.3)));

        assertTrue(izquierda.getRed() > 200 && izquierda.getGreen() < 60);
        assertTrue(derecha.getGreen() > 200);
    }

    @Test
    void unRecorteGrandeSeReduceSinDeformarse() {
        ImagenesDeLibro.Imagen toda = imagenes.recorte(pdf, 1, 0, 0, 1, 1);

        assertEquals(ImagenesDeLibro.ANCHO_MAXIMO_RECORTE, toda.ancho());
        assertEquals(1400, toda.alto(), 3);
    }

    @Test
    void unaPaginaQueNoExisteDa400() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ReglaNegocioException.class,
                () -> imagenes.hoja(pdf, 2)).getEstado());
    }
}
