package com.leeconmigo.app.audio

import android.content.Context
import android.media.AudioManager
import kotlin.math.ceil

/** Con el teléfono callado, quien no lee se queda sin guía. Aquí se sube lo justo para que la oiga. */
object Volumen {
    const val MINIMO = .30f

    /** A qué nivel hay que subir, o null si ya se oye. */
    fun nivel(actual: Int, maximo: Int): Int? = ceil(maximo * MINIMO).toInt().takeIf { actual < it }

    /** Sube el volumen de la música y los videos, nunca el del timbre. Devuelve si de verdad lo subió. */
    fun asegurar(contexto: Context): Boolean = runCatching {
        val a = contexto.getSystemService(AudioManager::class.java)
        val musica = AudioManager.STREAM_MUSIC
        val sube = nivel(a.getStreamVolume(musica), a.getStreamMaxVolume(musica)) ?: return false
        // Android enseña su barra de volumen, que sale junto a los botones de los que habla la guía.
        a.setStreamVolume(musica, sube, AudioManager.FLAG_SHOW_UI)
        a.getStreamVolume(musica) >= sube
    }.getOrDefault(false)
}
