package com.leeconmigo.app.audio

import androidx.compose.runtime.State

/** La voz que guía. Nunca suenan dos audios a la vez: decir algo nuevo calla lo anterior. */
interface Guia {
    /** Clave del audio que suena ahora mismo, o null en silencio. Las pantallas pintan con esto. */
    val sonando: State<String?>
    /** En qué letra del texto va la voz, o -1 si no se sabe. Con esto se marca cada palabra mientras suena. */
    val letra: State<Int>
    fun decir(claves: List<String>, alTerminar: () -> Unit = {})
    fun callar()
    /** Calla y conserva el turno de audio mientras el micrófono escucha, para que no regrese la música. [alPerder] avisa si lo pide una llamada. */
    fun guardarSilencio(alPerder: () -> Unit)
    fun soltar()
}

fun Guia.decir(vararg claves: String, alTerminar: () -> Unit = {}) = decir(claves.toList(), alTerminar)
