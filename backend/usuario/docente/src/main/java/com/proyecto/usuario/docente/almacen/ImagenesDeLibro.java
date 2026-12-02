package com.proyecto.usuario.docente.almacen;

import com.proyecto.usuario.docente.exception.ReglaNegocioException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Biblioteca: convierte una hoja de un libro en imagen y recorta partes de ella.
 * Las medidas de un recorte son fracciones de la hoja (0 a 1), así no dependen
 * del tamaño con el que se vio en pantalla.
 */
@Component
public class ImagenesDeLibro {

    private static final Logger log = LoggerFactory.getLogger(ImagenesDeLibro.class);
    private static final int PPP_VISTA = 100;
    private static final int PPP_RECORTE = 160;
    // suficiente para una tablet sin que la imagen pese demasiado
    static final int ANCHO_MAXIMO_RECORTE = 1000;
    private static final float CALIDAD_JPEG = 0.85f;

    /** @param jpeg la imagen en formato JPEG */
    public record Imagen(byte[] jpeg, int ancho, int alto) {
    }

    /** La hoja completa, para que el docente marque sobre ella. Páginas desde 1. */
    public Imagen hoja(Path pdf, int pagina) {
        return codificar(renderizar(pdf, pagina, PPP_VISTA));
    }

    public Imagen recorte(Path pdf, int pagina, double x, double y, double ancho, double alto) {
        BufferedImage hoja = renderizar(pdf, pagina, PPP_RECORTE);
        int px = (int) Math.floor(x * hoja.getWidth());
        int py = (int) Math.floor(y * hoja.getHeight());
        int pAncho = Math.max(1, Math.min(hoja.getWidth() - px, (int) Math.round(ancho * hoja.getWidth())));
        int pAlto = Math.max(1, Math.min(hoja.getHeight() - py, (int) Math.round(alto * hoja.getHeight())));
        return codificar(reducir(hoja.getSubimage(px, py, pAncho, pAlto), ANCHO_MAXIMO_RECORTE));
    }

    private BufferedImage renderizar(Path pdf, int pagina, int ppp) {
        try (PDDocument documento = Loader.loadPDF(pdf.toFile())) {
            int total = documento.getNumberOfPages();
            if (pagina < 1 || pagina > total) {
                throw new ReglaNegocioException(
                        "El libro tiene " + total + " páginas: elige entre 1 y " + total,
                        HttpStatus.BAD_REQUEST);
            }
            return new PDFRenderer(documento).renderImageWithDPI(pagina - 1, ppp, ImageType.RGB);
        } catch (IOException e) {
            log.warn("No se pudo convertir en imagen una hoja: {}", e.getMessage());
            throw new ReglaNegocioException(
                    "No se pudo mostrar esa hoja del libro", HttpStatus.BAD_GATEWAY);
        }
    }

    // reduce sin deformar; nunca agranda
    static BufferedImage reducir(BufferedImage imagen, int anchoMaximo) {
        int ancho = Math.min(imagen.getWidth(), anchoMaximo);
        int alto = Math.max(1, (int) Math.round(imagen.getHeight() * (ancho / (double) imagen.getWidth())));
        BufferedImage salida = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = salida.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);
        g.drawImage(imagen, 0, 0, ancho, alto, null);
        g.dispose();
        return salida;
    }

    private static Imagen codificar(BufferedImage imagen) {
        ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream salida = ImageIO.createImageOutputStream(bytes)) {
            escritor.setOutput(salida);
            ImageWriteParam parametros = escritor.getDefaultWriteParam();
            parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            parametros.setCompressionQuality(CALIDAD_JPEG);
            escritor.write(null, new IIOImage(imagen, null, null), parametros);
        } catch (IOException e) {
            throw new ReglaNegocioException(
                    "No se pudo preparar la imagen", HttpStatus.INTERNAL_SERVER_ERROR);
        } finally {
            escritor.dispose();
        }
        return new Imagen(bytes.toByteArray(), imagen.getWidth(), imagen.getHeight());
    }
}
