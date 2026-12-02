package com.proyecto.usuario.docente.almacen;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Biblioteca: saca el texto de unas páginas de un PDF. El resultado es un
 * borrador: en páginas con recuadros o columnas puede salir desordenado, así que
 * el docente siempre lo revisa antes de guardarlo.
 */
@Component
public class ExtractorTexto {

    private static final Logger log = LoggerFactory.getLogger(ExtractorTexto.class);

    // líneas que son solo un número de página o una marca de imprenta
    private static final Pattern SOLO_NUMERO = Pattern.compile("\\d{1,4}");
    // numeración del libro escrita también en letras: "16 dieciséis"
    private static final String UNIDADES = "uno|dos|tres|cuatro|cinco|seis|siete|ocho|nueve";
    private static final Pattern NUMERO_CON_LETRAS = Pattern.compile(
            "[0-9]{1,3} (?:diez|once|doce|trece|catorce|quince|dieci(?:séis|seis|siete|ocho|nueve)"
                    + "|veinte|veinti(?:uno|dós|dos|trés|tres|cuatro|cinco|séis|seis|siete|ocho|nueve)"
                    + "|(?:treinta|cuarenta|cincuenta|sesenta|setenta|ochenta|noventa)(?: y (?:" + UNIDADES + "))?"
                    + "|" + UNIDADES + ")",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern CORTE_DE_PALABRA = Pattern.compile("(\\p{L})-\\n(\\p{Ll})");

    /** @param total páginas que tiene el libro */
    public record Extraccion(String texto, int total) {
    }

    /** Las páginas se cuentan como las muestra el visor de PDF, desde 1. */
    public Extraccion extraer(Path pdf, int desde, int hasta) {
        try (PDDocument documento = Loader.loadPDF(pdf.toFile())) {
            int total = documento.getNumberOfPages();
            if (hasta > total) {
                throw new ReglaNegocioException(
                        "El libro tiene " + total + " páginas: elige entre 1 y " + total,
                        HttpStatus.BAD_REQUEST);
            }
            PDFTextStripper lector = new PDFTextStripper();
            lector.setSortByPosition(true);
            lector.setStartPage(desde);
            lector.setEndPage(hasta);
            return new Extraccion(limpiar(lector.getText(documento)), total);
        } catch (IOException e) {
            log.warn("No se pudo leer el PDF de un libro: {}", e.getMessage());
            throw new ReglaNegocioException(
                    "No se pudo leer el texto de este libro", HttpStatus.BAD_GATEWAY);
        }
    }

    // quita números de página, une palabras cortadas y ordena los espacios
    static String limpiar(String texto) {
        String lineas = Arrays.stream(texto.replace("\r", "").split("\n"))
                .map(linea -> linea.replaceAll("[ \\t\\u00A0]+", " ").trim())
                .filter(linea -> !SOLO_NUMERO.matcher(linea).matches()
                        && !NUMERO_CON_LETRAS.matcher(linea).matches()
                        && !linea.toLowerCase().contains(".indd"))
                .collect(Collectors.joining("\n"));
        return CORTE_DE_PALABRA.matcher(lineas).replaceAll("$1$2")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }
}
