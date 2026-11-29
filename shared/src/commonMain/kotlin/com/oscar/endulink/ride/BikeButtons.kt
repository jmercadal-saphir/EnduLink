package com.oscar.endulink.ride

import com.oscar.endulink.bike.BikeInput

/** Botón capturado en modo "aprender". */
data class LearnedButton(val keyCode: Int, val downType: Int?, val upType: Int?) {
    val supportsLongPress: Boolean get() = downType != null && upType != null && downType != upType
    val label: String get() = BikeButtonInterpreter.describeCode(keyCode)
}

/**
 * Traduce las pulsaciones que manda la moto (tecla del manillar o toque en la pantalla) en acciones.
 * No sabemos de antemano qué códigos manda cada moto, así que el usuario los "enseña" en ajustes.
 */
class BikeButtonInterpreter {

    companion object {
        /** Código usado para "toque en la pantalla del TFT" (la moto no manda tecla). */
        const val TOUCH_CODE = -1
        const val LONG_PRESS_MS = 700L
        const val LEARN_PAIR_WINDOW_MS = 1200L
        const val SINGLE_EVENT_DEBOUNCE_MS = 350L

        fun codeOf(input: BikeInput): Int = if (input.key != 0) input.key else TOUCH_CODE

        fun describeCode(code: Int): String = if (code == TOUCH_CODE) "Toque en pantalla" else "Botón $code"
    }

    private var learning = false
    private var learnFirst: Pair<BikeInput, Long>? = null
    private var learnResult: LearnedButton? = null
    private val downAt = HashMap<Int, Long>()
    private val lastSingleAt = HashMap<Int, Long>()

    val isLearning: Boolean get() = learning

    fun startLearning() {
        learning = true
        learnFirst = null
        learnResult = null
    }

    fun cancelLearning() {
        learning = false
        learnFirst = null
    }

    /**
     * Procesa una pulsación. En modo aprender la captura y devuelve null; si no, devuelve la acción a ejecutar.
     */
    fun onInput(input: BikeInput, nowMs: Long, bindings: List<BikeButtonBinding>): BikeButtonAction? {
        val code = codeOf(input)
        if (learning) {
            val first = learnFirst
            if (first == null) {
                learnFirst = input to nowMs
            } else if (codeOf(first.first) == code && first.first.type != input.type && nowMs - first.second <= LEARN_PAIR_WINDOW_MS) {
                learnResult = LearnedButton(code, first.first.type, input.type)
                learning = false
                learnFirst = null
            }
            return null
        }

        val forCode = bindings.filter { it.keyCode == code }
        if (forCode.isEmpty()) return null
        val paired = forCode.firstOrNull { it.downType != null && it.upType != null && it.downType != it.upType }

        if (paired != null) {
            return when (input.type) {
                paired.downType -> {
                    downAt[code] = nowMs
                    null
                }
                paired.upType -> {
                    val started = downAt.remove(code) ?: nowMs
                    val isLong = nowMs - started >= LONG_PRESS_MS
                    val match = forCode.firstOrNull { it.longPress == isLong }
                        ?: forCode.firstOrNull { !it.longPress }
                    match?.action
                }
                else -> null
            }
        }

        // La moto manda un solo evento por pulsación: sin pulsación larga, con antirrebote
        val last = lastSingleAt[code]
        if (last != null && nowMs - last < SINGLE_EVENT_DEBOUNCE_MS) return null
        lastSingleAt[code] = nowMs
        return forCode.firstOrNull { !it.longPress }?.action ?: forCode.first().action
    }

    /** Llamar periódicamente durante el aprendizaje: devuelve el botón cuando está listo. */
    fun pollLearned(nowMs: Long): LearnedButton? {
        learnResult?.let {
            learnResult = null
            return it
        }
        val first = learnFirst
        if (learning && first != null && nowMs - first.second > LEARN_PAIR_WINDOW_MS) {
            // Solo llegó un evento: botón sin pulsación larga
            learning = false
            learnFirst = null
            return LearnedButton(codeOf(first.first), null, null)
        }
        return null
    }
}
