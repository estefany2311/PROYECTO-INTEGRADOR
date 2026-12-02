package com.proyecto.movil.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.movil.model.Ejercicio
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.view.componentes.LeccionAventura
import com.proyecto.movil.viewmodel.EstadoRespuesta
import com.proyecto.movil.viewmodel.LeccionUiState
import com.proyecto.movil.viewmodel.LeccionViewModel

// Lección del nivel: momento "antes" (calentamiento) o "despues" (comprensión).
// Al terminar, saltar, o si no hay ejercicios, sigue con onTerminar (lectura o resultado)
@Composable
fun PantallaLeccion(
    nivelId: Int,
    momento: String,
    onTerminar: () -> Unit,
    viewModel: LeccionViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(nivelId, momento) { viewModel.cargar(nivelId, momento) }
    LaunchedEffect(estado.terminado) { if (estado.terminado) onTerminar() }
    // En "escucha y elige" y en el dictado el koala habla apenas aparece el ejercicio
    val actual = estado.actual
    LaunchedEffect(estado.indice, actual?.tipo) {
        if (actual?.tipo == Ejercicio.ESCUCHA_ELIGE || actual?.tipo == Ejercicio.DICTADO) viewModel.escuchar()
    }

    LeccionAventura(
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
}

private val ORDENA = Ejercicio(1, "antes", "ordena_oracion", "Ordena la oración", listOf("gato", "Tengo", "un"), "Tengo un gato")
private val PREGUNTA = Ejercicio(1, "despues", "opcion_multiple", "¿Quién soy? Tengo lana suave y vivo en los Andes.",
    listOf("el cóndor", "la llama", "el gato"), "la llama")

@Preview(name = "Lección · ordena la oración", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun LeccionOrdenaPreview() = AppMovilTheme(dynamicColor = false) {
    LeccionAventura(LeccionUiState(cargando = false, ejercicios = listOf(ORDENA, PREGUNTA), seleccion = listOf(1)), {}, {}, {}, {}, {})
}

@Preview(name = "Lección · correcto con combo", widthDp = 400, heightDp = 800, showBackground = true)
@Composable
fun LeccionCorrectoPreview() = AppMovilTheme(dynamicColor = false) {
    LeccionAventura(
        LeccionUiState(cargando = false, ejercicios = listOf(PREGUNTA), seleccion = listOf(1),
            estado = EstadoRespuesta.CORRECTO, combo = 3, aciertos = 3),
        {}, {}, {}, {}, {}
    )
}

@Preview(name = "Lección · incorrecto", widthDp = 400, heightDp = 800, showBackground = true)
@Composable
fun LeccionIncorrectoPreview() = AppMovilTheme(dynamicColor = false) {
    LeccionAventura(
        LeccionUiState(cargando = false, ejercicios = listOf(PREGUNTA), seleccion = listOf(0), estado = EstadoRespuesta.INCORRECTO),
        {}, {}, {}, {}, {}
    )
}
