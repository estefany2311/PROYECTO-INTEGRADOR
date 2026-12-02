package com.proyecto.movil.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.proyecto.movil.model.Tarea
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.ui.theme.ColoresAventura
import com.proyecto.movil.view.componentes.BotonAventura
import com.proyecto.movil.view.componentes.CargadorImagenes
import com.proyecto.movil.view.componentes.EstiloBoton
import com.proyecto.movil.view.componentes.Koala
import com.proyecto.movil.viewmodel.TareasUiState

private val ANCHO_MAXIMO = 720.dp

// Pestaña Tareas: todas las tareas del profesor en tarjetas con relieve. Sin ViewModel: para pruebas y Preview
@Composable
fun ContenidoTareas(
    estado: TareasUiState,
    onAbrir: (Tarea) -> Unit,
    onReintentar: () -> Unit,
    urlMiniatura: (Tarea) -> String? = { null }
) {
    Box(Modifier.fillMaxSize().background(ColoresAventura.Cielo), contentAlignment = Alignment.TopCenter) {
        when (estado) {
            TareasUiState.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = ColoresAventura.Turquesa, trackColor = ColoresAventura.Linea, strokeWidth = 7.dp,
                    modifier = Modifier.size(64.dp).testTag("cargando_tareas")
                )
            }
            is TareasUiState.Error -> Aviso(estado.mensaje, "error_tareas") {
                if (estado.puedeReintentar) {
                    BotonAventura(
                        "Intentar de nuevo", onReintentar,
                        Modifier.widthIn(min = 240.dp).testTag("boton_reintentar_tareas"), estilo = EstiloBoton.Alterno
                    )
                }
            }
            is TareasUiState.Lista ->
                if (estado.tareas.isEmpty()) {
                    Aviso("Todavía no tienes tareas de tu profesor.", "sin_tareas") {}
                } else {
                    ListaTareas(estado.tareas, onAbrir, urlMiniatura)
                }
        }
    }
}

@Composable
private fun ListaTareas(tareas: List<Tarea>, onAbrir: (Tarea) -> Unit, urlMiniatura: (Tarea) -> String?) {
    val pendientes = tareas.count { it.esPendiente }
    LazyColumn(
        Modifier.widthIn(max = ANCHO_MAXIMO).fillMaxSize().testTag("lista_tareas"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Tus tareas", fontSize = 26.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TurquesaTexto)
                Text(
                    when (pendientes) {
                        0 -> "No tienes tareas pendientes."
                        1 -> "Tienes 1 tarea pendiente."
                        else -> "Tienes $pendientes tareas pendientes."
                    },
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoSuave,
                    modifier = Modifier.testTag("resumen_tareas")
                )
            }
        }
        items(tareas, key = { it.asignacionId }) { tarea ->
            TarjetaTarea(tarea, urlMiniatura(tarea)) { onAbrir(tarea) }
        }
    }
}

// Colores de cada estado: borde (relieve) y etiqueta
private data class ColoresEstado(val borde: Color, val fondoEtiqueta: Color, val textoEtiqueta: Color)

private fun coloresDe(tarea: Tarea) = when (tarea.estado) {
    Tarea.ENTREGADA -> ColoresEstado(ColoresAventura.TurquesaBorde, Color(0xFFD9F6F3), ColoresAventura.TurquesaTexto)
    Tarea.VENCIDA -> ColoresEstado(ColoresAventura.Gris, ColoresAventura.Bloqueado, ColoresAventura.TextoSuave)
    Tarea.CALIFICADA -> ColoresEstado(ColoresAventura.AzulBorde, Color(0xFFDDF0FC), Color(0xFF0B2A40))
    else -> ColoresEstado(ColoresAventura.AmarilloBorde, ColoresAventura.AmarilloSuave, ColoresAventura.AmarilloTexto)
}

@Composable
private fun TarjetaTarea(tarea: Tarea, miniatura: String?, onClick: () -> Unit) {
    val colores = coloresDe(tarea)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colores.borde)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ColoresAventura.Tarjeta)
            .padding(14.dp)
            .testTag("tarea_${tarea.asignacionId}")
    ) {
        if (miniatura != null) {
            val contexto = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(contexto).data(miniatura).build(),
                contentDescription = null,
                imageLoader = CargadorImagenes.de(contexto),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 84.dp, height = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ColoresAventura.Linea)
                    .testTag("miniatura_tarea_${tarea.asignacionId}")
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                tarea.titulo ?: "Tarea de tu profesor", fontSize = 20.sp, fontWeight = FontWeight.Black,
                color = ColoresAventura.TextoOscuro, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(
                listOfNotNull(tarea.textoTipo, tarea.textoFecha).joinToString(" · "),
                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoSuave
            )
            tarea.textoPreguntas?.let {
                Text(it, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoSuave,
                    modifier = Modifier.testTag("preguntas_tarea_${tarea.asignacionId}"))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            tarea.textoEstado,
            fontSize = 14.sp, fontWeight = FontWeight.Black, color = colores.textoEtiqueta, textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colores.fondoEtiqueta)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("estado_tarea_${tarea.asignacionId}")
        )
    }
}

@Composable
private fun Aviso(mensaje: String, etiqueta: String, boton: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Koala(tamano = 140.dp, saludando = false)
        Spacer(Modifier.height(16.dp))
        Text(
            mensaje, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
            color = ColoresAventura.TextoOscuro, modifier = Modifier.widthIn(max = 520.dp).testTag(etiqueta)
        )
        Spacer(Modifier.height(20.dp))
        boton()
    }
}

private val TAREAS_DE_PRUEBA = listOf(
    Tarea(11, "Caminando por el campo", "lectura", "fragmento", "2026-12-05", "pendiente", 3, 1, null, null, null, null, null),
    Tarea(10, "El aguaje", "oralidad", "fragmento", "2026-11-30", "vencida", 2, 0, null, null, null, null, null),
    Tarea(8, "Las frutas de la Amazonía", "lectura", "fragmento", null, "calificada", 2, 2, 18, "Muy bien", null, null, null)
)

@Preview(name = "Tareas", widthDp = 400, heightDp = 800, showBackground = true)
@Composable
fun ContenidoTareasPreview() = AppMovilTheme(dynamicColor = false) {
    ContenidoTareas(TareasUiState.Lista(TAREAS_DE_PRUEBA), {}, {})
}
