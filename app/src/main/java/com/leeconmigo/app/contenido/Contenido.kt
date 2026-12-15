package com.leeconmigo.app.contenido

import android.content.res.AssetManager
import org.json.JSONArray
import org.json.JSONObject

data class Pieza(val texto: String, val audio: String, val clave: String = texto)
data class Eleccion(val correcta: String, val opciones: List<String>)

/** Una lección completa. Ningún texto pedagógico vive dentro de las pantallas. */
data class Leccion(
    val id: String,
    val version: Int,
    val titulo: String,
    val texto: String,
    val frase: List<Pieza>,
    val mayuscula: Pieza,
    val minuscula: Pieza,
    val partes: List<Pieza>,
    val parteNueva: Pieza,
    val palabraNueva: Pieza,
    val elegir: Eleccion,
    val sinHablar: Eleccion,
    val evaluable: String,
    val distractores: Set<String>,
    val vocabulario: List<String>,
    /** Cuál de las partes se cambia para armar la palabra nueva. */
    val cambia: Int = partes.lastIndex,
    /** Con esto empiezan los audios propios de la lección. Los que no tiene, los toma de los comunes. */
    val voz: String = "",
) {
    val palabras get() = listOf(minuscula.clave, palabraNueva.clave) + frase.map { it.clave }
}

/** Lo que está mal en una lección, en palabras. Lista vacía: se puede usar. Kotlin puro. */
fun revisar(l: Leccion, guia: Map<String, String>): List<String> = buildList {
    val audios = l.frase.map { it.audio } + l.partes.map { it.audio } +
        listOf(l.mayuscula.audio, l.minuscula.audio, l.parteNueva.audio, l.palabraNueva.audio)
    audios.filter { it !in guia }.distinct().forEach { add("Falta el texto del audio $it") }
    (1..PASOS).map { "i%02d".format(it) }.filter { l.voz + it !in guia && it !in guia }.forEach { add("Falta la instrucción $it") }
    for (e in listOf(l.elegir, l.sinHablar)) e.opciones.map { if (it == e.correcta) "esta_$it" else "otra_$it" }.filter { l.voz + it !in guia }.forEach { add("Falta el texto del audio ${l.voz}$it") }
    if (l.frase.joinToString(" ") { it.texto } != l.texto) add("Las piezas no forman la frase")
    if (l.partes.joinToString("") { it.texto } != l.minuscula.texto) add("Las partes no forman la palabra")
    if (l.partes.mapIndexed { i, p -> if (i == l.cambia) l.parteNueva.texto else p.texto }.joinToString("") != l.palabraNueva.texto) add("La parte nueva no forma la palabra nueva")
    for (e in listOf(l.elegir, l.sinHablar)) {
        if (e.opciones.count { it == e.correcta } != 1) add("Debe haber una sola respuesta correcta: ${e.correcta}")
        if (e.opciones.size != e.opciones.distinct().size) add("Opciones repetidas: ${e.opciones}")
    }
    if (l.frase.none { it.clave == l.evaluable }) add("La palabra evaluable no está en la frase")
    (l.frase.map { it.clave } + l.distractores).filter { it !in l.vocabulario }.forEach { add("Falta en el vocabulario de voz: $it") }
}

const val PASOS = 10

/** Lee el contenido que viene dentro de la app. */
class RepositorioContenido(private val assets: AssetManager) {
    /** Lo que dice la voz, en inglés. Solo se muestra si se encienden los subtítulos. */
    val ingles: Map<String, String> = leer("guia-en.json").getJSONObject("textos").let { t -> t.keys().asSequence().associateWith(t::getString) }
    val guia: Map<String, String> = leer("guia.json").getJSONObject("textos").let { t -> t.keys().asSequence().associateWith(t::getString) }
    val lecciones: List<Leccion> = listOf("n1-clinica.json", "n1-ruta.json").map { archivo ->
        leccion(leer(archivo)).also { l ->
            val fallas = revisar(l, guia)
            check(fallas.isEmpty()) { "Lección ${l.id}: " + fallas.joinToString("; ") }
        }
    }

    private fun leer(nombre: String) = JSONObject(assets.open("contenido/$nombre").bufferedReader().use { it.readText() })

    private fun leccion(j: JSONObject): Leccion {
        require(j.getInt("schema_version") == 1) { "Versión de lección desconocida" }
        val p = j.getJSONObject("palabra")
        val partes = j.getJSONArray("partes").lista { pieza(getJSONObject(it)) }
        return Leccion(
            id = j.getString("id"), version = j.getInt("content_version"), titulo = j.getString("titulo"), texto = j.getString("texto"),
            frase = j.getJSONArray("frase").lista { pieza(getJSONObject(it)) },
            mayuscula = Pieza(p.getString("mayuscula"), p.getString("audio"), p.getString("clave")),
            minuscula = Pieza(p.getString("minuscula"), p.getString("audio"), p.getString("clave")),
            partes = partes, cambia = j.optInt("cambia", partes.lastIndex), voz = j.optString("voz"),
            parteNueva = pieza(j.getJSONObject("parte_nueva")),
            palabraNueva = pieza(j.getJSONObject("palabra_nueva")),
            elegir = eleccion(j.getJSONObject("elegir")), sinHablar = eleccion(j.getJSONObject("sin_hablar")),
            evaluable = j.getString("evaluable"), distractores = j.getJSONArray("distractores").lista(JSONArray::getString).toSet(),
            vocabulario = j.getJSONArray("vocabulario_voz").lista(JSONArray::getString),
        )
    }

    private fun pieza(o: JSONObject) = Pieza(o.getString("texto"), o.getString("audio"), o.optString("clave", o.getString("texto")))
    private fun eleccion(o: JSONObject) = Eleccion(o.getString("correcta"), o.getJSONArray("opciones").lista(JSONArray::getString))
    private fun <T> JSONArray.lista(f: JSONArray.(Int) -> T) = List(length()) { f(it) }
}
