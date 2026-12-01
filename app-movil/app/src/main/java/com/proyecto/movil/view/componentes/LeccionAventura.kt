package com.proyecto.movil.view.componentes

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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.movil.R
import com.proyecto.movil.model.Ejercicio
import com.proyecto.movil.ui.theme.ColoresAventura
import com.proyecto.movil.viewmodel.EstadoRespuesta
import com.proyecto.movil.viewmodel.LeccionUiState

private val VerdeFranja = Color(0xFFD7F5D0)
private val VerdeTexto = Color(0xFF2E7D1F)
private val RojoFranja = Color(0xFFFFE0E0)
private val RojoTexto = Color(0xFFB3261E)
private val AzulSuave = Color(0xFFDDF0FC)
private val ANCHO_MAXIMO = 640.dp

// Lección como en un camino de aventura: barra de avance, el koala con el enunciado, las opciones,
// COMPROBAR y la franja verde o roja con CONTINUAR. Sin ViewModel: para @Preview y pruebas
@Composable
fun LeccionAventura(
    estado: LeccionUiState,
    onElegir: (Int) -> Unit,
    onQuitar: (Int) -> Unit,
    onComprobar: () -> Unit,
    onContinuar: () -> Unit,
    onSaltar: () -> Unit,
    onEscuchar: () -> Unit = {},
    onEscucharLento: () -> Unit = {},
    onNoPuedoEscuchar: () -> Unit = {},
    onElegirIzquierda: (Int) -> Unit = {},
    onElegirDerecha: (Int) -> Unit = {},
    onLimpiarFallo: () -> Unit = {}
) {
    // En pares, el intento fallido parpadea en rojo un momento y se suelta
    LaunchedEffect(estado.pares.fallo) {
        if (estado.pares.fallo != null) {
            delay(600)
            onLimpiarFallo()
        }
    }
    Column(
        Modifier.fillMaxSize().background(ColoresAventura.Cielo),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier.widthIn(max = ANCHO_MAXIMO).fillMaxWidth().weight(1f).padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Cabecera(estado, onSaltar)
            Spacer(Modifier.height(16.dp))
            val ejercicio = estado.actual
            if (estado.cargando || ejercicio == null) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ColoresAventura.Turquesa, modifier = Modifier.size(56.dp).testTag("cargando_leccion"))
                }
            } else {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                    Text(
                        titulo(ejercicio),
                        fontSize = 26.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoOscuro,
                        modifier = Modifier.testTag("titulo_ejercicio")
                    )
                    Spacer(Modifier.height(12.dp))
                    KoalaConGlobo(ejercicio, estado.estado == EstadoRespuesta.CORRECTO, onEscuchar, onEscucharLento)
                    Spacer(Modifier.height(20.dp))
                    when {
                        ejercicio.tipo == Ejercicio.PARES -> Pares(ejercicio, estado, onElegirIzquierda, onElegirDerecha)
                        ejercicio.esDeSecuencia -> Fichas(ejercicio, estado, onElegir, onQuitar)
                        else -> Opciones(ejercicio, estado, onElegir)
                    }
                    if (ejercicio.tipo == Ejercicio.DICTADO && estado.estado == EstadoRespuesta.RESPONDIENDO) {
                        Spacer(Modifier.height(16.dp))
                        TextButton(
                            onClick = onNoPuedoEscuchar,
                            modifier = Modifier.align(Alignment.CenterHorizontally).testTag("boton_no_puedo_escuchar")
                        ) {
                            Text("NO PUEDO ESCUCHAR AHORA", fontSize = 16.sp, fontWeight = FontWeight.Black, color = ColoresAventura.TextoSuave)
                        }
                    }
                }
            }
        }
        if (!estado.cargando && estado.actual != null) Pie(estado, onComprobar, onContinuar)
    }
}

@Composable
private fun Cabecera(estado: LeccionUiState, onSaltar: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        // COMBO arriba de la barra, como en el mockup
        Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
            if (estado.mostrarCombo) {
                Text(
                    "COMBO x${estado.combo}", fontSize = 18.sp, fontWeight = FontWeight.Black,
                    color = ColoresAventura.AmarilloBorde, modifier = Modifier.testTag("combo_leccion")
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onSaltar, modifier = Modifier.testTag("boton_saltar_leccion")) {
                Text("Saltar", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = ColoresAventura.TextoSuave)
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(ColoresAventura.Linea)
                    .semantics { contentDescription = "Avance ${(estado.progreso * 100).toInt()} por ciento" }
                    .testTag("barra_progreso_leccion")
            ) {
                Box(
                    Modifier.fillMaxWidth(estado.progreso.coerceIn(0f, 1f)).fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp)).background(ColoresAventura.Amarillo)
                )
            }
        }
    }
}

private fun titulo(e: Ejercicio) = when (e.tipo) {
    Ejercicio.FORMA_PALABRA -> "Forma la palabra"
    Ejercicio.ORDENA_ORACION -> "Ordena la oración"
    Ejercicio.COMPLETA -> "Completa la oración"
    Ejercicio.ESCUCHA_ELIGE -> "Escucha y elige la palabra"
    Ejercicio.PARES -> "Selecciona los pares"
    Ejercicio.ARMA_ORACION -> "Arma la oración"
    Ejercicio.DICTADO -> "Escucha y arma la oración"
    Ejercicio.ELIGE_FORMA -> "Elige la forma correcta"
    Ejercicio.CLASIFICA -> "Clasifica la palabra"
    Ejercicio.CORRIGE -> "Corrige la oración"
    else -> "Lee y responde"
}

// Botón con el altavoz (normal) o con la tortuga escrita (lento)
@Composable
private fun BotonEscuchar(texto: String, descripcion: String, tag: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = descripcion }
            .padding(6.dp)
            .testTag(tag)
    ) {
        Icon(painterResource(R.drawable.ic_altavoz), contentDescription = null, tint = ColoresAventura.Azul, modifier = Modifier.size(36.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoOscuro)
    }
}

// El koala (feliz al acertar) y un globo con la pregunta, la oración con hueco o los botones para escuchar
@Composable
private fun KoalaConGlobo(e: Ejercicio, feliz: Boolean, onEscuchar: () -> Unit, onEscucharLento: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Koala(tamano = 96.dp, saludando = false, soloCara = true, feliz = feliz, modifier = Modifier.testTag(if (feliz) "koala_feliz" else "koala_leccion"))
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(ColoresAventura.Tarjeta)
                .border(2.dp, ColoresAventura.Linea, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            when (e.tipo) {
                Ejercicio.ESCUCHA_ELIGE -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClick = onEscuchar)
                        .semantics { contentDescription = "Escuchar la palabra" }
                        .padding(6.dp)
                        .testTag("boton_escuchar")
                ) {
                    Icon(painterResource(R.drawable.ic_altavoz), contentDescription = null, tint = ColoresAventura.Azul, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Toca para escuchar", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoOscuro)
                }
                // Dictado: la oración no se muestra, solo se escucha (normal o lento)
                Ejercicio.DICTADO -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BotonEscuchar("Escuchar", "Escuchar la oración", "boton_escuchar", onEscuchar)
                    BotonEscuchar("Lento", "Escuchar la oración despacio", "boton_escuchar_lento", onEscucharLento)
                }
                Ejercicio.FORMA_PALABRA, Ejercicio.ORDENA_ORACION -> Text(
                    if (e.tipo == Ejercicio.FORMA_PALABRA) "Toca las sílabas en orden" else "Toca las palabras en orden",
                    fontSize = 19.sp, fontWeight = FontWeight.Bold, color = ColoresAventura.TextoOscuro
                )
                else -> Text(
                    e.enunciado.orEmpty(), fontSize = 21.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold,
                    color = ColoresAventura.TextoOscuro, modifier = Modifier.testTag("enunciado_ejercicio")
                )
            }
        }
    }
}

// Opción múltiple, completa y escucha: una tarjeta por opción; la elegida se pinta
@Composable
private fun Opciones(e: Ejercicio, estado: LeccionUiState, onElegir: (Int) -> Unit) {
    val respondido = estado.estado != EstadoRespuesta.RESPONDIENDO
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        e.opciones.orEmpty().forEachIndexed { i, opcion ->
            val elegida = i in estado.seleccion
            val esLaCorrecta = respondido && opcion.equals(e.respuesta, ignoreCase = true)
            val (fondo, borde, texto) = when {
                esLaCorrecta -> Triple(VerdeFranja, VerdeTexto, VerdeTexto)
                elegida && respondido -> Triple(RojoFranja, RojoTexto, RojoTexto)
                elegida -> Triple(AzulSuave, ColoresAventura.Azul, ColoresAventura.AzulBorde)
                else -> Triple(ColoresAventura.Tarjeta, ColoresAventura.Linea, ColoresAventura.TextoOscuro)
            }
            Ficha(opcion, fondo, borde, texto, Modifier.fillMaxWidth().testTag("opcion_$i"), habilitada = !respondido) { onElegir(i) }
        }
    }
}

// Selecciona los pares: dos columnas desordenadas; al unir una pareja queda en verde y se apaga
@Composable
private fun Pares(e: Ejercicio, estado: LeccionUiState, onIzquierda: (Int) -> Unit, onDerecha: (Int) -> Unit) {
    val pares = e.pares
    val p = estado.pares
    val respondido = estado.estado != EstadoRespuesta.RESPONDIENDO
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().testTag("pares")) {
        listOf(true, false).forEach { esIzquierda ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                val orden = if (esIzquierda) p.izquierda else p.derecha
                orden.forEachIndexed { lugar, par ->
                    val texto = if (esIzquierda) pares[par].first else pares[par].second
                    val hecho = par in p.hechos
                    val elegida = (if (esIzquierda) p.elegidaIzquierda else p.elegidaDerecha) == par
                    val fallida = p.fallo?.let { (if (esIzquierda) it.first else it.second) == par } == true
                    val (fondo, borde, color) = when {
                        hecho -> Triple(VerdeFranja, VerdeTexto, VerdeTexto.copy(alpha = 0.6f))
                        fallida -> Triple(RojoFranja, RojoTexto, RojoTexto)
                        elegida -> Triple(AzulSuave, ColoresAventura.Azul, ColoresAventura.AzulBorde)
                        else -> Triple(ColoresAventura.Tarjeta, ColoresAventura.Linea, ColoresAventura.TextoOscuro)
                    }
                    Ficha(
                        texto, fondo, borde, color,
                        Modifier.fillMaxWidth().testTag(if (esIzquierda) "par_izq_$lugar" else "par_der_$lugar"),
                        habilitada = !hecho && !respondido
                    ) { if (esIzquierda) onIzquierda(par) else onDerecha(par) }
                }
            }
        }
    }
}

// Forma la palabra y ordena la oración: arriba lo que va armando; abajo las fichas que quedan
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Fichas(e: Ejercicio, estado: LeccionUiState, onElegir: (Int) -> Unit, onQuitar: (Int) -> Unit) {
    val opciones = e.opciones.orEmpty()
    val respondido = estado.estado != EstadoRespuesta.RESPONDIENDO
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .border(2.dp, ColoresAventura.Linea, RoundedCornerShape(16.dp))
            .padding(10.dp)
            .testTag("respuesta_armada")
    ) {
        estado.seleccion.forEachIndexed { lugar, i ->
            Ficha(opciones[i], ColoresAventura.Tarjeta, ColoresAventura.AzulBorde, ColoresAventura.TextoOscuro,
                Modifier.testTag("ficha_elegida_$lugar"), habilitada = !respondido) { onQuitar(lugar) }
        }
    }
    Spacer(Modifier.height(24.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        opciones.forEachIndexed { i, opcion ->
            val usada = i in estado.seleccion
            // La usada deja su hueco gris, como en el mockup
            Ficha(
                opcion,
                if (usada) ColoresAventura.Bloqueado else ColoresAventura.Tarjeta,
                if (usada) ColoresAventura.Bloqueado else ColoresAventura.Linea,
                if (usada) ColoresAventura.Bloqueado else ColoresAventura.TextoOscuro,
                Modifier.testTag("ficha_$i"),
                habilitada = !usada && !respondido
            ) { onElegir(i) }
        }
    }
}

// Ficha blanca con borde y relieve abajo
@Composable
private fun Ficha(
    texto: String, fondo: Color, borde: Color, colorTexto: Color, modifier: Modifier,
    habilitada: Boolean, onClick: () -> Unit
) {
    Text(
        texto,
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        color = colorTexto,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(borde)
            .clickable(enabled = habilitada, role = Role.Button, onClick = onClick)
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(fondo)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    )
}

// COMPROBAR; o la franja verde/roja con CONTINUAR
@Composable
private fun Pie(estado: LeccionUiState, onComprobar: () -> Unit, onContinuar: () -> Unit) {
    val respondido = estado.estado != EstadoRespuesta.RESPONDIENDO
    val correcto = estado.estado == EstadoRespuesta.CORRECTO
    Box(
        Modifier
            .fillMaxWidth()
            .background(if (!respondido) Color.Transparent else if (correcto) VerdeFranja else RojoFranja)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(Modifier.widthIn(max = ANCHO_MAXIMO).fillMaxWidth()) {
            if (!respondido) {
                BotonAventura(
                    "COMPROBAR", onComprobar, Modifier.fillMaxWidth().testTag("boton_comprobar"),
                    estilo = EstiloBoton.Exito, enabled = estado.puedeComprobar
                )
            } else {
                if (correcto) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("franja_correcto")) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = VerdeTexto, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("¡Correcto!", fontSize = 24.sp, fontWeight = FontWeight.Black, color = VerdeTexto)
                    }
                } else {
                    Column(Modifier.testTag("franja_incorrecto")) {
                        Text("La respuesta era:", fontSize = 20.sp, fontWeight = FontWeight.Black, color = RojoTexto)
                        Text(estado.actual?.respuesta.orEmpty(), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = RojoTexto)
                    }
                }
                Spacer(Modifier.height(12.dp))
                BotonAventura(
                    "CONTINUAR", onContinuar, Modifier.fillMaxWidth().testTag("boton_continuar"),
                    estilo = if (correcto) EstiloBoton.Exito else EstiloBoton.Alterno
                )
            }
        }
    }
}
