package com.proyecto.movil.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.movil.Dependencias
import com.proyecto.movil.model.Ejercicio
import com.proyecto.movil.model.TipoReto
import com.proyecto.movil.model.local.IAlmacenSesion
import com.proyecto.movil.view.PantallaCodigoAula
import com.proyecto.movil.view.PantallaConsigna
import com.proyecto.movil.view.PantallaDetalleNivel
import com.proyecto.movil.view.PantallaEditor
import com.proyecto.movil.view.PantallaEspera
import com.proyecto.movil.view.PantallaGrabacion
import com.proyecto.movil.view.PantallaLeccion
import com.proyecto.movil.view.PantallaLectura
import com.proyecto.movil.view.PantallaMapa
import com.proyecto.movil.view.PantallaPerfiles
import com.proyecto.movil.view.PantallaPin
import com.proyecto.movil.view.PantallaPreguntas
import com.proyecto.movil.view.PantallaPractica

private val ARGUMENTO_NIVEL = listOf(navArgument(Rutas.ARG_NIVEL) { type = NavType.IntType })

private fun NavBackStackEntry.nivelId() = arguments?.getInt(Rutas.ARG_NIVEL) ?: 0

// Borra el historial: con "atrás" no se regresa a la pantalla anterior (PIN o mapa de otro niño)
private fun NavHostController.irSinVolver(ruta: String) = navigate(ruta) {
    popUpTo(graph.id) { inclusive = true }
}

// Navegación de la app: qué pantalla se abre con cada acción del niño
@Composable
fun NavegacionApp(almacen: IAlmacenSesion = Dependencias.almacenSesion) {
    val nav = rememberNavController()
    // T-205: si el niño no cerró sesión, la tablet abre directo en su mapa (se decide una sola vez)
    val inicio = remember { if (almacen.leer() != null) Rutas.MAPA else Rutas.CODIGO_AULA }

    NavHost(navController = nav, startDestination = inicio) {
        composable(Rutas.CODIGO_AULA) {
            PantallaCodigoAula(onContinuar = { codigo ->
                val limpio = codigo.trim()
                almacen.guardarCodigoAula(limpio)   // T-205: para volver aquí al salir
                nav.navigate(Rutas.perfiles(limpio))
            })
        }
        composable(Rutas.PERFILES) { entrada ->
            PantallaPerfiles(
                codigoAula = entrada.arguments?.getString(Rutas.ARG_CODIGO_AULA) ?: "",
                onPerfilElegido = { perfil -> nav.navigate(Rutas.pin(perfil.id, perfil.nombre, perfil.avatarUrl)) },
                // Si el código no sirve, vuelve a la pantalla para escribir otro
                onCambiarCodigo = { if (!nav.popBackStack()) nav.irSinVolver(Rutas.CODIGO_AULA) }
            )
        }
        composable(
            Rutas.PIN,
            arguments = listOf(
                navArgument(Rutas.ARG_ESTUDIANTE) { type = NavType.LongType },
                navArgument(Rutas.ARG_NOMBRE) { defaultValue = "" },
                navArgument(Rutas.ARG_AVATAR) { defaultValue = "" }
            )
        ) { entrada ->
            val args = entrada.arguments
            PantallaPin(
                estudianteId = args?.getLong(Rutas.ARG_ESTUDIANTE) ?: 0L,
                nombre = args?.getString(Rutas.ARG_NOMBRE) ?: "",
                avatarUrl = args?.getString(Rutas.ARG_AVATAR) ?: "",
                onVolver = { nav.popBackStack() },
                onSesionIniciada = { nav.irSinVolver(Rutas.MAPA) }
            )
        }
        composable(Rutas.MAPA) {
            PantallaMapa(
                onAbrirNivel = { nivelId -> nav.navigate(Rutas.nivel(nivelId)) },
                // Pestaña Tareas: una pendiente de lectura u oralidad abre su lectura; las demás
                // (entregadas, vencidas, calificadas o de escritura) abren sus preguntas con la nota
                onAbrirLeccion = { leccionId -> nav.navigate(Rutas.practica(leccionId)) },
                onAbrirTarea = { tarea ->
                    if (tarea.esPendiente && !tarea.esDeEscritura) nav.navigate(Rutas.tarea(tarea.asignacionId))
                    else nav.navigate(Rutas.preguntas(tarea.asignacionId, 0, sinGrabacion = tarea.esDeEscritura))
                },
                // T-208: vuelve a "¿Quién eres?" del mismo salón para que entre otro niño
                onSalir = { codigoAula ->
                    nav.irSinVolver(Rutas.CODIGO_AULA)
                    if (!codigoAula.isNullOrBlank()) nav.navigate(Rutas.perfiles(codigoAula))
                }
            )
        }
        composable(Rutas.NIVEL, arguments = ARGUMENTO_NIVEL) { entrada ->
            PantallaDetalleNivel(
                nivelId = entrada.nivelId(),
                onVolver = { nav.popBackStack() },
                onComenzar = { detalle ->
                    when (detalle.reto) {
                        // Primero la lección de calentamiento; si no hay ejercicios pasa sola a la lectura
                        TipoReto.LECTURA, TipoReto.ORALIDAD -> nav.navigate(Rutas.leccionAntes(detalle.id))
                        TipoReto.ESCRITURA -> nav.navigate(Rutas.consigna(detalle.id))
                        TipoReto.DESCONOCIDO -> Unit
                    }
                }
            )
        }
        composable(Rutas.LECTURA, arguments = ARGUMENTO_NIVEL) { entrada ->
            PantallaLectura(
                nivelId = entrada.nivelId(),
                onVolver = { nav.popBackStack() },
                onGrabar = { lectura -> nav.navigate(Rutas.grabar(lectura.nivelId)) },
                onPreguntas = { lectura ->
                    lectura.asignacionId?.let { nav.navigate(Rutas.preguntas(it, lectura.nivelId)) }
                }
            )
        }
        // Fase 3: lección de práctica; al terminar (o saltar) vuelve al mapa, que se actualiza
        composable(
            Rutas.PRACTICA,
            arguments = listOf(navArgument(Rutas.ARG_LECCION) { type = NavType.LongType })
        ) { entrada ->
            PantallaPractica(
                leccionId = entrada.arguments?.getLong(Rutas.ARG_LECCION) ?: 0L,
                onSalir = { nav.popBackStack(Rutas.MAPA, inclusive = false) }
            )
        }
        // Lectura de una tarea pendiente desde la pestaña Tareas (sin calentamiento: es el texto del profesor)
        composable(
            Rutas.TAREA,
            arguments = listOf(navArgument(Rutas.ARG_ASIGNACION) { type = NavType.LongType })
        ) { entrada ->
            val asignacionId = entrada.arguments?.getLong(Rutas.ARG_ASIGNACION) ?: 0L
            PantallaLectura(
                nivelId = 0,
                asignacionId = asignacionId,
                onVolver = { nav.popBackStack() },
                onGrabar = { lectura -> nav.navigate(Rutas.grabar(lectura.nivelId, asignacionId)) },
                onPreguntas = { nav.navigate(Rutas.preguntas(asignacionId, 0)) }
            )
        }
        composable(
            Rutas.GRABAR,
            arguments = listOf(
                navArgument(Rutas.ARG_NIVEL) { type = NavType.IntType },
                navArgument(Rutas.ARG_ASIGNACION) { type = NavType.LongType; defaultValue = Rutas.SIN_TAREA }
            )
        ) { entrada ->
            val asignacionId = entrada.arguments?.getLong(Rutas.ARG_ASIGNACION)?.takeIf { it != Rutas.SIN_TAREA }
            // Una tarea usa el texto que ya cargó su pantalla (si ya se entregó, el backend no lo vuelve a dar)
            val entradaTarea = remember(entrada) {
                if (asignacionId == null) null else runCatching { nav.getBackStackEntry(Rutas.TAREA) }.getOrNull()
            }
            PantallaGrabacion(
                nivelId = entrada.nivelId(),
                asignacionId = asignacionId,
                onVolver = { nav.popBackStack() },
                // T-418: al enviar pasa a las preguntas de comprensión y luego a la espera (la IA trabaja
                // mientras tanto); "atrás" ya no regresa a la grabación. Una tarea va directo a la espera
                onEnviada = { evidenciaId ->
                    val destino = if (asignacionId != null) Rutas.espera(evidenciaId)
                    else Rutas.leccionDespues(entrada.nivelId(), evidenciaId)
                    nav.navigate(destino) { popUpTo(Rutas.GRABAR) { inclusive = true } }
                },
                lecturaViewModel = if (entradaTarea != null) viewModel(entradaTarea) else viewModel()
            )
        }
        // Lección interactiva: "antes" lleva a la lectura y "despues" al resultado de la grabación.
        // No cambia las estrellas: esas salen de la IA
        composable(
            Rutas.LECCION,
            arguments = listOf(
                navArgument(Rutas.ARG_NIVEL) { type = NavType.IntType },
                navArgument(Rutas.ARG_MOMENTO) { defaultValue = Ejercicio.ANTES },
                navArgument(Rutas.ARG_EVIDENCIA) { type = NavType.LongType; defaultValue = 0L }
            )
        ) { entrada ->
            val nivelId = entrada.nivelId()
            val momento = entrada.arguments?.getString(Rutas.ARG_MOMENTO) ?: Ejercicio.ANTES
            val evidenciaId = entrada.arguments?.getLong(Rutas.ARG_EVIDENCIA) ?: 0L
            PantallaLeccion(
                nivelId = nivelId,
                momento = momento,
                onTerminar = {
                    val destino = if (momento == Ejercicio.DESPUES) Rutas.espera(evidenciaId) else Rutas.lectura(nivelId)
                    nav.navigate(destino) { popUpTo(Rutas.LECCION) { inclusive = true } }
                }
            )
        }
        composable(
            Rutas.ESPERA,
            arguments = listOf(navArgument(Rutas.ARG_EVIDENCIA) { type = NavType.LongType })
        ) { entrada ->
            PantallaEspera(
                evidenciaId = entrada.arguments?.getLong(Rutas.ARG_EVIDENCIA) ?: 0L,
                onVolverAlMapa = { nav.popBackStack(Rutas.MAPA, inclusive = false) },
                // T-431: vuelve a la lectura del mismo nivel (o de la tarea) para leer y grabar otra vez
                onIntentarDeNuevo = { nivelId ->
                    if (!nav.popBackStack(Rutas.TAREA, inclusive = false) && !nav.popBackStack(Rutas.LECTURA, inclusive = false)) {
                        nav.navigate(Rutas.lectura(nivelId)) { popUpTo(Rutas.MAPA) }
                    }
                },
                onResponderPreguntas = { asignacionId, nivelId -> nav.navigate(Rutas.preguntas(asignacionId, nivelId)) }
            )
        }
        // Preguntas del fragmento que asignó el docente (backend de Noemí)
        composable(
            Rutas.PREGUNTAS,
            arguments = listOf(
                navArgument(Rutas.ARG_ASIGNACION) { type = NavType.LongType },
                navArgument(Rutas.ARG_NIVEL) { type = NavType.IntType; defaultValue = 0 },
                navArgument(Rutas.ARG_SIN_GRABACION) { type = NavType.BoolType; defaultValue = false }
            )
        ) { entrada ->
            PantallaPreguntas(
                asignacionId = entrada.arguments?.getLong(Rutas.ARG_ASIGNACION) ?: 0L,
                nivelId = entrada.nivelId(),
                sinGrabacion = entrada.arguments?.getBoolean(Rutas.ARG_SIN_GRABACION) ?: false,
                onVolver = { nav.popBackStack() }
            )
        }
        composable(Rutas.CONSIGNA, arguments = ARGUMENTO_NIVEL) { entrada ->
            PantallaConsigna(
                nivelId = entrada.nivelId(),
                onVolver = { nav.popBackStack() },
                onEmpezar = { consigna -> nav.navigate(Rutas.escribir(consigna.nivelId)) }
            )
        }
        composable(Rutas.ESCRIBIR, arguments = ARGUMENTO_NIVEL) { entrada ->
            PantallaEditor(
                nivelId = entrada.nivelId(),
                onVolver = { nav.popBackStack() },
                // T-435: después de enviar el texto vuelve al mapa (se refresca con el nivel desbloqueado)
                onVolverAlMapa = { nav.popBackStack(Rutas.MAPA, inclusive = false) }
            )
        }
    }
}
