package com.leeconmigo.app.evaluacion

import com.leeconmigo.app.voz.PalabraOida

/** Confianza mínima para dar una palabra por oída. Valor inicial: la prueba con personas lo ajusta. */
const val UMBRAL = 0.60

enum class Estado { LOGRADO, PARA_PRACTICAR, NO_SE_OYO }

/** [oidas] dice, palabra por palabra de la frase, si el teléfono la oyó en su lugar. Las que no se oyeron no se marcan. */
data class Resultado(val estado: Estado, val parejas: Int, val fraseReconocida: Boolean, val oidas: List<Boolean>, val porPartes: Boolean = false)

/** Compara la frase esperada con lo oído. Kotlin puro: se puede probar sin teléfono. */
fun evaluar(
    esperadas: List<String>,
    oidasCrudas: List<PalabraOida>,
    evaluable: String,
    distractores: Set<String>,
    umbral: Double = UMBRAL,
): Resultado {
    val oidas = oidasCrudas.filter { it.texto != "[unk]" }
    val n = esperadas.size
    val m = oidas.size
    // Subsecuencia común más larga: palabras iguales en el mismo orden.
    val t = Array(n + 1) { IntArray(m + 1) }
    for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) {
        t[i][j] = if (esperadas[i] == oidas[j].texto) t[i + 1][j + 1] + 1 else maxOf(t[i + 1][j], t[i][j + 1])
    }
    val pareja = IntArray(n) { -1 }
    var i = 0
    var j = 0
    while (i < n && j < m) {
        if (esperadas[i] == oidas[j].texto && t[i][j] == t[i + 1][j + 1] + 1) {
            pareja[i++] = j++
        } else if (t[i + 1][j] >= t[i][j + 1]) i++ else j++
    }
    val k = esperadas.indexOf(evaluable)
    if (pareja[k] >= 0) {
        // Si la repitió, cuenta la vez que mejor se oyó.
        val fin = (k + 1 until n).firstOrNull { pareja[it] >= 0 }?.let { pareja[it] } ?: m
        pareja[k] = (pareja[k] until fin).filter { oidas[it].texto == evaluable }.maxBy { oidas[it].confianza }
    }
    val parejas = pareja.count { it >= 0 }
    val estado = if (pareja[k] >= 0) {
        if (oidas[pareja[k]].confianza >= umbral) Estado.LOGRADO else Estado.NO_SE_OYO
    } else {
        val desde = (k - 1 downTo 0).firstOrNull { pareja[it] >= 0 }?.let { pareja[it] + 1 } ?: 0
        val hasta = (k + 1 until n).firstOrNull { pareja[it] >= 0 }?.let { pareja[it] } ?: m
        val otra = oidas.subList(desde, hasta).any { it.texto in distractores && it.confianza >= umbral }
        if (otra) Estado.PARA_PRACTICAR else Estado.NO_SE_OYO
    }
    return Resultado(estado, parejas, estado == Estado.LOGRADO && parejas >= minOf(2, n), pareja.mapIndexed { x, p -> p >= 0 && (x != k || estado == Estado.LOGRADO) })
}

/** Junta las sílabas y luego evalúa. Quien lee sílaba por sílaba está leyendo: nunca se le marca un error. */
fun evaluarLectura(esperadas: List<String>, oidas: List<PalabraOida>, evaluable: String, distractores: Set<String>): Resultado {
    val u = unirSilabas(oidas, esperadas)
    val r = evaluar(esperadas, u.palabras, evaluable, distractores)
    val partes = u.porPartes.isNotEmpty()
    return if (r.estado == Estado.PARA_PRACTICAR && (u.sobranSilabas || partes)) r.copy(estado = Estado.NO_SE_OYO, porPartes = partes)
    else r.copy(porPartes = partes)
}
