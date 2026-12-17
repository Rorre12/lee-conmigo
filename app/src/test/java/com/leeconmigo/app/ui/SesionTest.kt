package com.leeconmigo.app.ui

import com.leeconmigo.app.GuiaFalsa
import com.leeconmigo.app.LECCION
import com.leeconmigo.app.MotorFalso
import com.leeconmigo.app.ProgresoFalso
import com.leeconmigo.app.RUTA
import com.leeconmigo.app.SinSonido
import com.leeconmigo.app.evaluacion.Estado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Las reglas del plan, probadas sin teléfono. */
class SesionTest {
    private val guia = GuiaFalsa()
    private val motor = MotorFalso()
    private val avance = ProgresoFalso()
    private var permiso = true
    private var solo = true
    private var bajo = false
    private val espera = mutableListOf<() -> Unit>()
    private var alMomento = true
    private val s by lazy {
        Sesion(listOf(LECCION, RUTA), listOf("titulo", "ruta_titulo", "libreta_titulo", "ruta_i01", "ruta_i01b", "ruta_i05", "ruta_i05b", "ruta_i08", "ruta_r01", "ruta_r05", "ruta_otra_ruta").associateWith { "" }, guia, motor, SinSonido, avance, { permiso }, { solo }, { bajo }, { _, f -> if (alMomento) f() else espera += f }, { it })
    }

    /** Lo que dijo la guía sin la explicación de los botones, que suena tras el primer resultado. */
    private val sinBotones get() = guia.dicho.filter { it != "b01" && it != "b02" }
    private fun hasta(paso: Int) { s.comenzar(); while (s.pantalla != Pantalla.Paso(paso)) s.seguir(); guia.nuevo() }
    private fun lee(frase: String) { s.microfono(); motor.oye(frase) }

    @Test fun inicioEnSilencio() { assertEquals(Pantalla.Inicio, s.pantalla); assertTrue(guia.dicho.isEmpty()) }

    @Test fun recorridoCompletoSoloConToques() {
        s.comenzar()
        (1..10).forEach { assertEquals(Pantalla.Paso(it), s.pantalla); assertEquals(it, avance.pasoPendiente); s.seguir() }
        assertEquals(Pantalla.Elegir, s.pantalla)
        assertEquals(0, avance.pasoPendiente)
        assertEquals(0, motor.veces)
        assertEquals(listOf("tome", "toma", "medicina"), s.practicadas)
    }

    @Test fun vocesEnOrden() {
        s.comenzar(); repeat(10) { s.seguir() }
        assertEquals(listOf("i01", "a_repetir", "a_seguir", "i02", "a_seguir", "i03", "a_casa", "a_seguir", "i04", "i05", "i06", "i07", "a_oir", "a_leer", "a_sin_hablar", "ejemplo", "i08", "i09", "a_leer", "a_sin_hablar", "i10", "a_seguir", "e11", "m01"), guia.dicho)
    }

    @Test fun laInstruccionSuenaSolaUnaVez() {
        s.comenzar(); s.seguir(); s.regresar(); guia.nuevo(); s.seguir()
        assertTrue(guia.dicho.isEmpty())
        s.bocina(); assertEquals(listOf("i02", "a_seguir"), guia.nuevo())
        s.bocina(); assertNull(guia.sonando.value)
    }

    @Test fun conTalkBackNadaSuenaSolo() {
        solo = false; s.comenzar(); repeat(9) { s.seguir() }
        assertTrue(guia.dicho.isEmpty())
        s.bocina(); assertEquals(listOf("i10", "a_seguir"), guia.dicho)
    }

    @Test fun elPaso7NoDiceLaPalabra() { hasta(6); s.seguir(); assertFalse("palabra_toma" in guia.dicho); assertFalse("r05" in guia.dicho) }

    @Test fun dosToquesSeguidosNoSaltanUnPaso() {
        alMomento = false
        s.comenzar(); espera.toList().also { espera.clear() }.forEach { it() }
        s.seguir(); s.seguir(); s.seguir()
        assertEquals(Pantalla.Paso(2), s.pantalla)
    }

    @Test fun armarConUnToqueYRegresar() { hasta(6); s.pegar(); assertTrue(s.pegada); s.pegar(); assertFalse(s.pegada); assertEquals(listOf("silaba_ma", "silaba_me"), guia.dicho) }
    @Test fun elPapelitoNuncaSePegaSolo() { hasta(6); repeat(6) { s.tocarParte(0) }; assertFalse(s.pegada); assertEquals("i06", guia.dicho.last()); guia.acaba(); assertEquals(Llama.PAPELITO, s.llama); s.pegar(); assertTrue(s.pegada) }

    @Test fun elegirBien() { hasta(8); s.elegir("toma"); assertTrue(s.resuelta); assertEquals(listOf("r05"), guia.dicho) }
    @Test fun elegirDosVecesOtra() {
        hasta(8); s.elegir("meto"); assertFalse(s.resuelta); assertFalse(s.mostrada); s.elegir("tome")
        // La equivocada nunca se da por buena ni se marca la correcta sola: se señala y la persona la toca.
        assertFalse(s.resuelta); assertTrue(s.mostrada); assertEquals(setOf("tome"), s.tocadas)
        assertEquals(listOf("otra_meto", "otra_tome", "esta_toma"), guia.dicho)
        guia.acaba(); assertEquals(Llama.CORRECTA, s.llama); s.elegir("toma"); assertTrue(s.resuelta); assertEquals("r05", guia.dicho.last())
    }
    @Test fun alAbrirDaLaBienvenidaUnaVez() { s.bienvenida(); s.bienvenida(); assertEquals(listOf("e01"), guia.dicho); assertEquals(Llama.PRINCIPAL, s.llama) }
    @Test fun siEstabaCalladoLoAvisaAntesDeSaludar() { bajo = true; s.bienvenida(); assertEquals(listOf("e15", "e01"), guia.dicho) }
    @Test fun elVolumenSubeHastaTreintaPorCiento() { assertEquals(5, com.leeconmigo.app.audio.Volumen.nivel(0, 15)); assertEquals(5, com.leeconmigo.app.audio.Volumen.nivel(4, 15)); assertNull(com.leeconmigo.app.audio.Volumen.nivel(5, 15)) }
    @Test fun alRegresarOtroDiaSaludaDistinto() { avance.pasoPendiente = 5; s.bienvenida(); assertEquals(listOf("e13"), guia.dicho) }
    @Test fun recuerdaQueHacerUnaSolaVez() { hasta(4); guia.acaba(); s.recordar(); guia.acaba(); s.recordar(); assertEquals(listOf("a_seguir"), guia.dicho) }
    @Test fun noRecuerdaMientrasEscuchaNiOculta() { hasta(7); s.microfono(); s.recordar(); assertTrue(guia.dicho.isEmpty()); s.alFondo(); s.recordar(); assertTrue(guia.dicho.isEmpty()) }
    @Test fun lateLoQueSeNombra() { hasta(6); guia.acaba(); assertEquals(Llama.PAPELITO, s.llama); s.pegar(); guia.acaba(); assertEquals(Llama.PRINCIPAL, s.llama); s.seguir(); guia.sonando.value = "a_oir"; assertEquals(Llama.OIR, s.llama); guia.sonando.value = "a_leer"; assertEquals(Llama.PRINCIPAL, s.llama) }

    // Prueba con personas, 16 y 17 dic 2026.
    @Test fun siFaltaUnaPalabraNoDiceMuyBien() { hasta(9); lee("come la medicina"); assertEquals(Estado.LOGRADO, s.resultado?.estado); assertFalse("r01" in guia.dicho); assertEquals("r11", guia.dicho.first()) }
    @Test fun losBotonesSeExplicanUnaVez() {
        hasta(9); lee(""); assertEquals(listOf("r04", "b01", "b02"), guia.nuevo())
        guia.sonando.value = "b01"; assertEquals(Llama.SECUNDARIO, s.llama); guia.sonando.value = "b02"; assertEquals(Llama.PRINCIPAL, s.llama)
        lee(""); assertEquals(listOf("r04"), guia.nuevo())
    }
    @Test fun repetirLaLeccionRepiteLasInstrucciones() { termina(); s.tocarDibujo(0); assertEquals(Pantalla.Paso(1), s.pantalla); assertEquals(listOf("i11", "i01", "a_repetir", "a_seguir"), guia.dicho) }
    @Test fun otraVezDesdeElCierreRepiteLasInstrucciones() { hasta(10); s.otraVez(); assertEquals(listOf("i11", "i01", "a_repetir", "a_seguir"), guia.dicho) }
    @Test fun laPrimeraVezNoDiceQueEsOtraVez() { s.comenzar(); assertFalse("i11" in guia.dicho) }

    @Test fun lecturaBien() { hasta(9); lee("tome la medicina"); assertEquals(Estado.LOGRADO, s.resultado?.estado); assertEquals(listOf(true, true, true), s.resultado?.oidas); assertEquals(listOf("r01", "b01", "b02"), guia.dicho) }
    @Test fun lecturaOtraPalabraDosVeces() { hasta(9); lee("tome la cocina"); assertEquals("r02", sinBotones.last()); lee("tome la cocina"); assertEquals("r03", sinBotones.last()); s.seguir(); assertEquals(Pantalla.Paso(10), s.pantalla) }
    @Test fun lecturaSinOir() { hasta(9); lee(""); assertEquals(Estado.NO_SE_OYO, s.resultado?.estado); assertEquals("r04", sinBotones.last()) }
    @Test fun lecturaPorPartes() { hasta(9); lee("to me la me di sí na"); assertTrue(s.resultado!!.porPartes); assertEquals(Estado.LOGRADO, s.resultado?.estado); assertEquals(listOf("r09", "frase_normal", "b01", "b02"), guia.dicho) }
    @Test fun siNadieHablaEnElPaso7NoDiceQueLeyo() { hasta(7); lee(""); assertFalse(s.resuelta); assertEquals(listOf("r04"), sinBotones) }
    @Test fun esperaAQueCargueLaVoz() { hasta(7); alMomento = false; motor.listo = false; s.microfono(); repeat(5) { corre() }; assertFalse(s.abierto); assertTrue(s.enTurno); motor.listo = true; repeat(3) { corre() }; assertTrue(motor.abierto) }
    @Test fun leaAhoraSoloConElMicrofonoAbierto() { hasta(7); alMomento = false; s.microfono(); assertTrue(s.enTurno); assertFalse(s.abierto); corre(); corre(); assertTrue(s.abierto); assertTrue(motor.abierto) }
    @Test fun repetirBorraElResultado() { hasta(9); lee(""); s.microfono(); assertNull(s.resultado); assertEquals(Lectura.ESCUCHANDO, s.lectura) }

    @Test fun nuncaGuiaYMicrofonoALaVez() { hasta(9); s.bocina(); alMomento = false; s.microfono(); assertNull(guia.sonando.value); assertFalse(motor.abierto); espera.toList().also { espera.clear() }.forEach { it() }; espera.toList().forEach { it() }; assertTrue(motor.abierto) }
    private fun corre() = espera.toList().also { espera.clear() }.forEach { it() }

    @Test fun conElMicrofonoAbiertoLaGuiaNoSuena() { hasta(7); s.microfono(); assertTrue(motor.abierto); s.bocina(); s.oir("palabra_toma"); assertTrue(guia.dicho.isEmpty()); assertNull(guia.sonando.value) }
    @Test fun terminarAntesDeQueAbraNoAtoraLaPantalla() { hasta(9); alMomento = false; s.microfono(); s.yaTermine(); assertEquals(Lectura.ESCUCHANDO, s.lectura); corre(); corre(); s.yaTermine(); assertEquals(Lectura.PROCESANDO, s.lectura) }
    @Test fun unaLlamadaSueltaElMicrofono() { hasta(9); s.microfono(); guia.perder(); assertFalse(motor.abierto); assertEquals(Lectura.INACTIVA, s.lectura) }
    @Test fun elPaso10NoHablaConLaAppOculta() { hasta(9); alMomento = false; espera.clear(); s.alFondo(); s.seguir(); s.alFondo(); corre(); assertFalse("i10" in guia.dicho) }
    @Test fun siDijoQueNoNoSeInsiste() { permiso = false; hasta(7); s.microfono(); s.permiso(false); assertEquals(Pantalla.Permiso, s.pantalla); assertEquals("e14", guia.dicho.last()); s.permiso(false); s.microfono(); assertEquals(Pantalla.Paso(7), s.pantalla); assertEquals("r08", guia.dicho.last()); s.seguir(); s.seguir(); s.microfono(); assertTrue(s.sinHablar) }
    @Test fun elPaso7AceptaPorPartesYPideConfianza() { hasta(7); lee("to ma"); assertTrue(s.resuelta); lee("tome"); assertFalse(s.resuelta); assertEquals(listOf("r05", "r06"), sinBotones) }
    @Test fun regresarMientrasEscuchaSueltaElMicrofono() { hasta(9); s.microfono(); s.regresar(); assertFalse(motor.abierto); assertEquals(Pantalla.Paso(9), s.pantalla); assertEquals(Lectura.INACTIVA, s.lectura) }
    @Test fun unResultadoAtrasadoSeIgnora() { hasta(9); s.microfono(); s.alFondo(); motor.oye("tome la medicina"); assertNull(s.resultado); assertEquals(Lectura.INACTIVA, s.lectura) }
    @Test fun irseAntesDeQueAbraNoAbre() { hasta(9); alMomento = false; s.microfono(); s.alFondo(); espera.toList().forEach { it() }; assertFalse(motor.abierto) }

    @Test fun permisoSoloAlTocarElMicrofono() { permiso = false; hasta(9); assertEquals(Pantalla.Paso(9), s.pantalla); s.microfono(); assertEquals(Pantalla.Permiso, s.pantalla); assertEquals(listOf("e03"), guia.dicho) }
    @Test fun laPracticaAbreElAvisoAlTerminarLaVoz() {
        permiso = false; hasta(7); s.microfono(); var pedidos = 0
        s.ensayar(false) { pedidos++ }; assertFalse(s.ensayado); assertEquals("e03", guia.dicho.last())
        s.ensayar(true) { pedidos++ }; assertTrue(s.ensayado); assertEquals("e12", guia.dicho.last()); assertEquals(0, pedidos)
        guia.acaba(); assertEquals(1, pedidos)
    }
    @Test fun siSeFueDeLaPracticaNoSePideNada() { permiso = false; hasta(7); s.microfono(); var pedidos = 0; s.ensayar(true) { pedidos++ }; s.regresar(); guia.acaba(); assertEquals(0, pedidos); assertFalse(s.ensayado) }
    @Test fun permisoConcedido() { permiso = false; hasta(7); s.microfono(); permiso = true; s.permiso(true); assertEquals(Pantalla.Paso(7), s.pantalla); assertEquals(listOf("e04", "a_leer"), guia.dicho.takeLast(2)) }
    @Test fun permisoNegadoSigueSinHablar() { permiso = false; hasta(9); s.microfono(); s.permiso(false); s.permiso(false); assertTrue(s.sinHablar); assertEquals(listOf("e03", "e14", "e05", "e05", "palabra_medicina"), guia.dicho); s.elegir("medicina"); assertTrue(s.resuelta) }
    @Test fun sinHablarEnElPaso7() { permiso = false; hasta(7); s.microfono(); s.seguirSinHablar(); assertEquals(Pantalla.Paso(7), s.pantalla); assertEquals("r08", guia.dicho.last()) }
    @Test fun ahoraNoPuedoHablar() { hasta(9); s.noPuedoHablar(); assertEquals(listOf("e06", "palabra_medicina"), guia.dicho); s.elegir("cocina"); s.elegir("medida"); assertFalse(s.resuelta); assertTrue(s.mostrada); s.elegir("medicina"); assertTrue(s.resuelta); s.regresar(); assertFalse(s.sinHablar); assertEquals(Pantalla.Paso(9), s.pantalla) }

    @Test fun retomaDondeSeQuedo() { avance.pasoPendiente = 6; s.comenzar(); s.tocarDibujo(0); assertEquals(Pantalla.Paso(6), s.pantalla); assertEquals(listOf("m08", "e02", "i06"), guia.dicho) }
    @Test fun borrarDejaTodoEnCero() { hasta(10); s.seguir(); s.verAvances(); s.preguntarBorrar(); s.borrar(); assertEquals(Pantalla.Inicio, s.pantalla); assertTrue(s.practicadas.isEmpty()); assertTrue(avance.practicadas.isEmpty()); assertEquals(0, avance.pasoPendiente); assertEquals("e10", guia.dicho.last()) }
    @Test fun conservarNoBorra() { hasta(10); s.seguir(); s.verAvances(); s.preguntarBorrar(); s.regresar(); assertEquals(Pantalla.Avances, s.pantalla); assertEquals(3, s.practicadas.size) }
    private fun termina() { hasta(10); s.seguir(); guia.nuevo() }

    @Test fun alTerminarSeEligeYTodoEstaAbierto() { termina(); assertEquals(Pantalla.Elegir, s.pantalla); guia.acaba(); assertEquals(1, s.tarjeta); s.tocarDibujo(2); assertEquals(Pantalla.Avances, s.pantalla); s.regresar(); s.tocarDibujo(0); assertEquals(LECCION, s.leccion) }
    @Test fun desdeCeroTambienSePuedeElegir() { s.verTodo(); s.tocarDibujo(1); assertEquals(RUTA, s.leccion); assertEquals(Pantalla.Paso(1), s.pantalla); assertTrue("ruta_i01b" in guia.dicho); repeat(4) { s.seguir() }; assertTrue("ruta_i05b" in guia.dicho) }
    @Test fun siYaPracticoLaPrimeraNoUsaLaVersionB() { termina(); s.tocarDibujo(1); while (s.pantalla is Pantalla.Repaso) s.seguir(); assertTrue("ruta_i01" in guia.dicho); assertFalse("ruta_i01b" in guia.dicho); repeat(4) { s.seguir() }; assertTrue("ruta_i05" in guia.dicho) }
    @Test fun tocarOtraDespuesDeAcertarNoLaDaPorBuena() { hasta(8); s.elegir("toma"); s.elegir("meto"); assertEquals("r10", guia.dicho.last()); assertEquals(setOf("toma"), s.tocadas); assertTrue(s.resuelta) }
    @Test fun laLibretaSenalaComoSalir() { termina(); s.tocarDibujo(2); assertEquals("a_salir", guia.dicho.last()); guia.sonando.value = "a_salir"; assertEquals(Llama.REGRESAR, s.llama) }
    @Test fun laCasitaGuardaCadaLeccionPorSeparado() {
        hasta(5); s.verTodo(); s.tocarDibujo(1); while (s.pantalla is Pantalla.Repaso) s.seguir(); s.seguir(); s.seguir(); assertEquals(Pantalla.Paso(3), s.pantalla)
        s.verTodo(); s.tocarDibujo(0); assertEquals(Pantalla.Paso(5), s.pantalla); assertEquals(LECCION, s.leccion)
        s.verTodo(); s.tocarDibujo(1); assertEquals(Pantalla.Paso(3), s.pantalla); assertEquals(RUTA, s.leccion)
    }
    @Test fun cadaLeccionUsaSusAudios() { s.verTodo(); s.tocarDibujo(1); while (s.pantalla != Pantalla.Paso(8)) s.seguir(); assertEquals("ruta_i08", sinBotones.last()); s.elegir("ruta"); assertEquals("ruta_otra_ruta", sinBotones.last()); s.elegir("meta"); assertEquals("ruta_r05", sinBotones.last()); s.seguir(); lee("tome la ruta"); assertEquals("ruta_r01", sinBotones.last()) }
    @Test fun loQueCostoRegresaEnLaSiguienteLeccion() {
        hasta(7); lee("toma"); s.seguir(); s.seguir(); lee("tome la cocina"); s.seguir(); s.seguir()
        assertEquals(setOf("toma", "tome"), s.leidas); guia.nuevo()
        s.tocarDibujo(1); assertEquals(Pantalla.Repaso("medicina"), s.pantalla); assertEquals(listOf("p01", "a_leer"), guia.nuevo())
        lee("medicina"); assertEquals("p03", guia.dicho.last()); assertTrue("medicina" in s.leidas)
        s.seguir(); assertEquals(Pantalla.Paso(1), s.pantalla); assertEquals(RUTA, s.leccion); assertTrue("p05" in guia.dicho)
    }
    @Test fun siLeyoTodoNoHayRepasoForzado() { hasta(7); lee("toma"); s.seguir(); s.seguir(); lee("tome la medicina"); s.seguir(); s.seguir(); s.tocarDibujo(1); assertEquals(Pantalla.Paso(1), s.pantalla) }
    @Test fun repasoDesdeLaLibreta() {
        termina(); s.tocarDibujo(2); guia.nuevo(); s.repasar(); assertEquals(listOf("m05", "a_leer"), guia.nuevo())
        lee("toma"); assertEquals(listOf("p04", "palabra_tome", "b01", "b02"), guia.nuevo()); s.seguir(); assertEquals(listOf("p02", "a_leer"), guia.nuevo())
        lee(""); assertEquals(listOf("r04"), guia.nuevo()); s.seguir(); s.seguir(); assertEquals(Pantalla.Elegir, s.pantalla); assertEquals(listOf("p02", "a_leer", "m06"), guia.dicho)
    }
    @Test fun cambiarLaPrimeraParte() { s.verTodo(); s.tocarDibujo(1); while (s.pantalla != Pantalla.Paso(6)) s.seguir(); guia.nuevo(); s.pegar(); s.pegar(); assertEquals(listOf("silaba_me", "silaba_ru"), guia.dicho) }
    @Test fun permisoDesdeElRepasoVuelveAlRepaso() { termina(); s.tocarDibujo(2); s.repasar(); permiso = false; s.microfono(); assertEquals(Pantalla.Permiso, s.pantalla); permiso = true; s.permiso(true); assertEquals(Pantalla.Repaso("tome"), s.pantalla); assertEquals(listOf("e04", "a_leer"), guia.dicho.takeLast(2)) }
    @Test fun cadaDibujoDiceSuNombre() { termina(); s.nombreDe(1); assertEquals("ruta_titulo", guia.dicho.last()); assertEquals(1, s.tarjeta); s.nombreDe(2); assertEquals("libreta_titulo", guia.dicho.last()); s.nombreDe(0); assertEquals("titulo", guia.dicho.last()) }
    @Test fun loAMediasSeMueveAlRegresar() { hasta(5); s.verTodo(); s.regresar(); guia.nuevo(); s.comenzar(); assertEquals(Pantalla.Elegir, s.pantalla); assertEquals(listOf("m08"), guia.dicho); guia.acaba(); assertEquals(0, s.tarjeta); s.tocarDibujo(0); assertEquals(Pantalla.Paso(5), s.pantalla) }
    @Test fun losSubtitulosNoSeBorranConElAvance() { s.cambiarSubtitulos(); assertTrue(avance.subtitulos); termina(); s.verAvances(); s.preguntarBorrar(); s.borrar(); assertTrue(s.subtitulos) }
    @Test fun quienRegresaElige() { avance.practicar("tome"); s.bienvenida(); assertEquals(listOf("m07"), guia.dicho); s.comenzar(); assertEquals(Pantalla.Elegir, s.pantalla) }
    @Test fun regresarDesdeInicioCierra() { assertFalse(s.regresar()) }
}
