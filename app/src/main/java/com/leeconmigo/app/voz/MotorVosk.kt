package com.leeconmigo.app.voz

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import kotlin.concurrent.thread

/**
 * Escucha de verdad, sin internet. El sonido se procesa en memoria: nunca se escribe en el teléfono ni sale de él.
 * Los tiempos salen de la prueba del 12 de diciembre de 2026 en un Redmi Note 9S.
 */
class MotorVosk(contexto: Context) : MotorVoz {
    override val simulado = false
    override var listo = false; private set

    private val principal = Handler(Looper.getMainLooper())
    private var modelo: Model? = null
    private var escucha: Escucha? = null

    init {
        // Si el modelo no carga, la app no se detiene: cada lectura responde "no alcancé a oír" y se puede seguir sin hablar.
        StorageService.unpack(contexto, "modelo-es", "modelo", { modelo = it; listo = true }, { listo = true })
    }

    override fun escuchar(vocabulario: List<String>, ultimas: Set<String>, fin: (List<PalabraOida>) -> Unit, falla: () -> Unit) {
        cancelar()
        val m = modelo ?: return falla()
        try {
            escucha = Escucha(m, vocabulario.distinct(), ultimas, fin, falla).also { it.empezar() }
        } catch (_: Exception) {
            escucha?.cancelar()
            escucha = null
            falla()
        }
    }

    override fun terminar() { escucha?.cerrar() }
    override fun cancelar() { escucha?.cancelar() }

    private inner class Escucha(
        m: Model, lista: List<String>, private val ultimas: Set<String>,
        private val fin: (List<PalabraOida>) -> Unit, private val falla: () -> Unit,
    ) : RecognitionListener {
        private val rec = Recognizer(m, FRECUENCIA, JSONArray(lista).toString()).apply { setWords(true) }
        private val servicio = try { SpeechService(rec, FRECUENCIA) } catch (e: Exception) { rec.close(); throw e }
        private val oidas = mutableListOf<PalabraOida>()
        private var ultimo = ""
        private var cerrando = false
        private var viva = true
        private val cierra = Runnable { cerrar() }
        private val tope = Runnable { cerrar() }

        fun empezar() {
            servicio.startListening(this)
            principal.postDelayed(cierra, SIN_VOZ)
            principal.postDelayed(tope, MAXIMO)
        }

        private fun oyoAlgo() {
            if (cerrando) return
            principal.removeCallbacks(cierra)
            // Si ya se oyó la última palabra, cierra pronto. Si falta, da tiempo de seguir leyendo.
            val completa = ultimo.ifBlank { oidas.lastOrNull()?.texto.orEmpty() }.split(" ").last() in ultimas
            principal.postDelayed(cierra, if (completa) YA_ACABO else LE_FALTA)
        }

        private fun quitarRelojes() { principal.removeCallbacks(cierra); principal.removeCallbacks(tope) }

        fun cerrar() {
            if (cerrando) return
            cerrando = true
            quitarRelojes()
            thread { servicio.stop() }
        }

        fun cancelar() {
            if (!viva) return
            viva = false
            quitarRelojes()
            soltar()
        }

        private fun soltar() {
            if (escucha === this) escucha = null
            // Si se suelta antes de que Vosk arranque su hilo, cancel() truena por dentro (cierre visto el 16 dic 2026): se ignora.
            thread { runCatching { servicio.cancel() }; runCatching { servicio.shutdown() }; runCatching { rec.close() } }
        }

        override fun onPartialResult(h: String?) {
            if (!viva) return
            val p = JSONObject(h ?: return).optString("partial")
            if (p.isNotBlank() && p != ultimo) { ultimo = p; oyoAlgo() }
        }

        override fun onResult(h: String?) {
            if (!viva) return
            val nuevas = palabras(h)
            oidas += nuevas
            ultimo = ""
            if (nuevas.isNotEmpty()) oyoAlgo()
        }

        override fun onFinalResult(h: String?) {
            if (!viva) return
            viva = false
            oidas += palabras(h)
            quitarRelojes()
            soltar()
            fin(oidas.toList())
        }

        override fun onError(e: Exception?) {
            if (!viva) return
            viva = false
            quitarRelojes()
            soltar()
            falla()
        }

        override fun onTimeout() = cerrar()
    }

    companion object {
        const val FRECUENCIA = 16000f
        /** Nadie ha hablado todavía. En la prueba eran 6 s; se da más tiempo a quien apenas se anima. */
        private const val SIN_VOZ = 9000L
        private const val LE_FALTA = 5000L
        private const val YA_ACABO = 2000L
        private const val MAXIMO = 25000L

        /** Las palabras de una respuesta de Vosk. */
        fun palabras(json: String?): List<PalabraOida> {
            val r = JSONObject(json ?: return emptyList()).optJSONArray("result") ?: return emptyList()
            return (0 until r.length()).map(r::getJSONObject).map { PalabraOida(it.getString("word"), it.optDouble("conf", 0.0), it.optDouble("start"), it.optDouble("end")) }
        }
    }
}
