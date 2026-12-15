package com.leeconmigo.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

val Espanol = LocaleList("es-MX")

@Composable
fun lectura(tam: Float, color: Color = Tono.Tinta) =
    TextStyle(
        color = color, fontSize = tam.sp, fontFamily = LocalLetras.current.lectura, localeList = Espanol,
        // Andika trae renglones muy altos. Se fija el alto para que ocupe lo mismo con cualquier letra.
        lineHeight = 1.25.em, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )

@Composable
fun interfaz(tam: Float, color: Color = Tono.Marino, peso: FontWeight = FontWeight.Bold) =
    TextStyle(color = color, fontSize = tam.sp, fontFamily = LocalLetras.current.interfaz, fontWeight = peso, localeList = Espanol)

/** Texto que crece con el ajuste del teléfono y, si ya no cabe, se ajusta en lugar de cortarse. */
@Composable
fun Letrero(texto: String, estilo: TextStyle, modifier: Modifier = Modifier, renglones: Int = 1, alMedir: ((TextLayoutResult) -> Unit)? = null) = BasicText(
    texto, modifier, estilo, onTextLayout = alMedir, softWrap = renglones > 1, maxLines = renglones, overflow = TextOverflow.Clip,
    autoSize = TextAutoSize.StepBased(minFontSize = (estilo.fontSize.value * .45f).sp, maxFontSize = estilo.fontSize, stepSize = 1.sp),
)

/** Botón con respuesta al dedo, foco visible de dos tonos y sombra cálida sobre la mesa. */
fun Modifier.tocable(forma: Shape, sombra: Dp = 0.dp, accion: String? = null, rol: Role = Role.Button, alTocar: () -> Unit): Modifier = composed {
    val toque = remember { MutableInteractionSource() }
    val hundido by toque.collectIsPressedAsState()
    val foco by toque.collectIsFocusedAsState()
    val tam by animateFloatAsState(if (hundido) .97f else 1f, tween(120), label = "toque")
    scale(tam)
        .shadow(sombra * (if (hundido) .5f else 1f), forma, clip = false, ambientColor = Tono.Sombra, spotColor = Tono.Sombra)
        .drawWithContent {
            drawContent()
            if (foco) {
                val o = forma.createOutline(size, layoutDirection, this)
                drawOutline(o, Tono.Marino, style = Stroke(9.dp.toPx()))
                drawOutline(o, Tono.Papel, style = Stroke(4.dp.toPx()))
            }
        }
        .clip(forma)
        .clickable(toque, ripple(color = Tono.Marino), onClickLabel = accion, role = rol, onClick = alTocar)
}

/** Se hace grande y chico para decir "toque aquí", sin palabras ni íconos que haya que conocer. */
@Composable
fun Modifier.late(activo: Boolean, cuanto: Float = .06f): Modifier {
    if (!activo) return this
    val v = rememberInfiniteTransition(label = "late").animateFloat(0f, 1f, infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "latido")
    return graphicsLayer { scaleX = 1 + cuanto * v.value; scaleY = scaleX }
}

fun Modifier.en(x: Dp, y: Dp, ancho: Dp, alto: Dp) = offset(x, y).size(ancho, alto)

/** Redondo de arriba: regresar y bocina. */
@Composable
private fun Redondo(icono: Icono, dice: String, fondo: Color, tinta: Color, x: Dp, ondas: () -> Float = { 1f }, llama: Boolean = false, alTocar: () -> Unit) = Box(
    Modifier.en(x, 20.dp, 64.dp, 64.dp).late(llama, .22f).tocable(CircleShape, 8.dp, alTocar = alTocar).background(fondo).semantics { contentDescription = dice },
    Alignment.Center,
) { Dibujo(icono, tinta, 33.dp, ondas = ondas) }

@Composable
fun BoxScope.Cabecera(paso: Int?, habla: Boolean, regresar: (() -> Unit)?, casa: (() -> Unit)?, llama: Llama?, bocina: () -> Unit) {
    if (regresar != null) Redondo(Icono.REGRESAR, "Regresar", Tono.Papel, Tono.Marino, 20.dp, llama = llama == Llama.REGRESAR, alTocar = regresar)
    if (casa != null) Redondo(Icono.CASA, "Salir y elegir otra cosa", Tono.Papel, Tono.Marino, 92.dp, llama = llama == Llama.CASA, alTocar = casa)
    if (paso != null) Tira(paso)
    val pulso = ondasDeVoz(habla)
    Redondo(Icono.BOCINA, if (habla) "Callar la guía" else "Escuchar la instrucción", if (habla) Tono.Ambar else Tono.Marino, if (habla) Tono.Tinta else Tono.Papel, 306.dp, pulso, llama == Llama.BOCINA, bocina)
}

@Composable
private fun ondasDeVoz(habla: Boolean): () -> Float {
    if (!habla) return { 1f }
    val v = rememberInfiniteTransition(label = "bocina").animateFloat(1f, .25f, infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "ondas")
    return { v.value }
}

@Composable
private fun Tira(paso: Int) = Row(
    Modifier.en(164.dp, 36.dp, 134.dp, 32.dp).shadow(8.dp, CircleShape, ambientColor = Tono.Sombra, spotColor = Tono.Sombra).background(Tono.Papel, CircleShape)
        .clearAndSetSemantics { contentDescription = "Paso $paso de 10" },
    Arrangement.spacedBy(3.5.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
) {
    for (i in 1..10) {
        val ancho by animateFloatAsState(if (i == paso) 17f else 7.5f, tween(300), label = "punto")
        Box(Modifier.size(ancho.dp, 7.5.dp).background(if (i < paso) Tono.Marino else if (i == paso) Tono.AmbarHondo else Tono.Punto, CircleShape))
    }
}

/** El botón principal de cada pantalla. [lleno] en falso: se puede seguir, aunque todavía falta contestar. */
@Composable
fun Principal(texto: String, y: Dp, icono: Icono = Icono.SEGUIR, lleno: Boolean = true, llama: Boolean = false, alTocar: () -> Unit) {
    val fondo by animateColorAsState(if (lleno) Tono.Marino else Tono.Papel, tween(260), label = "lleno")
    Row(
    Modifier.en(20.dp, y, 350.dp, 84.dp).late(llama).tocable(CircleShape, 10.dp, alTocar = alTocar).background(fondo).padding(start = 30.dp, end = 12.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    Letrero(texto, interfaz(27f, if (lleno) Tono.Papel else Tono.Marino), Modifier.weight(1f))
    Box(Modifier.size(60.dp).late(llama, .14f).background(if (lleno) Tono.Ambar else Color.Transparent, CircleShape), Alignment.Center) {
        Dibujo(icono, if (lleno) Tono.Tinta else Tono.Marino, 34.dp)
    }
    }
}

@Composable
fun Secundario(texto: String, icono: Icono, y: Dp, alto: Dp = 72.dp, x: Dp = 20.dp, ancho: Dp = 350.dp, llama: Boolean = false, alTocar: () -> Unit) = Row(
    Modifier.en(x, y, ancho, alto).late(llama).tocable(CircleShape, 10.dp, alTocar = alTocar).background(Tono.Papel).padding(horizontal = 18.dp),
    Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
) {
    Dibujo(icono, Tono.Marino, 30.dp)
    Letrero(texto, interfaz(if (alto > 72.dp) 26f else 22f), Modifier.weight(1f, fill = false))
}

/** Línea de corte, como la de una caja de medicina. */
@Composable
fun CorteHorizontal() = Canvas(Modifier.fillMaxWidth().height(3.dp)) {
    drawLine(Tono.Corte, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 3.dp.toPx(), StrokeCap.Butt, guiones(3.dp.toPx()))
}

@Composable
fun CorteVertical() = Canvas(Modifier.fillMaxHeight().width(3.dp)) {
    drawLine(Tono.Corte, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 3.dp.toPx(), StrokeCap.Butt, guiones(3.dp.toPx()))
}

private fun guiones(g: Float) = PathEffect.dashPathEffect(floatArrayOf(g * 2.2f, g * 1.4f))

/** Fondo de marcador que se recorre de izquierda a derecha, como cuando alguien subraya. */
fun Modifier.marcador(color: Color?): Modifier = composed {
    val avance by animateFloatAsState(if (color == null) 0f else 1f, tween(if (color == null) 160 else 380), label = "marcador")
    val ultimo = remember { arrayOf(Color.Transparent) }
    if (color != null) ultimo[0] = color
    val pinta = ultimo[0]
    drawBehind {
        if (avance > 0f) drawRoundRect(pinta, Offset(0f, 5.dp.toPx()), size.copy(width = size.width * avance, height = size.height - 8.dp.toPx()), CornerRadius(10.dp.toPx()))
    }
}

@Composable
fun RowScope.BotonEtiqueta(texto: String, icono: Icono, suena: Boolean, llama: Boolean = false, alTocar: () -> Unit) = Row(
    Modifier.weight(1f).fillMaxHeight().tocable(RectangleShape, alTocar = alTocar).background(if (suena || llama) Tono.Marcador else Color.Transparent).padding(horizontal = 6.dp),
    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
) {
    Dibujo(icono, Tono.Marino, 30.dp, Modifier.late(llama, .35f))
    Letrero(texto, interfaz(21f), Modifier.weight(1f, fill = false))
}
