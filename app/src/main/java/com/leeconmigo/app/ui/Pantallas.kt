package com.leeconmigo.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as mezcla
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.leeconmigo.app.R
import com.leeconmigo.app.contenido.Pieza
import com.leeconmigo.app.evaluacion.Estado
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val Suave = CubicBezierEasing(.16f, 1f, .3f, 1f)

/** Toda la app. [pedirPermiso] abre el aviso de Android. */
@Composable
fun App(s: Sesion, letras: Letras, ingles: Map<String, String>, pedirPermiso: () -> Unit) = CompositionLocalProvider(LocalLetras provides letras) {
    val p = s.pantalla
    val suena by s.guia.sonando
    val tacto = LocalHapticFeedback.current
    LaunchedEffect(s.lectura, s.pegada) {
        if (s.lectura == Lectura.ESCUCHANDO || s.lectura == Lectura.RESULTADO || s.pegada) tacto.performHapticFeedback(HapticFeedbackType.ContextClick)
    }
    LaunchedEffect(Unit) { delay(700); s.bienvenida() }
    // Cualquier cambio reinicia la cuenta. Si en diez segundos no pasa nada, la guía repite qué hacer.
    LaunchedEffect(p, suena, s.lectura, s.pegada, s.resuelta, s.mostrada, s.sinHablar, s.tocadas) { if (suena == null) { delay(10_000); s.recordar() } }
    var antes by remember { mutableStateOf(p) }
    Escena(p, s.leccion.id) { m ->
        Box(Modifier.fillMaxSize().sinToques { s.cambiando }) {
            // Lo impreso aparece sobre el papel. Los botones no se mueven ni parpadean: siempre están en el mismo lugar.
            key(p) {
                val tinta = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    // Si cambia el objeto (de la mesa a la caja, o a la libreta), la tinta espera a que llegue el papel.
                    val espera = if (objeto(antes) == objeto(p)) 0 else LUZ / 2
                    antes = p
                    tinta.animateTo(1f, tween(320, espera))
                }
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = tinta.value }.semantics { paneTitle = titulo(p) }) {
                    when (p) {
                        Pantalla.Inicio -> Inicio()
                        Pantalla.Elegir -> Elegir(s, m)
                        is Pantalla.Paso -> Paso(s, p.n, m, suena)
                        is Pantalla.Repaso -> LeerPalabra(s, suena)
                        Pantalla.Permiso -> Permiso(s, pedirPermiso)
                        Pantalla.Avances -> Avances(s)
                        Pantalla.Borrar -> Borrar()
                    }
                }
            }
            Abajo(s, p, m)
        }
        // Con TalkBack, primero se recorre la parte de arriba.
        Box(Modifier.fillMaxSize().semantics { isTraversalGroup = true; traversalIndex = -1f }) {
            // Para los jueces: lo que dice la voz, en inglés. Va arriba para no tapar lo que se lee.
            if (s.subtitulos) suena?.let(ingles::get)?.let { linea ->
                Box(Modifier.en(16.dp, 92.dp, 358.dp, 58.dp).background(Tono.Marino.copy(alpha = .9f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }, Alignment.Center) {
                    Letrero(linea, interfaz(15f, Tono.Papel, FontWeight.Bold).copy(lineHeight = 1.2.em), renglones = 3)
                }
            }
            if (p == Pantalla.Inicio) Box(Modifier.en(20.dp, 28.dp, 184.dp, 48.dp).tocable(CircleShape, 6.dp, accion = "turn English captions on or off", alTocar = s::cambiarSubtitulos)
                .background(if (s.subtitulos) Tono.Marino else Tono.Papel.copy(alpha = .8f)).clearAndSetSemantics { contentDescription = "English captions"; stateDescription = if (s.subtitulos) "on" else "off"; role = Role.Switch; onClick { s.cambiarSubtitulos(); true } }, Alignment.Center) {
                Letrero(if (s.subtitulos) "English captions: on" else "English captions", interfaz(15f, if (s.subtitulos) Tono.Papel else Tono.Marino), Modifier.padding(horizontal = 10.dp))
            }
            Cabecera((p as? Pantalla.Paso)?.n, suena != null, if (p == Pantalla.Inicio) null else ({ s.regresar(); Unit }), if (p is Pantalla.Paso || p is Pantalla.Repaso) s::verTodo else null, s.llama, s::bocina)
        }
    }
}

/** Mientras [bloquea], ningún toque llega a los botones. No afecta a TalkBack, que activa los controles por otra vía. */
private fun Modifier.sinToques(bloquea: () -> Boolean) = pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).let { e -> if (bloquea()) e.changes.forEach { it.consume() } } }
}

/** Los controles de abajo de todas las pantallas. */
@Composable
private fun Abajo(s: Sesion, p: Pantalla, m: Marco) {
    val azul = s.llama == Llama.PRINCIPAL
    val blanco = s.llama == Llama.SECUNDARIO
    val seguir: @Composable (Boolean) -> Unit = { Principal("Seguir", m.botonY, lleno = it, llama = azul, alTocar = s::seguir) }
    val n = (p as? Pantalla.Paso)?.n ?: 0
    when {
        p == Pantalla.Inicio -> {
            // Un solo botón: no hay que decidir nada para empezar.
            Principal(if (s.hayAvance) "Seguir" else "Comenzar", m.botonY, llama = azul, alTocar = s::comenzar)
        }
        p == Pantalla.Elegir -> Unit
        p == Pantalla.Permiso -> {
            Box(Modifier.en(75.dp, m.mesaY - 22.dp, 240.dp, 44.dp).background(Tono.Papel.copy(alpha = .86f), RoundedCornerShape(6.dp)).padding(horizontal = 12.dp), Alignment.Center) { Letrero("Su voz no se guarda", interfaz(21f)) }
            // No hay "Continuar": se avanza tocando el botón que enseña la mano.
            Secundario("Seguir sin hablar", Icono.SEGUIR, m.botonY, 84.dp, alTocar = s::seguirSinHablar)
        }
        p == Pantalla.Avances -> {
            if (s.practicadas.isNotEmpty()) Secundario("Borrar mis avances", Icono.BORRAR, m.botonY - 88.dp, alTocar = s::preguntarBorrar)
            if (s.practicadas.isEmpty()) Principal("Comenzar", m.botonY, llama = azul, alTocar = s::comenzar)
            else Principal("Repasar", m.botonY, Icono.MICROFONO, llama = azul, alTocar = s::repasar)
        }
        p == Pantalla.Borrar -> {
            // Los dos botones son iguales a propósito: la app no empuja hacia ninguno.
            Secundario("Conservar", Icono.LISTO, m.botonY - 100.dp, 84.dp) { s.regresar() }
            Secundario("Borrar", Icono.BORRAR, m.botonY, 84.dp, alTocar = s::borrar)
        }
        s.lectura == Lectura.ESCUCHANDO || s.lectura == Lectura.PROCESANDO -> Microfono(s, m)
        s.lectura == Lectura.RESULTADO -> {
            Secundario("Leer otra vez", Icono.MICROFONO, m.mesaY - 36.dp, llama = blanco, alTocar = s::microfono)
            seguir(true)
        }
        s.palabraSola != null -> {
            // Leer es la acción de este paso: lleva el botón grande, en el mismo lugar que en el paso 9.
            Secundario("Seguir sin hablar", Icono.SEGUIR, m.mesaY - 36.dp, llama = blanco, alTocar = s::seguir)
            Principal("Leer en voz alta", m.botonY, Icono.MICROFONO, llama = azul, alTocar = s::microfono)
        }
        n == 9 && !s.sinHablar -> {
            Secundario("Ahora no puedo hablar", Icono.SEGUIR, m.mesaY - 36.dp, llama = blanco, alTocar = s::noPuedoHablar)
            Principal("Leer", m.botonY, Icono.MICROFONO, llama = azul, alTocar = s::microfono)
        }
        n == 10 -> {
            Secundario("Otra vez", Icono.OTRA_VEZ, m.botonY - 88.dp, alTocar = s::otraVez)
            Principal("Terminar", m.botonY, Icono.LISTO, llama = azul, alTocar = s::seguir)
        }
        else -> seguir(if (n == 6) s.pegada else if (n == 8 || n == 9) s.resuelta else true)
    }
}

private fun objeto(p: Pantalla) = when (p) {
    Pantalla.Inicio, Pantalla.Elegir, Pantalla.Paso(1) -> p.toString()
    Pantalla.Avances, Pantalla.Borrar -> "libreta"
    else -> "caja"
}

/** Lo que TalkBack dice al cambiar de pantalla. */
private fun titulo(p: Pantalla) = when (p) {
    Pantalla.Inicio -> "Inicio"
    is Pantalla.Paso -> "Paso ${p.n} de 10"
    Pantalla.Elegir -> "Elegir qué practicar"
    is Pantalla.Repaso -> "Repaso"
    Pantalla.Permiso -> "Permiso del micrófono"
    Pantalla.Avances -> "Mis avances"
    Pantalla.Borrar -> "Borrar su avance"
}

// ---------------- Pantallas sin lección ----------------

@Composable
private fun Inicio() {
    Letrero(
        "Lee\nconmigo", interfaz(78f, peso = FontWeight.ExtraBold).copy(lineHeight = .98.em, letterSpacing = (-.02).em),
        Modifier.offset(24.dp, 104.dp).size(340.dp, 166.dp).semantics { heading() }, renglones = 2,
    )
}

/** Cada lección y la libreta son un dibujo grande. Se toca el que se quiera, en cualquier orden. */
@Composable
private fun Elegir(s: Sesion, m: Marco) {
    val alto = (m.alto - 100.dp - 20.dp - 28.dp) / 3
    val dibujos = listOf(R.drawable.tarjeta_medicina, R.drawable.tarjeta_ruta)
    for (i in 0..s.lecciones.size) {
        val l = s.lecciones.getOrNull(i)
        val nombre = l?.titulo ?: "Mi libreta"
        val hecha = l != null && l.id in s.terminadas
        val late = s.tarjeta == i
        Column(
            Modifier.en(20.dp, 100.dp + (alto + 14.dp) * i, 350.dp, alto).late(late, .035f).tocable(RoundedCornerShape(26.dp), 10.dp) { s.tocarDibujo(i) }
                .background(Tono.Papel).border(if (late) 6.dp else 0.dp, if (late) Tono.Ambar else Color.Transparent, RoundedCornerShape(26.dp))
                .clearAndSetSemantics { contentDescription = nombre + if (hecha) ", ya la terminó" else ""; role = Role.Button; onClick { s.tocarDibujo(i); true } },
        ) {
            Image(painterResource(if (l == null) R.drawable.tarjeta_libreta else dibujos[i]), null, Modifier.weight(1f).fillMaxWidth(), contentScale = ContentScale.Crop)
            Row(Modifier.fillMaxWidth().height(60.dp).padding(start = 22.dp, end = 76.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Letrero(nombre, interfaz(30f), Modifier.weight(1f))
                if (hecha) Dibujo(Icono.LISTO, Tono.Bien, 40.dp)
            }
        }
        // Su bocina, encima del dibujo: oír de qué trata sin entrar.
        val y = 100.dp + (alto + 14.dp) * i + alto - 64.dp
        Box(Modifier.en(300.dp, y, 64.dp, 60.dp).tocable(RoundedCornerShape(18.dp), accion = "oír el nombre") { s.nombreDe(i) }
            .background(if (s.suenaNombre(i)) Tono.Marcador else Tono.PapelHondo.copy(alpha = .45f)).clearAndSetSemantics { contentDescription = "Oír: $nombre"; role = Role.Button; onClick { s.nombreDe(i); true } }, Alignment.Center) {
            Dibujo(Icono.BOCINA, Tono.Marino, 32.dp)
        }
    }
}

/** Una palabra sola para leer en voz alta: la nueva de la lección o la del repaso. */
@Composable
private fun LeerPalabra(s: Sesion, suena: String?) {
    val p = s.palabraSola ?: return
    Etiqueta { PalabraSola(p, s, suena); if (s.enTurno) EspacioAviso() else Oir(s, suena, p.audio) }
}

private val AvisoFondo = Color(0xFFFFFFFF)
private val AvisoBoton = Color(0xFFE4E8F2)

/** Práctica del permiso: una copia dibujada del aviso de Android, con una mano que enseña cuál botón tocar. */
@Composable
private fun Permiso(s: Sesion, pedir: () -> Unit) {
    val contexto = LocalContext.current
    val aviso = remember { avisoDelTelefono(contexto) }
    val t by rememberInfiniteTransition(label = "mano").animateFloat(0f, 1f, infiniteRepeatable(tween(1900, easing = LinearEasing)), label = "toque")
    Letrero("Practique aquí", interfaz(22f, peso = FontWeight.ExtraBold), Modifier.en(42.dp, 151.dp, 306.dp, 30.dp).semantics { heading() })
    Column(
        Modifier.en(42.dp, 188.dp, 306.dp, 290.dp).shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = Tono.Sombra, spotColor = Tono.Sombra)
            .background(AvisoFondo, RoundedCornerShape(24.dp)).padding(14.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
    ) {
        Dibujo(Icono.MICROFONO, Tono.Marino, if (aviso.botones.size > 2) 30.dp else 48.dp)
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            Letrero("¿Permitir que Lee conmigo\ngrabe audio?", interfaz(19f, Tono.Tinta).copy(textAlign = TextAlign.Center), renglones = 2)
        }
        if (aviso.enFila) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            aviso.botones.forEachIndexed { i, b -> BotonAviso(b, i == aviso.bueno, s, pedir, Modifier.weight(1f)) }
        } else aviso.botones.forEachIndexed { i, b -> BotonAviso(b, i == aviso.bueno, s, pedir, Modifier.fillMaxWidth()) }
    }
    if (!s.ensayado) {
        // La punta del dedo baja al botón, lo toca y deja una onda. No estorba al toque de verdad.
        // Los botones miden 50 con 8 de separación y el último termina en y = 464.
        val punta = if (aviso.enFila) Offset(322f, 446f) else Offset(322f, 464f - 58f * (aviso.botones.size - 1 - aviso.bueno) - 22f)
        val baja = (if (t < .35f) 1 - t / .35f else if (t > .75f) (t - .75f) / .25f else 0f)
        val onda = ((t - .35f) / .4f).coerceIn(0f, 1f)
        if (onda > 0f && onda < 1f) Box(Modifier.offset((punta.x - 34).dp, (punta.y - 34).dp).size(68.dp).graphicsLayer { scaleX = .3f + onda; scaleY = .3f + onda; alpha = 1 - onda }.background(Tono.Ambar, CircleShape))
        Dibujo(Icono.MANO, Tono.Ambar, 88.dp, Modifier.offset((punta.x - 32).dp, (punta.y - 9 + 22 * baja).dp).clearAndSetSemantics {}, orilla = Tono.Marino)
    }
}

@Composable
private fun BotonAviso(texto: String, correcto: Boolean, s: Sesion, pedir: () -> Unit, modifier: Modifier) {
    val bien = correcto && s.ensayado
    Row(
        modifier.height(50.dp).tocable(CircleShape, accion = if (correcto) "practicar" else "oír la explicación") { s.ensayar(correcto, pedir) }
            .background(if (bien) Tono.BienFondo else AvisoBoton).border(if (correcto) 3.dp else 0.dp, if (bien) Tono.Bien else if (correcto) Tono.Ambar else Color.Transparent, CircleShape).padding(horizontal = 14.dp),
        Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        Letrero(texto, interfaz(18f, Tono.Tinta), Modifier.weight(1f, fill = false))
        if (bien) Dibujo(Icono.LISTO, Tono.Bien, 28.dp)
    }
}

/** Una hoja de libreta: el texto se apoya en las rayas que ya vienen en el render. */
@Composable
private fun Avances(s: Sesion) {
    val hay = s.practicadas
    Letrero(
        if (hay.isEmpty()) "Aquí aparecerá\nsu práctica" else "Ya practicó", interfaz(if (hay.isEmpty()) 36f else 40f, peso = FontWeight.ExtraBold),
        Modifier.en(54.dp, 146.dp, 282.dp, 84.dp).semantics { heading() }, renglones = 2,
    )
    // Primero las que faltan por leer: son las que se van a repasar.
    hay.reversed().sortedBy { it in s.leidas }.take(4).forEachIndexed { i, palabra ->
        val k = "palabra_$palabra"
        Row(
            Modifier.en(46.dp, (238 + 74 * i).dp, 298.dp, 70.dp).tocable(RoundedCornerShape(10.dp), accion = "oír") { s.oir(k) }
                .marcador(if (s.guia.sonando.value == k) Tono.Marcador else null).padding(horizontal = 10.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically,
        ) {
            Letrero(palabra, lectura(52f), Modifier.weight(1f))
            if (palabra in s.leidas) Dibujo(Icono.LISTO, Tono.Bien, 38.dp, Modifier.padding(end = 4.dp))
            Dibujo(Icono.BOCINA, Tono.Marino, 32.dp)
        }
    }
}

@Composable
private fun Borrar() {
    Letrero(
        "¿Borrar\nsu avance?", interfaz(42f, peso = FontWeight.ExtraBold).copy(lineHeight = 1.05.em),
        Modifier.en(54.dp, 138.dp, 282.dp, 94.dp).semantics { heading() }, renglones = 2,
    )
    listOf("No se puede", "recuperar.").forEachIndexed { i, t -> Letrero(t, interfaz(30f), Modifier.en(54.dp, (262 + 74 * i).dp, 282.dp, 44.dp)) }
}

// ---------------- Lección ----------------

@Composable
private fun Paso(s: Sesion, n: Int, m: Marco, suena: String?) {
    val l = s.leccion
    when (n) {
        1 -> Letrero(l.titulo, lectura(62f, Tono.Marino), Modifier.offset(24.dp, 118.dp).size(342.dp, 96.dp).semantics { heading() })
        2 -> Etiqueta { Frase(s); Oir(s, suena, s.clave("frase_normal"), s.clave("frase_lenta")) }
        3 -> Etiqueta { Fila(s, l.mayuscula, suena); CorteHorizontal(); Fila(s, l.minuscula, suena) }
        4 -> Etiqueta { Partes(s, l.partes, suena); CorteHorizontal(); Juntas(s, l.minuscula, suena) }
        5 -> Etiqueta { Partes(s, listOf(l.partes[l.cambia], l.parteNueva), suena, compara = l.partes[l.cambia].texto.dropLast(1) == l.parteNueva.texto.dropLast(1)) }
        6 -> Armar(s, m, suena)
        7 -> LeerPalabra(s, suena)
        8 -> Opciones(s)
        9 -> if (s.sinHablar) Opciones(s) else Etiqueta { Frase(s, activa = !s.enTurno); if (s.enTurno) EspacioAviso() else Oir(s, suena, s.clave("frase_normal"), s.clave("frase_lenta")) }
        else -> Cierre(s, suena)
    }
}

/** El papel de la etiqueta: cae justo sobre la cara de la caja del render. */
@Composable
private fun Etiqueta(contenido: @Composable ColumnScope.() -> Unit) = Column(Modifier.en(30.dp, 147.dp, 330.dp, 343.dp), content = contenido)

@Composable
private fun ColumnScope.Oir(s: Sesion, suena: String?, normal: String, lenta: String? = null) {
    CorteHorizontal()
    Row(Modifier.fillMaxWidth().height(92.dp)) {
        BotonEtiqueta("Escuchar", Icono.BOCINA, suena == normal, s.llama == Llama.OIR) { s.oir(normal) }
        if (lenta != null) { CorteVertical(); BotonEtiqueta("Despacio", Icono.DESPACIO, suena == lenta) { s.oir(lenta) } }
    }
}

/** Mientras se lee, los botones de oír dejan su lugar al aviso "Lea ahora"; la palabra no cambia de sitio. */
@Composable
private fun EspacioAviso() { CorteHorizontal(); Box(Modifier.fillMaxWidth().height(92.dp)) }

/** Qué palabra de la frase va diciendo la guía, o -1. */
@Composable
private fun palabraSonando(s: Sesion): Int {
    val clave = s.guia.sonando.value ?: return -1
    val frase = s.leccion.frase
    val sola = frase.indexOfFirst { it.audio == clave }
    if (sola >= 0) return sola
    val desde = s.texto(clave).indexOf(s.leccion.texto.dropLast(1), ignoreCase = true)
    val letra = s.guia.letra.value - desde
    if (desde < 0 || letra !in s.leccion.texto.indices) return -1
    var fin = 0
    return frase.indexOfFirst { fin += it.texto.length + 1; letra < fin }
}

/** La frase en palabras que se pueden tocar. Las marcas aparecen después de leer; nunca hay tache. */
@Composable
private fun ColumnScope.Frase(s: Sesion, activa: Boolean = true) {
    val r = s.resultado
    val sonando = palabraSonando(s)
    val medidor = rememberTextMeasurer()
    val base = lectura(if (r == null) 66f else 56f)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 6.dp), Alignment.CenterStart) {
        val d = LocalDensity.current
        val estilo = remember(constraints, r, d, base) {
            // La palabra más larga tiene que caber entera: medicina no se parte ni se corta.
            val marca = if (r == null) 0f else with(d) { 41.dp.toPx() }
            val ancho = constraints.maxWidth - with(d) { 18.dp.toPx() } - marca
            generateSequence(base.fontSize.value) { it - 1 }.map { base.copy(fontSize = it.sp, lineHeight = 1.25.em) }.first { e ->
                val t = s.leccion.frase.map { medidor.measure(it.texto, e, softWrap = false).size }
                t.maxOf { it.width } <= ancho && t.maxOf { it.height } * 2.15f <= constraints.maxHeight
            }
        }
        FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp), Arrangement.spacedBy(8.dp)) {
            s.leccion.frase.forEachIndexed { i, pieza ->
                val oida = r?.oidas?.get(i) == true
                val practicar = r?.estado == Estado.PARA_PRACTICAR && pieza.clave == s.leccion.evaluable
                val color = if (i == sonando) Tono.Marcador else if (oida) Tono.BienFondo else if (practicar) Tono.PracticarFondo else null
                val toque = if (activa) Modifier.tocable(RoundedCornerShape(10.dp), accion = "oír") { s.oir(pieza.audio) } else Modifier
                Row(
                    toque.marcador(color).padding(horizontal = 9.dp).semantics(mergeDescendants = true) {
                        if (oida) stateDescription = "leída" else if (practicar) stateDescription = "para practicar"
                    },
                    Arrangement.spacedBy(7.dp), Alignment.CenterVertically,
                ) {
                    BasicText(pieza.texto, style = estilo, softWrap = false)
                    if (oida) Dibujo(Icono.LISTO, Tono.Bien, 34.dp) else if (practicar) Dibujo(Icono.BOCINA, Tono.Practicar, 34.dp)
                }
            }
        }
    }
}

/** Una palabra en su renglón. La raya bajo la primera letra compara la grande con la chica sin depender solo del color. */
@Composable
private fun ColumnScope.Fila(s: Sesion, p: Pieza, suena: String?) = Row(
    Modifier.weight(1f).fillMaxWidth().tocable(RectangleShape, accion = "oír") { s.oir(p.audio) }
        .background(if (suena == p.audio) Tono.Marcador.copy(alpha = .45f) else Color.Transparent).padding(horizontal = 22.dp),
    Arrangement.SpaceBetween, Alignment.CenterVertically,
) {
    var letra by remember { mutableStateOf(Rect.Zero) }
    var base by remember { mutableFloatStateOf(0f) }
    Box(Modifier.weight(1f)) {
        Letrero(p.texto, lectura(92f), Modifier.drawBehind {
            drawRoundRect(Tono.AmbarHondo, Offset(letra.left + 3.dp.toPx(), base + 9.dp.toPx()), Size(letra.width - 6.dp.toPx(), 7.dp.toPx()), CornerRadius(4.dp.toPx()))
        }) { letra = it.getBoundingBox(0); base = it.firstBaseline }
    }
    Dibujo(Icono.BOCINA, Tono.Marino, 36.dp)
}

@Composable
private fun ColumnScope.Partes(s: Sesion, partes: List<Pieza>, suena: String?, compara: Boolean = false) = Row(Modifier.weight(1f).fillMaxWidth()) {
    partes.forEachIndexed { i, p ->
        if (i > 0) CorteVertical()
        Celda(p.texto, suena == p.audio, compara, llama = s.llama == Llama.PARTES) { s.oir(p.audio) }
    }
}

@Composable
private fun RowScope.Celda(texto: String, suena: Boolean, marcaFinal: Boolean = false, fondo: Color = Color.Transparent, llama: Boolean = false, alTocar: () -> Unit) = Box(
    Modifier.weight(1f).fillMaxHeight().tocable(RectangleShape, accion = "oír", alTocar = alTocar).background(if (suena && fondo == Color.Transparent) Tono.Marcador else fondo),
    Alignment.Center,
) {
    // Al comparar dos partes, solo la letra que cambia lleva marcador. Se mide: cada tipo de letra tiene su ancho.
    var letra by remember { mutableStateOf(Rect.Zero) }
    Letrero(texto, lectura(102f), Modifier.late(llama, .10f).padding(horizontal = 8.dp).drawBehind {
        if (marcaFinal && !suena) drawRoundRect(Tono.Marcador, Offset(letra.left - 2.dp.toPx(), letra.top + letra.height * .22f), Size(letra.width + 4.dp.toPx(), letra.height * .66f), CornerRadius(10.dp.toPx()))
    }) { letra = it.getBoundingBox(texto.lastIndex) }
}

@Composable
private fun Juntas(s: Sesion, p: Pieza, suena: String?) = Row(
    Modifier.fillMaxWidth().height(108.dp).tocable(RectangleShape, accion = "oír") { s.oir(p.audio) }
        .background(if (suena == p.audio) Tono.Marcador else Color.Transparent).padding(horizontal = 20.dp),
    Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
) {
    Dibujo(Icono.BOCINA, Tono.Marino, 34.dp)
    Letrero(p.texto, lectura(66f), Modifier.weight(1f, fill = false))
}

@Composable
private fun ColumnScope.PalabraSola(p: Pieza, s: Sesion, suena: String?) {
    val leida = s.lectura == Lectura.RESULTADO && s.resuelta
    Box(Modifier.weight(1f).fillMaxWidth().background(if (leida) Tono.BienFondo else Color.Transparent), Alignment.Center) {
        Letrero(p.texto, lectura(128f), Modifier.padding(horizontal = 10.dp).marcador(if (suena == p.audio) Tono.Marcador else null))
        if (leida) Dibujo(Icono.LISTO, Tono.Bien, 46.dp, Modifier.align(Alignment.TopEnd).offset((-10).dp, 8.dp))
    }
}

// ---------------- Paso 6: la calcomanía ----------------

/** Hoja con la esquina levantada. [dobla] va de 1 (sobre la mesa) a 0 (pegada y lisa). */
private data class Hoja(val dobla: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(hoja(size, with(density) { 12.dp.toPx() * dobla }, dobla))
}

private fun hoja(t: Size, r: Float, dobla: Float) = Path().apply {
    val c = 44f / 152f * minOf(t.height, t.width) * dobla
    moveTo(r, 0f); lineTo(t.width - r, 0f); quadraticTo(t.width, 0f, t.width, r)
    lineTo(t.width, t.height - c); lineTo(t.width - c, t.height); lineTo(r, t.height); quadraticTo(0f, t.height, 0f, t.height - r)
    lineTo(0f, r); quadraticTo(0f, 0f, r, 0f); close()
}

@Composable
private fun Calcomania(texto: String, fondo: Color, hondo: Color, modifier: Modifier, dobla: Float = 1f) = Box(
    modifier.drawBehind {
        drawPath(hoja(size, 12.dp.toPx() * dobla, dobla), Brush.linearGradient(listOf(fondo, mezcla(fondo, hondo, .3f * dobla))))
        val c = 44f / 152f * size.minDimension * dobla
        drawPath(Path().apply {
            moveTo(size.width, size.height - c); quadraticTo(size.width - c * .4f, size.height - c * .84f, size.width - c * .86f, size.height - c)
            quadraticTo(size.width - c * .72f, size.height - c * .4f, size.width - c, size.height); close()
        }, hondo)
    },
    Alignment.Center,
) { Letrero(texto, lectura(96f), Modifier.offset(y = (-6).dp)) }

@Composable
private fun Armar(s: Sesion, m: Marco, suena: String?) {
    val cual = s.leccion.cambia
    val vieja = s.leccion.partes[cual]
    val nueva = s.leccion.parteNueva
    // 0: sobre la mesa. 1: pegada en la etiqueta.
    val vuelo by animateFloatAsState(if (s.pegada) 1f else 0f, tween(460, easing = Suave), label = "calcomania")
    Etiqueta {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            s.leccion.partes.forEachIndexed { i, p ->
                if (i > 0) CorteVertical()
                if (i == cual && vuelo > .98f) Celda(nueva.texto, false, fondo = Tono.Ambar) { s.oir(nueva.audio) }
                else Celda(p.texto, suena == p.audio) { s.tocarParte(i) }
            }
        }
    }
    val destino = if (cual == 0) 30.dp else 196.dp
    val y = m.mesaY - 76.dp
    if (s.pegada) Calcomania(
        vieja.texto, Tono.Papel, Tono.PapelHondo,
        Modifier.en(104.dp, y, 182.dp, 152.dp).alpha(vuelo).rotate(-4f).tocable(Hoja(1f), 10.dp, "regresar a la palabra de antes", alTocar = s::pegar),
    )
    if (vuelo <= .98f) Calcomania(
        nueva.texto, Tono.Ambar, Tono.AmbarHondo,
        Modifier.en(lerp(104.dp, destino, vuelo), lerp(y, 147.dp, vuelo), lerp(182.dp, 164.dp, vuelo), lerp(152.dp, 343.dp, vuelo)).rotate(-4f * (1 - vuelo)).late(s.llama == Llama.PAPELITO, .12f)
            .tocable(Hoja(1 - vuelo), 12.dp * (1 - vuelo), "pegar en la etiqueta", alTocar = s::pegar),
        dobla = 1 - vuelo,
    )
}

// ---------------- Paso 8 y paso 9 sin hablar ----------------

@Composable
private fun Opciones(s: Sesion) = Etiqueta {
    s.opciones.forEachIndexed { i, o ->
        if (i > 0) CorteHorizontal()
        val tocada = o in s.tocadas
        val bien = tocada && o == s.eleccion.correcta
        Row(
            Modifier.weight(1f).fillMaxWidth().tocable(RectangleShape) { s.elegir(o) }
                .background(if (bien) Tono.BienFondo else if (tocada) Tono.PracticarFondo else Color.Transparent).padding(horizontal = 22.dp)
                .semantics { if (bien) stateDescription = "es esta" else if (tocada) stateDescription = "es otra palabra" },
            Arrangement.SpaceBetween, Alignment.CenterVertically,
        ) {
            Letrero(o, lectura(70f), Modifier.weight(1f).late(s.llama == Llama.CORRECTA && o == s.eleccion.correcta, .10f))
            if (bien) Dibujo(Icono.LISTO, Tono.Bien, 46.dp) else if (tocada) Dibujo(Icono.BOCINA, Tono.Practicar, 40.dp)
        }
    }
}

// ---------------- Pasos 7 y 9: leer en voz alta ----------------

/** Barra que dice que el teléfono escucha. Mientras procesa, la misma barra se queda en calma. */
@Composable
private fun Microfono(s: Sesion, m: Marco) {
    // Las ondas se mueven hasta que el micrófono de verdad está abierto.
    val escucha = s.lectura == Lectura.ESCUCHANDO && s.abierto
    val t by rememberInfiniteTransition(label = "voz").animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "t")
    val fuerza by animateFloatAsState(if (escucha) 1f else .12f, tween(260), label = "fuerza")
    Row(
        Modifier.en(20.dp, m.mesaY - 64.dp, 350.dp, 128.dp).shadow(12.dp, CircleShape, ambientColor = Tono.Sombra, spotColor = Tono.Sombra).background(Tono.Ambar, CircleShape)
            .clearAndSetSemantics { liveRegion = LiveRegionMode.Polite; contentDescription = if (escucha) "El teléfono está escuchando" else "Un momento" },
        Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        Dibujo(Icono.MICROFONO, Tono.Tinta, 64.dp)
        Canvas(Modifier.size(179.dp, 84.dp)) {
            val paso = 17.dp.toPx()
            val ancho = 9.dp.toPx()
            for (i in 0..10) {
                val onda = abs(sin(2 * PI * (t * 2 + i * .13)) * .55 + sin(2 * PI * (t * 3 - i * .21)) * .45).toFloat()
                val h = 14.dp.toPx() + 64.dp.toPx() * onda * fuerza
                drawRoundRect(Tono.Tinta, Offset(i * paso, (size.height - h) / 2), Size(ancho, h), CornerRadius(ancho / 2))
            }
        }
    }
    if (s.motor.simulado) Box(Modifier.en(95.dp, m.mesaY - 77.dp, 200.dp, 26.dp).background(Tono.Papel, CircleShape).padding(horizontal = 10.dp), Alignment.Center) {
        Letrero("Prueba: voz simulada", interfaz(14f))
    }
    Secundario("Terminar", Icono.TERMINAR, m.botonY, 84.dp, alTocar = s::yaTermine)
    // El aviso va en la etiqueta, debajo de lo que se lee: ahí está mirando la persona.
    Box(Modifier.en(30.dp, 398.dp, 330.dp, 92.dp).clearAndSetSemantics {}, Alignment.Center) {
        Letrero(if (escucha) "Lea ahora" else "Un momento", interfaz(30f, if (escucha) Tono.Marino else Tono.AmbarHondo, FontWeight.ExtraBold))
    }
}

// ---------------- Paso 10 ----------------

@Composable
private fun Cierre(s: Sesion, suena: String?) = Etiqueta {
    val nueva = s.leccion.palabraNueva
    Column(
        Modifier.weight(1f).fillMaxWidth().tocable(RectangleShape, accion = "oír") { s.oir(s.clave("frase_normal")) }
            .background(if (suena == s.clave("frase_normal")) Tono.Marcador else Color.Transparent).padding(horizontal = 18.dp),
        Arrangement.Center,
    ) {
        Letrero("Hoy practicó", interfaz(20f))
        Letrero(s.leccion.texto, lectura(35f))
    }
    CorteHorizontal()
    Column(Modifier.fillMaxWidth().height(196.dp).tocable(RectangleShape, accion = "oír") { s.oir(nueva.audio) }.padding(horizontal = 18.dp), Arrangement.Center) {
        Letrero("Palabra nueva", interfaz(20f))
        Letrero(nueva.texto, lectura(100f), Modifier.offset((-9).dp).marcador(Tono.Marcador).padding(horizontal = 9.dp))
    }
}
