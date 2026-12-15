package com.leeconmigo.app.evaluacion

import com.leeconmigo.app.voz.PalabraOida

/** Pedazos que Vosk conoce y las sílabas que representan. Uno por sonido: "ci", "si" y "sí" suenan igual y se reparten la confianza. */
private val PEDAZOS = mapOf(
    "to" to listOf("to"), "me" to listOf("me"), "ma" to listOf("ma"), "di" to listOf("di"),
    "sí" to listOf("ci"), "na" to listOf("na"),
    "medi" to listOf("me", "di"), "cina" to listOf("ci", "na"),
    "ru" to listOf("ru"), "ta" to listOf("ta"),
)
private val PARTES = mapOf(
    "tome" to listOf("to", "me"), "toma" to listOf("to", "ma"), "medicina" to listOf("me", "di", "ci", "na"),
    "ruta" to listOf("ru", "ta"), "meta" to listOf("me", "ta"),
)
/** Solo los pedazos de esas palabras: cada sílaba de más es una oportunidad de confundirse. */
fun silabasDe(palabras: Collection<String>): List<String> {
    val usadas = palabras.flatMap { PARTES[it].orEmpty() }.toSet()
    return PEDAZOS.filterValues { usadas.containsAll(it) }.keys.toList()
}
/** Con qué puede acabar la lectura: la palabra entera o su última sílaba. */
fun finales(palabra: String): Set<String> = setOf(palabra) + PARTES[palabra]?.last().let { u -> PEDAZOS.filterValues { it.last() == u }.keys }

data class Union(val palabras: List<PalabraOida>, val porPartes: Set<String>, val sobranSilabas: Boolean)

/**
 * Junta "to me" en "tome" y "me di ci na" en "medicina".
 * En palabras de 4 sílabas perdona una: las sílabas cortas son difíciles de oír.
 * Solo la perdona si faltó; si en su lugar se oyó otra sílaba, no.
 * "cocina" y "vecina" solo comparten 2 con "medicina", así que no pasan.
 */
fun unirSilabas(oidas: List<PalabraOida>, esperadas: List<String>): Union {
    val salida = mutableListOf<PalabraOida>()
    val unidas = mutableSetOf<String>()
    var sobran = false
    var tramo = mutableListOf<PalabraOida>()

    fun cerrarTramo() {
        var resto = tramo.flatMap { p -> PEDAZOS.getValue(p.texto).map { p.copy(texto = it) } }
        for (palabra in esperadas) {
            val partes = PARTES[palabra] ?: continue
            val opciones = listOf(partes) + if (partes.size >= 4) partes.indices.map { q -> partes.filterIndexed { i, _ -> i != q } } else emptyList()
            val usadas = opciones.firstNotNullOfOrNull { o ->
                buscar(resto, o)?.takeIf { o.size == partes.size || sinOtras(resto, it) }
            } ?: continue
            val ps = usadas.map { resto[it] }
            salida += PalabraOida(palabra, ps.map { it.confianza }.average(), ps.first().inicio, ps.last().fin)
            unidas += palabra
            if (usadas.first() > 0) sobran = true
            resto = resto.drop(usadas.last() + 1)
        }
        if (resto.isNotEmpty()) sobran = true
        tramo = mutableListOf()
    }
    for (p in oidas) if (p.texto in PEDAZOS) tramo += p else if (p.texto != "[unk]") { cerrarTramo(); salida += p }
    cerrarTramo()
    return Union(salida, unidas, sobran)
}

/** Posiciones de [buscadas] dentro de [en], en orden, o null si falta alguna. */
private fun buscar(en: List<PalabraOida>, buscadas: List<String>): List<Int>? {
    var j = 0
    return buscadas.map { b ->
        while (j < en.size && en[j].texto != b) j++
        if (j == en.size) return null
        j++
    }
}

/** Entre las sílabas usadas no hay ninguna distinta; repetir la misma sí se vale. */
private fun sinOtras(en: List<PalabraOida>, usadas: List<Int>) =
    usadas.zipWithNext().all { (a, b) -> (a + 1 until b).all { en[it].texto == en[a].texto || en[it].texto == en[b].texto } }
