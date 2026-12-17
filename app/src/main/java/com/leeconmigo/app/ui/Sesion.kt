package com.leeconmigo.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.leeconmigo.app.audio.Efectos
import com.leeconmigo.app.audio.Guia
import com.leeconmigo.app.contenido.Eleccion
import com.leeconmigo.app.contenido.Leccion
import com.leeconmigo.app.contenido.PASOS
import com.leeconmigo.app.contenido.Pieza
import com.leeconmigo.app.evaluacion.Estado
import com.leeconmigo.app.evaluacion.Resultado
import com.leeconmigo.app.evaluacion.UMBRAL
import com.leeconmigo.app.evaluacion.evaluarLectura
import com.leeconmigo.app.evaluacion.finales
import com.leeconmigo.app.evaluacion.silabasDe
import com.leeconmigo.app.evaluacion.unirSilabas
import com.leeconmigo.app.progreso.RepositorioProgreso
import com.leeconmigo.app.voz.MotorVoz
import com.leeconmigo.app.voz.PalabraOida

sealed interface Pantalla {
    data object Inicio : Pantalla
    data class Paso(val n: Int) : Pantalla
    /** Los dibujos grandes: cada lección y la libreta. Todo abierto, sin candados. */
    data object Elegir : Pantalla
    /** Una palabra ya practicada, para leerla otra vez. */
    data class Repaso(val palabra: String) : Pantalla
    data object Permiso : Pantalla
    data object Avances : Pantalla
    data object Borrar : Pantalla
}

/** Lo que late en la pantalla para decir "toque aquí". Nunca se pide buscar un ícono ni una palabra: se señala. */
enum class Llama { PRINCIPAL, SECUNDARIO, BOCINA, OIR, PARTES, PAPELITO, CORRECTA, CASA, REGRESAR }

/** En qué va el micrófono dentro de los pasos 7 y 9. */
enum class Lectura { INACTIVA, ESCUCHANDO, PROCESANDO, RESULTADO }

/**
 * Todo lo que pasa en la app, sin dibujar nada. Las pantallas leen estas variables y llaman estas funciones.
 * [despues] espera unos milisegundos y ejecuta; en las pruebas ejecuta al momento.
 */
class Sesion(
    val lecciones: List<Leccion>,
    private val textos: Map<String, String>,
    val guia: Guia,
    val motor: MotorVoz,
    private val efectos: Efectos,
    private val progreso: RepositorioProgreso,
    private val hayPermiso: () -> Boolean,
    /** Falso con TalkBack encendido: dos voces a la vez no se entienden. */
    private val hablaSola: () -> Boolean = { true },
    /** Sube el volumen si casi no se oye; dice si tuvo que hacerlo. */
    private val subirVolumen: () -> Boolean = { false },
    private val despues: (Long, () -> Unit) -> Unit,
    private val revolver: (List<String>) -> List<String> = { it.shuffled() },
) {
    /** La lección abierta. */
    var leccion by mutableStateOf(lecciones.first()); private set
    var pantalla by mutableStateOf<Pantalla>(Pantalla.Inicio); private set
    /** Paso 6: la parte nueva ya está en la etiqueta. */
    var pegada by mutableStateOf(false); private set
    var lectura by mutableStateOf(Lectura.INACTIVA); private set
    var resultado by mutableStateOf<Resultado?>(null); private set
    /** Paso 9 sin micrófono: escuchar una palabra y tocarla entre tres. */
    var sinHablar by mutableStateOf(false); private set
    var opciones by mutableStateOf(emptyList<String>()); private set
    var tocadas by mutableStateOf(emptySet<String>()); private set
    /** La pregunta ya se contestó, o la app mostró la respuesta después de dos intentos. */
    var resuelta by mutableStateOf(false); private set
    var practicadas by mutableStateOf(progreso.practicadas); private set
    var subtitulos by mutableStateOf(progreso.subtitulos); private set
    fun cambiarSubtitulos() { subtitulos = !subtitulos; progreso.subtitulos = subtitulos }
    /** Las que el teléfono ya le oyó leer. Llevan palomita en la libreta. */
    var leidas by mutableStateOf(progreso.leidas); private set
    var terminadas by mutableStateOf(progreso.terminadas); private set
    private val porRepasar get() = practicadas.filter { it !in leidas }

    /** Palabras que faltan en el repaso y si después sigue una lección. */
    private var cola = emptyList<String>()
    private var sigueLeccion = false
    private var primeraDelRepaso = true

    private val yaHablo = mutableSetOf<Pair<String, Pantalla>>()
    /** "Leer otra vez" y "Seguir" se explican una vez cada que se abre la app. */
    private var botonesExplicados = false
    private var intentos = 0
    private var turno = 0
    private var vuelta = 0
    /** Ya tocó el botón correcto en la práctica del permiso. */
    var ensayado by mutableStateOf(false); private set
    /** El micrófono ya oye: antes suenan dos notas. */
    var abierto by mutableStateOf(false); private set
    private var negados = 0
    private val dijoNo get() = negados >= 2
    private var saludo = false
    private var recordado = false
    private var oculta = false
    /** Después de dos intentos, la app señala la respuesta, pero la persona es quien la toca. */
    var mostrada by mutableStateOf(false); private set
    /** El micrófono está ocupado: nada más puede sonar. */
    val enTurno get() = lectura == Lectura.ESCUCHANDO || lectura == Lectura.PROCESANDO

    /** Recién cambió algo en la pantalla: un segundo toque rápido caería en el botón que acaba de aparecer ahí. */
    var cambiando = false; private set
    private var origen: Pantalla = Pantalla.Paso(9)
    private var respuesta: List<String>? = null

    private val paso get() = (pantalla as? Pantalla.Paso)?.n ?: 0

    /** La palabra suelta que se lee en esta pantalla: la nueva de la lección o la del repaso. */
    val palabraSola: Pieza? get() = when (val p = pantalla) {
        is Pantalla.Repaso -> Pieza(p.palabra, "palabra_${p.palabra}")
        is Pantalla.Paso -> leccion.palabraNueva.takeIf { p.n == 7 }
        else -> null
    }

    /** El audio propio de la lección abierta, si lo tiene; si no, el común. */
    fun clave(k: String) = if (leccion.voz.isNotEmpty() && leccion.voz + k in textos) leccion.voz + k else k
    private fun di(claves: List<String>, alTerminar: () -> Unit = {}) = guia.decir(claves.map(::clave), alTerminar)
    private fun di(vararg claves: String) = di(claves.toList())

    // ---- Señalar ----

    /** Qué late ahora: lo que la guía va nombrando o, en silencio, lo que sigue por hacer. */
    val llama: Llama? get() = when (val k = guia.sonando.value?.removePrefix(leccion.voz)) {
        null -> pendiente
        "a_seguir", "a_leer", "e01", "e13", "m07", "a_repasar", "a_comenzar", "b02" -> Llama.PRINCIPAL
        "a_sin_hablar", "r02", "r04", "r11", "b01" -> Llama.SECUNDARIO
        "a_repetir" -> Llama.BOCINA
        "a_casa" -> Llama.CASA
        "a_salir" -> Llama.REGRESAR
        "a_oir" -> Llama.OIR
        "i04", "i05" -> Llama.PARTES
        "i06" -> Llama.PAPELITO
        else -> if (k.startsWith("esta_")) Llama.CORRECTA else null
    }

    /** Cuál dibujo se mueve en "Elegir": el que la voz nombra o, en silencio, el que convendría ahora. */
    val tarjeta: Int? get() = when (val k = guia.sonando.value) {
        "libreta_titulo" -> lecciones.size
        else -> lecciones.indexOfFirst { clave(it, "titulo") == k }.takeIf { it >= 0 } ?: recomendada
    }

    /** La que dejó a medias; si no, la primera que no ha terminado; si ya terminó todas y le falta repasar, la libreta. */
    private val recomendada: Int? get() = lecciones.indexOf(aMedias).takeIf { it >= 0 }
        ?: lecciones.indexOfFirst { it.id !in terminadas }.takeIf { it >= 0 } ?: lecciones.size.takeIf { porRepasar.isNotEmpty() }

    /** Cada dibujo dice su nombre con su bocina: así caben las lecciones que se agreguen, sin nombrarlas todas en voz alta. */
    fun nombreDe(i: Int) {
        if (enTurno) return
        turno++
        guia.decir(listOf(lecciones.getOrNull(i)?.let { clave(it, "titulo") } ?: "libreta_titulo"))
    }

    fun suenaNombre(i: Int) = guia.sonando.value == (lecciones.getOrNull(i)?.let { clave(it, "titulo") } ?: "libreta_titulo")

    private fun clave(l: Leccion, k: String) = if (l.voz + k in textos) l.voz + k else k

    private val eligiendo get() = paso == 8 || sinHablar

    private val pendiente: Llama? get() = when {
        enTurno || pantalla == Pantalla.Permiso || pantalla == Pantalla.Borrar || pantalla == Pantalla.Elegir -> null
        paso == 6 && !pegada -> Llama.PAPELITO
        eligiendo && !resuelta -> if (mostrada) Llama.CORRECTA else null
        else -> Llama.PRINCIPAL
    }

    /** Al abrir, la app habla primero: quien no lee no puede saber qué hacer en una pantalla callada. */
    fun bienvenida() {
        if (saludo || pantalla != Pantalla.Inicio) return
        saludo = true
        // Una sola vez al abrir: si la persona lo baja después, es su decisión.
        if (hablaSola()) di((if (subirVolumen()) listOf("e15") else emptyList()) + instrucciones())
    }

    /** Pasó un rato sin que nadie tocara nada: se repite qué hacer, una sola vez por pantalla. */
    fun recordar() {
        if (recordado || oculta || enTurno || !hablaSola() || guia.sonando.value != null) return
        recordado = true
        when {
            pantalla == Pantalla.Permiso || pantalla == Pantalla.Borrar || pantalla == Pantalla.Elegir -> di(instrucciones())
            pantalla == Pantalla.Avances && practicadas.isNotEmpty() -> di("a_repasar")
            paso == 6 && !pegada -> di("i06")
            eligiendo && !resuelta -> di(if (mostrada) listOf("esta_${eleccion.correcta}") else instrucciones())
            (palabraSola != null || paso == 9) && lectura == Lectura.INACTIVA && !sinHablar -> di("a_leer")
            else -> di("a_seguir")
        }
    }

    fun alFrente() { oculta = false }

    // ---- Moverse ----

    private val aMedias get() = lecciones.firstOrNull { it.id == progreso.enCurso && progreso.paso(it.id) in 2..PASOS }

    /** Ya hizo algo: el botón del inicio dice "Seguir". */
    val hayAvance get() = practicadas.isNotEmpty() || terminadas.isNotEmpty() || aMedias != null

    /** Quien empieza entra directo a la primera lección, sin decidir nada. Quien dejó algo a medias lo retoma. Los demás eligen. */
    fun comenzar() {
        val l = aMedias
        // Un solo botón en el inicio: lo que dejó a medias se mueve entre los dibujos.
        if (!hayAvance) { leccion = lecciones.first(); ir(Pantalla.Paso(1)) }
        else ir(Pantalla.Elegir, if (l != null) listOf("m08") else emptyList())
    }

    /** Los dibujos para elegir. El avance de la lección abierta queda guardado. */
    fun verTodo() = ir(Pantalla.Elegir)

    /** Tocó un dibujo: una lección o, al final, la libreta. */
    fun tocarDibujo(i: Int) {
        if (cambiando) return
        val l = lecciones.getOrNull(i) ?: return verAvances()
        if (progreso.paso(l.id) in 2..PASOS) return abrir(l)
        leccion = l
        // Lo que costó trabajo en otra lección regresa aquí, una sola palabra, antes de lo nuevo.
        val pendiente = porRepasar.filter { it !in l.palabras }.take(1)
        if (pendiente.isEmpty()) ir(Pantalla.Paso(1), deNuevo()) else empezarRepaso(pendiente, luegoLeccion = true)
    }

    private fun abrir(l: Leccion) {
        leccion = l
        ir(Pantalla.Paso(progreso.paso(l.id)), listOf("e02"))
    }

    /** La lección dice que ya conoce algunas palabras solo si de verdad practicó la anterior. Si no, usa la versión "b". */
    private fun variante(base: String): String {
        val antes = lecciones.takeWhile { it != leccion }.flatMap { it.palabras }
        val conoce = practicadas.any { it in antes }
        return if (!conoce && leccion.voz + base + "b" in textos) base + "b" else base
    }

    // ---- Repaso ----

    /** Desde la libreta: primero las que faltan; si ya leyó todas, las que sean. */
    fun repasar() {
        if (cambiando || practicadas.isEmpty()) return
        empezarRepaso(porRepasar.ifEmpty { revolver(practicadas) }.take(3), luegoLeccion = false)
    }

    private fun empezarRepaso(palabras: List<String>, luegoLeccion: Boolean) {
        cola = palabras.drop(1)
        sigueLeccion = luegoLeccion
        primeraDelRepaso = true
        ir(Pantalla.Repaso(palabras.first()))
    }

    private fun seguirRepaso() {
        val otra = cola.firstOrNull()
        primeraDelRepaso = false
        when {
            otra != null -> { cola = cola.drop(1); ir(Pantalla.Repaso(otra)) }
            sigueLeccion -> ir(Pantalla.Paso(1), listOf("p05") + deNuevo())
            else -> ir(Pantalla.Elegir, listOf("m06"))
        }
    }

    fun verAvances() = ir(Pantalla.Avances)
    fun preguntarBorrar() = ir(Pantalla.Borrar)
    fun otraVez() = ir(Pantalla.Paso(1), deNuevo(terminada = true))

    /**
     * Repite una lección que ya terminó: se avisa que empieza de nuevo y las instrucciones vuelven a sonar,
     * porque quien regresa otro día ya no las recuerda (prueba con personas, 16 y 17 dic 2026).
     */
    private fun deNuevo(terminada: Boolean = leccion.id in terminadas): List<String> {
        if (!terminada) return emptyList()
        yaHablo.removeAll { it.first == leccion.id }
        return listOf("i11")
    }

    fun seguir() {
        if (cambiando) return // Dos toques seguidos no saltan un paso.
        if (pantalla is Pantalla.Repaso) return seguirRepaso()
        val n = paso
        when (n) {
            4 -> practicar(leccion.minuscula.clave)
            8 -> practicar(leccion.palabraNueva.clave)
            9 -> practicar(leccion.evaluable)
        }
        when {
            n == PASOS -> { progreso.terminar(leccion.id); terminadas = progreso.terminadas; ir(Pantalla.Elegir, listOf("e11")) }
            // Se oye en una oración para que "toma" no suene a orden de tú.
            n == 7 -> ir(Pantalla.Paso(8), listOf("ejemplo"))
            n > 0 -> ir(Pantalla.Paso(n + 1))
        }
    }

    /** Devuelve falso si ya no hay a dónde regresar: entonces Android cierra la app. */
    fun regresar(): Boolean {
        when (val p = pantalla) {
            Pantalla.Inicio -> return false
            Pantalla.Elegir -> ir(Pantalla.Inicio)
            Pantalla.Avances -> ir(Pantalla.Elegir)
            is Pantalla.Repaso -> if (lectura != Lectura.INACTIVA) ir(p) else ir(Pantalla.Elegir)
            Pantalla.Borrar -> ir(Pantalla.Avances)
            Pantalla.Permiso -> ir(origen)
            is Pantalla.Paso -> when {
                lectura != Lectura.INACTIVA || sinHablar -> ir(p)
                p.n == 1 -> ir(if (practicadas.isEmpty()) Pantalla.Inicio else Pantalla.Elegir)
                else -> ir(Pantalla.Paso(p.n - 1))
            }
        }
        return true
    }

    private fun ir(p: Pantalla, antes: List<String> = emptyList()) {
        soltarMicrofono()
        pegada = false
        ensayado = false
        sinHablar = false
        resuelta = false
        mostrada = false
        recordado = false
        resultado = null
        respuesta = null
        tocadas = emptySet()
        if (p != pantalla) intentos = 0
        opciones = if (p == Pantalla.Paso(8)) revolver(leccion.elegir.opciones) else emptyList()
        pantalla = p
        pausarToques()
        if (p is Pantalla.Paso) progreso.guardarPaso(leccion.id, p.n)
        // La instrucción suena sola la primera vez. En el paso 8 siempre, porque ahí se dice qué palabra buscar.
        // Al elegir y al repasar también: cada vez hay algo distinto que decir.
        val primera = yaHablo.add((if (p is Pantalla.Paso) leccion.id else "") to p) || p == Pantalla.Paso(8) || p == Pantalla.Elegir || p is Pantalla.Repaso
        val voz = antes + if (primera && p != Pantalla.Inicio) instrucciones().filter { it != "m01" || ("m06" !in antes && "m08" !in antes) } else emptyList()
        when {
            !hablaSola() || voz.isEmpty() -> guia.callar()
            p == Pantalla.Paso(PASOS) -> { guia.callar(); efectos.acorde(); val mio = turno; despues(1100) { if (mio == turno) di(voz) } }
            else -> di(voz)
        }
    }

    private fun pausarToques() {
        cambiando = true
        val mia = ++vuelta
        despues(350) { if (mia == vuelta) cambiando = false }
    }

    // ---- Escuchar ----

    private fun instrucciones(): List<String> = respuesta ?: when (val p = pantalla) {
        Pantalla.Inicio -> listOf(if (aMedias != null) "e13" else if (practicadas.isNotEmpty() || terminadas.isNotEmpty()) "m07" else "e01")
        Pantalla.Elegir -> listOf("m01")
        is Pantalla.Repaso -> listOf(if (!primeraDelRepaso) "p02" else if (sigueLeccion) "p01" else "m05", "a_leer")
        Pantalla.Permiso -> listOf("e03")
        Pantalla.Avances -> if (practicadas.isEmpty()) listOf("e08", "a_salir") else listOf("e07") + (if (practicadas.any { it in leidas }) listOf("p06") else emptyList()) + listOf("a_repasar", "a_salir")
        Pantalla.Borrar -> listOf("e09")
        is Pantalla.Paso -> if (sinHablar) listOf("e06", "palabra_${leccion.evaluable}") else listOf(variante("i%02d".format(p.n))) + when (p.n) {
            1 -> listOf("a_repetir", "a_seguir")
            3 -> listOf("a_casa", "a_seguir")
            2, PASOS -> listOf("a_seguir")
            7 -> listOf("a_oir", "a_leer", "a_sin_hablar")
            9 -> listOf("a_leer", "a_sin_hablar")
            else -> emptyList()
        }
    }

    /** La bocina de arriba: un toque repite la instrucción, otro la detiene. */
    fun bocina() {
        if (enTurno) return // Nunca suenan la guía y el micrófono a la vez.
        turno++
        if (guia.sonando.value != null) guia.callar() else di(instrucciones())
    }

    fun texto(clave: String) = textos[clave].orEmpty()

    fun oir(clave: String) {
        if (enTurno) return
        turno++
        di(clave)
    }

    private fun responder(vararg claves: String) {
        respuesta = claves.toList()
        // La primera vez que aparecen "Leer otra vez" y "Seguir", se dice para qué es cada uno, señalándolo.
        val botones = if (lectura == Lectura.RESULTADO && !botonesExplicados) { botonesExplicados = true; listOf("b01", "b02") } else emptyList()
        di(claves.toList() + botones)
    }

    // ---- Paso 6: armar ----

    fun pegar() {
        pegada = !pegada
        recordado = false
        pausarToques()
        efectos.pega()
        di(if (pegada) leccion.parteNueva.audio else leccion.partes[leccion.cambia].audio)
    }

    /** Tocó la etiqueta y no la calcomanía: oye la parte y, a la segunda, se le señala el papelito. La app nunca lo pega por la persona. */
    fun tocarParte(indice: Int) {
        val parte = leccion.partes[indice].audio
        if (paso == 6 && !pegada && ++intentos >= 2) { intentos = 0; di(parte, "i06") } else di(parte)
    }

    // ---- Paso 8 y paso 9 sin hablar: elegir ----

    val eleccion: Eleccion get() = if (sinHablar) leccion.sinHablar else leccion.elegir

    fun elegir(opcion: String) {
        if (opcion == eleccion.correcta) {
            tocadas = setOf(opcion)
            resuelta = true
            recordado = false
            if (sinHablar) responder("palabra_$opcion") else responder("r05")
            return
        }
        // Ya encontró la buena: tocar otra no la deshace, y no se le dice que esa también es la buena.
        if (resuelta) return di("r10")
        // Solo queda marcada la última que tocó. La correcta nunca se marca sola: parecería premio a la equivocada.
        tocadas = setOf(opcion)
        recordado = false
        if (++intentos >= 2) mostrada = true
        di(listOf("otra_$opcion") + if (mostrada) listOf("esta_${eleccion.correcta}") else emptyList())
    }

    fun noPuedoHablar() {
        soltarMicrofono()
        intentos = 0
        resultado = null
        respuesta = null
        tocadas = emptySet()
        resuelta = false
        mostrada = false
        recordado = false
        sinHablar = true
        opciones = revolver(leccion.sinHablar.opciones)
        di(instrucciones())
    }

    // ---- Micrófono ----

    fun microfono() {
        if (!hayPermiso()) {
            origen = pantalla
            return when {
                !dijoNo -> ir(Pantalla.Permiso)
                paso == 9 -> noPuedoHablar()
                else -> di("r08")
            }
        }
        // Si entra una llamada mientras escucha, se suelta el micrófono.
        guia.guardarSilencio { if (enTurno) soltarMicrofono() }
        resultado = null
        respuesta = null
        resuelta = false
        abierto = false
        lectura = Lectura.ESCUCHANDO
        val mio = ++turno
        // Primero calla la guía, luego dos notas, y hasta que acaban se abre el micrófono.
        prepararse(mio, 100)
    }

    /** Si el modelo de voz todavía carga, la pantalla sigue en "Un momento" y las notas esperan. */
    private fun prepararse(mio: Int, quedan: Int) {
        despues(300) {
            if (mio == turno && !motor.listo && quedan > 0) prepararse(mio, quedan - 1)
            else if (mio == turno) {
                efectos.abreMicrofono()
                despues(520) { if (mio == turno) escuchar(mio) }
            }
        }
    }

    private fun escuchar(mio: Int) {
        abierto = true
        val esperada = palabraSola?.clave ?: leccion.evaluable
        // En el repaso, la palabra puede venir de otra lección: se escucha con la lista de esa.
        val l = if (pantalla is Pantalla.Repaso) lecciones.firstOrNull { esperada in it.palabras } ?: leccion else leccion
        motor.escuchar(l.vocabulario + silabasDe(l.palabras), finales(esperada),
            fin = { oidas -> if (mio == turno) cerrar(oidas) },
            falla = { if (mio == turno) cerrar(emptyList()) })
    }

    fun yaTermine() {
        if (lectura != Lectura.ESCUCHANDO || !abierto) return
        lectura = Lectura.PROCESANDO
        motor.terminar()
    }

    private fun cerrar(oidas: List<PalabraOida>) {
        turno++
        efectos.cierraMicrofono()
        lectura = Lectura.RESULTADO
        recordado = false
        pausarToques()
        palabraSola?.clave?.let { clave ->
            val nada = oidas.none { it.texto != "[unk]" }
            resuelta = unirSilabas(oidas, listOf(clave)).palabras.any { it.texto == clave && it.confianza >= UMBRAL }
            if (!nada) marcar(clave, resuelta)
            val repaso = pantalla is Pantalla.Repaso
            return when {
                resuelta -> responder(if (repaso) "p03" else "r05")
                nada -> responder("r04")
                repaso -> responder("p04", "palabra_$clave")
                else -> responder("r06")
            }
        }
        val r = evaluarLectura(leccion.frase.map { it.clave }, oidas, leccion.evaluable, leccion.distractores)
        resultado = r
        // "la" no se repasa: es tan corta que casi siempre se oye.
        leccion.frase.forEachIndexed { i, p -> if (r.oidas[i] && p.clave.length > 2) marcar(p.clave, true) }
        if (r.estado == Estado.PARA_PRACTICAR) marcar(leccion.evaluable, false)
        // "Muy bien" solo si se oyeron todas las palabras: si falta una, la pantalla y la voz dirían cosas distintas.
        val completa = r.oidas.all { it }
        when {
            r.porPartes && r.estado == Estado.LOGRADO && completa -> responder("r09", "frase_normal")
            r.fraseReconocida && completa -> responder("r01")
            r.estado == Estado.LOGRADO -> responder("r11")
            r.estado == Estado.PARA_PRACTICAR -> responder(if (++intentos == 1) "r02" else "r03")
            else -> responder("r04")
        }
    }

    private fun soltarMicrofono() {
        turno++
        motor.cancelar()
        abierto = false
        lectura = Lectura.INACTIVA
    }

    /**
     * Práctica del permiso: quien no lee aprende con la mano cuál botón tocar y luego lo encuentra en el mismo lugar.
     * [pedir] abre el aviso de verdad cuando la guía termina. Si algo la calló, un segundo toque lo abre.
     */
    fun ensayar(correcto: Boolean, pedir: () -> Unit) {
        turno++
        if (!correcto) return di("e03")
        if (ensayado) { guia.callar(); return pedir() }
        ensayado = true
        di(listOf("e12")) { if (pantalla == Pantalla.Permiso) pedir() }
    }

    /** Respuesta del aviso de Android. Si dijo que no, no se insiste. */
    fun permiso(concedido: Boolean) {
        val n = (origen as? Pantalla.Paso)?.n
        if (concedido) return volver(listOf("e04", "a_leer"))
        // Tal vez se equivocó de botón: se ofrece practicar una vez más. Si vuelve a decir que no, no se insiste.
        if (++negados == 1) return ir(Pantalla.Permiso, listOf("e14"))
        volver(listOf("e05"))
        if (n == 9) { sinHablar = true; opciones = revolver(leccion.sinHablar.opciones); di("e05", "palabra_${leccion.evaluable}") }
    }

    /** De regreso a donde tocó el micrófono. No repite la instrucción: ya la oyó. */
    private fun volver(antes: List<String>) {
        ir(origen)
        if (hablaSola()) di(antes) else guia.callar()
    }

    fun seguirSinHablar() {
        volver(listOf("r08"))
        if (origen == Pantalla.Paso(9)) noPuedoHablar()
    }

    // ---- Avance ----

    private fun marcar(palabra: String, leida: Boolean) {
        progreso.marcar(palabra, leida)
        leidas = progreso.leidas
    }

    private fun practicar(palabra: String) {
        progreso.practicar(palabra)
        practicadas = progreso.practicadas
    }

    fun borrar() {
        progreso.borrar()
        practicadas = emptyList()
        leidas = emptySet()
        terminadas = emptySet()
        leccion = lecciones.first()
        yaHablo.clear()
        ir(Pantalla.Inicio, listOf("e10"))
    }

    /** La app dejó de verse: se suelta el micrófono y se calla la guía. El avance ya está guardado. */
    fun alFondo() {
        oculta = true
        if (enTurno) soltarMicrofono() else turno++
        guia.callar()
    }
}
