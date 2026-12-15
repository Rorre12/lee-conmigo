package com.leeconmigo.app.voz

/** Una palabra reconocida. No contiene audio. */
data class PalabraOida(val texto: String, val confianza: Double, val inicio: Double, val fin: Double)

/**
 * Lo único que la app sabe del reconocimiento de voz. Detrás puede estar Vosk o la versión simulada.
 * Los avisos llegan siempre en el hilo principal.
 */
interface MotorVoz {
    /** Verdadero si no escucha de verdad: la pantalla lo avisa para no confundir una prueba. */
    val simulado: Boolean
    /** Falso mientras prepara el modelo: la primera vez tarda unos segundos. */
    val listo: Boolean get() = true
    fun escuchar(vocabulario: List<String>, ultimas: Set<String>, fin: (List<PalabraOida>) -> Unit, falla: () -> Unit)
    /** La persona tocó "Ya terminé": entrega lo que haya oído. */
    fun terminar()
    /** Suelta el micrófono sin entregar nada. */
    fun cancelar()
}
