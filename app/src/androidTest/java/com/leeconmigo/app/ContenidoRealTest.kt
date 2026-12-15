package com.leeconmigo.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.leeconmigo.app.contenido.RepositorioContenido
import com.leeconmigo.app.progreso.ProgresoLocal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Lo que necesita Android de verdad: los archivos que viajan dentro de la app, el avance y los permisos. */
@RunWith(AndroidJUnit4::class)
class ContenidoRealTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun laLeccionYTodosTextos() {
        val c = RepositorioContenido(app.assets)
        assertEquals(98, c.guia.size)
        assertEquals("Tome la medicina.", c.lecciones.first().texto)
        assertEquals(listOf("La medicina", "La ruta"), c.lecciones.map { it.titulo })
        assertFalse("La instrucción del paso 7 no debe decir la palabra", c.guia.getValue("i07").contains("toma", ignoreCase = true))
    }

    @Test fun cadaAudioTieneSuSubtituloEnIngles() {
        val c = RepositorioContenido(app.assets)
        assertEquals(c.guia.keys, c.ingles.keys)
    }

    @Test fun guardarCerrarYBorrar() {
        // Otro archivo, para no tocar el avance real. Se lee del disco, no de la memoria.
        val disco = java.io.File(app.dataDir, "shared_prefs/prueba.xml")
        fun escrito(): String { repeat(40) { if (disco.exists()) return disco.readText(); Thread.sleep(50) }; return "" }
        val p = ProgresoLocal(app, "prueba").apply { borrar(); guardarPaso("x", 6); practicar("tome"); practicar("tome"); marcar("tome", true) }
        repeat(40) { if ("tome" !in escrito()) Thread.sleep(50) }
        assertTrue(escrito().contains("6") && escrito().contains("tome"))
        assertEquals(listOf("tome"), p.practicadas); assertEquals(setOf("tome"), p.leidas); assertEquals(6, p.paso("x")); assertEquals("x", p.enCurso)
        p.borrar()
        assertFalse(escrito().contains("tome"))
        app.deleteSharedPreferences("prueba")
    }

    @Test fun siHayAudiosGrabadosEstanTodos() {
        val grabados = app.assets.list("audio").orEmpty().filter { it.endsWith(".ogg") }.map { it.removeSuffix(".ogg") }.toSet()
        if (grabados.isNotEmpty()) assertEquals(RepositorioContenido(app.assets).guia.keys, grabados)
    }

    @Test fun subeElVolumenSoloSiCasiNoSeOye() {
        val a = app.getSystemService(android.media.AudioManager::class.java); val m = android.media.AudioManager.STREAM_MUSIC
        val antes = a.getStreamVolume(m); val tope = a.getStreamMaxVolume(m)
        a.setStreamVolume(m, 0, 0); assertTrue(com.leeconmigo.app.audio.Volumen.asegurar(app)); assertTrue(a.getStreamVolume(m) >= tope * .3f)
        a.setStreamVolume(m, tope, 0); assertFalse(com.leeconmigo.app.audio.Volumen.asegurar(app)); assertEquals(tope, a.getStreamVolume(m))
        a.setStreamVolume(m, antes, 0)
    }

    @Test fun elAvisoTraeLasPalabrasDeEsteTelefono() {
        val a = com.leeconmigo.app.ui.avisoDelTelefono(app)
        android.util.Log.i("LeeConmigo", "aviso: $a")
        assertTrue(a.botones.size in 2..3 && a.botones.all { it.isNotBlank() } && a.bueno in a.botones.indices)
    }

    @Test fun sinPermisoDeInternet() {
        val pide = app.packageManager.getPackageInfo(app.packageName, android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse(pide.any { it == "android.permission.INTERNET" || it == "android.permission.ACCESS_NETWORK_STATE" })
        assertTrue(pide.contains("android.permission.RECORD_AUDIO"))
    }
}
