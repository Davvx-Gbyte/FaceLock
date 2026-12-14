package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged

private const val LIQUID_GLASS_SURFACE_AGSL = """
    uniform shader composable;
    uniform float2 resolution;
    uniform float cornerRadius;
    uniform float time;
    uniform float pressBoost;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(in float2 fragCoord) {
        float2 halfSize = max(resolution * 0.5, float2(1.0));
        float r = clamp(cornerRadius, 1.0, min(halfSize.x, halfSize.y));
        float2 p = fragCoord - halfSize;

        float dist = sdRoundedBox(p, halfSize, r);
        // Tight 5.5px perimeter bevel; keep interior completely sharp and unblurred
        float edgeZone = 5.5;
        if (dist > 0.5 || dist < -edgeZone) {
            return composable.eval(fragCoord);
        }

        // Approximate inward normal from SDF gradient
        float eps = 1.0;
        float dx = sdRoundedBox(p + float2(eps, 0.0), halfSize, r) - sdRoundedBox(p - float2(eps, 0.0), halfSize, r);
        float dy = sdRoundedBox(p + float2(0.0, eps), halfSize, r) - sdRoundedBox(p - float2(0.0, eps), halfSize, r);
        float2 normal = normalize(float2(dx, dy) + float2(0.0001));

        // Edge-only optical blur + subtle bevel refraction
        float edgeWeight = smoothstep(-edgeZone, -0.5, dist);
        float blurStep = (1.6 + pressBoost * 1.1) * edgeWeight;
        float2 refractCoord = fragCoord - normal * (2.2 + pressBoost * 1.5) * edgeWeight;
        float2 maxC = resolution - float2(1.0);

        half4 s0 = composable.eval(clamp(refractCoord, float2(0.0), maxC));
        half4 s1 = composable.eval(clamp(refractCoord + float2(blurStep, 0.0), float2(0.0), maxC));
        half4 s2 = composable.eval(clamp(refractCoord - float2(blurStep, 0.0), float2(0.0), maxC));
        half4 s3 = composable.eval(clamp(refractCoord + float2(0.0, blurStep), float2(0.0), maxC));
        half4 s4 = composable.eval(clamp(refractCoord - float2(0.0, blurStep), float2(0.0), maxC));
        half4 edgeColor = (s0 + s1 + s2 + s3 + s4) * 0.2;

        // Thin, sharp 1.3px specular rim highlight right along the outer bevel
        float sharpRim = smoothstep(-1.6, -0.35, dist) * (1.0 - smoothstep(-0.2, 0.4, dist));
        float topLight = clamp(-normal.y * 0.65 - normal.x * 0.20 + 0.35, 0.18, 1.0);
        float subtleMotion = 0.92 + 0.08 * sin(time * 2.2 + (p.x - p.y) * 0.04);
        float rimIntensity = sharpRim * (0.34 + 0.36 * topLight) * subtleMotion * (1.0 + pressBoost * 0.25);

        half3 lit = edgeColor.rgb + half3(rimIntensity);
        return half4(clamp(lit, 0.0, 1.0), edgeColor.a);
    }
"""

private const val LIQUID_GLASS_DROPLET_AGSL = """
    uniform float2 dropletCenter;
    uniform float2 dropletSize;
    uniform float time;
    uniform float activeMix;
    uniform float stretched;

    float sdCapsule(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(in float2 fragCoord) {
        float2 halfSize = max(dropletSize * 0.5, float2(1.0));
        float r = min(halfSize.x, halfSize.y);
        float2 p = fragCoord - dropletCenter;

        float dist = sdCapsule(p, halfSize, r);
        float inside = 1.0 - smoothstep(-0.8, 0.4, dist);
        if (inside <= 0.001) {
            return half4(0.0);
        }

        // Sharp edge-only Fresnel rim (~1.6px) with clean transparent/white interior
        float sharpRim = smoothstep(-2.0, -0.3, dist);
        float edgeBevelBlur = smoothstep(-4.5, -0.5, dist) * (1.0 - sharpRim);
        float normY = p.y / max(halfSize.y, 1.0);
        float topBias = clamp(-normY * 0.5 + 0.5, 0.25, 1.0);

        float baseAlpha = mix(0.92, 0.22, stretched) + edgeBevelBlur * 0.14 + sharpRim * (0.45 + 0.25 * topBias);
        half3 tint = mix(half3(1.0), half3(0.88, 0.95, 1.0), activeMix * 0.22 * stretched);
        half3 finalRgb = clamp(tint * (0.90 + sharpRim * 0.24), 0.0, 1.0);

        return half4(finalRgb, clamp(baseAlpha, 0.0, 0.98) * inside);
    }
"""

fun Modifier.liquidGlassAgsl(
    cornerRadiusDp: Float = 28f,
    timeSeconds: Float = 0f,
    pressBoost: Float = 0f,
    isFullPill: Boolean = false
): Modifier = composed {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        this
    } else {
        val shader = remember { RuntimeShader(LIQUID_GLASS_SURFACE_AGSL) }
        var widthPx = 1f
        var heightPx = 1f

        this
            .onSizeChanged { size ->
                widthPx = size.width.toFloat().coerceAtLeast(1f)
                heightPx = size.height.toFloat().coerceAtLeast(1f)
            }
            .graphicsLayer {
                val rPx = if (isFullPill) {
                    minOf(widthPx, heightPx) * 0.5f
                } else {
                    cornerRadiusDp * density
                }
                shader.setFloatUniform("resolution", widthPx, heightPx)
                shader.setFloatUniform("cornerRadius", rPx.coerceAtLeast(1f))
                shader.setFloatUniform("time", timeSeconds)
                shader.setFloatUniform("pressBoost", pressBoost.coerceIn(0f, 1.5f))
                renderEffect = RenderEffect
                    .createRuntimeShaderEffect(shader, "composable")
                    .asComposeRenderEffect()
            }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class AgslDropletBrushHolder {
    private val shader = RuntimeShader(LIQUID_GLASS_DROPLET_AGSL)
    val brush = ShaderBrush(shader)

    fun update(
        centerX: Float,
        centerY: Float,
        widthPx: Float,
        heightPx: Float,
        timeSeconds: Float,
        activeMix: Float,
        stretched: Float
    ) {
        shader.setFloatUniform("dropletCenter", centerX, centerY)
        shader.setFloatUniform("dropletSize", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
        shader.setFloatUniform("time", timeSeconds)
        shader.setFloatUniform("activeMix", activeMix.coerceIn(0f, 1f))
        shader.setFloatUniform("stretched", stretched.coerceIn(0f, 1f))
    }
}
