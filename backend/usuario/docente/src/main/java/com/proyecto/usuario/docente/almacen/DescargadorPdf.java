package com.proyecto.usuario.docente.almacen;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;

/** Biblioteca: abre el contenido de un PDF remoto (en las pruebas se simula). */
public interface DescargadorPdf {

    InputStream abrir(URI direccion) throws IOException;
}
