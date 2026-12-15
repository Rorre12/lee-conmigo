package com.leeconmigo.app.voz

import android.os.Handler
import android.os.Looper

/**
 * Voz de mentira para construir y probar las pantallas. NO abre el micrófono.
 * Recorre los cuatro casos que las pantallas deben saber mostrar, siempre en el mismo orden.
 */
class MotorSimulado(private val demora: Long = 3800) : MotorVoz {
    override val simulado = true
    private val reloj = Handler(Looper.getMainLooper())
    private var pendiente: (() -> Unit)? = null
    private var turno = 0

    override fun escuchar(vocabulario: List<String>, ultimas: Set<String>, fin: (List<PalabraOida>) -> Unit, falla: () -> Unit) {
        cancelar()
        val oye = if ("medicina" in ultimas) FRASES[turno++ % FRASES.size] else if ("ruta" in ultimas) "tome la ruta" else ultimas.first()
        pendiente = { fin(oye.split(" ").filter(String::isNotBlank).mapIndexed { i, p -> PalabraOida(p, 0.95, i.toDouble(), i + 0.6) }) }
        reloj.postDelayed(::terminar, demora)
    }

    override fun terminar() {
        val p = pendiente ?: return
        cancelar()
        reloj.postDelayed(p, 350)
    }

    override fun cancelar() {
        pendiente = null
        reloj.removeCallbacksAndMessages(null)
    }

    companion object {
        val FRASES = listOf("tome la cocina", "tome la medicina", "", "to me la me di sí na")
    }
}
