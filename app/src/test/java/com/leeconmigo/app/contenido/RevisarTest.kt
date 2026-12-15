package com.leeconmigo.app.contenido

import com.leeconmigo.app.LECCION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RevisarTest {
    private val guia = ((1..10).map { "i%02d".format(it) } + listOf("palabra_tome", "palabra_la", "palabra_medicina", "palabra_toma", "silaba_to", "silaba_me", "silaba_ma", "otra_tome", "otra_meto", "esta_toma", "otra_cocina", "otra_medida", "esta_medicina")).associateWith { "texto" }

    @Test fun laSegundaLeccionUsaSusAudiosYLosComunes() {
        val suya = guia + listOf("palabra_ruta", "palabra_meta", "silaba_ru", "silaba_ta", "ruta_otra_ruta", "ruta_otra_meto", "ruta_esta_meta", "ruta_otra_fruta", "ruta_otra_rata", "ruta_esta_ruta").associateWith { "texto" }
        assertEquals(emptyList<String>(), revisar(com.leeconmigo.app.RUTA, suya))
        assertTrue(revisar(com.leeconmigo.app.RUTA, suya - "ruta_esta_meta").single().contains("ruta_esta_meta"))
    }
    @Test fun leccionBuena() = assertEquals(emptyList<String>(), revisar(LECCION, guia))
    @Test fun faltaUnAudio() = assertTrue(revisar(LECCION, guia - "silaba_ma").single().contains("silaba_ma"))
    @Test fun dosRespuestasCorrectas() = assertTrue(revisar(LECCION.copy(elegir = Eleccion("toma", listOf("toma", "toma", "meto"))), guia).isNotEmpty())
    @Test fun partesQueNoForman() = assertTrue(revisar(LECCION.copy(parteNueva = Pieza("mi", "silaba_ma")), guia).isNotEmpty())
    @Test fun fraseQueNoCoincide() = assertTrue(revisar(LECCION.copy(texto = "Lave la papaya."), guia).isNotEmpty())
}
