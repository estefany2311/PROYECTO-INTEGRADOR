package com.proyecto.movil.view

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.movil.R
import com.proyecto.movil.model.LecturaNivel
import com.proyecto.movil.model.PreguntaTarea
import com.proyecto.movil.model.TareaPreguntas
import com.proyecto.movil.model.fechaCorta
import com.proyecto.movil.model.resumen
import com.proyecto.movil.model.textoFaltan
import com.proyecto.movil.model.ImagenFragmento
import com.proyecto.movil.view.componentes.ImagenesFragmento
import com.proyecto.movil.viewmodel.ImagenesViewModel
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.ui.theme.ColoresAventura
import com.proyecto.movil.view.componentes.BotonAventura
import com.proyecto.movil.view.componentes.EstiloBoton
import com.proyecto.movil.view.componentes.Koala
import com.proyecto.movil.viewmodel.AvisoPregunta
import com.proyecto.movil.viewmodel.PreguntasUiState
import com.proyecto.movil.viewmodel.PreguntasViewModel

// Lo que la pantalla puede pedirle al ViewModel (así las pruebas usan la parte sin estado)
data class AccionesPreguntas(
    val onVolver: () -> Unit = {},
    val onReintentar: () -> Unit = {},
    val onEscribir: (Long, String) -> Unit = { _, _ -> },
    val onEnviarTexto: (Long) -> Unit = {},
    val onGrabar: (Long) -> Unit = {},
    val onTerminar: () -> Unit = {},
    val onEscuchar: (Long) -> Unit = {},
    val onEnviarAudio: (Long) -> Unit = {}
)

@Composable
fun PantallaPreguntas(
    asignacionId: Long,
    nivelId: Int,
    onVolver: () -> Unit,
    sinGrabacion: Boolean = false,      // tarea de solo preguntas: se entrega al responderlas todas
    viewModel: PreguntasViewModel = viewModel(),
    imagenesViewModel: ImagenesViewModel = viewModel()
) {
    LaunchedEffect(asignacionId) {
        viewModel.cargar(asignacionId, nivelId, sinGrabacion)
        imagenesViewModel.cargar(asignacionId)
    }
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val imagenes by imagenesViewModel.imagenes.collectAsStateWithLifecycle()

    // El micrófono casi siempre ya está permitido por la lectura; si no, se pide al tocar "Grabar"
    val contexto = LocalContext.current
    var pendiente by remember { mutableStateOf<Long?>(null) }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        pendiente?.let { if (concedido) viewModel.grabar(it) }
        pendiente = null
    }

    ContenidoPreguntas(
        estado,
        AccionesPreguntas(
            onVolver = onVolver,
            onReintentar = viewModel::reintentar,
            onEscribir = viewModel::escribir,
            onEnviarTexto = viewModel::enviarTexto,
            onGrabar = { id ->
                if (tienePermisoMicrofono(contexto)) viewModel.grabar(id)
                else { pendiente = id; permiso.launch(Manifest.permission.RECORD_AUDIO) }
            },
            onTerminar = viewModel::terminarGrabacion,
            onEscuchar = viewModel::escuchar,
            onEnviarAudio = viewModel::enviarAudio
        ),
        imagenes
    )
}

@Composable
fun ContenidoPreguntas(
    estado: PreguntasUiState,
    acciones: AccionesPreguntas,
    imagenes: List<ImagenFragmento> = emptyList()
) {
    Column(Modifier.fillMaxSize().background(ColoresAventura.Cielo)) {
        Row(
            Modifier.fillMaxWidth().background(ColoresAventura.Tarjeta).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val grabando = (estado as? PreguntasUiState.Lista)?.grabando != null
            TextButton(onClick = acciones.onVolver, enabled = !grabando, modifier = Modifier.testTag("boton_volver_preguntas")) {
                Text("←  Volver", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = ColoresAventura.TextoSuave)
            }
            Text(
                "Preguntas de tu profesor",
                fontSize = 20.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(end = 48.dp)
            )
        }
        when (estado) {
            PreguntasUiState.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = ColoresAventura.Turquesa, trackColor = ColoresAventura.Linea, strokeWidth = 7.dp,
                    modifier = Modifier.size(64.dp).testTag("cargando_preguntas")
                )
            }
            is PreguntasUiState.Error -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Koala(tamano = 120.dp, saludando = false, soloCara = true)
                Spacer(Modifier.height(12.dp))
                Text(
                    estado.mensaje, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                    color = ColoresAventura.TextoOscuro, modifier = Modifier.testTag("error_preguntas")
                )
                Spacer(Modifier.height(20.dp))
                BotonAventura(
                    "Intentar de nuevo", acciones.onReintentar,
                    Modifier.widthIn(min = 240.dp).testTag("boton_reintentar_preguntas"), estilo = EstiloBoton.Alterno
                )
            }
            is PreguntasUiState.Lista -> ListaPreguntas(estado, acciones, imagenes)
        }
    }
}

@Composable
private fun ListaPreguntas(estado: PreguntasUiState.Lista, acciones: AccionesPreguntas, imagenes: List<ImagenFragmento>) {
    val tarea = estado.tarea
    val resumen = tarea.resumen()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val ancho = Modifier.widthIn(max = 720.dp).fillMaxWidth()

        tarea.nota?.let { TarjetaNota(it, tarea.comentario, ancho) }
        when {
            !tarea.abierta -> Franja(
                tarea.motivoCierre?.takeIf { it.isNotBlank() } ?: "Ya no se pueden enviar respuestas.",
                Color(0xFFFDE2E1), ColoresAventura.Rojo, ancho.testTag("tarea_cerrada")
            )
            resumen.total > 0 && resumen.faltan > 0 -> Franja(
                textoFaltan(resumen.faltan) + (tarea.fechaLimite?.let { " · hasta el ${fechaCorta(it)}" } ?: ""),
                ColoresAventura.AmarilloSuave, ColoresAventura.AmarilloTexto, ancho.testTag("faltan_preguntas")
            )
            resumen.total > 0 -> Franja(
                "¡Respondiste todas! Puedes corregirlas mientras la tarea siga abierta.",
                Color(0xFFD9F6F3), ColoresAventura.TurquesaTexto, ancho.testTag("todas_respondidas")
            )
        }

        // Imágenes del fragmento arriba del texto
        ImagenesFragmento(imagenes, ancho)
        estado.lectura?.let { TextoFragmento(it, ancho) }

        if (tarea.lista.isEmpty()) {
            Text(
                "Esta lectura no tiene preguntas.", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                color = ColoresAventura.TextoSuave, modifier = Modifier.testTag("sin_preguntas")
            )
        }
        tarea.lista.forEach { pregunta ->
            TarjetaPregunta(pregunta, estado, tarea.abierta, acciones, ancho)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun TarjetaPregunta(
    pregunta: PreguntaTarea,
    estado: PreguntasUiState.Lista,
    abierta: Boolean,
    acciones: AccionesPreguntas,
    modifier: Modifier
) {
    val id = pregunta.preguntaId
    val enviando = estado.enviando == id
    val ocupado = estado.enviando != null || (estado.grabando != null && estado.grabando != id)
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ColoresAventura.Tarjeta)
            .border(2.dp, if (pregunta.respondida) ColoresAventura.Turquesa else ColoresAventura.Linea, RoundedCornerShape(20.dp))
            .padding(16.dp)
            .testTag("pregunta_$id"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(if (pregunta.respondida) ColoresAventura.Turquesa else ColoresAventura.Amarillo),
                contentAlignment = Alignment.Center
            ) {
                if (pregunta.respondida) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = "Respondida", tint = Color.White, modifier = Modifier.size(20.dp))
                } else {
                    Text("${pregunta.orden}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = ColoresAventura.AmarilloTexto)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(pregunta.enunciado, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = ColoresAventura.TextoOscuro)
                Text(
                    when {
                        pregunta.respondida && pregunta.esAudio -> "Respondida con tu voz"
                        pregunta.respondida -> "Respondida"
                        pregunta.esAudio -> "Responde con tu voz"
                        else -> "Responde escribiendo"
                    },
                    fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    color = if (pregunta.respondida) ColoresAventura.TurquesaTexto else ColoresAventura.TextoSuave,
                    modifier = Modifier.testTag("estado_pregunta_$id")
                )
            }
        }

        if (pregunta.esAudio) {
            RespuestaAudio(pregunta, estado, abierta, ocupado, enviando, acciones)
        } else {
            val texto = estado.borradores[id] ?: pregunta.respuestaTexto ?: ""
            OutlinedTextField(
                value = texto,
                onValueChange = { acciones.onEscribir(id, it) },
                enabled = abierta && !enviando,
                placeholder = { Text("Escribe tu respuesta aquí", fontSize = 18.sp) },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, color = ColoresAventura.TextoOscuro),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ColoresAventura.Naranja, unfocusedBorderColor = ColoresAventura.Linea,
                    focusedContainerColor = ColoresAventura.Tarjeta, unfocusedContainerColor = ColoresAventura.Tarjeta
                ),
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("respuesta_$id")
            )
            if (abierta) {
                val cambio = estado.borradores[id] != null && estado.borradores[id] != pregunta.respuestaTexto
                BotonAventura(
                    if (enviando) "Enviando…" else if (pregunta.respondida) "Enviar corrección" else "Enviar",
                    { acciones.onEnviarTexto(id) },
                    Modifier.fillMaxWidth().testTag("enviar_$id"),
                    estilo = EstiloBoton.Alterno,
                    enabled = !ocupado && texto.isNotBlank() && (cambio || !pregunta.respondida)
                )
            }
        }
        estado.avisos[id]?.let { AvisoDebajo(it, id) }
    }
}

@Composable
private fun RespuestaAudio(
    pregunta: PreguntaTarea,
    estado: PreguntasUiState.Lista,
    abierta: Boolean,
    ocupado: Boolean,
    enviando: Boolean,
    acciones: AccionesPreguntas
) {
    val id = pregunta.preguntaId
    val grabandoEsta = estado.grabando == id
    val nueva = id in estado.grabadas
    if (grabandoEsta) {
        Text(
            "Grabando… ${formatoTiempo(estado.duracionMs)} de ${formatoTiempo(PreguntasViewModel.DURACION_MAXIMA_MS)}",
            fontSize = 18.sp, fontWeight = FontWeight.Black, color = ColoresAventura.Rojo,
            modifier = Modifier.testTag("grabando_$id")
        )
        BotonAventura("Terminar", acciones.onTerminar, Modifier.fillMaxWidth().testTag("terminar_$id"), estilo = EstiloBoton.Principal)
        return
    }
    // Escuchar: el audio nuevo, o el que ya envió
    if (nueva || pregunta.tieneAudio) {
        BotonAventura(
            if (estado.sonando == id) "Pausar" else if (nueva) "Escuchar mi grabación" else "Escuchar lo que envié",
            { acciones.onEscuchar(id) },
            Modifier.fillMaxWidth().testTag("escuchar_$id"),
            estilo = EstiloBoton.Secundario,
            enabled = !ocupado
        )
    }
    if (abierta) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            BotonAventura(
                if (nueva || pregunta.tieneAudio) "Volver a grabar" else "Grabar",
                { acciones.onGrabar(id) },
                Modifier.weight(1f).testTag("grabar_$id"),
                estilo = EstiloBoton.Oralidad,
                enabled = !ocupado
            )
            if (nueva) {
                BotonAventura(
                    if (enviando) "Enviando…" else "Enviar",
                    { acciones.onEnviarAudio(id) },
                    Modifier.weight(1f).testTag("enviar_$id"),
                    estilo = EstiloBoton.Alterno,
                    enabled = !ocupado
                )
            }
        }
    }
}

@Composable
private fun AvisoDebajo(aviso: AvisoPregunta, id: Long) {
    Text(
        aviso.texto, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
        color = if (aviso.esError) ColoresAventura.Rojo else ColoresAventura.TurquesaTexto,
        modifier = Modifier.testTag("aviso_$id")
    )
}

@Composable
private fun Franja(texto: String, fondo: Color, color: Color, modifier: Modifier) {
    Text(
        texto, fontSize = 16.sp, fontWeight = FontWeight.Black, color = color, textAlign = TextAlign.Center,
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(fondo).padding(horizontal = 14.dp, vertical = 10.dp)
    )
}

// Nota sobre 20 con el comentario de la profesora (tarjeta turquesa con relieve)
@Composable
private fun TarjetaNota(nota: Int, comentario: String?, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(ColoresAventura.TurquesaBorde).padding(bottom = 6.dp).testTag("nota_preguntas")) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ColoresAventura.Tarjeta).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Koala(tamano = 56.dp, saludando = false, soloCara = true, feliz = nota >= 11)
            Column {
                Text("Tu nota: $nota/20", fontSize = 22.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TurquesaTexto)
                comentario?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoOscuro)
                }
            }
        }
    }
}

// El texto del fragmento arriba, para releerlo mientras responde
@Composable
private fun TextoFragmento(lectura: LecturaNivel, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ColoresAventura.Tarjeta)
            .border(2.dp, ColoresAventura.Linea, RoundedCornerShape(20.dp))
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("texto_fragmento")
    ) {
        Text(lectura.titulo, fontSize = 20.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TurquesaTexto)
        Spacer(Modifier.height(6.dp))
        Text(lectura.texto, fontSize = 18.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold, color = ColoresAventura.TextoOscuro)
    }
}

@Preview(widthDp = 390, heightDp = 1100, showBackground = true)
@Composable
fun PantallaPreguntasPreview() {
    val tarea = TareaPreguntas(
        8L, "Regresando a clases", "Ana", "2026-12-05", true, "",
        listOf(
            PreguntaTarea(1, 1, "¿Qué encontró la profesora?", "texto", "Un cuaderno", false, "2026-11-30T10:00:00"),
            PreguntaTarea(2, 2, "¿Cómo ayudarías a encontrar al dueño?", "audio", null, false, null)
        ),
        null, null
    )
    AppMovilTheme { ContenidoPreguntas(PreguntasUiState.Lista(tarea), AccionesPreguntas()) }
}
