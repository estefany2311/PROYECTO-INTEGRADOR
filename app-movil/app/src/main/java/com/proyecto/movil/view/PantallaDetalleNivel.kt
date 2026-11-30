package com.proyecto.movil.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.movil.model.NivelDetalle
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.ui.theme.ColoresAventura
import com.proyecto.movil.viewmodel.DetalleNivelUiState
import com.proyecto.movil.viewmodel.DetalleNivelViewModel
import com.proyecto.movil.model.TipoReto
import com.proyecto.movil.view.componentes.BotonAventura
import com.proyecto.movil.view.componentes.EstiloBoton
import com.proyecto.movil.view.componentes.Koala
import com.proyecto.movil.view.componentes.estiloDe

@Composable
fun PantallaDetalleNivel(
    nivelId: Int,
    onVolver: () -> Unit,
    onComenzar: (NivelDetalle) -> Unit,
    viewModel: DetalleNivelViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(nivelId) { viewModel.cargar(nivelId) }

    ContenidoDetalleNivel(
        estado = estado,
        onVolver = onVolver,
        onComenzar = onComenzar,
        onReintentar = viewModel::reintentar
    )
}

// Sin ViewModel: para @Preview y para las pruebas de T-243
@Composable
fun ContenidoDetalleNivel(
    estado: DetalleNivelUiState,
    onVolver: () -> Unit,
    onComenzar: (NivelDetalle) -> Unit,
    onReintentar: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(ColoresAventura.Cielo)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextButton(
            onClick = onVolver,
            modifier = Modifier.align(Alignment.Start).testTag("boton_volver_mapa")
        ) {
            Text("←  Volver al mapa", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = ColoresAventura.TextoSuave)
        }
        Spacer(Modifier.height(16.dp))

        when (estado) {
            is DetalleNivelUiState.Cargando ->
                CircularProgressIndicator(
                    color = ColoresAventura.Turquesa, trackColor = ColoresAventura.Linea, strokeWidth = 7.dp,
                    modifier = Modifier.padding(48.dp).size(64.dp).testTag("cargando_nivel")
                )
            is DetalleNivelUiState.Exito -> TarjetaDetalle(estado.detalle) { onComenzar(estado.detalle) }
            is DetalleNivelUiState.Bloqueado -> MensajeNivel(estado.mensaje, "mensaje_nivel_bloqueado") {
                BotonAventura("Volver al mapa", onVolver, Modifier.widthIn(min = 240.dp), estilo = EstiloBoton.Secundario)
            }
            is DetalleNivelUiState.Error -> MensajeNivel(estado.mensaje, "error_nivel") {
                BotonAventura(
                    "Intentar de nuevo", onReintentar,
                    Modifier.widthIn(min = 240.dp).testTag("boton_reintentar_nivel"), estilo = EstiloBoton.Alterno
                )
            }
        }
    }
}

// Tarjeta blanca con relieve del color del reto: ícono, nombre, consigna y "Comenzar"
@Composable
private fun TarjetaDetalle(detalle: NivelDetalle, onComenzar: () -> Unit) {
    val estilo = estiloDe(detalle.reto)
    val borde = bordeDe(detalle.reto)
    Box(
        Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(estilo.color)
            .padding(start = 3.dp, end = 3.dp, top = 3.dp, bottom = 8.dp)
            .testTag("detalle_nivel")
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(25.dp))
                .background(ColoresAventura.Tarjeta)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // T-242: el mismo ícono y color que el nivel tiene en el mapa, con relieve
            Box(
                Modifier
                    .size(112.dp, 110.dp)
                    .clip(RoundedCornerShape(50))
                    .background(borde)
                    .testTag("icono_reto"),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    Modifier.size(112.dp, 102.dp).clip(RoundedCornerShape(50)).background(estilo.color),
                    contentAlignment = Alignment.Center
                ) {
                    estilo.icono?.let {
                        Icon(painterResource(it), contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "NIVEL ${detalle.orden}",
                fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp, color = ColoresAventura.TextoSuave
            )
            Text(
                detalle.nombre,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                color = ColoresAventura.TextoOscuro
            )
            Spacer(Modifier.height(10.dp))
            // T-242: etiqueta del tipo de reto con su color
            Text(
                "Reto de ${estilo.nombre}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(estilo.color)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("tipo_reto")
            )
            detalle.descripcion?.let {
                Spacer(Modifier.height(16.dp))
                // La consigna con el koala al lado, como si él la contara
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Koala(tamano = 56.dp, saludando = false, soloCara = true)
                    Text(
                        it,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColoresAventura.TextoOscuro,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ColoresAventura.AmarilloSuave)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
            if (detalle.completado) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "¡Ya lo completaste! Puedes jugarlo otra vez.",
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                    color = ColoresAventura.TurquesaTexto,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(24.dp))
            // Botón grande: lo más importante de la pantalla
            BotonAventura("Comenzar", onComenzar, Modifier.fillMaxWidth().testTag("boton_comenzar"), estilo = EstiloBoton.Principal)
        }
    }
}

// Franja de relieve de la tarjeta e ícono según el reto
private fun bordeDe(reto: TipoReto): Color = when (reto) {
    TipoReto.LECTURA -> ColoresAventura.TurquesaBorde
    TipoReto.ESCRITURA -> ColoresAventura.NaranjaBorde
    TipoReto.ORALIDAD -> ColoresAventura.AzulBorde
    TipoReto.DESCONOCIDO -> ColoresAventura.BloqueadoIcono
}

@Composable
private fun MensajeNivel(mensaje: String, tag: String, boton: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 32.dp)) {
        Koala(tamano = 120.dp, saludando = false, soloCara = true)
        Spacer(Modifier.height(12.dp))
        Text(
            mensaje,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            color = ColoresAventura.TextoOscuro,
            modifier = Modifier.testTag(tag)
        )
        Spacer(Modifier.height(24.dp))
        boton()
    }
}

// T-242: un preview por tipo de reto para comparar ícono y color
@Preview(name = "Detalle · lectura", widthDp = 400, heightDp = 900, showBackground = true)
@Composable
fun DetalleNivelLecturaPreview() = DetalleDePrueba(1, "Primeros pasos", "lectura", "Lee palabras y oraciones cortas")

@Preview(name = "Detalle · escritura", widthDp = 400, heightDp = 900, showBackground = true)
@Composable
fun DetalleNivelEscrituraPreview() = DetalleDePrueba(2, "Palabras nuevas", "escritura", "Escribe palabras y frases sencillas")

@Preview(name = "Detalle · oralidad", widthDp = 400, heightDp = 900, showBackground = true)
@Composable
fun DetalleNivelOralidadPreview() = DetalleDePrueba(3, "Cuento corto", "oralidad", "Cuenta un cuento con tus palabras")

@Composable
private fun DetalleDePrueba(orden: Int, nombre: String, reto: String, descripcion: String) {
    AppMovilTheme(dynamicColor = false) {
        ContenidoDetalleNivel(
            estado = DetalleNivelUiState.Exito(NivelDetalle(orden, orden, nombre, reto, descripcion, "desbloqueado")),
            onVolver = {}, onComenzar = {}, onReintentar = {}
        )
    }
}
