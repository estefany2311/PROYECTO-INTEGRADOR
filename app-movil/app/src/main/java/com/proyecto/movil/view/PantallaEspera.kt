package com.proyecto.movil.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.movil.R
import com.proyecto.movil.model.PalabraLeida
import com.proyecto.movil.model.ResultadoEvaluacion
import com.proyecto.movil.model.ResumenPreguntas
import com.proyecto.movil.model.textoFaltan
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.ui.theme.ColoresAventura
import com.proyecto.movil.view.componentes.BotonAventura
import com.proyecto.movil.view.componentes.EstiloBoton
import com.proyecto.movil.view.componentes.Koala
import com.proyecto.movil.view.componentes.ListaPalabrasPorMejorar
import com.proyecto.movil.view.componentes.TextoConPalabrasPorMejorar
import com.proyecto.movil.viewmodel.EsperaUiState
import com.proyecto.movil.viewmodel.EsperaViewModel
import com.proyecto.movil.viewmodel.ResumenPreguntasViewModel

// T-418 (US-13): el koala "escucha" mientras la IA transcribe la lectura
@Composable
fun PantallaEspera(
    evidenciaId: Long,
    onVolverAlMapa: () -> Unit,
    onIntentarDeNuevo: (Int) -> Unit = {},
    // Preguntas del fragmento: asignacionId y nivelId
    onResponderPreguntas: (Long, Int) -> Unit = { _, _ -> },
    esperaViewModel: EsperaViewModel = viewModel(),
    resumenViewModel: ResumenPreguntasViewModel = viewModel()
) {
    val estado by esperaViewModel.uiState.collectAsStateWithLifecycle()
    val palabraElegida by esperaViewModel.palabraElegida.collectAsStateWithLifecycle()
    val resumen by resumenViewModel.resumen.collectAsStateWithLifecycle()
    LaunchedEffect(evidenciaId) { esperaViewModel.seguir(evidenciaId) }

    // Si la lectura era una tarea, se cuenta cuántas preguntas le faltan; al volver de responderlas se cuenta otra vez
    val resultado = (estado as? EsperaUiState.Resultado)?.resultado
    val asignacionId = resultado?.asignacionId
    val dueno = LocalLifecycleOwner.current
    DisposableEffect(asignacionId, dueno) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME && asignacionId != null) resumenViewModel.cargar(asignacionId)
        }
        dueno.lifecycle.addObserver(observador)
        onDispose { dueno.lifecycle.removeObserver(observador) }
    }

    ContenidoEspera(
        estado, palabraElegida, esperaViewModel::escuchar, onVolverAlMapa, onIntentarDeNuevo,
        resumenPreguntas = resumen,
        onResponderPreguntas = { if (asignacionId != null) onResponderPreguntas(asignacionId, resultado?.nivelId ?: 0) }
    )
}

// Sin ViewModel: para @Preview y para las pruebas
@Composable
fun ContenidoEspera(estado: EsperaUiState, onVolverAlMapa: () -> Unit) =
    ContenidoEspera(estado, palabraElegida = null, onEscuchar = {}, onVolverAlMapa = onVolverAlMapa)

// T-428/T-430: con la palabra elegida y qué hacer al tocar una palabra por mejorar.
// T-431: onIntentarDeNuevo recibe el nivel para volver a empezar el reto
@Composable
fun ContenidoEspera(
    estado: EsperaUiState,
    palabraElegida: String?,
    onEscuchar: (String) -> Unit,
    onVolverAlMapa: () -> Unit,
    onIntentarDeNuevo: (Int) -> Unit = {},
    resumenPreguntas: ResumenPreguntas? = null,
    onResponderPreguntas: () -> Unit = {}
) {
    val conResultado = estado is EsperaUiState.Resultado
    Column(
        Modifier.fillMaxSize().background(ColoresAventura.Cielo).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (conResultado) Arrangement.Top else Arrangement.Center
    ) {
        Column(
            Modifier.widthIn(max = ANCHO_MAXIMO).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (estado is EsperaUiState.Resultado) {
                // Mockup: la X para volver y la barra de precisión arriba
                CabeceraResultado(estado.resultado.precision, onVolverAlMapa)
                Spacer(Modifier.height(8.dp))
                Koala(tamano = 120.dp, saludando = false, soloCara = true, feliz = (estado.resultado.estrellas ?: 0) > 0)
            } else {
                Koala(tamano = 200.dp, saludando = estado !is EsperaUiState.Escuchando)
                Spacer(Modifier.height(24.dp))
            }
            when (estado) {
                EsperaUiState.Escuchando -> {
                    Titulo("Estamos escuchando tu lectura…", "titulo_escuchando")
                    Spacer(Modifier.height(20.dp))
                    CircularProgressIndicator(
                        color = ColoresAventura.Turquesa,
                        trackColor = ColoresAventura.Linea,
                        strokeWidth = 7.dp,
                        modifier = Modifier.size(64.dp).testTag("indicador_escuchando")
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Esto puede tardar un ratito", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoSuave)
                }
                is EsperaUiState.Lista -> {
                    Titulo("¡Te escuchamos!", "titulo_lista")
                    Spacer(Modifier.height(16.dp))
                    Text("Esto entendimos:", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoSuave)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        estado.transcripcion.ifBlank { "No escuchamos palabras en tu grabación." },
                        fontSize = 22.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ColoresAventura.TextoOscuro,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ColoresAventura.Tarjeta)
                            .border(2.dp, ColoresAventura.Linea, RoundedCornerShape(20.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp)
                            .testTag("transcripcion")
                    )
                }
                is EsperaUiState.Resultado -> ResultadoConEstrellas(estado.resultado, palabraElegida, onEscuchar)
                is EsperaUiState.Error -> Aviso(estado.mensaje)
                EsperaUiState.TardaMucho -> Aviso("Está tardando más de lo normal. Tu profesor igual recibirá tu lectura.")
            }
            Spacer(Modifier.height(24.dp))
            if (estado is EsperaUiState.Resultado && resumenPreguntas != null && resumenPreguntas.total > 0) {
                AvisoPreguntas(resumenPreguntas, onResponderPreguntas)
                Spacer(Modifier.height(14.dp))
            }
            if (estado is EsperaUiState.Resultado) {
                // T-431: con el resultado puede repetir la lectura para mejorar; o seguir al mapa
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    BotonAventura(
                        "Intentar de nuevo", { onIntentarDeNuevo(estado.resultado.nivelId) },
                        Modifier.weight(1f).testTag("boton_intentar_de_nuevo"), estilo = EstiloBoton.Alterno
                    )
                    BotonAventura(
                        "Continuar", onVolverAlMapa,
                        Modifier.weight(1f).testTag("boton_volver_mapa_espera"), estilo = EstiloBoton.Exito
                    )
                }
            } else if (estado !is EsperaUiState.Escuchando) {
                BotonAventura(
                    "Volver al mapa", onVolverAlMapa,
                    Modifier.fillMaxWidth().testTag("boton_volver_mapa_espera"), estilo = EstiloBoton.Exito
                )
            }
        }
    }
}

private val ANCHO_MAXIMO = 560.dp

// La lectura era una tarea con preguntas: le avisa cuántas le faltan y lo lleva a responderlas
@Composable
private fun AvisoPreguntas(resumen: ResumenPreguntas, onResponder: () -> Unit) {
    val faltan = resumen.faltan > 0
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (faltan) ColoresAventura.AmarilloSuave else Color(0xFFD9F6F3))
            .padding(14.dp)
            .testTag("aviso_preguntas"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            if (faltan) textoFaltan(resumen.faltan) else "¡Respondiste todas las preguntas!",
            fontSize = 17.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
            color = if (faltan) ColoresAventura.AmarilloTexto else ColoresAventura.TurquesaTexto
        )
        BotonAventura(
            if (faltan) "Responder preguntas" else "Ver mis respuestas", onResponder,
            Modifier.fillMaxWidth().testTag("boton_responder_preguntas"), estilo = EstiloBoton.Oralidad
        )
    }
}

// La X para salir al mapa y la barra de precisión (como la barra de avance de una lección)
@Composable
private fun CabeceraResultado(precision: Int?, onCerrar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onCerrar)
                .semantics { contentDescription = "Cerrar y volver al mapa" }
                .testTag("boton_cerrar_resultado"),
            contentAlignment = Alignment.Center
        ) {
            Text("✕", fontSize = 26.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoSuave)
        }
        val fraccion = ((precision ?: 0).coerceIn(0, 100)) / 100f
        Box(
            Modifier
                .weight(1f)
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ColoresAventura.Linea)
                .semantics { contentDescription = "Precisión ${precision ?: 0} por ciento" }
        ) {
            Box(Modifier.fillMaxWidth(fraccion).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(ColoresAventura.Turquesa))
        }
    }
}

// T-426 (US-14): estrellas, cuántas palabras leyó bien, puntos y si abrió un nivel nuevo
@Composable
private fun ResultadoConEstrellas(resultado: ResultadoEvaluacion, palabraElegida: String?, onEscuchar: (String) -> Unit) {
    val estrellas = (resultado.estrellas ?: 0).coerceIn(0, 3)
    Titulo(tituloPara(estrellas), "titulo_resultado")
    if (resultado.correctas != null && resultado.evaluadas != null) {
        Spacer(Modifier.height(2.dp))
        Text(
            "Leíste bien ${resultado.correctas} de ${resultado.evaluadas} palabras",
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            color = ColoresAventura.TextoOscuro,
            modifier = Modifier.testTag("palabras_bien")
        )
    }
    Spacer(Modifier.height(10.dp))
    // La del medio más grande, como en el mockup
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.semantics { contentDescription = "$estrellas de 3 estrellas" }.testTag("estrellas_resultado")
    ) {
        repeat(3) { i ->
            Icon(
                painterResource(R.drawable.ic_estrella_llena),
                contentDescription = null,
                tint = if (i < estrellas) Color.Unspecified else ColoresAventura.Gris,
                modifier = Modifier.size(if (i == 1) 80.dp else 62.dp)
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        resultado.puntos?.let {
            Dato("+$it", " puntos", ColoresAventura.Amarillo, Color(0xFF8A6A00), Modifier.weight(1f).testTag("puntos_resultado"))
        }
        resultado.precision?.let {
            Dato("$it %", " de precisión", ColoresAventura.Turquesa, ColoresAventura.TurquesaTexto, Modifier.weight(1f).testTag("precision_resultado"))
        }
    }
    // T-432: si superó su mejor intento en este nivel
    resultado.mensajeMejorIntento()?.let {
        Spacer(Modifier.height(10.dp))
        Etiqueta(it, ColoresAventura.AmarilloSuave, ColoresAventura.AmarilloTexto, "mejor_intento")
    }
    resultado.nivelDesbloqueadoNombre?.let {
        Spacer(Modifier.height(10.dp))
        Etiqueta("¡Desbloqueaste un nivel nuevo: $it!", Color(0xFFD9F6F3), ColoresAventura.TurquesaTexto, "nivel_desbloqueado")
    }
    PalabrasDelResultado(resultado, palabraElegida, onEscuchar)
}

// Tarjeta blanca con borde de color y relieve: "+9 puntos", "85 % de precisión"
@Composable
private fun Dato(valor: String, unidad: String, borde: Color, texto: Color, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontSize = 26.sp, fontWeight = FontWeight.Black)) { append(valor) }
            withStyle(SpanStyle(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)) { append(unidad) }
        },
        color = texto,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(borde)
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ColoresAventura.Tarjeta)
            .padding(vertical = 10.dp, horizontal = 8.dp)
    )
}

// Mensaje corto sobre fondo suave (mejor intento, nivel nuevo)
@Composable
private fun Etiqueta(texto: String, fondo: Color, color: Color, etiqueta: String) {
    Text(
        texto,
        fontSize = 15.sp,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(fondo)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(etiqueta)
    )
}

// T-428/T-429/T-430: el texto con las palabras por mejorar resaltadas y la lista para escucharlas
@Composable
private fun PalabrasDelResultado(resultado: ResultadoEvaluacion, palabraElegida: String?, onEscuchar: (String) -> Unit) {
    val palabras = resultado.palabras.orEmpty()
    if (palabras.isEmpty()) return   // backend anterior o lectura sin texto
    val porMejorar = resultado.palabrasPorMejorar()
    Spacer(Modifier.height(20.dp))
    TextoConPalabrasPorMejorar(palabras, palabraElegida, onEscuchar)
    Spacer(Modifier.height(20.dp))
    if (porMejorar.isEmpty()) {
        Text(
            "¡Leíste todas las palabras bien!",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = ColoresAventura.Turquesa,
            modifier = Modifier.testTag("todas_bien")
        )
    } else {
        ListaPalabrasPorMejorar(porMejorar, palabraElegida, onEscuchar)
    }
}

private fun tituloPara(estrellas: Int) = when (estrellas) {
    3 -> "¡Excelente lectura!"
    2 -> "¡Muy bien!"
    1 -> "¡Bien hecho!"
    else -> "¡Sigue practicando!"
}

@Composable
private fun Titulo(texto: String, etiqueta: String) {
    Text(
        texto,
        fontSize = 30.sp,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        color = ColoresAventura.TurquesaTexto,
        modifier = Modifier.testTag(etiqueta)
    )
}

@Composable
private fun Aviso(mensaje: String) {
    Text(
        mensaje,
        fontSize = 22.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        color = ColoresAventura.TextoOscuro,
        modifier = Modifier.testTag("aviso_espera")
    )
}

@Preview(name = "Espera · escuchando", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun EsperaEscuchandoPreview() = AppMovilTheme(dynamicColor = false) {
    ContenidoEspera(EsperaUiState.Escuchando) {}
}

@Preview(name = "Resultado · 2 estrellas", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun ResultadoPreview() = AppMovilTheme(dynamicColor = false) {
    ContenidoEspera(
        EsperaUiState.Resultado(ResultadoEvaluacion(50L, 1, "listo", "Había una vez", 81, 13, 16, 2, 8, 2, "Palabras nuevas", null))
    ) {}
}

@Preview(name = "Resultado · palabras por mejorar", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun ResultadoPalabrasPreview() = AppMovilTheme(dynamicColor = false) {
    val palabras = "Había una vez un cóndor que vivía en los Andes.".split(" ")
        .map { PalabraLeida(it, it == "cóndor" || it == "Andes.") }
    ContenidoEspera(
        EsperaUiState.Resultado(ResultadoEvaluacion(50L, 1, "listo", "Había una vez", 80, 8, 10, 2, 8, null, null, null, palabras)),
        palabraElegida = "cóndor",
        onEscuchar = {},
        onVolverAlMapa = {}
    )
}

@Preview(name = "Espera · lista", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun EsperaListaPreview() = AppMovilTheme(dynamicColor = false) {
    ContenidoEspera(EsperaUiState.Lista("Había una vez un cóndor que vivía en los Andes.")) {}
}
