package com.leeconmigo.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.leeconmigo.app.R
import com.leeconmigo.app.contenido.PASOS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

private val RUTA = intArrayOf(
    R.drawable.ruta_01, R.drawable.ruta_02, R.drawable.ruta_03, R.drawable.ruta_04, R.drawable.ruta_05,
    R.drawable.ruta_06, R.drawable.ruta_07, R.drawable.ruta_08, R.drawable.ruta_09, R.drawable.ruta_10,
)
private val MEDICINA = intArrayOf(
    R.drawable.escena_situacion, R.drawable.escena_paso02, R.drawable.escena_paso03, R.drawable.escena_paso04, R.drawable.escena_paso05,
    R.drawable.escena_paso06, R.drawable.escena_paso07, R.drawable.escena_paso08, R.drawable.escena_paso09, R.drawable.escena_paso10,
)

/** Cada lección tiene su lugar y cada paso su propia hora: la luz va de la mañana al atardecer. */
@DrawableRes
fun fondo(p: Pantalla, leccion: String): Int {
    val pasos = if (leccion == "n1-ruta") RUTA else MEDICINA
    return when (p) {
        Pantalla.Inicio -> R.drawable.escena_inicio
        Pantalla.Elegir -> R.drawable.escena_elegir
        Pantalla.Avances, Pantalla.Borrar -> R.drawable.escena_libreta
        Pantalla.Permiso -> pasos[8]
        is Pantalla.Repaso -> R.drawable.escena_paso06
        is Pantalla.Paso -> pasos[p.n - 1]
    }
}

/** La que probablemente sigue, para tenerla lista antes de que la pidan. */
private fun siguiente(p: Pantalla, l: String): Int = fondo(if (p is Pantalla.Paso && p.n < PASOS) Pantalla.Paso(p.n + 1) else if (p == Pantalla.Inicio) Pantalla.Paso(1) else Pantalla.Elegir, l)

/** Guarda tres fondos como máximo: cada uno ocupa unos 16 MB en la memoria gráfica. */
private val guardados = LruCache<Int, ImageBitmap>(3)

@Composable
private fun rememberFondo(id: Int, luego: Int): ImageBitmap {
    val recursos = LocalContext.current.resources
    fun decodificar(cual: Int, modo: Bitmap.Config): Bitmap? = BitmapFactory.decodeResource(recursos, cual, BitmapFactory.Options().apply { inPreferredConfig = modo })
    fun leer(cual: Int) = guardados[cual] ?: checkNotNull(decodificar(cual, Bitmap.Config.HARDWARE) ?: decodificar(cual, Bitmap.Config.ARGB_8888))
        .asImageBitmap().also { guardados.put(cual, it) }
    // El primero se lee al momento: mientras, Android sigue mostrando el ícono y no hay parpadeo.
    var listo by remember { mutableStateOf(id to leer(id)) }
    LaunchedEffect(id) {
        // Se asigna afuera: si ya se fue a otra pantalla, esta lectura se cancela y no deja un fondo equivocado.
        val img = withContext(Dispatchers.Default) { leer(id) }
        listo = id to img
        withContext(Dispatchers.Default) { leer(luego) }
    }
    return listo.second
}

/** Medidas de la pantalla, en unidades de diseño (390 de ancho). */
data class Marco(val alto: Dp, val botonY: Dp) {
    /** Centro de la franja de mesa que queda entre la caja y el botón de abajo. */
    val mesaY: Dp get() = (CAJA_ABAJO.dp + 6.dp + botonY) / 2
}

const val ANCHO = 390
const val CAJA_ABAJO = 500
private const val ALTO_MINIMO = 764

/** Lo que tarda en cambiar la luz, en milisegundos. */
const val LUZ = 600

/**
 * Pinta el fondo y coloca encima un lienzo de 390 unidades de ancho. Aquí dentro 1 dp es una unidad de diseño,
 * así la palabra cae exactamente sobre la etiqueta de la caja en cualquier teléfono.
 */
@Composable
fun Escena(p: Pantalla, leccion: String, contenido: @Composable BoxScope.(Marco) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Tono.Madera)) {
        val d = LocalDensity.current
        val margen = WindowInsets.safeDrawing
        val arriba = margen.getTop(d).toFloat()
        val abajo = margen.getBottom(d).toFloat()
        val ancho = constraints.maxWidth.toFloat()
        val alto = constraints.maxHeight.toFloat()
        val s = min(ancho / ANCHO, (alto - arriba - abajo) / ALTO_MINIMO)
        val x0 = (ancho - ANCHO * s) / 2

        val fondo = rememberFondo(fondo(p, leccion), siguiente(p, leccion))
        // La luz nueva entra encima de la anterior, que se queda sólida: si las dos se aclararan a la vez, el papel se oscurecería.
        var debajo by remember { mutableStateOf(fondo) }
        val entra = remember { Animatable(1f) }
        LaunchedEffect(fondo) {
            if (fondo !== debajo) { entra.snapTo(0f); entra.animateTo(1f, tween(LUZ)); debajo = fondo }
        }
        Canvas(Modifier.fillMaxSize()) {
            // El render mide 560 x 1000 unidades y la pantalla de diseño empieza en (85, 60).
            val r = max(s, max(ancho / 560f, alto / 1000f))
            val x = if (r == s) x0 - 85 * s else (ancho - 560 * r) / 2
            val y = min(0f, max(arriba - 60 * s, alto - 1000 * r))
            val donde = IntOffset(x.toInt(), y.toInt())
            val mide = IntSize(ceil(560 * r).toInt(), ceil(1000 * r).toInt())
            if (debajo !== fondo) drawImage(debajo, dstOffset = donde, dstSize = mide, filterQuality = FilterQuality.Medium)
            drawImage(fondo, dstOffset = donde, dstSize = mide, alpha = if (debajo === fondo) 1f else entra.value, filterQuality = FilterQuality.Medium)
        }

        CompositionLocalProvider(LocalDensity provides Density(s, d.fontScale)) {
            val altoUtil = ((alto - arriba - abajo) / s).dp
            Box(
                Modifier.align(Alignment.TopStart).offset { IntOffset(x0.toInt(), arriba.toInt()) }.size(ANCHO.dp, altoUtil),
            ) { contenido(Marco(altoUtil, altoUtil - 84.dp - 20.dp)) }
        }
    }
}
