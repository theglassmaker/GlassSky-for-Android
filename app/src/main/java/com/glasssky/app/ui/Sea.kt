package com.glasssky.app.ui

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Sea glass, as in GlassCast and GlassBook. What it looks like, and the shader
 * that does it, come from the Sea Glass library for Compose
 * (github.com/mttmcknn/sea-glass, Apache License 2.0, see SEA-GLASS-LICENSE.txt),
 * with the outline worked out here instead of in pictures.
 */

/** How a piece is made: how frosted and grainy, how far its edge wanders, how thick and domed it is, how much light comes through, and how even its color is from the middle to the edge. */
class Tumble(val frost: Float, val grain: Float, val wander: Float, val thick: Float, val dome: Float, val through: Float, val even: Float = 0f) {
    companion object {
        /** What the hour is on. */
        val Pebble = Tumble(0.60f, 0.55f, 0.045f, 8f, 0.74f, 0.54f)
        /** Thin and nearly flat, for anything wide. */
        val Quiet = Tumble(0.38f, 0.23f, 0.012f, 3f, 0.30f, 0.50f, 0.68f)
    }
}

/** The outline of one piece, in dp. The sea's never quite even about it. [turn] turns it over in the hand rather than around. */
private class Outline(val w: Float, val h: Float, corner: Float, wander: Float, seed: Float, turn: Float) {
    val p0 = seed * 2.399f + turn * PI.toFloat()
    val p1 = seed * 4.127f + turn * 2.0944f
    val much = min(w, h) * wander
    val hx = (w / 2 - much * 0.95f).coerceAtLeast(0.5f)
    val hy = (h / 2 - much * 0.95f).coerceAtLeast(0.5f)
    val half = min(hx, hy)
    val r = min(corner, half)
    val soft = (half * 0.5f).coerceAtLeast(0.01f)
    val far = half * 1.002f

    fun into(path: Path, density: Float) {
        path.rewind()
        val sx = (hx - r).coerceAtLeast(0f) * 2
        val sy = (hy - r).coerceAtLeast(0f) * 2
        val arc = (PI * r / 2).toFloat()
        val parts = floatArrayOf(sx, arc, sy, arc, sx, arc, sy, arc)
        val all = parts.sum()
        val n = 96
        val xs = FloatArray(n)
        val ys = FloatArray(n)
        for (i in 0 until n) {
            var d = i / n.toFloat() * all
            var k = 0
            while (k < 7 && d >= parts[k]) { d -= parts[k]; k++ }
            val x: Float
            val y: Float
            val nx: Float
            val ny: Float
            when (k) {
                0 -> { x = -hx + r + d; y = -hy; nx = 0f; ny = -1f }
                2 -> { x = hx; y = -hy + r + d; nx = 1f; ny = 0f }
                4 -> { x = hx - r - d; y = hy; nx = 0f; ny = 1f }
                6 -> { x = -hx; y = hy - r - d; nx = -1f; ny = 0f }
                else -> {
                    val c = (k - 1) / 2
                    val a = (-PI / 2 + (c + if (parts[k] > 0) d / parts[k] else 0f) * PI / 2).toFloat()
                    nx = cos(a)
                    ny = sin(a)
                    x = (hx - r) * (if (c < 2) 1f else -1f) + nx * r
                    y = (hy - r) * (if (c == 1 || c == 2) 1f else -1f) + ny * r
                }
            }
            val a = atan2(y, x)
            val e = much * (sin(2 * a + p0) * 0.75f + sin(3 * a + p1) * 0.2f)
            xs[i] = (w / 2 + x + nx * e) * density
            ys[i] = (h / 2 + y + ny * e) * density
        }
        path.moveTo((xs[n - 1] + xs[0]) / 2, (ys[n - 1] + ys[0]) / 2)
        for (i in 0 until n) { val j = (i + 1) % n; path.quadraticTo(xs[i], ys[i], (xs[i] + xs[j]) / 2, (ys[i] + ys[j]) / 2) }
        path.close()
    }
}

private const val BODY = """
uniform float2 size; uniform float density; uniform float4 outline; uniform float4 tumble; uniform float4 recipeA; uniform float4 recipeB;
uniform float3 bodyColor; uniform float3 edgeColor;
float hash(float2 p2, float salt) { float3 p = fract(float3(p2.x, p2.y, p2.x) * 0.1031 + salt); p += dot(p, p.yzx + 33.33); return fract((p.x + p.y) * p.z) * 2.0 - 1.0; }
float noise(float2 p, float s, float salt) {
    float2 c = p / s; float2 i = floor(c); float2 f = fract(c); float2 e = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i, salt), hash(i + float2(1.0, 0.0), salt), e.x), mix(hash(i + float2(0.0, 1.0), salt), hash(i + float2(1.0, 1.0), salt), e.x), e.y);
}
float softMax(float a, float b, float k) { float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0); return mix(a, b, h) + k * h * (1.0 - h); }
float inside(float2 at) {
    float2 p = at - size * 0.5; float2 q = abs(p) - outline.xy + outline.z;
    float d = length(max(q, 0.0)) + min(softMax(q.x, q.y, outline.w), 0.0) - outline.z;
    float a = length(p) > 0.001 ? atan(p.y, p.x) : 0.0;
    float out1 = clamp(length(p) / min(outline.x, outline.y) * 1.25, 0.0, 1.0);
    return -d + tumble.x * out1 * out1 * (3.0 - 2.0 * out1) * (sin(2.0 * a + tumble.y) * 0.75 + sin(3.0 * a + tumble.z) * 0.2);
}
half4 main(float2 coordinates) {
    float2 at = coordinates / density;
    float frost = recipeA.x; float grain = recipeA.y; float thick = recipeA.z; float bulge = recipeA.w;
    float through = recipeB.x; float seed = recipeB.y; float far = recipeB.z; float even = recipeB.w;
    float small = min(size.x, size.y);
    float fine = noise(at, 0.68, seed + 0.11); float micro = noise(at, 1.7, seed + 0.29); float worn = noise(at, 7.5, seed + 0.47);
    float cloud = noise(at, small * 0.44, seed + 0.71) * 0.75 + worn * 0.25;
    float rough = fine * 0.54 + micro * 0.32 + worn * 0.14;
    float2 slopeOf = float2(noise(at + float2(0.35, 0.0), 1.7, seed + 0.29) - micro, noise(at + float2(0.0, 0.35), 1.7, seed + 0.29) - micro) / 0.35;
    float e = 0.35; float in1 = max(inside(at), 0.0);
    float2 to = float2(inside(at + float2(e, 0.0)) - inside(at - float2(e, 0.0)), inside(at + float2(0.0, e)) - inside(at - float2(0.0, e)));
    float2 way = to / max(length(to), 0.0001);
    float roll = small * (0.205 + cloud * 0.023); float rising = exp(-2.0 * in1 / roll);
    float dome = (1.0 - rising) / (1.0 + rising); float domeSlope = (1.0 - dome * dome) / roll;
    float q = clamp(in1 / far, 0.0, 1.0); float arch = sqrt(q * (2.0 - q)); float archSlope = (1.0 - q) / (far * max(arch, 0.035));
    float along = sin(clamp(at.x / size.x, 0.0, 1.0) * 3.14159265); float longArch = 0.86 + 0.14 * along * along;
    float longSlope = 0.14 * 3.14159265 / size.x * sin(at.x / size.x * 6.2831853);
    float height = mix(dome, arch * longArch, bulge);
    float2 slope = mix(way * domeSlope, way * archSlope * longArch + float2(arch * longSlope, 0.0), bulge);
    float rise = 0.9 + min(thick * 1.55, small * 0.22) + bulge * small * 0.34;
    float3 shape = normalize(float3(-slope * rise, 1.0));
    float3 n = normalize(float3(-slope * rise + slopeOf * grain * (0.025 + frost * 0.04), 1.0));
    float down = clamp(at.y / size.y, 0.0, 1.0); float flow = down * down * (3.0 - 2.0 * down);
    float depth = (1.05 - flow * through * 0.13) * (0.70 + height * (0.52 + thick * 0.012)) * (1.0 + (1.0 - shape.z) * max(0.0, -shape.y) * 0.28) * (1.0 + cloud * 0.035);
    depth = mix(depth, 1.0, even);
    float3 color = 1.0 - (1.0 - (bodyColor * 0.96 + edgeColor * 0.04)) * depth;
    color += (1.0 - color) * frost * (0.06 + (cloud + 1.0) * 0.025);
    float lz = 0.52; float side = sqrt(1.0 - lz * lz); float2 l = float2(-0.7071, -0.7071); float3 light = float3(l * side, lz);
    float lit = max(0.0, dot(n, light)); float3 back = float3(2.0 * n.xy * n.z, 2.0 * n.z * n.z - 1.0); float seen = max(0.0, dot(back, light));
    float a1 = (-l.y * back.x + l.x * back.y) / (0.78 + frost * 0.24); float a2 = (-lz * dot(l, back.xy) + side * back.z) / (0.46 + frost * 0.24);
    float shine = exp(-(a1 * a1 + a2 * a2)) * clamp(seen / 0.30, 0.0, 1.0) * (0.15 + bulge * 0.12) * (0.82 + frost * 0.18);
    float u = (n.y + 0.40) / 0.38; float upper = exp(-u * u) * pow(max(n.z, 0.000001), 0.55) * (0.10 + bulge * 0.14) * (0.85 + frost * 0.15);
    float pits = pow(max(0.0, rough + 0.20), 2.0) * grain * (5.0 + frost * 10.0) * (0.65 + lit * 0.35);
    float graze = sqrt(max(0.0, 1.0 - shape.z * shape.z)); float low = clamp((shape.y + 0.16) / 0.80, 0.0, 1.0);
    float shoulder = pow(graze, 2.3) * low * low * (3.0 - 2.0 * low);
    float leaves = clamp(through * (0.10 * flow + 1.65 * shoulder) * (0.96 - thick * 0.005), 0.0, 0.96);
    float hot = pow(max(0.0, 1.0 - shape.z), 2.2) * low * 0.85;
    color += (1.0 - color) * (shine + upper);
    color += (edgeColor + (1.0 - edgeColor) * hot - color) * leaves;
    color += (pits / 255.0 + rough * grain * (0.012 + frost * 0.016)) * (1.0 - leaves * 0.45);
    return half4(clamp(color, 0.0, 1.0), 1.0);
}
"""

object Sea {
    private val shader: Any? by lazy { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { RuntimeShader(BODY) }.getOrNull() else null }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    @Volatile private var broken = false

    /** One piece of it, as big as [size]. [corner] is in dp, and [path] is only lent to it. */
    fun DrawScope.piece(size: Size, body: Color, edge: Color, how: Tumble, path: Path, corner: Float = 1000f, seed: Float = 1f, turn: Float = 0f, alpha: Float = 1f, shade: Float = 1f) {
        val w = size.width / density
        val h = size.height / density
        if (w < 1f || h < 1f || alpha <= 0.004f) return
        val o = Outline(w, h, corner, how.wander, seed, turn)
        o.into(path, density)
        drawIntoCanvas {
            val c = it.nativeCanvas
            // What it lets through lands beside it, in its own color.
            if (shade > 0f) {
                paint.shader = null
                paint.alpha = 255
                paint.color = lerp(body, Color.Black, 0.35f).copy(alpha = 0.02f).toArgb()
                paint.setShadowLayer(9f * density, 0f, 3.4f * density, lerp(body, Color.Black, 0.45f).copy(alpha = 0.30f * alpha * shade).toArgb())
                c.drawPath(path.asAndroidPath(), paint)
                paint.clearShadowLayer()
            }
            val s = shader
            if (s != null && !broken && c.isHardwareAccelerated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) broken = runCatching { fill(s as RuntimeShader, o, body, edge, how, seed, density) }.isFailure
            if (s == null || broken || !c.isHardwareAccelerated) plain(c, o, path, body, edge, alpha, density, 1f - how.even * 0.85f) else {
                paint.alpha = (alpha * 255).toInt()
                c.drawPath(path.asAndroidPath(), paint)
            }
            paint.shader = null
        }
    }

    /** Only its outline, for something flat that has the same shape. */
    fun DrawScope.outline(size: Size, how: Tumble, path: Path, corner: Float = 1000f, seed: Float = 1f, turn: Float = 0f): Path = path.also { Outline(size.width / density, size.height / density, corner, how.wander, seed, turn).into(it, density) }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun fill(s: RuntimeShader, o: Outline, body: Color, edge: Color, how: Tumble, seed: Float, density: Float) {
        s.setFloatUniform("size", o.w, o.h)
        s.setFloatUniform("density", density)
        s.setFloatUniform("outline", o.hx, o.hy, o.r, o.soft)
        s.setFloatUniform("tumble", o.much, o.p0, o.p1, 0f)
        s.setFloatUniform("recipeA", how.frost, how.grain, how.thick, how.dome)
        s.setFloatUniform("recipeB", how.through, seed * 0.37f % 1f, o.far, how.even)
        s.setFloatUniform("bodyColor", body.red, body.green, body.blue)
        s.setFloatUniform("edgeColor", edge.red, edge.green, edge.blue)
        paint.shader = s
    }

    /** The same with gradients, for phones and pictures that can't run a shader. */
    private fun plain(c: android.graphics.Canvas, o: Outline, path: Path, body: Color, edge: Color, alpha: Float, density: Float, deep: Float) {
        val w = o.w * density
        val h = o.h * density
        val p = path.asAndroidPath()
        fun a(q: Color, x: Float) = q.copy(alpha = x * alpha).toArgb()
        paint.style = Paint.Style.FILL
        paint.alpha = 255
        paint.shader = LinearGradient(0f, 0f, 0f, h, a(lerp(body, edge, 0.30f * deep), 1f), a(lerp(body, Color.Black, 0.05f * deep), 1f), Shader.TileMode.CLAMP)
        c.drawPath(p, paint)
        paint.shader = RadialGradient(w * 0.32f, h * 0.22f, min(w, h) * 0.66f, a(Color.White, 0.30f * deep), a(Color.White, 0f), Shader.TileMode.CLAMP)
        c.drawPath(p, paint)
        paint.shader = LinearGradient(0f, h * 0.60f, 0f, h, a(edge, 0f), a(edge, 0.66f * deep), Shader.TileMode.CLAMP)
        c.drawPath(p, paint)
        paint.shader = null
        val save = c.save()
        c.clipPath(p)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f * density
        paint.color = a(edge, 0.5f * deep)
        c.drawPath(p, paint)
        c.restoreToCount(save)
        paint.style = Paint.Style.FILL
    }
}
