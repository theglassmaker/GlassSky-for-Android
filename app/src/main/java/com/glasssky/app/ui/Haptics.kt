package com.glasssky.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** What a touch meant. How firm it is follows from that. */
enum class Feel(val step: Int, val strength: Float) {
    /** An hour going by under the finger. */
    TICK(2, 0.35f),
    /** One of the seven that have a name on the bar. */
    STOP(3, 0.6f),
    TAP(4, 0.5f),
    /** Something growing to fill the screen, and going back. */
    OPEN(7, 0.85f),
    SHUT(5, 0.6f)
}

/**
 * The motor. OPPO, OnePlus and realme phones have effects of their own that
 * feel far better than what they make of Android's, so those are asked for
 * first (the same as in GlassCast), by name because they aren't in the SDK.
 */
class Haptics private constructor(context: Context) {
    private val motor: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    private var own: ((Int) -> Unit)? = own(context)
    private val made = HashMap<Feel, VibrationEffect>()

    fun play(feel: Feel) {
        own?.let { strike ->
            if (runCatching { strike(feel.step) }.isSuccess) return
            own = null
        }
        val m = motor ?: return
        if (!m.hasVibrator()) return
        runCatching { m.vibrate(made.getOrPut(feel) { effect(m, feel) }) }
    }

    private fun effect(m: Vibrator, feel: Feel): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val kind = if (feel.step <= 3) VibrationEffect.Composition.PRIMITIVE_TICK else VibrationEffect.Composition.PRIMITIVE_CLICK
            if (m.areAllPrimitivesSupported(kind)) return VibrationEffect.startComposition().addPrimitive(kind, feel.strength).compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return VibrationEffect.createPredefined(if (feel.step <= 3) VibrationEffect.EFFECT_TICK else if (feel.step <= 6) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_HEAVY_CLICK)
        return VibrationEffect.createOneShot(12L + feel.step, if (m.hasAmplitudeControl()) (60 + feel.strength * 190).toInt() else VibrationEffect.DEFAULT_AMPLITUDE)
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var one: Haptics? = null
        fun of(context: Context): Haptics = one ?: synchronized(this) { one ?: Haptics(context.applicationContext).also { one = it } }

        private const val EFFECT = "com.oplus.os.WaveformEffect"

        @SuppressLint("WrongConstant", "PrivateApi")
        private fun own(context: Context): ((Int) -> Unit)? = runCatching {
            val service = context.getSystemService("linearmotor") ?: return null
            val effect = Class.forName(EFFECT)
            val maker = Class.forName("$EFFECT\$Builder")
            val new = maker.getDeclaredConstructor()
            val type = maker.getMethod("setEffectType", Int::class.javaPrimitiveType)
            val force = maker.getMethod("setEffectStrength", Int::class.javaPrimitiveType)
            val aside = runCatching { maker.getMethod("setAsynchronous", Boolean::class.javaPrimitiveType) }.getOrNull()
            val build = maker.getMethod("build")
            val strike = service.javaClass.methods.first { it.name == "vibrate" && it.parameterTypes.size == 1 && it.parameterTypes[0].isAssignableFrom(effect) }
            fun number(name: String, usual: Int) = runCatching { effect.getField(name).getInt(null) }.getOrDefault(usual)
            val kinds = listOf(number("EFFECT_WEAKEST_SHORT_VIBRATE_ONCE", 0), number("EFFECT_WEAK_SHORT_VIBRATE_ONCE", 1), number("EFFECT_MODERATE_SHORT_VIBRATE_ONCE", 2))
            val forces = listOf(number("STRENGTH_LIGHT", 0), number("STRENGTH_MEDIUM", 1), number("STRENGTH_STRONG", 2))
            // Weakest to firmest: three effects, each at three strengths.
            val steps = kinds.flatMap { k ->
                forces.map { f ->
                    val b = new.newInstance()
                    type.invoke(b, k)
                    force.invoke(b, f)
                    aside?.let { runCatching { it.invoke(b, true) } }
                    build.invoke(b)!!
                }
            }
            val play: (Int) -> Unit = { n -> strike.invoke(service, steps[n.coerceIn(0, 8)]) }
            play
        }.getOrNull()
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val context = LocalContext.current
    return remember(context) { Haptics.of(context) }
}
