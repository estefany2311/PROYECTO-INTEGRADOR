package com.proyecto.movil.view

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.proyecto.movil.R
import com.proyecto.movil.ui.theme.ColoresAventura
import com.proyecto.movil.view.componentes.BotonAventura
import com.proyecto.movil.view.componentes.EstiloBoton
import com.proyecto.movil.view.componentes.Koala
import com.proyecto.movil.viewmodel.Celebracion
import com.proyecto.movil.viewmodel.TipoCelebracion

// Fase 4: el koala feliz celebra la racha que subió, una insignia nueva o los desafíos del día
@Composable
fun PantallaCelebracion(celebracion: Celebracion, onContinuar: () -> Unit) {
    Dialog(onDismissRequest = onContinuar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val salto = remember { Animatable(0.6f) }
        LaunchedEffect(celebracion) { salto.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
        Box(
            Modifier.fillMaxSize().background(ColoresAventura.Cielo).padding(24.dp).testTag("celebracion"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Koala(
                        tamano = 200.dp, saludando = true, feliz = true,
                        modifier = Modifier.graphicsLayer { scaleX = salto.value; scaleY = salto.value }
                    )
                    val icono = when (celebracion.tipo) {
                        TipoCelebracion.RACHA, TipoCelebracion.INSIGNIA -> R.drawable.ic_racha
                        TipoCelebracion.DESAFIOS -> R.drawable.ic_cofre
                    }
                    Icon(painterResource(icono), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(64.dp))
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    celebracion.titulo, fontSize = 30.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                    color = ColoresAventura.TurquesaTexto, modifier = Modifier.testTag("titulo_celebracion")
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    celebracion.detalle, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                    color = ColoresAventura.TextoOscuro
                )
                Spacer(Modifier.height(28.dp))
                BotonAventura("Continuar", onContinuar, Modifier.fillMaxWidth().testTag("boton_continuar_celebracion"), estilo = EstiloBoton.Exito)
            }
        }
    }
}
