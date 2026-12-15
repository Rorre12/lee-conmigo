package com.leeconmigo.app.progreso

import android.content.Context
import androidx.core.content.edit

/** Qué se guarda: hasta dónde llegó en cada lección y qué palabras practicó. Nunca nombre, voz ni lo que dijo. */
interface RepositorioProgreso {
    /** La última lección que dejó a medias, o null. */
    val enCurso: String?
    /** Último paso de una lección sin terminar, o 0 si no hay nada a medias. */
    fun paso(leccion: String): Int
    val terminadas: Set<String>
    val practicadas: List<String>
    /** De las practicadas, las que el teléfono le oyó leer. */
    val leidas: Set<String>
    fun guardarPaso(leccion: String, paso: Int)
    fun terminar(leccion: String)
    fun practicar(palabra: String)
    fun marcar(palabra: String, leida: Boolean)
    fun borrar()
    /** Subtítulos en inglés para quien no habla español, como los jueces. No es parte del avance: borrar no lo quita. */
    var subtitulos: Boolean
}

class ProgresoLocal(contexto: Context, archivo: String = "progreso") : RepositorioProgreso {
    private val datos = contexto.getSharedPreferences(archivo, Context.MODE_PRIVATE)
    private fun lista(clave: String) = datos.getString(clave, "").orEmpty().split("|").filter(String::isNotBlank)
    private fun guardar(clave: String, l: Collection<String>) = datos.edit { putString(clave, l.joinToString("|")) }

    override val enCurso get() = datos.getString(CURSO, null)
    override fun paso(leccion: String) = datos.getInt("paso_$leccion", 0)
    override val terminadas get() = lista(TERMINADAS).toSet()
    override val practicadas get() = lista(PALABRAS)
    override val leidas get() = lista(LEIDAS).toSet()
    override fun guardarPaso(leccion: String, paso: Int) = datos.edit { putInt("paso_$leccion", paso); putString(CURSO, leccion) }
    override fun terminar(leccion: String) {
        datos.edit { putInt("paso_$leccion", 0); remove(CURSO) }
        guardar(TERMINADAS, terminadas + leccion)
    }
    override fun practicar(palabra: String) { if (palabra !in practicadas) guardar(PALABRAS, practicadas + palabra) }
    override fun marcar(palabra: String, leida: Boolean) = guardar(LEIDAS, if (leida) leidas + palabra else leidas - palabra)
    override fun borrar() { val en = subtitulos; datos.edit(commit = true) { clear() }; subtitulos = en }
    override var subtitulos: Boolean
        get() = datos.getBoolean(INGLES, false)
        set(v) = datos.edit { putBoolean(INGLES, v) }

    private companion object { const val CURSO = "en_curso"; const val TERMINADAS = "terminadas"; const val PALABRAS = "palabras"; const val LEIDAS = "leidas"; const val INGLES = "subtitulos_en" }
}
