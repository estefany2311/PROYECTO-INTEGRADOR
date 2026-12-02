package com.proyecto.movil.view.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.movil.R
import com.proyecto.movil.model.LeccionMapa
import com.proyecto.movil.model.Unidad
import com.proyecto.movil.ui.theme.ColoresAventura

// Mismo zigzag que los niveles: centro, derecha, centro, izquierda
private val POSICIONES = listOf(0.5f, 0.72f, 0.5f, 0.28f)
private val NODO = 72.dp
private val RELIEVE = 7.dp
private val FILA = 104.dp

// Tarjeta de cada sección del camino: "SECCIÓN 2" y el tema ("Verbos"), con relieve como la de avance
@Composable
fun EncabezadoSeccion(orden: Int, titulo: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ColoresAventura.AmarilloBorde)
            .padding(bottom = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Sección $orden: $titulo" }
            .testTag("seccion_$orden")
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ColoresAventura.AmarilloSuave)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Text("SECCIÓN $orden", fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp, color = ColoresAventura.AmarilloTexto)
            Text(titulo, fontSize = 22.sp, fontWeight = FontWeight.Black, color = ColoresAventura.AmarilloTexto)
        }
    }
}

// Una unidad: su encabezado y sus lecciones en zigzag
@Composable
fun SeccionPractica(unidad: Unidad, onLeccionTocada: (LeccionMapa) -> Unit, anchoMaximo: Dp, anchoCamino: Dp) {
    Spacer(Modifier.height(20.dp))
    EncabezadoSeccion(unidad.orden, unidad.titulo ?: "Práctica", Modifier.widthIn(max = anchoMaximo).fillMaxWidth())
    Spacer(Modifier.height(16.dp))
    CaminoDeLecciones(unidad, onLeccionTocada, Modifier.widthIn(max = anchoCamino).fillMaxWidth())
}

@Composable
private fun CaminoDeLecciones(unidad: Unidad, onLeccionTocada: (LeccionMapa) -> Unit, modifier: Modifier) {
    val lecciones = unidad.lecciones.orEmpty().sortedBy { it.orden }
    if (lecciones.isEmpty()) return
    val alto = FILA * (lecciones.size - 1) + NODO + RELIEVE + 28.dp
    BoxWithConstraints(modifier.height(alto)) {
        val ancho = maxWidth
        fun x(i: Int) = POSICIONES[i % POSICIONES.size]
        fun centroY(i: Int): Dp = FILA * i + NODO / 2

        Canvas(Modifier.matchParentSize()) {
            lecciones.indices.drop(1).forEach { i ->
                val x0 = ancho.toPx() * x(i - 1); val y0 = centroY(i - 1).toPx()
                val x1 = ancho.toPx() * x(i); val y1 = centroY(i).toPx()
                drawPath(
                    Path().apply { moveTo(x0, y0); cubicTo(x0, (y0 + y1) / 2, x1, (y0 + y1) / 2, x1, y1) },
                    ColoresAventura.Linea,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(1f, 18.dp.toPx()))
                    )
                )
            }
        }
        lecciones.forEachIndexed { i, leccion ->
            NodoLeccion(
                leccion, unidad.titulo.orEmpty(), { onLeccionTocada(leccion) },
                Modifier.offset(x = ancho * x(i) - NODO / 2, y = centroY(i) - NODO / 2)
            )
        }
    }
}

// Círculo con relieve: completada = turquesa con sus estrellas; disponible = amarilla; bloqueada = gris
@Composable
private fun NodoLeccion(leccion: LeccionMapa, unidad: String, onClick: () -> Unit, modifier: Modifier) {
    val (fondo, borde, colorIcono) = when {
        leccion.completada -> Triple(ColoresAventura.Turquesa, ColoresAventura.TurquesaBorde, Color.White)
        leccion.disponible -> Triple(ColoresAventura.Amarillo, ColoresAventura.AmarilloBorde, ColoresAventura.AmarilloTexto)
        else -> Triple(ColoresAventura.Bloqueado, ColoresAventura.Gris, ColoresAventura.BloqueadoIcono)
    }
    val icono = when {
        leccion.completada -> R.drawable.ic_check
        leccion.disponible -> R.drawable.ic_estrella
        else -> R.drawable.ic_candado
    }
    val toque = remember { MutableInteractionSource() }
    val presionado by toque.collectIsPressedAsState()
    Column(
        modifier
            .testTag("leccion_${leccion.id}")
            .clickable(interactionSource = toque, indication = null, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${leccion.titulo ?: "Lección"} de $unidad"
                stateDescription = when {
                    leccion.completada -> "completada, ${leccion.estrellas} de 3 estrellas"
                    leccion.disponible -> "disponible"
                    else -> "bloqueada"
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(NODO, NODO + RELIEVE).clip(CircleShape).background(borde)) {
            Box(
                Modifier.size(NODO).offset(y = if (presionado) RELIEVE else 0.dp).clip(CircleShape).background(fondo),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(icono), contentDescription = null, tint = colorIcono, modifier = Modifier.size(NODO * 0.42f))
            }
        }
        if (leccion.completada) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 2.dp)) {
                repeat(3) { i ->
                    Icon(
                        painterResource(R.drawable.ic_estrella_llena), contentDescription = null,
                        tint = if (i < leccion.estrellas) Color.Unspecified else ColoresAventura.Gris,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
