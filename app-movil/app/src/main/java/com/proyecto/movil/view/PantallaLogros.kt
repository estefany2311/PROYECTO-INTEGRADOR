package com.proyecto.movil.view

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.movil.R
import com.proyecto.movil.model.MapaRespuesta
import com.proyecto.movil.model.Habilidad
import com.proyecto.movil.model.Premios
import com.proyecto.movil.view.componentes.SeccionPremios
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.proyecto.movil.model.MensajeDocente
import com.proyecto.movil.model.Racha
import com.proyecto.movil.model.TipoReto
import com.proyecto.movil.ui.theme.ColoresAventura
import com.proyecto.movil.view.componentes.MensajesProfesor

// Avance por tipo de reto: cuántos niveles de ese tipo completó del total
data class AvanceReto(val reto: TipoReto, val completados: Int, val total: Int)

fun avancePorReto(mapa: MapaRespuesta): List<AvanceReto> =
    listOf(TipoReto.LECTURA, TipoReto.ESCRITURA, TipoReto.ORALIDAD).map { reto ->
        val delTipo = mapa.niveles.filter { it.reto == reto }
        AvanceReto(reto, delTipo.count { it.completado }, delTipo.size)
    }

// Pestaña "Mis logros": contadores y avance salen del mapa ya cargado; los mensajes del profesor, de su endpoint
@Composable
fun ContenidoLogros(
    mapa: MapaRespuesta,
    mensajes: List<MensajeDocente> = emptyList(),
    racha: Racha? = null,
    habilidades: List<Habilidad> = emptyList(),
    // Fase 4: desafíos, cofre, insignias y protector (null si no llegaron: no se muestran)
    premios: Premios? = null,
    onAbrirCofre: () -> Unit = {},
    onComprarProtector: () -> Unit = {},
    cofreGanado: Int? = null,
    onAnimacionCofre: () -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Mis logros", fontSize = 28.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro)

        racha?.let { TarjetaRacha(it) }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Dato(R.drawable.ic_estrella_llena, mapa.estrellas, "estrellas", ColoresAventura.AmarilloSuave, ColoresAventura.Amarillo, Modifier.weight(1f).testTag("logro_estrellas"))
            Dato(R.drawable.ic_moneda, mapa.puntos, "puntos", Color(0xFFE2F1FB), ColoresAventura.Azul, Modifier.weight(1f).testTag("logro_puntos"))
        }

        premios?.let { SeccionPremios(it, onAbrirCofre, onComprarProtector, cofreGanado, onAnimacionCofre) }

        MensajesProfesor(mensajes)

        // Fase 3: una barra por competencia de Comunicación (si no llegaron, no se muestra la sección)
        if (habilidades.isNotEmpty()) {
            Text("Mis habilidades", fontSize = 20.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ColoresAventura.Tarjeta)
                    .padding(16.dp)
                    .testTag("mis_habilidades"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                habilidades.forEach { BarraHabilidad(it) }
            }
        }

        Text("Niveles completados", fontSize = 20.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ColoresAventura.Tarjeta)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            avancePorReto(mapa).filter { it.total > 0 }.forEach { BarraReto(it) }
        }
    }
}

// Racha: llama naranja con relieve y un mensaje para animarlo a no perderla
@Composable
private fun TarjetaRacha(racha: Racha) {
    val mensaje = when {
        racha.dias == 0 -> "Lee o escribe hoy para empezar tu racha"
        racha.practicoHoy -> "¡Ya practicaste hoy! Vuelve mañana"
        else -> "¡Practica hoy para no perderla!"
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ColoresAventura.NaranjaBorde)
            .padding(bottom = 6.dp)
            .testTag("logro_racha")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ColoresAventura.Tarjeta)
                .padding(14.dp)
        ) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFE8CC)), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_racha), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(32.dp))
            }
            Column {
                Text(
                    if (racha.dias == 1) "1 día seguido" else "${racha.dias} días seguidos",
                    fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFFC2410C)
                )
                Text(mensaje, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = ColoresAventura.TextoSuave)
            }
        }
    }
}

@Composable
private fun Dato(@DrawableRes icono: Int, valor: Int, nombre: String, fondo: Color, borde: Color, modifier: Modifier) {
    // Tarjeta blanca con la franja de abajo del color del dato (relieve)
    Box(modifier.clip(RoundedCornerShape(18.dp)).background(borde).padding(bottom = 6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ColoresAventura.Tarjeta)
                .padding(12.dp)
        ) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(fondo), contentAlignment = Alignment.Center) {
                Icon(painterResource(icono), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(28.dp))
            }
            Column {
                Text("$valor", fontSize = 24.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro)
                Text(nombre, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = ColoresAventura.TextoSuave)
            }
        }
    }
}

// Color de cada competencia
private fun colorHabilidad(clave: String): Color = when (clave) {
    "lectura" -> ColoresAventura.Turquesa
    "comprension" -> ColoresAventura.Azul
    "verbos" -> ColoresAventura.Naranja
    "ortografia" -> Color(0xFFB57EDC)
    "vocabulario" -> ColoresAventura.Amarillo
    else -> Color(0xFFFF8FA3)
}

@Composable
private fun BarraHabilidad(h: Habilidad) {
    val porcentaje = h.porcentaje.coerceIn(0, 100)
    val color = if (h.disponible) colorHabilidad(h.clave) else ColoresAventura.Gris
    Column(
        Modifier
            .semantics(mergeDescendants = true) {
                contentDescription = if (h.disponible) "${h.nombre}: $porcentaje por ciento" else "${h.nombre}: ${h.nota.orEmpty()}"
            }
            .testTag("habilidad_${h.clave}")
    ) {
        Row {
            Text(h.nombre.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro, modifier = Modifier.weight(1f))
            Text(
                if (h.disponible) "$porcentaje %" else h.nota.orEmpty(),
                fontSize = 15.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoSuave
            )
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(ColoresAventura.Linea)) {
            Box(Modifier.fillMaxWidth(porcentaje / 100f).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(color))
        }
    }
}

@Composable
private fun BarraReto(avance: AvanceReto) {
    val (nombre, color, icono) = when (avance.reto) {
        TipoReto.LECTURA -> Triple("Lectura", ColoresAventura.Turquesa, R.drawable.ic_reto_lectura)
        TipoReto.ESCRITURA -> Triple("Escritura", ColoresAventura.Naranja, R.drawable.ic_reto_escritura)
        else -> Triple("Oralidad", ColoresAventura.Azul, R.drawable.ic_reto_oralidad)
    }
    val fraccion = if (avance.total == 0) 0f else avance.completados.toFloat() / avance.total
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(color), contentAlignment = Alignment.Center) {
            Icon(painterResource(icono), contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Row {
                Text(nombre, fontSize = 15.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro, modifier = Modifier.weight(1f))
                Text("${avance.completados} de ${avance.total}", fontSize = 15.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoSuave)
            }
            Spacer(Modifier.height(5.dp))
            Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(ColoresAventura.Linea)) {
                Box(Modifier.fillMaxWidth(fraccion).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(color))
            }
        }
    }
}
