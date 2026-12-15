package com.leeconmigo.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.leeconmigo.app.R

/** Sonidos breves de la app. Nunca hay un sonido negativo. */
interface Efectos {
    fun abreMicrofono()
    fun cierraMicrofono()
    fun pega()
    fun acorde()
    fun soltar()
}

class EfectosSonoros(contexto: Context) : Efectos {
    private val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val abre = pool.load(contexto, R.raw.tono_abre, 1)
    private val cierra = pool.load(contexto, R.raw.tono_cierra, 1)
    private val papel = pool.load(contexto, R.raw.papel, 1)
    private val final = pool.load(contexto, R.raw.acorde, 1)
    private fun tocar(id: Int, v: Float) { pool.play(id, v, v, 1, 0, 1f) }
    override fun abreMicrofono() = tocar(abre, .5f)
    override fun cierraMicrofono() = tocar(cierra, .5f)
    override fun pega() = tocar(papel, .7f)
    override fun acorde() = tocar(final, .45f)
    override fun soltar() = pool.release()
}
