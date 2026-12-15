package com.leeconmigo.app.ui

import android.content.res.AssetManager
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/** Colores de "La etiqueta en la escena". No hay rojo en ninguna parte de la app. */
object Tono {
    val Marino = Color(0xFF0F2F47)
    val Tinta = Color(0xFF16202A)
    val Papel = Color(0xFFFFFAF0)
    val PapelHondo = Color(0xFFC9BCA2)
    val Ambar = Color(0xFFF2A93B)
    val AmbarHondo = Color(0xFFB8751A)
    val Marcador = Color(0xFFF9CF82)
    val Corte = Color(0xFFA79C88)
    val Punto = Color(0xFFCFC4AE)
    val BienFondo = Color(0xFFDCEFFA)
    val Bien = Color(0xFF0072B2)
    val PracticarFondo = Color(0xFFFBE7C2)
    val Practicar = Color(0xFFA86400)
    val Sombra = Color(0xFF1E0C04)
    val Madera = Color(0xFF8A5A34)
}

/** Dos fuentes con trabajos distintos: Andika para lo que se lee, Atkinson para botones y avisos. */
class Letras(assets: AssetManager) {
    private val hay = assets.list("fuentes").orEmpty().toSet()
    val lectura: FontFamily = if ("Andika-Regular.ttf" in hay) FontFamily(Font("fuentes/Andika-Regular.ttf", assets)) else FontFamily.SansSerif

    @OptIn(ExperimentalTextApi::class)
    val interfaz: FontFamily = if ("AtkinsonHyperlegibleNext.ttf" in hay) FontFamily(
        listOf(FontWeight.Bold, FontWeight.ExtraBold).map {
            Font("fuentes/AtkinsonHyperlegibleNext.ttf", assets, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
        }
    ) else FontFamily.SansSerif
}

val LocalLetras = staticCompositionLocalOf<Letras> { error("Falta Letras") }
