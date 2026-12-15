package com.leeconmigo.app.ui

import android.content.Context
import android.content.Intent
import android.os.Build

/** Cómo es el aviso del micrófono en este teléfono: sus botones, en orden, y cuál da el permiso. */
data class Aviso(val botones: List<String>, val bueno: Int, val enFila: Boolean)

/**
 * Cada marca y cada versión de Android escribe el aviso a su manera. Se le pregunta al teléfono qué app lo muestra
 * y se leen de ahí las palabras exactas, en el idioma del teléfono. Si no se puede, se usan las más comunes.
 * El orden sale de la versión: desde Android 10 el botón que da el permiso va arriba; antes iba a la derecha.
 */
fun avisoDelTelefono(contexto: Context, version: Int = Build.VERSION.SDK_INT): Aviso {
    val pm = contexto.packageManager
    val app = runCatching { pm.resolveActivity(Intent("android.content.pm.action.REQUEST_PERMISSIONS"), 0)?.activityInfo?.packageName }.getOrNull()
    val textos = app?.let { runCatching { pm.getResourcesForApplication(it) }.getOrNull() }
    fun lee(nombre: String, siNo: String): String {
        if (app == null || textos == null) return siNo
        for (paquete in listOf(app, "com.android.permissioncontroller", "com.android.packageinstaller")) {
            val id = runCatching { textos.getIdentifier(nombre, "string", paquete) }.getOrDefault(0)
            if (id != 0) runCatching { textos.getString(id) }.getOrNull()?.takeIf { it.isNotBlank() && it.length <= 40 }?.let { return it }
        }
        return siNo
    }
    val no = lee("grant_dialog_button_deny", if (version >= 30) "No permitir" else "Denegar")
    return when {
        version >= 30 -> Aviso(listOf(lee("grant_dialog_button_allow_foreground", "Mientras la app está en uso"), lee("grant_dialog_button_allow_one_time", "Solo esta vez"), no), 0, false)
        version == 29 -> Aviso(listOf(lee("grant_dialog_button_allow", "Permitir"), no), 0, false)
        else -> Aviso(listOf(no, lee("grant_dialog_button_allow", "Permitir")), 1, true)
    }
}
