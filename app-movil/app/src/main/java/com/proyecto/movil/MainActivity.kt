package com.proyecto.movil

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.proyecto.movil.navegacion.NavegacionApp
import com.proyecto.movil.ui.theme.AppMovilTheme
import com.proyecto.movil.ui.theme.ColoresAventura

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 15+ dibuja la app detrás de la barra de estado. Se deja la barra transparente
        // con íconos oscuros (el fondo es crema) y todas las pantallas empiezan debajo de ella
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            AppMovilTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ColoresAventura.Cielo) {
                    // Solo las barras del sistema: el teclado lo maneja cada pantalla (imePadding en el editor)
                    Box(Modifier.fillMaxSize().systemBarsPadding()) {
                        NavegacionApp()
                    }
                }
            }
        }
    }
}
