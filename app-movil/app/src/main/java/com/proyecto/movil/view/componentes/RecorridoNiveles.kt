package com.proyecto.movil.view.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.movil.R
import com.proyecto.movil.model.EstadoNivel
import com.proyecto.movil.model.MapaRespuesta
import com.proyecto.movil.model.NivelMapa
import com.proyecto.movil.model.LeccionMapa
import com.proyecto.movil.model.Unidad
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.ui.theme.ColoresAventura

// T-211: tamaños según la pantalla. Desde 600 dp de ancho se considera tablet.
// Cada nivel es un óvalo con relieve (franja más oscura abajo), como los botones de la app
private data class MedidasMapa(
    val ancho: Dp,          // óvalo de un nivel
    val alto: Dp,
    val relieve: Dp,
    val anchoActual: Dp,    // el nivel donde toca jugar es más grande
    val altoActual: Dp,
    val relieveActual: Dp,
    val fila: Dp,           // distancia vertical entre niveles
    val koala: Dp
) {
    companion object {
        val TELEFONO = MedidasMapa(76.dp, 70.dp, 7.dp, 96.dp, 88.dp, 9.dp, 112.dp, 96.dp)
        val TABLET = MedidasMapa(100.dp, 92.dp, 9.dp, 124.dp, 114.dp, 11.dp, 144.dp, 128.dp)
    }
}

private val ANCHO_TABLET = 600.dp
private val ANCHO_MAXIMO_MAPA = 720.dp     // la tarjeta de avance no se estira de borde a borde
private val ANCHO_MAXIMO_CAMINO = 520.dp   // el zigzag se ve mejor angosto
private val ESPACIO_BURBUJA = 64.dp        // sitio arriba del primer nivel para "¡Empieza aquí!"

// Zigzag del mockup: centro, derecha, centro, izquierda... (fracción del ancho)
private val POSICIONES_X = listOf(0.5f, 0.72f, 0.5f, 0.28f)

// El nivel donde toca jugar: el primero disponible que aún no se completó
fun nivelActual(niveles: List<NivelMapa>): NivelMapa? =
    niveles.sortedBy { it.orden }.firstOrNull { it.estadoNivel == EstadoNivel.DESBLOQUEADO }

// T-210/T-211: tarjeta de avance arriba y los niveles en zigzag con el koala al costado del actual
@Composable
fun RecorridoNiveles(
    mapa: MapaRespuesta,
    onNivelTocado: (NivelMapa) -> Unit = {},
    recienDesbloqueados: Set<Int> = emptySet(),
    onAnimacionTerminada: () -> Unit = {},
    // Fase 3: secciones de práctica después de los niveles (vacío si no llegaron: el mapa queda como antes)
    unidades: List<Unidad> = emptyList(),
    onLeccionTocada: (LeccionMapa) -> Unit = {}
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val medidas = if (maxWidth >= ANCHO_TABLET) MedidasMapa.TABLET else MedidasMapa.TELEFONO
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TarjetaAvance(mapa.completados, mapa.totalNiveles, Modifier.widthIn(max = ANCHO_MAXIMO_MAPA).fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            if (unidades.isNotEmpty()) {
                EncabezadoSeccion(1, TITULO_UNIDAD_1, Modifier.widthIn(max = ANCHO_MAXIMO_MAPA).fillMaxWidth())
                Spacer(Modifier.height(4.dp))
            }
            CaminoDeNiveles(
                mapa.niveles.sortedBy { it.orden }, medidas, onNivelTocado, recienDesbloqueados, onAnimacionTerminada,
                Modifier.widthIn(max = ANCHO_MAXIMO_CAMINO).fillMaxWidth()
            )
            unidades.sortedBy { it.orden }.forEach { unidad ->
                SeccionPractica(unidad, onLeccionTocada, ANCHO_MAXIMO_MAPA, ANCHO_MAXIMO_CAMINO)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// La Unidad 1 son los niveles del mapa
const val TITULO_UNIDAD_1 = "Leo y comprendo"

// Tarjeta amarilla con relieve: cuánto lleva de la aventura (estrellas y puntos ya están en la barra de arriba)
@Composable
private fun TarjetaAvance(completados: Int, total: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ColoresAventura.AmarilloBorde)
            .padding(bottom = 6.dp)
            .testTag("resumen_mapa")
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ColoresAventura.Amarillo)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text("TU AVENTURA", fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp, color = ColoresAventura.AmarilloTexto)
            Text("Completaste $completados de $total niveles", fontSize = 22.sp, fontWeight = FontWeight.Black, color = ColoresAventura.AmarilloTexto)
            Spacer(Modifier.height(8.dp))
            val fraccion = if (total == 0) 0f else completados.toFloat() / total
            Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(ColoresAventura.Tarjeta)) {
                Box(Modifier.fillMaxWidth(fraccion).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(ColoresAventura.Turquesa))
            }
        }
    }
}

@Composable
private fun CaminoDeNiveles(
    niveles: List<NivelMapa>,
    medidas: MedidasMapa,
    onNivelTocado: (NivelMapa) -> Unit,
    recienDesbloqueados: Set<Int>,
    onAnimacionTerminada: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actual = nivelActual(niveles)
    val alturaTotal = ESPACIO_BURBUJA + medidas.fila * (niveles.size - 1).coerceAtLeast(0) + medidas.altoActual + medidas.relieveActual + 24.dp
    BoxWithConstraints(modifier.height(alturaTotal)) {
        val ancho = maxWidth
        fun fraccionX(i: Int) = POSICIONES_X[i % POSICIONES_X.size]
        // Centro vertical del óvalo del nivel i
        fun centroY(i: Int): Dp = ESPACIO_BURBUJA + medidas.fila * i + medidas.altoActual / 2

        // Camino de puntitos suaves entre los niveles (debajo de todo)
        Canvas(Modifier.matchParentSize()) {
            if (niveles.size < 2) return@Canvas
            niveles.indices.drop(1).forEach { i ->
                val x0 = ancho.toPx() * fraccionX(i - 1); val y0 = centroY(i - 1).toPx()
                val x1 = ancho.toPx() * fraccionX(i); val y1 = centroY(i).toPx()
                val tramo = Path().apply { moveTo(x0, y0); cubicTo(x0, (y0 + y1) / 2, x1, (y0 + y1) / 2, x1, y1) }
                drawPath(
                    tramo, ColoresAventura.Linea,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(1f, 18.dp.toPx()))
                    )
                )
            }
        }

        niveles.forEachIndexed { i, nivel ->
            val esActual = nivel.id == actual?.id
            val anchoNodo = if (esActual) medidas.anchoActual else medidas.ancho
            val altoNodo = if (esActual) medidas.altoActual else medidas.alto
            NodoNivel(
                nivel = nivel,
                medidas = medidas,
                esActual = esActual,
                onClick = { onNivelTocado(nivel) },
                recienDesbloqueado = nivel.id in recienDesbloqueados,
                onAnimacionTerminada = onAnimacionTerminada,
                modifier = Modifier.offset(
                    x = ancho * fraccionX(i) - anchoNodo / 2,
                    y = centroY(i) - altoNodo / 2
                )
            )
        }

        // "¡Empieza aquí!" encima del nivel actual; caja ancha y centrada para que el texto no se corte
        val indiceActual = niveles.indexOfFirst { it.id == actual?.id }
        if (indiceActual >= 0) {
            val anchoBurbuja = 200.dp
            Box(
                Modifier
                    .offset(x = ancho * fraccionX(indiceActual) - anchoBurbuja / 2, y = centroY(indiceActual) - medidas.altoActual / 2 - ESPACIO_BURBUJA + 4.dp)
                    .width(anchoBurbuja),
                contentAlignment = Alignment.TopCenter
            ) { BurbujaEmpieza() }
        }

        // Koala animando al costado contrario del nivel actual (o del último, si ya terminó todo)
        val indiceKoala = indiceActual.takeIf { it >= 0 } ?: niveles.lastIndex
        if (indiceKoala >= 0) {
            val alLadoDerecho = fraccionX(indiceKoala) <= 0.5f
            val xKoala = if (alLadoDerecho) ancho - medidas.koala - 4.dp else 4.dp
            Koala(
                tamano = medidas.koala,
                saludando = false,
                soloCara = true,
                feliz = actual == null,
                modifier = Modifier
                    .offset(x = xKoala, y = centroY(indiceKoala) - medidas.koala / 2)
                    .testTag("koala_mapa")
            )
        }
    }
}

@Composable
private fun NodoNivel(
    nivel: NivelMapa,
    medidas: MedidasMapa,
    esActual: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    recienDesbloqueado: Boolean = false,
    onAnimacionTerminada: () -> Unit = {}
) {
    // T-216: un nivel recién desbloqueado empieza viéndose bloqueado, su ícono se sacude
    // y luego pasa a su color con un pequeño salto
    var comoBloqueado by remember(nivel.id, recienDesbloqueado) { mutableStateOf(recienDesbloqueado) }
    val escala = remember { Animatable(1f) }
    val giro = remember { Animatable(0f) }
    LaunchedEffect(nivel.id, recienDesbloqueado) {
        if (!recienDesbloqueado) return@LaunchedEffect
        kotlinx.coroutines.delay(400)
        listOf(-14f, 14f, -10f, 10f, 0f).forEach { giro.animateTo(it, tween(80)) }
        comoBloqueado = false
        escala.animateTo(1.2f, tween(180))
        escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        onAnimacionTerminada()
    }

    val bloqueado = nivel.bloqueado || comoBloqueado
    val completado = nivel.completado && !comoBloqueado
    // T-239: completado = turquesa con check; disponible = amarillo con el ícono del reto; bloqueado = gris
    val fondo by animateColorAsState(
        when { bloqueado -> ColoresAventura.Bloqueado; completado -> ColoresAventura.Turquesa; else -> ColoresAventura.Amarillo },
        tween(500), label = "fondoNivel"
    )
    val borde by animateColorAsState(
        when { bloqueado -> ColoresAventura.Gris; completado -> ColoresAventura.TurquesaBorde; else -> ColoresAventura.AmarilloBorde },
        tween(500), label = "bordeNivel"
    )
    val colorIcono = when { bloqueado -> ColoresAventura.BloqueadoIcono; completado -> Color.White; else -> ColoresAventura.AmarilloTexto }
    val icono = when {
        completado -> R.drawable.ic_check
        else -> estiloDe(nivel.reto).icono ?: R.drawable.ic_candado
    }

    val ancho = if (esActual) medidas.anchoActual else medidas.ancho
    val alto = if (esActual) medidas.altoActual else medidas.alto
    val relieve = if (esActual) medidas.relieveActual else medidas.relieve
    val toque = remember { MutableInteractionSource() }
    val presionado by toque.collectIsPressedAsState()

    Box(
        modifier
            .testTag("nivel_${nivel.orden}")
            .clickable(interactionSource = toque, indication = null, role = Role.Button, onClick = onClick)   // T-240
            .semantics {
                contentDescription = "Nivel ${nivel.orden}: ${nivel.nombre}"
                // TalkBack lee además el estado: "bloqueado", "disponible" o "completado"
                stateDescription = textoEstado(nivel.estadoNivel)
            }
    ) {
        Box(
            Modifier
                .graphicsLayer { scaleX = escala.value; scaleY = escala.value }
                // Halo amarillo alrededor del nivel actual (se dibuja por fuera, no cambia el tamaño)
                .drawBehind {
                    if (esActual) {
                        val extra = 8.dp.toPx()
                        drawRoundRect(
                            ColoresAventura.Amarillo.copy(alpha = 0.35f),
                            topLeft = Offset(-extra, -extra),
                            size = Size(size.width + 2 * extra, size.height + 2 * extra),
                            cornerRadius = CornerRadius((size.width + 2 * extra) / 2, (size.height + 2 * extra) / 2)
                        )
                    }
                }
                .size(ancho, alto + relieve)
                .clip(RoundedCornerShape(50))
                .background(borde)
        ) {
            // Al presionar, el óvalo baja y tapa el relieve, como un botón real
            Box(
                Modifier
                    .size(ancho, alto)
                    .offset(y = if (presionado) relieve else 0.dp)
                    .clip(RoundedCornerShape(50))
                    .background(fondo),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(icono),
                    contentDescription = null,
                    tint = colorIcono,
                    modifier = Modifier
                        .size(ancho * 0.42f)
                        .graphicsLayer { rotationZ = if (comoBloqueado) giro.value else 0f }
                )
            }
        }
    }
}

// "¡Empieza aquí!" rebotando encima del nivel actual
@Composable
private fun BurbujaEmpieza(modifier: Modifier = Modifier) {
    val rebote by rememberInfiniteTransition(label = "burbuja").animateFloat(
        initialValue = 0f, targetValue = -6f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rebote"
    )
    Column(
        modifier.graphicsLayer { translationY = rebote * density }.testTag("empieza_aqui"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "¡Empieza aquí!",
            fontSize = 15.sp, fontWeight = FontWeight.Black, color = ColoresAventura.AmarilloTexto,
            maxLines = 1, softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(ColoresAventura.Tarjeta)
                .border(2.dp, ColoresAventura.Amarillo, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
        // Piquito de la burbuja
        Canvas(Modifier.size(16.dp, 9.dp)) {
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }, ColoresAventura.Amarillo)
        }
    }
}

// T-239: lo que lee TalkBack después del nombre del nivel
private fun textoEstado(estado: EstadoNivel): String = when (estado) {
    EstadoNivel.BLOQUEADO -> "bloqueado"
    EstadoNivel.DESBLOQUEADO -> "disponible"
    EstadoNivel.COMPLETADO -> "completado"
}

@Preview(name = "Mapa · teléfono", widthDp = 390, heightDp = 900, showBackground = true)
@Preview(name = "Mapa · tablet", widthDp = 1280, heightDp = 1200, showBackground = true)
@Composable
fun RecorridoNivelesPreview() {
    val tipos = listOf("lectura", "escritura", "oralidad")
    val niveles = (1..6).map { n ->
        val estado = when (n) { 1, 2 -> "completado"; 3 -> "desbloqueado"; else -> "bloqueado" }
        NivelMapa(n, n, "Nivel $n", tipos[(n - 1) % 3], null, estado)
    }
    AppMovilTheme {
        Box(Modifier.background(ColoresAventura.Cielo)) {
            RecorridoNiveles(MapaRespuesta(1, "Ana", "Pérez", 6, 2, 10, niveles))
        }
    }
}
