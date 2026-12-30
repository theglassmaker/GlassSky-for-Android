package com.glasssky.app.ui

import android.graphics.Rect as Box
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.view.Choreographer
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.glasssky.app.data.AppIcons
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * How the app opens. Its icon always shows what it's like outside, and so does
 * the window, so the one just becomes the other: the square that was tapped
 * gets bigger until it's the window, and what was drawn in it is really there
 * by then. That fits every icon, whatever the weather made of it.
 *
 * Since Android 12 the phone puts the icon up by itself while an app starts,
 * and it's taken over from there. Before that it comes up in the middle. If a
 * phone does it in a way of its own, the window is simply there.
 */
@Stable
class Entrance(private val on: ComponentActivity) {
    /** Where the icon was, and what was around it. */
    private var from by mutableStateOf<Rect?>(null)
    private var around by mutableStateOf(Color.Transparent)
    /** The phone has no way of its own to show the icon. */
    private val old = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
    private val way = Animatable(if (old) 0f else 1f, 0.0005f)
    private var icon: Drawable? = null
    private val path = Path()

    /** Whether it's still on its way. */
    val open: Boolean get() = way.value >= 1f

    /** Has to be called while the activity is made. [ready] is whether there's anything to see yet: the icon stays up until then, but not for long. */
    fun wait(ready: () -> Boolean) {
        val since = SystemClock.uptimeMillis()
        val view = on.window.decorView
        view.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!ready() && SystemClock.uptimeMillis() - since < 900) return false
                view.viewTreeObserver.removeOnPreDrawListener(this)
                if (old) (112 * view.resources.displayMetrics.density).let { side -> begin(Rect(Offset((view.width - side) / 2, (view.height - side) / 2), Size(side, side)), null) }
                return true
            }
        })
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        on.splashScreen.setOnExitAnimationListener { v ->
            val i = v.iconView
            val w = i?.width ?: 0
            if (i == null || w <= 0) {
                v.remove()
                return@setOnExitAnimationListener
            }
            val at = IntArray(2).also { i.getLocationInWindow(it) }
            // Some phones leave a lot of room around it.
            val side = if (w > 200 * view.resources.displayMetrics.density) w * 2f / 3 else w.toFloat()
            val c = Offset(at[0] + w / 2f, at[1] + i.height / 2f)
            begin(Rect(c - Offset(side / 2, side / 2), Size(side, side)), (v.background as? ColorDrawable)?.color?.let { Color(it) }) {
                // It's under there by now, looking just the same.
                v.setBackgroundColor(android.graphics.Color.TRANSPARENT)
                i.animate().alpha(0f).setDuration(120).withEndAction { v.remove() }.start()
            }
        }
    }

    /** From this square on. [then] is called once that has been drawn. */
    fun begin(at: Rect, color: Color?, then: () -> Unit = {}) {
        icon = runCatching { AppIcons.current(on).let { (i, flat) -> on.packageManager.getActivityIcon(i.component(on, flat)) } }.getOrNull()
        around = color ?: Color(0xFF5FA8FF)
        from = at
        on.lifecycleScope.launch {
            way.snapTo(0f)
            after(2) {
                then()
                // An activity has nothing of its own that says when there's a new frame.
                on.lifecycleScope.launch(androidx.compose.ui.platform.AndroidUiDispatcher.Main) { way.animateTo(1f, spring(0.90f, 105f)) }
            }
        }
    }

    private fun after(frames: Int, what: () -> Unit) {
        if (frames <= 0) what() else Choreographer.getInstance().postFrameCallback { after(frames - 1, what) }
    }

    /** What's in the window while that gets bigger. */
    val modifier: Modifier = Modifier.drawWithContent {
        val v = way.value
        val a = from
        if (v >= 1f) return@drawWithContent drawContent()
        if (a == null) return@drawWithContent
        val r = Rect(mix(a.left, 0f, v), mix(a.top, 0f, v), mix(a.right, size.width, v), mix(a.bottom, size.height, v))
        val round = mix(a.width * 0.27f, 44.dp.toPx(), soft(0f, 0.8f, v))
        drawRect(around)
        clipPath(path.apply { rewind(); addRoundRect(RoundRect(r, CornerRadius(round))) }) {
            // What's in it is a little closer at first, like everything one looks at through a small window.
            val k = mix(0.62f, 1f, soft(0f, 1f, v))
            scale(k, k, Offset(size.width / 2, mix(size.height * 0.40f, size.height / 2, v))) { this@drawWithContent.drawContent() }
            val seen = 1f - soft(0.04f, 0.52f, v)
            val d = icon
            if (seen > 0.004f && d != null) {
                val s = max(r.width, r.height)
                fun put(q: Drawable?, side: Float) {
                    q ?: return
                    q.bounds = Box((r.center.x - side / 2).roundToInt(), (r.center.y - side / 2).roundToInt(), (r.center.x + side / 2).roundToInt(), (r.center.y + side / 2).roundToInt())
                    q.alpha = (seen * 255).roundToInt()
                    q.draw(drawContext.canvas.nativeCanvas)
                }
                // Both of its layers reach further than what's usually seen of them.
                if (d is AdaptiveIconDrawable) { put(d.background, s * 1.5f); put(d.foreground, s * 1.5f) } else put(d, s)
            }
        }
        // Until it's open everything's drawn somewhere else first. What's cut off can't be seen by the glass that's next to it, and that would go gray.
    }.graphicsLayer { compositingStrategy = if (way.value < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
}
