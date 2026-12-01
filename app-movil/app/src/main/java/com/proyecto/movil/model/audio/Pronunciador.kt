package com.proyecto.movil.model.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

// T-430 (US-14): dice en voz alta la palabra que el niño toca, con la voz del teléfono (sin internet)
interface IPronunciador {
    fun decir(palabra: String)

    // Dictado: lento = más despacio (velocidad 0,6), para que el niño escuche cada palabra
    fun decir(texto: String, lento: Boolean) = decir(texto)
}

class PronunciadorTts(private val contexto: Context) : IPronunciador {

    private var tts: TextToSpeech? = null
    private var listo = false
    private var pendiente: String? = null   // la que tocó mientras la voz todavía se preparaba

    private var velocidad = VELOCIDAD_NORMAL

    override fun decir(palabra: String) = decir(palabra, lento = false)

    override fun decir(texto: String, lento: Boolean) {
        velocidad = if (lento) VELOCIDAD_LENTA else VELOCIDAD_NORMAL
        if (listo) {
            hablar(texto)
            return
        }
        pendiente = texto
        // La voz se prepara la primera vez que se usa
        if (tts == null) tts = TextToSpeech(contexto) { estado -> alPrepararse(estado) }
    }

    private fun alPrepararse(estado: Int) {
        val motor = tts ?: return
        listo = estado == TextToSpeech.SUCCESS
        if (listo) {
            // Español de Perú; si el teléfono no lo tiene, cualquier español
            if (motor.setLanguage(Locale.forLanguageTag("es-PE")) < TextToSpeech.LANG_AVAILABLE) {
                motor.setLanguage(Locale.forLanguageTag("es"))
            }
            pendiente?.let { hablar(it) }
        }
        pendiente = null
    }

    private fun hablar(texto: String) {
        tts?.setSpeechRate(velocidad)
        tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "palabra")
    }

    companion object {
        const val VELOCIDAD_NORMAL = 0.8f   // un poco más lento para que el niño escuche bien
        const val VELOCIDAD_LENTA = 0.6f
    }
}
