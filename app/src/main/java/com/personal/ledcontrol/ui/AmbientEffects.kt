package com.personal.ledcontrol.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(
    var x: Float,
    var y: Float,
    var speed: Float,
    var size: Float,
    var alpha: Float,
    var phase: Float
)

@Composable
fun AmbientBackgroundEffect(
    effect: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (effect == "none") return

    val count = when (effect) {
        "embers" -> 22
        "snow" -> 30
        "rain" -> 28
        "constellation" -> 24
        else -> 0
    }
    val particles = remember(effect) {
        val rng = Random(42)
        List(count) {
            Particle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                speed = 0.02f + rng.nextFloat() * 0.045f,
                size = 1.4f + rng.nextFloat() * 2.4f,
                alpha = 0.14f + rng.nextFloat() * 0.28f,
                phase = rng.nextFloat() * 6.28f
            )
        }
    }

    var tick by remember { mutableStateOf(0f) }
    LaunchedEffect(effect) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            tick += dt
            particles.forEach { p ->
                when (effect) {
                    "embers" -> {
                        p.y -= p.speed * dt * 1.4f
                        p.x += sin(tick * 1.1f + p.phase) * 0.0005f
                        if (p.y < -0.05f) p.y = 1.05f
                    }
                    "snow" -> {
                        p.y += p.speed * dt * 1.2f
                        p.x += sin(tick * 0.8f + p.phase) * 0.0006f
                        if (p.y > 1.05f) p.y = -0.05f
                    }
                    "rain" -> {
                        p.y += p.speed * dt * 9.5f
                        p.x -= p.speed * dt * 1.4f
                        if (p.y > 1.05f) {
                            p.y = -0.08f
                            p.x = (p.x + 1.15f) % 1.15f
                        }
                    }
                    "constellation" -> {
                        p.x = (p.x + sin(p.phase) * p.speed * dt * 0.25f + 1f) % 1f
                        p.y = (p.y + kotlin.math.cos(p.phase) * p.speed * dt * 0.25f + 1f) % 1f
                    }
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        // read tick so Canvas redraws smoothly every frame
        val t = tick
        val w = size.width
        val h = size.height
        if (effect == "constellation") {
            val maxDist = w * 0.24f
            for (i in particles.indices) {
                val a = particles[i]
                val ax = a.x * w
                val ay = a.y * h
                for (j in i + 1 until particles.size) {
                    val b = particles[j]
                    val bx = b.x * w
                    val by = b.y * h
                    val d = hypot(ax - bx, ay - by)
                    if (d < maxDist) {
                        val lineAlpha = (1f - d / maxDist) * 0.14f
                        drawLine(
                            color = accentColor.copy(alpha = lineAlpha),
                            start = Offset(ax, ay),
                            end = Offset(bx, by),
                            strokeWidth = 1f
                        )
                    }
                }
                drawCircle(
                    color = accentColor.copy(alpha = a.alpha * 0.9f),
                    radius = a.size,
                    center = Offset(ax, ay)
                )
            }
        } else {
            particles.forEach { p ->
                val px = p.x * w
                val py = p.y * h
                when (effect) {
                    "embers" -> {
                        val pulse = 0.7f + 0.3f * sin(t * 2f + p.phase)
                        drawCircle(
                            color = Color(0xFFFFB562).copy(alpha = p.alpha * pulse),
                            radius = p.size,
                            center = Offset(px, py)
                        )
                    }
                    "snow" -> {
                        drawCircle(
                            color = Color.White.copy(alpha = p.alpha * 0.65f),
                            radius = p.size * 0.85f,
                            center = Offset(px, py)
                        )
                    }
                    "rain" -> {
                        drawLine(
                            color = accentColor.copy(alpha = p.alpha * 0.45f),
                            start = Offset(px, py),
                            end = Offset(px - 4f, py + 18f),
                            strokeWidth = 1.2f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
