package com.proyecto.movil.view.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.movil.R
import com.proyecto.movil.model.Desafio
import com.proyecto.movil.model.Insignia
import com.proyecto.movil.model.Premios
import com.proyecto.movil.ui.theme.ColoresAventura

private val VerdeHoja = Color(0xFF2E7D5B)
private val VerdeHojaSuave = Color(0xFFDDF3E7)

// Fase 4 en Logros: desafíos del día, cofre, insignias de racha y protector
@Composable
fun SeccionPremios(
    premios: Premios,
    onAbrirCofre: () -> Unit,
    onComprarProtector: () -> Unit,
    cofreGanado: Int? = null,
    onAnimacionCofre: () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Titulo("Desafíos de hoy")
        Tarjeta(Modifier.testTag("desafios")) {
            premios.desafios.orEmpty().forEach { FilaDesafio(it) }
        }
        TarjetaCofre(premios, onAbrirCofre, cofreGanado, onAnimacionCofre)
        Titulo("Insignias de racha")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().testTag("insignias")) {
            premios.insignias.orEmpty().forEach { InsigniaRacha(it, premios.racha, Modifier.weight(1f)) }
        }
        TarjetaProtector(premios, onComprarProtector)
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, fontSize = 20.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro)
}

@Composable
private fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ColoresAventura.Tarjeta)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = contenido
    )
}

@Composable
private fun FilaDesafio(d: Desafio) {
    val fraccion = if (d.meta <= 0) 0f else (d.avance.toFloat() / d.meta).coerceIn(0f, 1f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .semantics(mergeDescendants = true) {
                contentDescription = "${d.titulo}: ${d.avance} de ${d.meta}" + if (d.completo) ", cumplido" else ""
            }
            .testTag("desafio_${d.clave}")
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(if (d.completo) ColoresAventura.Turquesa else ColoresAventura.Bloqueado),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(if (d.completo) R.drawable.ic_check else R.drawable.ic_estrella), contentDescription = null,
                tint = if (d.completo) Color.White else ColoresAventura.BloqueadoIcono, modifier = Modifier.size(22.dp)
            )
        }
        Column(Modifier.weight(1f)) {
            Row {
                Text(d.titulo.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro, modifier = Modifier.weight(1f))
                Text("${d.avance}/${d.meta}", fontSize = 15.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoSuave)
            }
            Spacer(Modifier.height(5.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(ColoresAventura.Linea)) {
                Box(Modifier.fillMaxWidth(fraccion).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(ColoresAventura.Turquesa))
            }
        }
    }
}

// El cofre: se abre una vez por día con los 3 desafíos; al abrirlo salta y muestra las hojitas
@Composable
private fun TarjetaCofre(premios: Premios, onAbrir: () -> Unit, cofreGanado: Int?, onAnimacion: () -> Unit) {
    val cofre = premios.cofre ?: return
    val escala = remember { Animatable(1f) }
    val giro = remember { Animatable(0f) }
    LaunchedEffect(cofreGanado) {
        if (cofreGanado == null) return@LaunchedEffect
        listOf(-12f, 12f, -8f, 8f, 0f).forEach { giro.animateTo(it, tween(70)) }
        escala.animateTo(1.35f, tween(160))
        escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        kotlinx.coroutines.delay(1500)
        onAnimacion()
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ColoresAventura.AmarilloBorde)
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(ColoresAventura.AmarilloSuave)
            .padding(14.dp)
            .testTag("cofre")
    ) {
        Icon(
            painterResource(R.drawable.ic_cofre), contentDescription = null, tint = Color.Unspecified,
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer { scaleX = escala.value; scaleY = escala.value; rotationZ = giro.value }
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val texto = when {
                cofreGanado != null -> "¡+$cofreGanado hojitas!"
                cofre.abierto -> "Ya abriste el cofre de hoy. Vuelve mañana."
                cofre.disponible -> "¡Cumpliste los 3 desafíos! Abre tu cofre."
                else -> "Cumple los 3 desafíos para abrir el cofre (${cofre.hojas} hojitas)."
            }
            Text(
                texto, fontSize = 16.sp, fontWeight = FontWeight.Black, color = ColoresAventura.AmarilloTexto,
                modifier = Modifier.testTag("texto_cofre")
            )
            if (cofre.disponible && !cofre.abierto && cofreGanado == null) {
                BotonAventura("Abrir cofre", onAbrir, Modifier.fillMaxWidth().testTag("boton_abrir_cofre"), estilo = EstiloBoton.Principal)
            }
        }
    }
}

// Una insignia: de color si la ganó; gris con los días que faltan si no
@Composable
private fun InsigniaRacha(i: Insignia, racha: Int, modifier: Modifier) {
    val color = if (i.ganada) ColoresAventura.Naranja else ColoresAventura.Bloqueado
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ColoresAventura.Tarjeta)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${i.titulo}: " + if (i.ganada) "ganada" else "te faltan ${i.dias - racha} días"
            }
            .testTag("insignia_${i.clave.replace(":", "_")}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_racha), contentDescription = null,
                tint = if (i.ganada) Color.Unspecified else ColoresAventura.BloqueadoIcono, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text("${i.dias} días", fontSize = 14.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro)
        Text(
            if (i.ganada) "¡Ganada!" else "Faltan ${(i.dias - racha).coerceAtLeast(1)}",
            fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
            color = if (i.ganada) ColoresAventura.TurquesaTexto else ColoresAventura.TextoSuave
        )
    }
}

// Protector de racha: cubre un día sin practicar. Se compra con hojitas y se tiene uno a la vez
@Composable
private fun TarjetaProtector(premios: Premios, onComprar: () -> Unit) {
    Tarjeta(Modifier.testTag("protector")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(VerdeHojaSuave), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_hoja), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Protector de racha", fontSize = 17.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro)
                Text(
                    if (premios.protectores > 0) "Tienes un protector guardado: cuida tu racha si un día no practicas."
                    else "Cuida tu racha si un día no puedes practicar.",
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoSuave,
                    modifier = Modifier.testTag("texto_protector")
                )
            }
        }
        if (premios.protectores == 0) {
            BotonAventura(
                "Comprar por ${premios.precioProtector} hojitas", onComprar,
                Modifier.fillMaxWidth().testTag("boton_comprar_protector"),
                estilo = EstiloBoton.Exito, enabled = premios.puedeComprarProtector
            )
            if (!premios.puedeComprarProtector) {
                Text(
                    "Te faltan ${premios.precioProtector - premios.hojas} hojitas.", fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, color = VerdeHoja
                )
            }
        }
    }
}
