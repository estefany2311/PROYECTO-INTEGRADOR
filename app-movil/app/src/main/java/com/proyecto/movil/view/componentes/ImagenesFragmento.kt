package com.proyecto.movil.view.componentes

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.proyecto.movil.model.ImagenFragmento
import com.proyecto.movil.model.remote.RetrofitClient
import com.proyecto.movil.ui.theme.ColoresAventura

// Coil con el mismo OkHttp de RetrofitClient: así la imagen lleva el token del alumno
internal object CargadorImagenes {
    @Volatile private var cargador: ImageLoader? = null

    fun de(contexto: Context): ImageLoader = cargador ?: synchronized(this) {
        cargador ?: ImageLoader.Builder(contexto.applicationContext)
            .okHttpClient(RetrofitClient.okHttpClient)
            .crossfade(true)
            .build()
            .also { cargador = it }
    }
}

// Las imágenes del fragmento, una debajo de otra y centradas, con el ancho de su tamaño.
// Mientras cargan (o si fallan) queda su espacio reservado. Al tocar una se abre en grande
@Composable
fun ImagenesFragmento(imagenes: List<ImagenFragmento>, modifier: Modifier = Modifier) {
    if (imagenes.isEmpty()) return
    var abierta by remember { mutableStateOf<ImagenFragmento?>(null) }

    Column(
        modifier.fillMaxWidth().testTag("imagenes_fragmento"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        imagenes.forEachIndexed { i, imagen ->
            Box(
                Modifier
                    .fillMaxWidth(imagen.fraccionAncho)
                    .aspectRatio(imagen.proporcion)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ColoresAventura.Linea)
                    .clickable(role = Role.Button) { abierta = imagen }
                    .semantics { contentDescription = "Imagen ${i + 1} del texto. Toca para verla en grande" }
                    .testTag("imagen_fragmento_$i")
            ) {
                Imagen(imagen, ContentScale.Crop, Modifier.fillMaxSize())
            }
        }
    }
    abierta?.let { VisorImagen(it) { abierta = null } }
}

@Composable
private fun Imagen(imagen: ImagenFragmento, escala: ContentScale, modifier: Modifier) {
    val contexto = LocalContext.current
    if (imagen.url == null) return
    AsyncImage(
        model = ImageRequest.Builder(contexto).data(imagen.url).build(),
        contentDescription = null,
        imageLoader = CargadorImagenes.de(contexto),
        contentScale = escala,
        modifier = modifier
    )
}

// Pantalla completa con fondo oscuro: se agranda con dos dedos, doble toque vuelve al tamaño normal
@Composable
fun VisorImagen(imagen: ImagenFragmento, onCerrar: () -> Unit) {
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var zoom by remember { mutableFloatStateOf(1f) }
        var desplazamiento by remember { mutableStateOf(Offset.Zero) }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xF2101418))
                .testTag("visor_imagen")
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, mover, pellizco, _ ->
                            zoom = (zoom * pellizco).coerceIn(1f, 5f)
                            desplazamiento = if (zoom == 1f) Offset.Zero else desplazamiento + mover
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { zoom = 1f; desplazamiento = Offset.Zero })
                    }
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = desplazamiento.x
                        translationY = desplazamiento.y
                    }
                    .semantics { contentDescription = "Imagen ampliada. Usa dos dedos para acercarla" }
                    .testTag("imagen_ampliada"),
                contentAlignment = Alignment.Center
            ) {
                Imagen(imagen, ContentScale.Fit, Modifier.fillMaxSize().padding(12.dp))
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f))
                    .clickable(role = Role.Button, onClick = onCerrar)
                    .semantics { contentDescription = "Cerrar imagen" }
                    .testTag("boton_cerrar_imagen"),
                contentAlignment = Alignment.Center
            ) {
                Text("✕", fontSize = 26.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro)
            }
        }
    }
}
