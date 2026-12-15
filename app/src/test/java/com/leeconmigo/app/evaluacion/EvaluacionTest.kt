package com.leeconmigo.app.evaluacion

import com.leeconmigo.app.voz.PalabraOida

import org.junit.Assert.assertEquals
import org.junit.Test

class EvaluacionTest {
    private fun caso(oido: String, estado: Estado, frase: Boolean, confUltima: Double = 0.91) {
        val p = oido.split(" ").filter { it.isNotBlank() }
        val o = p.mapIndexed { i, x -> PalabraOida(x, if (i == p.lastIndex) confUltima else 0.95, i.toDouble(), i + 0.5) }
        val r = evaluar(listOf("tome", "la", "medicina"), o, "medicina", setOf("cocina", "oficina", "vecina", "medida"))
        assertEquals("[$oido] estado", estado, r.estado)
        assertEquals("[$oido] frase", frase, r.fraseReconocida)
    }

    @Test fun completa() = caso("tome la medicina", Estado.LOGRADO, true)
    @Test fun repiteLa() = caso("tome la la medicina", Estado.LOGRADO, true)
    @Test fun seCorrige() = caso("tome la cocina medicina", Estado.LOGRADO, true)
    @Test fun vuelveAEmpezar() = caso("tome la tome la medicina", Estado.LOGRADO, true)
    @Test fun sinLa() = caso("tome medicina", Estado.LOGRADO, true)
    @Test fun dijoToma() = caso("toma la medicina", Estado.LOGRADO, true)
    @Test fun otraPalabra() = caso("tome la cocina", Estado.PARA_PRACTICAR, false)
    @Test fun incompleta() = caso("tome la", Estado.NO_SE_OYO, false)
    @Test fun pocaConfianza() = caso("tome la medicina", Estado.NO_SE_OYO, false, 0.41)
    @Test fun desconocida() = caso("tome la [unk]", Estado.NO_SE_OYO, false)
    @Test fun nada() = caso("", Estado.NO_SE_OYO, false)
    private fun oidas(vararg o: Pair<String, Double>) = evaluar(listOf("tome", "la", "medicina"), o.mapIndexed { i, (p, c) -> PalabraOida(p, c, i.toDouble(), i + .5) }, "medicina", setOf("cocina"))
    @Test fun loQueNoSeOyoBienNoLlevaPalomita() = assertEquals(listOf(true, true, false), oidas("tome" to .9, "la" to .9, "medicina" to .41).oidas)
    @Test fun siRepiteCuentaLaMejor() = assertEquals(Estado.LOGRADO, oidas("tome" to .9, "medicina" to .41, "medicina" to .95).estado)
    @Test fun soloMedicina() = caso("medicina", Estado.LOGRADO, false)
}
