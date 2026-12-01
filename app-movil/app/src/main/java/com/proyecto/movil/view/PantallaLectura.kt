package com.proyecto.movil.view

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.movil.R
import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.ui.theme.ColoresAventura
import com.proyecto.movil.viewmodel.LecturaUiState
import com.proyecto.movil.view.componentes.BotonAventura
import com.proyecto.movil.view.componentes.EstiloBoton
import com.proyecto.movil.view.componentes.Koala
import com.proyecto.movil.viewmodel.LecturaViewModel
import com.proyecto.movil.viewmodel.ImagenesViewModel
import com.proyecto.movil.viewmodel.ResumenPreguntasViewModel
import com.proyecto.movil.model.ImagenFragmento
import com.proyecto.movil.view.componentes.ImagenesFragmento


@Composable
fun PantallaLectura(
    nivelId: Int,
    onVolver: () -> Unit,
    onGrabar: (LecturaNivel) -> Unit,
    onPreguntas: (LecturaNivel) -> Unit = {},
    // Pestaña Tareas: se carga el texto de esa tarea en vez del nivel
    asignacionId: Long? = null,
    viewModel: LecturaViewModel = viewModel(),
    imagenesViewModel: ImagenesViewModel = viewModel(),
    resumenViewModel: ResumenPreguntasViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val indice by viewModel.indiceTamano.collectAsStateWithLifecycle()
    val imagenes by imagenesViewModel.imagenes.collectAsStateWithLifecycle()
    val resumen by resumenViewModel.resumen.collectAsStateWithLifecycle()

    LaunchedEffect(nivelId, asignacionId) {
        if (asignacionId != null) viewModel.cargarTarea(asignacionId) else viewModel.cargar(nivelId)
    }
    // Solo un fragmento asignado puede traer imágenes; se piden aparte y nunca frenan la lectura
    val lectura = (estado as? LecturaUiState.Exito)?.lectura
    LaunchedEffect(lectura?.origen, lectura?.asignacionId) {
        if (lectura != null) {
            val tarea = lectura.asignacionId.takeIf { lectura.origen == LecturaNivel.ORIGEN_FRAGMENTO }
            imagenesViewModel.cargar(tarea)
            // Para saber si la tarea tiene preguntas (si no tiene, no se muestra "Responder preguntas")
            tarea?.let { resumenViewModel.cargar(it) }
        }
    }

    ContenidoLectura(
        estado = estado,
        onVolver = onVolver,
        onGrabar = onGrabar,
        onReintentar = viewModel::reintentar,
        onPreguntas = onPreguntas,
        tamanoLetra = LecturaViewModel.TAMANOS_LETRA[indice],
        puedeAchicar = indice > 0,
        puedeAgrandar = indice < LecturaViewModel.TAMANOS_LETRA.lastIndex,
        onAchicar = viewModel::achicarLetra,
        onAgrandar = viewModel::agrandarLetra,
        imagenes = imagenes,
        tienePreguntas = (resumen?.total ?: 0) > 0
    )
}

// Sin ViewModel: para @Preview y para las pruebas de T-312
@Composable
fun ContenidoLectura(
    estado: LecturaUiState,
    onVolver: () -> Unit,
    onGrabar: (LecturaNivel) -> Unit,
    onReintentar: () -> Unit,
    tamanoLetra: Int = 32,
    puedeAchicar: Boolean = true,
    puedeAgrandar: Boolean = true,
    onAchicar: () -> Unit = {},
    onAgrandar: () -> Unit = {},
    onPreguntas: (LecturaNivel) -> Unit = {},
    imagenes: List<ImagenFragmento> = emptyList(),
    // false: la tarea no tiene preguntas (o todavía no se sabe) y no se muestra "Responder preguntas"
    tienePreguntas: Boolean = true
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(ColoresAventura.Cielo)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BotonAventura(
                "←  Volver", onVolver, Modifier.width(150.dp).testTag("boton_volver_lectura"),
                estilo = EstiloBoton.Secundario
            )
            Spacer(Modifier.weight(1f))
            // T-311: tamaño de letra (solo cuando hay texto que leer)
            if (estado is LecturaUiState.Exito) {
                BotonTamano("A−", "Letra más pequeña", puedeAchicar, onAchicar, "boton_letra_menos")
                Spacer(Modifier.width(10.dp))
                BotonTamano("A+", "Letra más grande", puedeAgrandar, onAgrandar, "boton_letra_mas")
            }
        }
        Spacer(Modifier.height(12.dp))

        when (estado) {
            is LecturaUiState.Cargando ->
                CircularProgressIndicator(
                    color = ColoresAventura.Turquesa, trackColor = ColoresAventura.Linea, strokeWidth = 7.dp,
                    modifier = Modifier.padding(48.dp).size(64.dp).testTag("cargando_lectura")
                )
            is LecturaUiState.Exito ->
                TextoParaLeer(estado.lectura, tamanoLetra, imagenes, tienePreguntas, { onPreguntas(estado.lectura) }) { onGrabar(estado.lectura) }
            is LecturaUiState.Error -> MensajeError(estado, onReintentar, onVolver)
        }
    }
}

@Composable
private fun BotonTamano(texto: String, descripcion: String, habilitado: Boolean, onClick: () -> Unit, tag: String) {
    BotonAventura(
        texto, onClick,
        Modifier
            .width(80.dp)
            .semantics { contentDescription = descripcion }
            .testTag(tag),
        estilo = EstiloBoton.Secundario,
        enabled = habilitado
    )
}

// El texto ocupa el espacio libre y se desliza solo él; el botón de grabar queda fijo abajo
@Composable
private fun ColumnScope.TextoParaLeer(
    lectura: LecturaNivel,
    tamanoLetra: Int,
    imagenes: List<ImagenFragmento>,
    tienePreguntas: Boolean,
    onPreguntas: () -> Unit,
    onGrabar: () -> Unit
) {
    val desplazamiento = rememberScrollState()
    Column(
        Modifier.widthIn(max = 720.dp).fillMaxWidth().weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Koala(tamano = 64.dp, saludando = false, soloCara = true)
            Spacer(Modifier.width(10.dp))
            Text(
                "Lee el texto en voz alta",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                color = ColoresAventura.TurquesaTexto
            )
        }
        if (lectura.asignadaPorDocente) {
            Spacer(Modifier.height(12.dp))
            EtiquetaTareaProfesor(lectura.fechaLimiteCorta)
        }
        Spacer(Modifier.height(18.dp))
        // Tarjeta blanca con borde y relieve abajo, como el resto de la app
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(28.dp))
                .background(ColoresAventura.Linea)
                .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 6.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color.White)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(desplazamiento)
                    .padding(horizontal = 28.dp, vertical = 24.dp)
                    .testTag("texto_lectura")
            ) {
                // Imágenes que el docente recortó del libro, arriba del texto (se deslizan con él)
                if (imagenes.isNotEmpty()) {
                    ImagenesFragmento(imagenes)
                    Spacer(Modifier.height(20.dp))
                }
                // El título no pasa de 34 sp y tiene su propio interlineado: si ocupa dos líneas no se montan
                val tamanoTitulo = minOf(tamanoLetra, 34)
                Text(
                    lectura.titulo,
                    fontSize = tamanoTitulo.sp,
                    lineHeight = (tamanoTitulo * 1.3f).sp,
                    fontWeight = FontWeight.Black,
                    color = ColoresAventura.Turquesa
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    lectura.texto,
                    fontSize = tamanoLetra.sp,
                    lineHeight = (tamanoLetra * 1.5f).sp,      // interlineado amplio en todos los tamaños
                    color = ColoresAventura.TextoOscuro,
                    modifier = Modifier.testTag("cuerpo_lectura")
                )
            }
            AvisoSigueLeyendo(desplazamiento, Modifier.align(Alignment.BottomCenter))
        }
        Spacer(Modifier.height(20.dp))
        // Botón grande: lo siguiente es grabar su lectura (US-11)
        BotonAventura(
            "Estoy listo, grabar", onGrabar,
            Modifier.fillMaxWidth().testTag("boton_grabar"),
            estilo = EstiloBoton.Alterno
        ) {
            Icon(painterResource(R.drawable.ic_microfono), contentDescription = null, tint = EstiloBoton.Alterno.texto, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(12.dp))
            Text("Estoy listo, grabar", fontSize = 24.sp, fontWeight = FontWeight.Black, color = EstiloBoton.Alterno.texto)
        }
        // Fragmento asignado por el docente: puede responder sus preguntas antes o después de leer
        if (lectura.origen == LecturaNivel.ORIGEN_FRAGMENTO && lectura.asignacionId != null && tienePreguntas) {
            Spacer(Modifier.height(12.dp))
            BotonAventura(
                "Responder preguntas", onPreguntas,
                Modifier.fillMaxWidth().testTag("boton_preguntas_lectura"), estilo = EstiloBoton.Secundario
            )
        }
    }
}

// Etiqueta pequeña cuando el texto es una tarea que dejó el docente; con su plazo si lo tiene
@Composable
fun EtiquetaTareaProfesor(fechaLimiteCorta: String?, modifier: Modifier = Modifier) {
    val texto = if (fechaLimiteCorta != null) "Tarea de tu profesor · hasta el $fechaLimiteCorta" else "Tarea de tu profesor"
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(ColoresAventura.AmarilloSuave)
            .border(2.dp, ColoresAventura.AmarilloBorde, RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("etiqueta_tarea_profesor")
    ) {
        Text(texto, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = ColoresAventura.AmarilloTexto)
    }
}

// T-311: si queda texto más abajo, una franja suave avisa que se puede deslizar
@Composable
private fun AvisoSigueLeyendo(desplazamiento: ScrollState, modifier: Modifier = Modifier) {
    if (!desplazamiento.canScrollForward) return
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0f), Color.White)))
            .padding(top = 28.dp, bottom = 10.dp)
            .testTag("aviso_sigue_leyendo"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "Desliza para seguir leyendo ↓",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = ColoresAventura.TextoOscuro.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun MensajeError(estado: LecturaUiState.Error, onReintentar: () -> Unit, onVolver: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(top = 32.dp)
    ) {
        Koala(tamano = 140.dp, saludando = false)
        Spacer(Modifier.height(16.dp))
        Text(
            estado.mensaje,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            color = ColoresAventura.TextoOscuro,
            modifier = Modifier.testTag("error_lectura")
        )
        Spacer(Modifier.height(24.dp))
        if (estado.puedeReintentar) {
            BotonAventura(
                "Intentar de nuevo", onReintentar,
                Modifier.fillMaxWidth().testTag("boton_reintentar_lectura"), estilo = EstiloBoton.Alterno
            )
        } else {
            BotonAventura("Volver", onVolver, Modifier.fillMaxWidth(), estilo = EstiloBoton.Secundario)
        }
    }
}

private val LECTURA_DE_PRUEBA = LecturaNivel(
    1, 3, "El koala Kiko",
    "Había una vez un koala llamado Kiko que vivía en un árbol muy alto. " +
        "Todas las mañanas leía un libro con sus amigos del bosque. " +
        "Un día encontró un libro nuevo debajo de una hoja grande. " +
        "Tenía dibujos de ríos, montañas y estrellas. Kiko lo leyó en voz alta para todos sus amigos, " +
        "y desde entonces cada tarde se reúnen bajo el árbol para escuchar un cuento.",
    2, "basica", false
)

@Preview(name = "Lectura · 32 sp", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun PantallaLecturaPreview() {
    AppMovilTheme(dynamicColor = false) {
        ContenidoLectura(LecturaUiState.Exito(LECTURA_DE_PRUEBA), onVolver = {}, onGrabar = {}, onReintentar = {})
    }
}

// Texto largo con la letra más grande: aparece el aviso para seguir leyendo
@Preview(name = "Lectura · 44 sp (texto largo)", widthDp = 400, heightDp = 800, showBackground = true)
@Composable
fun PantallaLecturaGrandePreview() {
    AppMovilTheme(dynamicColor = false) {
        ContenidoLectura(
            LecturaUiState.Exito(LECTURA_DE_PRUEBA), onVolver = {}, onGrabar = {}, onReintentar = {},
            tamanoLetra = 44, puedeAgrandar = false
        )
    }
}

// Tarea del docente con plazo: aparece la etiqueta amarilla arriba del texto
@Preview(name = "Lectura · tarea del profesor", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun PantallaLecturaTareaPreview() {
    AppMovilTheme(dynamicColor = false) {
        ContenidoLectura(
            LecturaUiState.Exito(LECTURA_DE_PRUEBA.copy(asignadaPorDocente = true, fechaLimite = "2026-12-05")),
            onVolver = {}, onGrabar = {}, onReintentar = {}
        )
    }
}
