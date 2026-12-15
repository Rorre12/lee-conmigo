package com.leeconmigo.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import java.util.Locale

/**
 * Toca `assets/audio/<clave>.ogg`. Si ese audio todavía no existe, lo dice la voz del teléfono (provisional),
 * y si el teléfono no tiene voz en español, espera en silencio lo que duraría la frase.
 * Poner los 41 audios definitivos en la carpeta basta: no hay que tocar el código.
 */
class GuiaHablada(private val contexto: Context, private val textos: Map<String, String>) : Guia {
    override val sonando = mutableStateOf<String?>(null)
    override val letra = mutableIntStateOf(-1)

    private val reloj = Handler(Looper.getMainLooper())
    private val grabados = contexto.assets.list("audio").orEmpty().toSet()
    private var reproductor: MediaPlayer? = null
    /** Cada pedido lleva un número: un aviso atrasado de otro pedido se ignora. */
    private var turno = 0
    private var cola = emptyList<String>()
    private var alTerminar: () -> Unit = {}

    private enum class Voz { PREPARANDO, LISTA, NO_HAY }
    private var voz = Voz.PREPARANDO
    private var alPreparar: (() -> Unit)? = null
    // Aparte de [reloj], porque parar() lo vacía y este aviso no se puede perder.
    private val arranque = Handler(Looper.getMainLooper())
    private val tts = TextToSpeech(contexto) { estado -> arranque.post { preparar(estado) } }

    private val atributos = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val sistema = contexto.getSystemService(AudioManager::class.java)
    private val foco = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(atributos)
        // Una llamada u otra app pide el sonido: la guía se calla y no revive sola.
        // Si solo piden bajar el volumen (lo hace TalkBack al hablar), la guía sigue.
        .setOnAudioFocusChangeListener({
            if (it == AudioManager.AUDIOFOCUS_LOSS || it == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) { val avisa = alPerderFoco; callar(); avisa() }
        }, arranque).build()
    private var alPerderFoco: () -> Unit = {}

    private fun preparar(estado: Int) {
        val hay = estado == TextToSpeech.SUCCESS && listOf(Locale.forLanguageTag("es-MX"), Locale.forLanguageTag("es-US"), Locale.forLanguageTag("es"))
            .any { tts.setLanguage(it) >= TextToSpeech.LANG_AVAILABLE }
        voz = if (hay) Voz.LISTA else Voz.NO_HAY
        if (hay) {
            tts.setAudioAttributes(atributos)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) = Unit
                override fun onDone(id: String) = avisar(id)
                override fun onRangeStart(id: String, desde: Int, hasta: Int, cuadro: Int) { reloj.post { if (id == turno.toString()) letra.intValue = desde } }
                @Deprecated("Lo pide la clase base") override fun onError(id: String) = avisar(id)
                override fun onError(id: String, codigo: Int) = avisar(id)
                private fun avisar(id: String) { reloj.post { if (id == turno.toString()) siguiente() } }
            })
        }
        alPreparar?.also { alPreparar = null }?.invoke()
    }

    override fun decir(claves: List<String>, alTerminar: () -> Unit) {
        parar()
        this.alTerminar = alTerminar
        cola = claves
        if (sistema.requestAudioFocus(foco) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return callar() // Hay una llamada.
        siguiente()
    }

    override fun callar() {
        parar()
        sistema.abandonAudioFocusRequest(foco)
    }

    override fun guardarSilencio(alPerder: () -> Unit) {
        parar()
        sistema.requestAudioFocus(foco)
        alPerderFoco = alPerder
    }

    override fun soltar() {
        callar()
        arranque.removeCallbacksAndMessages(null)
        tts.shutdown()
    }

    private fun parar() {
        turno++
        cola = emptyList()
        alTerminar = {}
        alPerderFoco = {}
        alPreparar = null
        sonando.value = null
        letra.intValue = -1
        reloj.removeCallbacksAndMessages(null)
        if (voz == Voz.LISTA) tts.stop()
        reproductor?.let { runCatching { it.stop() }; it.release() }
        reproductor = null
    }

    private fun siguiente() {
        turno++
        reproductor?.release()
        reproductor = null
        letra.intValue = -1
        val clave = cola.firstOrNull()
        sonando.value = clave
        if (clave == null) {
            sistema.abandonAudioFocusRequest(foco)
            alTerminar.also { alTerminar = {} }()
            return
        }
        cola = cola.drop(1)
        if ("$clave.ogg" in grabados && tocar(clave)) return
        when (voz) {
            Voz.PREPARANDO -> alPreparar = { hablar(clave) }
            else -> hablar(clave)
        }
    }

    private fun tocar(clave: String): Boolean = runCatching {
        val mio = turno
        contexto.assets.openFd("audio/$clave.ogg").use { f ->
            reproductor = MediaPlayer().apply {
                setAudioAttributes(atributos)
                setDataSource(f.fileDescriptor, f.startOffset, f.length)
                setOnCompletionListener { if (mio == turno) siguiente() }
                setOnErrorListener { _, _, _ -> if (mio == turno) siguiente(); true }
                prepare()
                start()
            }
        }
        if (clave in MARCAS) seguirFrase(clave, mio)
    }.isSuccess

    /** Un audio grabado no avisa por palabra: [MARCAS] dice en qué milisegundo empieza cada una. Si se regraba la frase, hay que medirla otra vez. */
    private fun seguirFrase(clave: String, mio: Int) {
        val r = reproductor
        val marcas = MARCAS[clave]
        if (mio != turno || r == null || marcas == null) return
        val palabra = marcas.indexOfLast { it <= r.currentPosition }.coerceAtLeast(0)
        letra.intValue = textos[clave].orEmpty().split(" ").take(palabra).sumOf { it.length + 1 }
        reloj.postDelayed({ seguirFrase(clave, mio) }, 40)
    }

    private companion object {
        val MARCAS = mapOf("frase_normal" to listOf(0, 300, 420), "frase_lenta" to listOf(0, 500, 760),
            "ruta_frase_normal" to listOf(0, 300, 400), "ruta_frase_lenta" to listOf(0, 540, 740))
    }

    private fun hablar(clave: String) {
        val texto = textos[clave].orEmpty()
        if (voz == Voz.LISTA) {
            tts.setSpeechRate(if (clave.endsWith("frase_lenta")) 0.55f else 0.88f)
            if (tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, turno.toString()) == TextToSpeech.SUCCESS) return
        }
        val mio = turno
        reloj.postDelayed({ if (mio == turno) siguiente() }, 500L + texto.length * 55L)
    }
}
