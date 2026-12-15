package com.leeconmigo.app

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.leeconmigo.app.audio.Efectos
import com.leeconmigo.app.audio.Guia
import com.leeconmigo.app.contenido.Eleccion
import com.leeconmigo.app.contenido.Leccion
import com.leeconmigo.app.contenido.Pieza
import com.leeconmigo.app.progreso.RepositorioProgreso
import com.leeconmigo.app.voz.MotorVoz
import com.leeconmigo.app.voz.PalabraOida

val LECCION = Leccion(
    id = "prueba", version = 1, titulo = "La medicina", texto = "Tome la medicina.",
    frase = listOf(Pieza("Tome", "palabra_tome", "tome"), Pieza("la", "palabra_la"), Pieza("medicina.", "palabra_medicina", "medicina")),
    mayuscula = Pieza("Tome", "palabra_tome", "tome"), minuscula = Pieza("tome", "palabra_tome"),
    partes = listOf(Pieza("to", "silaba_to"), Pieza("me", "silaba_me")), parteNueva = Pieza("ma", "silaba_ma"),
    palabraNueva = Pieza("toma", "palabra_toma"),
    elegir = Eleccion("toma", listOf("tome", "toma", "meto")), sinHablar = Eleccion("medicina", listOf("medicina", "cocina", "medida")),
    evaluable = "medicina", distractores = setOf("cocina", "medida"), vocabulario = listOf("tome", "la", "medicina", "toma", "cocina", "medida", "[unk]"),
)

val RUTA = Leccion(
    id = "ruta", version = 1, titulo = "La ruta", texto = "Tome la ruta.",
    frase = listOf(Pieza("Tome", "palabra_tome", "tome"), Pieza("la", "palabra_la"), Pieza("ruta.", "palabra_ruta", "ruta")),
    mayuscula = Pieza("Ruta", "palabra_ruta", "ruta"), minuscula = Pieza("ruta", "palabra_ruta"),
    partes = listOf(Pieza("ru", "silaba_ru"), Pieza("ta", "silaba_ta")), parteNueva = Pieza("me", "silaba_me"), cambia = 0, voz = "ruta_",
    palabraNueva = Pieza("meta", "palabra_meta"),
    elegir = Eleccion("meta", listOf("ruta", "meta", "meto")), sinHablar = Eleccion("ruta", listOf("ruta", "fruta", "rata")),
    evaluable = "ruta", distractores = setOf("fruta", "rata"), vocabulario = listOf("tome", "la", "ruta", "meta", "fruta", "rata", "[unk]"),
)

/** Guarda todo lo que la guía dijo, en orden. */
class GuiaFalsa : Guia {
    override val sonando = mutableStateOf<String?>(null)
    override val letra = mutableIntStateOf(-1)
    val dicho = mutableListOf<String>()
    private var fin: () -> Unit = {}
    override fun decir(claves: List<String>, alTerminar: () -> Unit) { dicho += claves; sonando.value = claves.firstOrNull(); fin = alTerminar }
    override fun callar() { sonando.value = null }
    var perder: () -> Unit = {}
    override fun guardarSilencio(alPerder: () -> Unit) { callar(); perder = alPerder }
    override fun soltar() = callar()
    fun acaba() { sonando.value = null; fin.also { fin = {} }() }
    fun nuevo(): List<String> = dicho.toList().also { dicho.clear() }
}

class MotorFalso : MotorVoz {
    override val simulado = true
    override var listo = true
    var abierto = false
    var veces = 0
    private var fin: (List<PalabraOida>) -> Unit = {}
    override fun escuchar(vocabulario: List<String>, ultimas: Set<String>, fin: (List<PalabraOida>) -> Unit, falla: () -> Unit) { abierto = true; veces++; this.fin = fin }
    override fun terminar() = Unit
    override fun cancelar() { abierto = false }
    fun oye(frase: String) { abierto = false; fin(frase.split(" ").filter(String::isNotBlank).mapIndexed { i, p -> PalabraOida(p, .95, i.toDouble(), i + .6) }) }
}

class ProgresoFalso : RepositorioProgreso {
    private val pasos = mutableMapOf<String, Int>()
    override var enCurso: String? = null
    /** El de la primera lección. */
    var pasoPendiente: Int
        get() = paso("prueba")
        set(n) { guardarPaso("prueba", n) }
    override val terminadas = mutableSetOf<String>()
    override val practicadas = mutableListOf<String>()
    override val leidas = mutableSetOf<String>()
    override fun paso(leccion: String) = pasos[leccion] ?: 0
    override fun guardarPaso(leccion: String, paso: Int) { pasos[leccion] = paso; enCurso = leccion }
    override fun terminar(leccion: String) { pasos[leccion] = 0; enCurso = null; terminadas += leccion }
    override fun practicar(palabra: String) { if (palabra !in practicadas) practicadas += palabra }
    override fun marcar(palabra: String, leida: Boolean) { if (leida) leidas += palabra else leidas -= palabra }
    override var subtitulos = false
    override fun borrar() { pasos.clear(); enCurso = null; practicadas.clear(); leidas.clear(); terminadas.clear() }
}

object SinSonido : Efectos {
    override fun abreMicrofono() = Unit
    override fun cierraMicrofono() = Unit
    override fun pega() = Unit
    override fun acorde() = Unit
    override fun soltar() = Unit
}
