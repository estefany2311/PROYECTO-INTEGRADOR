package com.proyecto.usuario.docente.almacen;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Biblioteca: texto de las páginas elegidas, con un PDF creado para la prueba
class ExtractorTextoTest {

    private final ExtractorTexto extractor = new ExtractorTexto();
    @TempDir Path carpeta;
    private Path pdf;

    @BeforeEach
    void crearPdf() throws IOException {
        pdf = carpeta.resolve("libro.pdf");
        try (PDDocument documento = new PDDocument()) {
            pagina(documento, "El sol brilla.", "7");
            pagina(documento, "Los pollitos comen maiz.", "8");
            documento.addPage(new PDPage()); // página sin texto
            documento.save(pdf.toFile());
        }
    }

    private static void pagina(PDDocument documento, String... lineas) throws IOException {
        PDPage pagina = new PDPage();
        documento.addPage(pagina);
        try (PDPageContentStream contenido = new PDPageContentStream(documento, pagina)) {
            int y = 700;
            for (String linea : lineas) {
                contenido.beginText();
                contenido.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                contenido.newLineAtOffset(72, y);
                contenido.showText(linea);
                contenido.endText();
                y -= 40;
            }
        }
    }

    @Test
    void sacaSoloLasPaginasElegidasSinElNumeroDePagina() {
        ExtractorTexto.Extraccion r = extractor.extraer(pdf, 2, 2);

        assertEquals("Los pollitos comen maiz.", r.texto());
        assertEquals(3, r.total());
    }

    @Test
    void juntaVariasPaginas() {
        String texto = extractor.extraer(pdf, 1, 2).texto();

        assertTrue(texto.contains("El sol brilla."));
        assertTrue(texto.contains("Los pollitos comen maiz."));
    }

    @Test
    void quitaLaNumeracionEscritaEnLetras() {
        String limpio = ExtractorTexto.limpiar(String.join(String.valueOf((char) 10),
                "El sol brilla.", "16 dieciséis", "23 veintitrés", "2 se van"));

        assertEquals(String.join(String.valueOf((char) 10), "El sol brilla.", "2 se van"), limpio);
    }

    @Test
    void unaPaginaSinTextoDaVacio() {
        assertTrue(extractor.extraer(pdf, 3, 3).texto().isEmpty());
    }

    @Test
    void unaPaginaQueNoExisteDa400() {
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> extractor.extraer(pdf, 3, 4));

        assertEquals(HttpStatus.BAD_REQUEST, error.getEstado());
        assertEquals("El libro tiene 3 páginas: elige entre 1 y 3", error.getMessage());
    }

    @Test
    void unArchivoDanadoDa502() throws IOException {
        Path roto = Files.writeString(carpeta.resolve("roto.pdf"), "no es un pdf");

        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(ReglaNegocioException.class,
                () -> extractor.extraer(roto, 1, 1)).getEstado());
    }

    @Test
    void limpiaPalabrasCortadasEspaciosYMarcasDeImprenta() {
        String limpio = ExtractorTexto.limpiar(
                "La   invita-\r\nción llegó.\n18\n\n\n\nlibro.indd 3\nFin.");

        assertEquals("La invitación llegó.\n\nFin.", limpio);
        assertFalse(limpio.contains("18"));
    }
}
