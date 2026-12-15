package com.leeconmigo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp

/** Íconos propios en una cuadrícula de 24. [relleno] se pinta sólido y [linea] con trazo redondo. */
enum class Icono(val relleno: String = "", val linea: String = "", val grosor: Float = 2.4f) {
    BOCINA(CUERPO, "M16.3 9.100a4.200 4.200 0 0 1 0 5.800M18.900 6.500a8 8 0 0 1 0 11"),
    DESPACIO(CUERPO + "M15.600 12a1.250 1.250 0 1 0 2.500 0a1.250 1.250 0 1 0 -2.500 0zM18.700 12a1.250 1.250 0 1 0 2.500 0a1.250 1.250 0 1 0 -2.500 0zM21.800 12a1.100 1.100 0 1 0 2.200 0a1.100 1.100 0 1 0 -2.200 0z"),
    MICROFONO("M12 2.500a3.300 3.300 0 0 0 -3.300 3.300v5.700a3.300 3.300 0 0 0 6.600 0v-5.700a3.300 3.300 0 0 0 -3.300 -3.300z", "M5.800 11.300a6.200 6.200 0 0 0 12.400 0M12 17.700v3.300M9 21.200h6", 2.2f),
    REGRESAR(linea = "M19 12H5.500M11.200 5.800L5 12l6.200 6.200", grosor = 2.9f),
    SEGUIR(linea = "M5 12h13.500M12.800 5.800L19 12l-6.200 6.200", grosor = 2.9f),
    MANO("M7 4.300a1.900 1.900 0 0 1 3.800 0v5.600l6.900 1.500a3 3 0 0 1 2.300 3.300l-.6 4.200a3.600 3.600 0 0 1 -3.600 3.100h-4.700a4 4 0 0 1 -3.100 -1.500L3.600 15.200a1.700 1.700 0 0 1 2.500 -2.300l.9 .9z", "M7 4.300a1.900 1.900 0 0 1 3.800 0v5.600l6.900 1.500a3 3 0 0 1 2.300 3.300l-.6 4.200a3.600 3.600 0 0 1 -3.600 3.100h-4.700a4 4 0 0 1 -3.100 -1.500L3.600 15.200a1.700 1.700 0 0 1 2.500 -2.300l.9 .9z", 1.5f),
    CASA("M3.200 11.600L12 3.800l8.800 7.800h-2.300v7.600a1.300 1.300 0 0 1 -1.300 1.300h-3.400v-5.700h-3.600v5.700H6.800a1.300 1.300 0 0 1 -1.300 -1.300v-7.600z", "M3.200 11.600L12 3.800l8.800 7.800", 2f),
    CUADROS("M4.500 4h5.500v7H4.500zM14 4h5.500v7H14zM4.500 14h15v6h-15z", "M4.500 4h5.500v7H4.500zM14 4h5.500v7H14zM4.500 14h15v6h-15z", 1.4f),
    LISTO(linea = "M5 12.800l4.600 4.600L19.200 7.200", grosor = 3.1f),
    CALENDARIO("M6.800 4.500h10.400a3 3 0 0 1 3 3v1.600H3.800V7.500a3 3 0 0 1 3 -3z", "M6.800 5.500h10.400a2.200 2.200 0 0 1 2.200 2.200v10a2.200 2.200 0 0 1 -2.200 2.200H6.800a2.200 2.200 0 0 1 -2.200 -2.200v-10a2.200 2.200 0 0 1 2.200 -2.200zM8.200 2.900v2.600M15.800 2.900v2.600M8.700 14.300l2.300 2.300 4.300 -4.300", 2f),
    TERMINAR("M8 5.800h8a2.200 2.200 0 0 1 2.200 2.200v8a2.200 2.200 0 0 1 -2.200 2.200H8a2.200 2.200 0 0 1 -2.200 -2.200V8a2.200 2.200 0 0 1 2.200 -2.200z"),
    BORRAR(linea = "M4.800 7h14.400M9.300 7V4.900a1 1 0 0 1 1 -1h3.400a1 1 0 0 1 1 1V7M6.700 7l.8 11.300a1.900 1.900 0 0 0 1.900 1.800h5.200a1.900 1.900 0 0 0 1.900 -1.800L17.300 7M10.300 10.800v5.600M13.700 10.800v5.600", grosor = 2f),
    OTRA_VEZ(linea = "M5.200 8.900a7.700 7.700 0 1 1 -.9 5.200M4.600 4.200v5h5", grosor = 2.6f),
}

private const val CUERPO = "M2.800 10.100v3.800a1.300 1.300 0 0 0 1.300 1.300h2.700l4.300 3.900c.8 .7 2 .2 2 -.9V5.800c0 -1.100 -1.200 -1.600 -2 -.9L6.800 8.800H4.100a1.300 1.300 0 0 0 -1.300 1.300z"

/** [ondas] de 0 a 1 enciende las líneas de la bocina mientras suena. */
@Composable
fun Dibujo(icono: Icono, color: Color, tam: Dp, modifier: Modifier = Modifier, orilla: Color = color, ondas: () -> Float = { 1f }) {
    val relleno = remember(icono) { PathParser().parsePathString(icono.relleno).toPath() }
    val linea = remember(icono) { PathParser().parsePathString(icono.linea).toPath() }
    Canvas(modifier.size(tam)) {
        scale(size.width / 24f, Offset.Zero) {
            drawPath(relleno, color)
            drawPath(linea, orilla, alpha = ondas(), style = Stroke(icono.grosor, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
