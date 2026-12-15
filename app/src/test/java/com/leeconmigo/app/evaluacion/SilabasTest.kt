package com.leeconmigo.app.evaluacion

import com.leeconmigo.app.voz.PalabraOida

import org.junit.Assert.assertEquals
import org.junit.Test

class SilabasTest {
    private val frase = listOf("tome", "la", "medicina")
    private fun caso(oido: String, queda: String, partes: Set<String>) {
        val o = oido.split(" ").map { PalabraOida(it, 0.9, 0.0, 0.0) }
        val u = unirSilabas(o, frase)
        assertEquals(oido, queda, u.palabras.joinToString(" ") { it.texto })
        assertEquals(oido, partes, u.porPartes)
    }
    @Test fun fluida() = caso("tome la medicina", "tome la medicina", emptySet())
    @Test fun todaPorSilabas() = caso("to me la me di sí na", "tome la medicina", setOf("tome", "medicina"))
    @Test fun soloUnaPalabra() = caso("tome la me di sí na", "tome la medicina", setOf("medicina"))
    @Test fun sinLa() = caso("to me me di sí na", "tome medicina", setOf("tome", "medicina"))
    @Test fun faltaUnaSilaba() = caso("to me la me di na", "tome la medicina", setOf("tome", "medicina"))
    @Test fun dosPedazos() = caso("tome la medi cina", "tome la medicina", setOf("medicina"))
    @Test fun seseo() = caso("tome la me di sí na", "tome la medicina", setOf("medicina"))
    @Test fun cocinaNoPasa() = caso("tome la sí na", "tome la", emptySet())
    @Test fun medidaNoPasa() = caso("tome la me di", "tome la", emptySet())
    @Test fun repiteSilaba() = caso("to to me la me me di sí na", "tome la medicina", setOf("tome", "medicina"))
    // Registros reales del 12 de diciembre.
    @Test fun realBien() = caso("to me la me di sí na", "tome la medicina", setOf("tome", "medicina"))
    @Test fun realCocina() = caso("to me la sí na", "tome la", setOf("tome"))
    @Test fun realOtraSilaba() = caso("to me la me to sí na", "tome la", setOf("tome"))
    @Test fun laPrimeraLeccionSigueOyendoLasMismasSilabas() = org.junit.Assert.assertEquals(setOf("to", "me", "ma", "di", "sí", "na", "medi", "cina"), silabasDe(listOf("tome", "toma", "la", "medicina")).toSet())
    @Test fun finalesDeCadaPalabra() { org.junit.Assert.assertEquals(setOf("medicina", "na", "cina"), finales("medicina")); org.junit.Assert.assertEquals(setOf("toma", "ma"), finales("toma")); org.junit.Assert.assertEquals(setOf("ruta", "ta"), finales("ruta")) }
}
