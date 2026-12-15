package com.leeconmigo.app

import android.Manifest
import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.leeconmigo.app.audio.EfectosSonoros
import com.leeconmigo.app.audio.GuiaHablada
import com.leeconmigo.app.audio.Volumen
import com.leeconmigo.app.contenido.RepositorioContenido
import com.leeconmigo.app.progreso.ProgresoLocal
import com.leeconmigo.app.ui.App
import com.leeconmigo.app.ui.Letras
import com.leeconmigo.app.ui.Pantalla
import com.leeconmigo.app.ui.Sesion
import com.leeconmigo.app.voz.MotorSimulado
import com.leeconmigo.app.voz.MotorVosk

/** Arma las piezas una sola vez y las conserva si Android vuelve a crear la pantalla. */
class Armado(app: Application) : AndroidViewModel(app) {
    private val reloj = Handler(Looper.getMainLooper())
    private val contenido = RepositorioContenido(app.assets)
    private val guia = GuiaHablada(app, contenido.guia)
    private val efectos = EfectosSonoros(app)
    private val accesibilidad = app.getSystemService(AccessibilityManager::class.java)
    val letras = Letras(app.assets)
    val ingles = contenido.ingles
    val sesion = Sesion(
        lecciones = contenido.lecciones,
        textos = contenido.guia,
        guia = guia,
        motor = if (fingir) MotorSimulado() else MotorVosk(app),
        efectos = efectos,
        progreso = ProgresoLocal(app),
        hayPermiso = { app.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED },
        hablaSola = { !accesibilidad.isTouchExplorationEnabled },
        subirVolumen = { Volumen.asegurar(app) },
        despues = { ms, f -> reloj.postDelayed(f, ms) },
    )

    companion object {
        /** Solo en versiones de desarrollo: el recorrido automático no tiene quién lea en voz alta. */
        var fingir = false
    }

    override fun onCleared() {
        reloj.removeCallbacksAndMessages(null)
        sesion.motor.cancelar()
        guia.soltar()
        efectos.soltar()
    }
}

class MainActivity : ComponentActivity() {
    private val armado: Armado by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Leer y pensar toma tiempo: la pantalla no se apaga a media lección.
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) Armado.fingir = intent.getBooleanExtra("fingir", false)
        val s = armado.sesion
        setContent {
            var pidiendo by remember { mutableStateOf(false) }
            val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { pidiendo = false; s.permiso(it) }
            BackHandler(s.pantalla != Pantalla.Inicio) { s.regresar() }
            App(s, armado.letras, armado.ingles) { if (!pidiendo) { pidiendo = true; permiso.launch(Manifest.permission.RECORD_AUDIO) } }
        }
    }

    override fun onStart() {
        super.onStart()
        armado.sesion.alFrente()
    }

    // En ON_STOP y no en ON_PAUSE: el aviso del permiso pausa la pantalla, pero no la oculta.
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) armado.sesion.alFondo()
    }
}
