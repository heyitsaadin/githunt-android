package com.githunt.android.ui.components

import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import android.graphics.RenderEffect as AndroidRenderEffect

/**
 * Describes one piece of "thick glass": a rounded shape whose rim bends the picture behind it.
 * All numbers are in pixels, in the local coordinates of the layer the effect is put on.
 *
 * @param box the glass shape's bounds
 * @param cornerRadius corner radius of the shape (half its height for a capsule)
 * @param depth how far in from the rim the bending reaches
 * @param amount how far the picture is pulled at the very rim
 * @param chroma colour fringing at the rim (0 = none, ~0.03 = subtle prism edge)
 */
internal class Refraction(
    val box: Rect,
    val cornerRadius: Float,
    val depth: Float,
    val amount: Float,
    val chroma: Float,
)

/**
 * The refraction, written in AGSL. Inside the rim band the picture is looked up from a point
 * pushed along the shape's edge normal. The push is a circular profile, so it is strongest at the
 * rim and fades smoothly to nothing [depth] pixels in. That is what makes a flat blur read as a
 * curved lip of glass. Red and blue are looked up a touch apart for a faint prism fringe.
 */
private const val RefractionAgsl = """
uniform shader content;
uniform float2 size;
uniform float4 box;
uniform float radius;
uniform float depth;
uniform float amount;
uniform float chroma;

half4 fetch(float2 p) {
    return content.eval(clamp(p, float2(0.5), size - float2(0.5)));
}

half4 main(float2 coord) {
    float2 c = (box.xy + box.zw) * 0.5;
    float2 hs = (box.zw - box.xy) * 0.5;
    float2 p = coord - c;
    float2 q = abs(p) - (hs - float2(radius));
    float sd = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
    float inside = -sd;
    if (inside <= 0.0 || inside >= depth) {
        return fetch(coord);
    }
    float sx = p.x < 0.0 ? -1.0 : 1.0;
    float sy = p.y < 0.0 ? -1.0 : 1.0;
    float2 n;
    if (q.x > 0.0 && q.y > 0.0) {
        n = normalize(q) * float2(sx, sy);
    } else if (q.x > q.y) {
        n = float2(sx, 0.0);
    } else {
        n = float2(0.0, sy);
    }
    float t = 1.0 - inside / depth;
    float bend = amount * (1.0 - sqrt(max(1.0 - t * t, 0.0)));
    float2 off = -n * bend;
    half4 mid = fetch(coord + off);
    half r = fetch(coord + off * (1.0 + chroma)).r;
    half b = fetch(coord + off * (1.0 - chroma)).b;
    return half4(r, mid.g, b, mid.a);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class RefractionShader {
    private val shader = RuntimeShader(RefractionAgsl)

    /** Blur first, then bend the blurred picture at the rim. */
    fun effect(blurPx: Float, size: Size, r: Refraction): RenderEffect {
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("box", r.box.left, r.box.top, r.box.right, r.box.bottom)
        shader.setFloatUniform("radius", r.cornerRadius)
        shader.setFloatUniform("depth", r.depth)
        shader.setFloatUniform("amount", r.amount)
        shader.setFloatUniform("chroma", r.chroma)
        val bend = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
        val result = if (blurPx > 0.5f) {
            val blur = AndroidRenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
            AndroidRenderEffect.createChainEffect(bend, blur)
        } else {
            bend
        }
        return result.asComposeRenderEffect()
    }
}

/**
 * Wraps the shader so callers never touch an API 33 class directly. [effect] returns null on
 * Android 12 and 12L (and older), where the caller falls back to a plain blur plus magnification.
 */
internal class RefractionEngine {
    private val impl: Any? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) RefractionShader() else null

    val supported: Boolean get() = impl != null

    fun effect(blurPx: Float, size: Size, refraction: Refraction): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val shader = impl as? RefractionShader ?: return null
        return shader.effect(blurPx, size, refraction)
    }
}
