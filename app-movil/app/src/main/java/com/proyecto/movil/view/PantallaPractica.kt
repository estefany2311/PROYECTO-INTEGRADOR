package com.proyecto.movil.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.movil.R
import com.proyecto.movil.model.ResultadoLeccion
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.ui.theme.ColoresAventura
import com.proyecto.movil.view.componentes.BotonAventura
import com.proyecto.movil.view.componentes.EstiloBoton
import com.proyecto.movil.view.componentes.Koala
import com.proyecto.movil.view.componentes.LeccionAventura
import com.proyecto.movil.viewmodel.LeccionViewModel
import com.proyecto.movil.viewmodel.ResultadoPracticaUiState
import com.proyecto.movil.viewmodel.ResultadoPracticaViewModel

// Fase 3: una lección de práctica de una unidad. Al terminar se guardan los aciertos y se ven las estrellas.
// Con "Saltar" se vuelve al mapa sin guardar nada
@Composable
fun PantallaPractica(
    leccionId: Long,
    onSalir: () -> Unit,
    viewModel: LeccionViewModel = viewModel(),
    resultadoViewModel: ResultadoPracticaViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val resultado by resultadoViewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(leccionId) { viewModel.cargarLeccion(leccionId) }
    val sinEjercicios = estado.terminado && estado.ejercicios.isEmpty()
    LaunchedEffect(estado.terminado, estado.saltada) {
        when {
            !estado.terminado -> Unit
            estado.saltada -> onSalir()
            estado.ejercicios.isNotEmpty() -> resultadoViewModel.enviar(leccionId, estado.aciertos, estado.ejercicios.size)
        }
    }

    when {
        sinEjercicios -> AvisoPractica("No pudimos traer esta lección. Revisa el internet e intenta más tarde.", onSalir)
        !estado.terminado -> LeccionAventura(
            estado = estado,
            onElegir = viewModel::elegir,
            onQuitar = viewModel::quitar,
            onComprobar = viewModel::comprobar,
            onContinuar = viewModel::continuar,
            onSaltar = viewModel::saltar,
            onEscuchar = { viewModel.escuchar() },
            onEscucharLento = { viewModel.escuchar(lento = true) },
            onNoPuedoEscuchar = viewModel::noPuedoEscuchar,
            onElegirIzquierda = viewModel::elegirIzquierda,
            onElegirDerecha = viewModel::elegirDerecha,
            onLimpiarFallo = viewModel::limpiarFallo
        )
        estado.saltada -> Unit
        else -> ContenidoResultadoPractica(
            resultado,
            onReintentar = { resultadoViewModel.enviar(leccionId, estado.aciertos, estado.ejercicios.size) },
            onContinuar = onSalir
        )
    }
}

// Las estrellas de la práctica, cuántas acertó y si abrió la siguiente. Sin ViewModel: para pruebas y Preview
@Composable
fun ContenidoResultadoPractica(estado: ResultadoPracticaUiState, onReintentar: () -> Unit, onContinuar: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(ColoresAventura.Cielo).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            when (estado) {
                ResultadoPracticaUiState.Esperando, ResultadoPracticaUiState.Enviando -> {
                    Koala(tamano = 140.dp, saludando = false)
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator(color = ColoresAventura.Turquesa, modifier = Modifier.size(56.dp).testTag("guardando_practica"))
                }
                is ResultadoPracticaUiState.Listo -> Estrellas(estado.resultado, onContinuar)
                is ResultadoPracticaUiState.Error -> {
                    Koala(tamano = 140.dp, saludando = false, soloCara = true)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Acertaste ${estado.aciertos} de ${estado.total}, pero no pudimos guardar tu resultado.",
                        fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                        color = ColoresAventura.TextoOscuro, modifier = Modifier.testTag("error_practica")
                    )
                    Spacer(Modifier.height(20.dp))
                    BotonAventura("Intentar de nuevo", onReintentar, Modifier.fillMaxWidth().testTag("boton_reintentar_practica"), estilo = EstiloBoton.Alterno)
                    Spacer(Modifier.height(10.dp))
                    BotonAventura("Volver al mapa", onContinuar, Modifier.fillMaxWidth(), estilo = EstiloBoton.Secundario)
                }
            }
        }
    }
}

@Composable
private fun Estrellas(r: ResultadoLeccion, onContinuar: () -> Unit) {
    val estrellas = r.estrellas.coerceIn(0, 3)
    Koala(tamano = 130.dp, saludando = false, soloCara = true, feliz = estrellas > 0)
    Spacer(Modifier.height(8.dp))
    Text(
        when (estrellas) { 3 -> "¡Excelente!"; 2 -> "¡Muy bien!"; 1 -> "¡Bien hecho!"; else -> "¡Sigue practicando!" },
        fontSize = 30.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TurquesaTexto,
        modifier = Modifier.testTag("titulo_practica")
    )
    Text(
        "Acertaste ${r.aciertos} de ${r.total}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
        color = ColoresAventura.TextoOscuro, modifier = Modifier.testTag("aciertos_practica")
    )
    Spacer(Modifier.height(10.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.semantics { contentDescription = "$estrellas de 3 estrellas" }.testTag("estrellas_practica")
    ) {
        repeat(3) { i ->
            Icon(
                painterResource(R.drawable.ic_estrella_llena), contentDescription = null,
                tint = if (i < estrellas) Color.Unspecified else ColoresAventura.Gris,
                modifier = Modifier.size(if (i == 1) 80.dp else 62.dp)
            )
        }
    }
    r.siguienteTitulo?.let {
        Spacer(Modifier.height(12.dp))
        Text(
            "¡Abriste la siguiente lección: $it!", fontSize = 16.sp, fontWeight = FontWeight.Black,
            color = ColoresAventura.TurquesaTexto, textAlign = TextAlign.Center, modifier = Modifier.testTag("siguiente_practica")
        )
    }
    if (estrellas == 0) {
        Spacer(Modifier.height(8.dp))
        Text(
            "Necesitas acertar la mitad para completar la lección.", fontSize = 15.sp, fontWeight = FontWeight.Bold,
            color = ColoresAventura.TextoSuave, textAlign = TextAlign.Center
        )
    }
    Spacer(Modifier.height(24.dp))
    BotonAventura("Continuar", onContinuar, Modifier.fillMaxWidth().testTag("boton_continuar_practica"), estilo = EstiloBoton.Exito)
}

@Composable
private fun AvisoPractica(mensaje: String, onVolver: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(ColoresAventura.Cielo).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Koala(tamano = 140.dp, saludando = false)
        Spacer(Modifier.height(16.dp))
        Text(
            mensaje, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
            color = ColoresAventura.TextoOscuro, modifier = Modifier.widthIn(max = 520.dp).testTag("aviso_practica")
        )
        Spacer(Modifier.height(20.dp))
        BotonAventura("Volver al mapa", onVolver, Modifier.widthIn(min = 240.dp).testTag("boton_volver_practica"), estilo = EstiloBoton.Secundario)
    }
}

@Preview(name = "Práctica · resultado", widthDp = 400, heightDp = 800, showBackground = true)
@Composable
fun ResultadoPracticaPreview() = AppMovilTheme(dynamicColor = false) {
    ContenidoResultadoPractica(
        ResultadoPracticaUiState.Listo(ResultadoLeccion(101, 4, 5, 2, true, 2, 102, "Práctica 2")), {}, {}
    )
}
