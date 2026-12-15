package com.leeconmigo.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.leeconmigo.app.contenido.RepositorioContenido
import com.leeconmigo.app.evaluacion.Estado
import com.leeconmigo.app.evaluacion.UMBRAL
import com.leeconmigo.app.evaluacion.silabasDe
import com.leeconmigo.app.evaluacion.evaluarLectura
import com.leeconmigo.app.evaluacion.unirSilabas
import com.leeconmigo.app.voz.MotorVosk
import com.leeconmigo.app.voz.PalabraOida
import org.json.JSONArray
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.StorageService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** El reconocedor de verdad, con la voz de la guía en lugar del micrófono. No mide precisión con personas. */
@RunWith(AndroidJUnit4::class)
class VoskRealTest {
    private val l = RepositorioContenido(ins.targetContext.assets).lecciones.first()
    private val ruta = RepositorioContenido(ins.targetContext.assets).lecciones.last()

    private fun oye(audio: String, l: com.leeconmigo.app.contenido.Leccion = this.l): List<PalabraOida> {
        // Las grabaciones de la guía no van en el repositorio público: sin ellas, la prueba se salta.
        val leido = runCatching { ins.context.assets.open("$audio.pcm").readBytes() }.getOrNull()
        org.junit.Assume.assumeTrue("Falta $audio.pcm", leido != null)
        val pcm = leido!!
        val rec = Recognizer(modelo, MotorVosk.FRECUENCIA, JSONArray((l.vocabulario + silabasDe(l.palabras)).distinct()).toString()).apply { setWords(true) }
        val salida = mutableListOf<PalabraOida>()
        pcm.toList().chunked(6400).forEach { b -> if (rec.acceptWaveForm(b.toByteArray(), b.size)) salida += MotorVosk.palabras(rec.result) }
        salida += MotorVosk.palabras(rec.finalResult)
        rec.close()
        android.util.Log.i("LeeConmigo", "$audio: " + salida.joinToString(" ") { "${it.texto} ${it.confianza}" })
        return salida
    }

    private fun frase(audio: String, l: com.leeconmigo.app.contenido.Leccion = this.l) = evaluarLectura(l.frase.map { it.clave }, oye(audio, l), l.evaluable, l.distractores)
    private fun dijo(palabra: String, audio: String, l: com.leeconmigo.app.contenido.Leccion) = unirSilabas(oye(audio, l), listOf(palabra)).palabras.any { it.texto == palabra && it.confianza >= UMBRAL }
    private fun dijoToma(audio: String) = unirSilabas(oye(audio), listOf("toma")).palabras.any { it.texto == "toma" && it.confianza >= UMBRAL }

    @Test fun fraseNormal() = assertEquals(Estado.LOGRADO, frase("frase_normal").estado)
    @Test fun fraseLenta() = assertEquals(Estado.LOGRADO, frase("frase_lenta").estado)
    @Test fun rutaNormal() = assertEquals(Estado.LOGRADO, frase("ruta_frase_normal", ruta).estado)
    @Test fun rutaLenta() = assertEquals(Estado.LOGRADO, frase("ruta_frase_lenta", ruta).estado)
    @Test fun metaSiEsMeta() = assertTrue(dijo("meta", "palabra_meta", ruta))
    @Test fun rutaNoEsMeta() = assertFalse(dijo("meta", "palabra_ruta", ruta))
    @Test fun unaFraseNoPasaPorLaOtra() { assertEquals(Estado.NO_SE_OYO, frase("frase_normal", ruta).estado) }
    @Test fun tomaSiEsToma() = assertTrue(dijoToma("palabra_toma"))
    @Test fun tomeNoEsToma() = assertFalse(dijoToma("palabra_tome"))

    companion object {
        private val ins = InstrumentationRegistry.getInstrumentation()
        private lateinit var modelo: Model

        @BeforeClass @JvmStatic fun carga() {
            val ya = CountDownLatch(1)
            StorageService.unpack(ins.targetContext, "modelo-es", "modelo", { modelo = it; ya.countDown() }, { ya.countDown() })
            assertTrue("El modelo no cargó", ya.await(60, TimeUnit.SECONDS))
        }

        @AfterClass @JvmStatic fun cierra() = modelo.close()
    }
}
