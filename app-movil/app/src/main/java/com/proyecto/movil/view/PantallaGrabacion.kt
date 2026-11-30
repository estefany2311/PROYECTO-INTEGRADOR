package com.proyecto.movil.view

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.proyecto.movil.viewmodel.GrabacionUiState
import com.proyecto.movil.viewmodel.GrabacionViewModel
import com.proyecto.movil.viewmodel.LecturaUiState
import com.proyecto.movil.viewmodel.LecturaViewModel
import com.proyecto.movil.viewmodel.Reproduccion

@Composable
fun PantallaGrabacion(
    nivelId: Int,
    onVolver: () -> Unit,
    onEnviada: (Long) -> Unit = {},
    lecturaViewModel: LecturaViewModel = viewModel(),
    grabacionViewModel: GrabacionViewModel = viewModel()
) {
    ConPermisoMicrofono(onAhoraNo = onVolver) {
        val lectura by lecturaViewModel.uiState.collectAsStateWithLifecycle()
        val grabacion by grabacionViewModel.uiState.collectAsStateWithLifecycle()
        val reproduccion by grabacionViewModel.reproduccion.collectAsStateWithLifecycle()

        // T-418: cuando el audio ya está en el servidor, pasa a la pantalla de espera
        LaunchedEffect(grabacion) {
            (grabacion as? GrabacionUiState.Enviada)?.let { onEnviada(it.evidenciaId) }
        }

        // T-410: si la app pasa a segundo plano, se pausa el audio
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { grabacionViewModel.pausar() }

        LaunchedEffect(nivelId) {
            lecturaViewModel.cargar(nivelId)
            grabacionViewModel.revisarGuardada(nivelId)   // T-317: si ya grabó este nivel, se muestra
        }

        val lecturaActual = (lectura as? LecturaUiState.Exito)?.lectura
        ContenidoGrabacion(
            lectura = lecturaActual,
            estado = grabacion,
            onVolver = onVolver,
            onGrabar = { grabacionViewModel.grabar(nivelId) },
            onTerminar = grabacionViewModel::terminar,
            onGrabarOtraVez = grabacionViewModel::grabarOtraVez,
            reproduccion = reproduccion,
            onEscuchar = grabacionViewModel::escuchar,
            // T-417: sube el audio con el id de la lectura que tenía en pantalla
            onEnviar = { lecturaActual?.let { grabacionViewModel.enviar(nivelId, it.lecturaId, it.origenParaEnviar) } }
        )
    }
}

// Sin ViewModel: para @Preview y para las pruebas de T-318
@Composable
fun ContenidoGrabacion(
    lectura: LecturaNivel?,
    estado: GrabacionUiState,
    onVolver: () -> Unit,
    onGrabar: () -> Unit,
    onTerminar: () -> Unit,
    onGrabarOtraVez: () -> Unit,
    reproduccion: Reproduccion = Reproduccion(),
    onEscuchar: () -> Unit = {},
    onEnviar: () -> Unit = {}
) {
    Column(
        Modifier.fillMaxSize().background(ColoresAventura.Cielo).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mientras graba no se puede volver: primero hay que terminar
        TextButton(
            onClick = onVolver,
            enabled = estado !is GrabacionUiState.Grabando && estado !is GrabacionUiState.Enviando,
            modifier = Modifier.align(Alignment.Start).testTag("boton_volver_grabacion")
        ) { Text("←  Volver", fontSize = 20.sp, color = ColoresAventura.TextoOscuro) }

        // El texto queda a la vista para que lo lea mientras graba
        Column(
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color.White)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            if (lectura != null) {
                Text(lectura.titulo, fontSize = 30.sp, lineHeight = 39.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.Turquesa)
                Spacer(Modifier.height(12.dp))
                Text(lectura.texto, fontSize = 30.sp, lineHeight = 45.sp, color = ColoresAventura.TextoOscuro)
            }
        }
        Spacer(Modifier.height(20.dp))
        ControlesGrabacion(estado, reproduccion, onGrabar, onTerminar, onGrabarOtraVez, onEscuchar, onEnviar, onVolver)
    }
}

@Composable
private fun ControlesGrabacion(
    estado: GrabacionUiState,
    reproduccion: Reproduccion,
    onGrabar: () -> Unit,
    onTerminar: () -> Unit,
    onGrabarOtraVez: () -> Unit,
    onEscuchar: () -> Unit,
    onEnviar: () -> Unit,
    onVolver: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
        when (estado) {
            is GrabacionUiState.Lista -> {
                BotonMicrofono(ColoresAventura.Rojo, "Empezar a grabar", "boton_empezar_grabar", onGrabar)
                Spacer(Modifier.height(8.dp))
                Text("Toca el micrófono y lee en voz alta", fontSize = 20.sp, color = ColoresAventura.TextoOscuro)
            }
            is GrabacionUiState.Grabando -> {
                IndicadorGrabando(estado.nivelVoz)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PuntoRojo()
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Grabando… ${formatoTiempo(estado.duracionMs)}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColoresAventura.Rojo,
                        modifier = Modifier.testTag("tiempo_grabacion")
                    )
                }
                Spacer(Modifier.height(8.dp))
                BarraTiempo(estado.duracionMs)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onTerminar,
                    colors = ButtonDefaults.buttonColors(containerColor = ColoresAventura.TextoOscuro),
                    shape = RoundedCornerShape(36.dp),
                    modifier = Modifier.fillMaxWidth().height(72.dp).testTag("boton_terminar_grabar")
                ) { Text("Terminar", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White) }
            }
            is GrabacionUiState.Grabada -> {
                // T-316: si se detuvo sola, se le explica por qué
                if (estado.porTiempo) {
                    Text(
                        "Se terminó el tiempo de ${formatoTiempo(GrabacionViewModel.DURACION_MAXIMA_MS)}",
                        fontSize = 22.sp,
                        textAlign = TextAlign.Center,
                        color = ColoresAventura.TextoOscuro,
                        modifier = Modifier.testTag("aviso_tiempo_terminado")
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    if (estado.deAntes) "Ya grabaste esta lectura (${formatoTiempo(estado.grabacion.duracionMs)})"
                    else "¡Listo! Grabaste ${formatoTiempo(estado.grabacion.duracionMs)}",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = ColoresAventura.Turquesa,
                    modifier = Modifier.testTag("grabacion_terminada")
                )
                // T-317: le da tranquilidad saber que no se pierde aunque cierre la app
                Text(
                    "Tu grabación quedó guardada en la tablet",
                    fontSize = 16.sp,
                    color = ColoresAventura.TextoOscuro,
                    modifier = Modifier.testTag("aviso_guardada")
                )
                Spacer(Modifier.height(12.dp))
                ReproductorGrabacion(reproduccion, estado.grabacion.duracionMs, onEscuchar)
                Spacer(Modifier.height(12.dp))
                // T-408
                OutlinedButton(
                    onClick = onGrabarOtraVez,
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier.fillMaxWidth().height(64.dp).testTag("boton_grabar_otra_vez")
                ) { Text("Volver a grabar", fontSize = 22.sp, color = ColoresAventura.TextoOscuro) }
            }
            is GrabacionUiState.Enviando -> EnviandoAudio(estado.progreso)
            is GrabacionUiState.Enviada -> {
                Text(
                    "¡Enviamos tu lectura!",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = ColoresAventura.Turquesa,
                    modifier = Modifier.testTag("lectura_enviada")
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onVolver,
                    colors = ButtonDefaults.buttonColors(containerColor = ColoresAventura.Turquesa),
                    shape = RoundedCornerShape(36.dp),
                    modifier = Modifier.fillMaxWidth().height(72.dp).testTag("boton_volver_mapa")
                ) { Text("Volver al mapa", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White) }
            }
            // T-419: sin internet la grabación no se pierde; se envía sola después
            is GrabacionUiState.EnCola -> {
                Text(
                    "No hay internet",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = ColoresAventura.TextoOscuro,
                    modifier = Modifier.testTag("titulo_en_cola")
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tu lectura quedó guardada y se enviará sola cuando vuelva la conexión.",
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    color = ColoresAventura.TextoOscuro,
                    modifier = Modifier.testTag("aviso_en_cola")
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onVolver,
                    colors = ButtonDefaults.buttonColors(containerColor = ColoresAventura.Turquesa),
                    shape = RoundedCornerShape(36.dp),
                    modifier = Modifier.fillMaxWidth().height(72.dp).testTag("boton_volver_en_cola")
                ) { Text("Volver", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onEnviar,
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier.fillMaxWidth().height(64.dp).testTag("boton_enviar_ahora")
                ) { Text("Intentar ahora", fontSize = 22.sp, color = ColoresAventura.TextoOscuro) }
            }
            is GrabacionUiState.ErrorEnvio -> {
                Text(
                    estado.mensaje,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = ColoresAventura.TextoOscuro,
                    modifier = Modifier.testTag("error_envio")
                )
                Spacer(Modifier.height(12.dp))
                // Sin internet: se reintenta con la misma grabación, que sigue guardada en la tablet
                if (estado.puedeReintentar) {
                    Button(
                        onClick = onEnviar,
                        colors = ButtonDefaults.buttonColors(containerColor = ColoresAventura.Turquesa),
                        shape = RoundedCornerShape(36.dp),
                        modifier = Modifier.fillMaxWidth().height(72.dp).testTag("boton_reintentar_envio")
                    ) { Text("Intentar otra vez", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedButton(
                    onClick = onGrabarOtraVez,
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier.fillMaxWidth().height(64.dp).testTag("boton_grabar_otra_vez")
                ) { Text("Volver a grabar", fontSize = 22.sp, color = ColoresAventura.TextoOscuro) }
            }
            is GrabacionUiState.Error -> {
                Text(
                    estado.mensaje,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = ColoresAventura.TextoOscuro,
                    modifier = Modifier.testTag("error_grabacion")
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onGrabarOtraVez, modifier = Modifier.height(56.dp)) {
                    Text("Intentar otra vez", fontSize = 20.sp, color = ColoresAventura.TextoOscuro)
                }
            }
        }
        // T-409: se ve antes de grabar y con la grabación lista; solo se activa cuando hay grabación
        if (estado is GrabacionUiState.Lista || estado is GrabacionUiState.Grabada || estado is GrabacionUiState.Error) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onEnviar,
                enabled = estado is GrabacionUiState.Grabada,
                colors = ButtonDefaults.buttonColors(containerColor = ColoresAventura.Turquesa),
                shape = RoundedCornerShape(36.dp),
                modifier = Modifier.fillMaxWidth().height(72.dp).testTag("boton_enviar_grabacion")
            ) { Text("Enviar", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        }
    }
}

// T-417: barra de subida con el porcentaje
@Composable
private fun EnviandoAudio(progreso: Float) {
    val porcentaje = (progreso.coerceIn(0f, 1f) * 100).toInt()
    Text(
        "Enviando tu lectura… $porcentaje %",
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        color = ColoresAventura.Turquesa,
        modifier = Modifier.testTag("texto_enviando")
    )
    Spacer(Modifier.height(12.dp))
    LinearProgressIndicator(
        progress = { progreso.coerceIn(0f, 1f) },
        color = ColoresAventura.Turquesa,
        trackColor = Color.White,
        modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(8.dp)).testTag("barra_envio")
    )
    Spacer(Modifier.height(8.dp))
    Text("No cierres la app", fontSize = 18.sp, color = ColoresAventura.TextoOscuro)
}

// T-407: botón para escuchar o pausar, barra de avance y tiempo
@Composable
private fun ReproductorGrabacion(reproduccion: Reproduccion, duracionMs: Long, onEscuchar: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("reproductor_grabacion")
    ) {
        val descripcion = if (reproduccion.reproduciendo) "Pausar mi grabación" else "Escuchar mi grabación"
        Button(
            onClick = onEscuchar,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = ColoresAventura.Turquesa),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(64.dp).semantics { contentDescription = descripcion }.testTag("boton_escuchar")
        ) {
            Icon(
                painterResource(if (reproduccion.reproduciendo) R.drawable.ic_pausa else R.drawable.ic_play),
                contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            LinearProgressIndicator(
                progress = { if (duracionMs > 0) (reproduccion.posicionMs.toFloat() / duracionMs).coerceIn(0f, 1f) else 0f },
                color = ColoresAventura.Turquesa,
                trackColor = ColoresAventura.Cielo,
                modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).testTag("barra_reproduccion")
            )
            Spacer(Modifier.height(6.dp))
            Text(
                reproduccion.error ?: "${formatoTiempo(reproduccion.posicionMs)} / ${formatoTiempo(duracionMs)}",
                fontSize = 18.sp,
                color = ColoresAventura.TextoOscuro,
                modifier = Modifier.testTag("tiempo_reproduccion")
            )
        }
    }
}

@Composable
private fun IndicadorGrabando(nivelVoz: Float) {
    // Se suaviza para que no tiemble; con poca voz igual "respira" un poco
    val voz by animateFloatAsState(targetValue = nivelVoz.coerceIn(0f, 1f), animationSpec = tween(120), label = "voz")
    val respira by rememberInfiniteTransition(label = "respira").animateFloat(
        initialValue = 0f, targetValue = 0.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "respiracion"
    )
    val escala = 1f + respira + voz * 0.55f
    Box(
        Modifier.size(170.dp).semantics { contentDescription = "Grabando tu voz" }.testTag("indicador_grabando"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(112.dp)
                .graphicsLayer { scaleX = escala; scaleY = escala }
                .clip(CircleShape)
                .background(ColoresAventura.Rojo.copy(alpha = 0.22f))
        )
        Box(Modifier.size(112.dp).clip(CircleShape).background(ColoresAventura.Rojo), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_microfono), contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
        }
    }
}

// T-315: punto rojo que parpadea, como en cualquier grabadora
@Composable
private fun PuntoRojo() {
    val alfa by rememberInfiniteTransition(label = "punto").animateFloat(
        initialValue = 1f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "parpadeo"
    )
    Box(Modifier.size(16.dp).graphicsLayer { alpha = alfa }.clip(CircleShape).background(ColoresAventura.Rojo))
}

// T-315: cuánto tiempo queda de los 2 minutos que dura como máximo una lectura
@Composable
private fun BarraTiempo(duracionMs: Long) {
    val maximo = GrabacionViewModel.DURACION_MAXIMA_MS
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { (duracionMs.toFloat() / maximo).coerceIn(0f, 1f) },
            color = ColoresAventura.Rojo,
            trackColor = Color.White,
            modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).testTag("barra_tiempo")
        )
        Spacer(Modifier.height(4.dp))
        // T-316: en los últimos 15 segundos se avisa cuánto falta, para que no lo tome por sorpresa
        val restante = maximo - duracionMs
        if (restante <= GrabacionViewModel.AVISO_FINAL_MS) {
            Text(
                "¡Te quedan ${formatoTiempo(restante.coerceAtLeast(0) + 999)}!",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ColoresAventura.Rojo,
                modifier = Modifier.testTag("aviso_tiempo_final")
            )
        } else {
            Text("Puedes leer hasta ${formatoTiempo(maximo)}", fontSize = 16.sp, color = ColoresAventura.TextoOscuro)
        }
    }
}

// Botón redondo grande con el micrófono
@Composable
private fun BotonMicrofono(color: Color, descripcion: String, tag: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(112.dp).semantics { contentDescription = descripcion }.testTag(tag)
    ) {
        Icon(painterResource(R.drawable.ic_microfono), contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
    }
}

// 75 000 ms → "1:15"
fun formatoTiempo(ms: Long): String {
    val segundos = ms / 1000
    return "%d:%02d".format(segundos / 60, segundos % 60)
}

private val LECTURA_PRUEBA = LecturaNivel(1, 3, "El cóndor y el zorro", "Había una vez un cóndor que vivía en lo alto de la montaña con su amigo el zorro.", 2, "basica", false)

@Preview(name = "Grabación · lista", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun GrabacionListaPreview() = GrabacionDePrueba(GrabacionUiState.Lista)

@Preview(name = "Grabación · grabando", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun GrabacionGrabandoPreview() = GrabacionDePrueba(GrabacionUiState.Grabando(12_000, 0.4f))

@Preview(name = "Grabación · últimos segundos", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun GrabacionUltimosSegundosPreview() = GrabacionDePrueba(GrabacionUiState.Grabando(108_000, 0.4f))

@Preview(name = "Grabación · se acabó el tiempo", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun GrabacionPorTiempoPreview() = GrabacionDePrueba(
    GrabacionUiState.Grabada(com.proyecto.movil.model.audio.Grabacion(java.io.File("nivel_1.wav"), 120_000), porTiempo = true)
)

@Preview(name = "Grabación · guardada de antes", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun GrabacionGuardadaPreview() = GrabacionDePrueba(
    GrabacionUiState.Grabada(com.proyecto.movil.model.audio.Grabacion(java.io.File("nivel_1.wav"), 45_000), deAntes = true)
)

@Preview(name = "Grabación · escuchando", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun GrabacionEscuchandoPreview() = GrabacionDePrueba(
    GrabacionUiState.Grabada(com.proyecto.movil.model.audio.Grabacion(java.io.File("nivel_1.wav"), 45_000)),
    Reproduccion(reproduciendo = true, posicionMs = 18_000)
)

@Preview(name = "Grabación · enviando", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun GrabacionEnviandoPreview() = GrabacionDePrueba(
    GrabacionUiState.Enviando(com.proyecto.movil.model.audio.Grabacion(java.io.File("nivel_1.wav"), 45_000), 0.45f)
)

@Preview(name = "Grabación · sin internet", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun GrabacionErrorEnvioPreview() = GrabacionDePrueba(
    GrabacionUiState.ErrorEnvio(
        com.proyecto.movil.model.audio.Grabacion(java.io.File("nivel_1.wav"), 45_000),
        GrabacionViewModel.MENSAJE_SIN_CONEXION, puedeReintentar = true
    )
)

@Composable
private fun GrabacionDePrueba(estado: GrabacionUiState, reproduccion: Reproduccion = Reproduccion()) {
    AppMovilTheme(dynamicColor = false) {
        ContenidoGrabacion(LECTURA_PRUEBA, estado, onVolver = {}, onGrabar = {}, onTerminar = {}, onGrabarOtraVez = {}, reproduccion = reproduccion)
    }
}
