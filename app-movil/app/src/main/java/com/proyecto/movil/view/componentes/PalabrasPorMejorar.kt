package com.proyecto.movil.view.componentes

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.movil.R
import com.proyecto.movil.model.PalabraLeida
import com.proyecto.movil.model.limpiarPalabra
import com.proyecto.movil.ui.theme.ColoresAventura

// T-429 (US-14): el texto que leyó, con las palabras por mejorar en rojo y subrayadas (como en T-331).
// T-430: al tocar una de esas palabras, se escucha.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextoConPalabrasPorMejorar(
    palabras: List<PalabraLeida>,
    palabraElegida: String?,
    onEscuchar: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ColoresAventura.Tarjeta)
            .border(2.dp, ColoresAventura.Linea, RoundedCornerShape(20.dp))
            .padding(16.dp)
            .testTag("texto_leido")
    ) {
        palabras.forEach { palabra ->
            if (palabra.mejorar) {
                val elegida = limpiarPalabra(palabra.texto).equals(palabraElegida, ignoreCase = true)
                Text(
                    palabra.texto,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ColoresAventura.Rojo,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ColoresAventura.Rojo.copy(alpha = if (elegida) 0.30f else 0.12f))
                        .clickable(role = Role.Button) { onEscuchar(palabra.texto) }
                        .padding(horizontal = 4.dp)
                )
            } else {
                Text(palabra.texto, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = ColoresAventura.TextoOscuro)
            }
        }
    }
}

// T-428 (US-14): las palabras que debe practicar, sin repetir; cada una se puede tocar para escucharla (T-430)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListaPalabrasPorMejorar(
    palabras: List<String>,
    palabraElegida: String?,
    onEscuchar: (String) -> Unit
) {
    // Tarjeta blanca del mockup; cada palabra es un chip con relieve naranja y un parlante
    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ColoresAventura.Tarjeta)
            .border(2.dp, ColoresAventura.Linea, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("palabras_por_mejorar")
    ) {
        Text("Palabras por mejorar", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFFC2410C))
        Text("Toca una palabra para escucharla", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoSuave)
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            palabras.forEach { palabra ->
                val elegida = palabra.equals(palabraElegida, ignoreCase = true)
                val forma = RoundedCornerShape(14.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(forma)
                        .background(ColoresAventura.Naranja)
                        .clickable(role = Role.Button) { onEscuchar(palabra) }
                        .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 5.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (elegida) ColoresAventura.AmarilloSuave else ColoresAventura.Tarjeta)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .semantics { contentDescription = "Escuchar $palabra" }
                        .testTag("chip_$palabra")
                ) {
                    Icon(painterResource(R.drawable.ic_altavoz), contentDescription = null, tint = Color(0xFFC2410C), modifier = Modifier.size(18.dp))
                    Text(palabra, fontSize = 18.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro)
                }
            }
        }
    }
}
