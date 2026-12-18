package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Canvas-drawn fighting game iconography for ergonomic arcade combat buttons.
 */
@Composable
fun FistIcon(
    color: Color,
    isHeavy: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (isHeavy) {
            // Power impact rays behind heavy punch fist
            val center = Offset(w * 0.54f, h * 0.44f)
            for (i in 0 until 6) {
                val ang = (-130.0 + i * 52.0) * PI / 180.0
                val r1 = w * 0.34f
                val r2 = w * 0.47f
                drawLine(
                    color = color.copy(alpha = 0.85f),
                    start = Offset(center.x + cos(ang).toFloat() * r1, center.y + sin(ang).toFloat() * r1),
                    end = Offset(center.x + cos(ang).toFloat() * r2, center.y + sin(ang).toFloat() * r2),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Wrist cuff
        drawRoundRect(
            color = color.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.30f, h * 0.68f),
            size = Size(w * 0.38f, h * 0.19f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )

        // Four clenched knuckles
        val knuckleWidth = w * 0.115f
        val knuckleStart = w * 0.25f
        for (i in 0 until 4) {
            val kx = knuckleStart + i * (knuckleWidth * 1.12f)
            val kh = if (i == 1 || i == 2) h * 0.25f else h * 0.22f
            val ky = if (i == 1 || i == 2) h * 0.20f else h * 0.23f
            drawRoundRect(
                color = color,
                topLeft = Offset(kx, ky),
                size = Size(knuckleWidth, kh),
                cornerRadius = CornerRadius(w * 0.045f, w * 0.045f)
            )
        }

        // Palm / main fist body
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.25f, h * 0.38f),
            size = Size(w * 0.50f, h * 0.27f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )

        // Thumb locked across lower knuckles
        val thumbPath = Path().apply {
            moveTo(w * 0.20f, h * 0.44f)
            lineTo(w * 0.48f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.56f)
            lineTo(w * 0.22f, h * 0.58f)
            close()
        }
        drawPath(thumbPath, color = color)
        drawPath(
            thumbPath,
            color = Color(0x88090B12),
            style = Stroke(width = w * 0.045f, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun KickIcon(
    color: Color,
    isHeavy: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Dynamic swing arc
        drawArc(
            color = color.copy(alpha = 0.55f),
            startAngle = 195f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.14f),
            size = Size(w * 0.80f, h * 0.72f),
            style = Stroke(width = w * (if (isHeavy) 0.08f else 0.055f), cap = StrokeCap.Round)
        )

        // Angled martial leg & boot strike
        rotate(degrees = -22f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            // Shin / leg shaft
            drawRoundRect(
                color = color.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.18f, h * 0.42f),
                size = Size(w * 0.40f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
            )
            // Striking boot / foot
            val bootPath = Path().apply {
                moveTo(w * 0.52f, h * 0.36f)
                lineTo(w * 0.84f, h * 0.28f)
                lineTo(w * 0.88f, h * 0.48f)
                lineTo(w * 0.74f, h * 0.66f)
                lineTo(w * 0.50f, h * 0.62f)
                close()
            }
            drawPath(bootPath, color = color)
        }

        if (isHeavy) {
            // Impact star near toe
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = w * 0.09f,
                center = Offset(w * 0.80f, h * 0.26f)
            )
        }
    }
}

@Composable
fun ShieldIcon(
    color: Color,
    isActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val outerShield = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.84f, h * 0.24f)
            lineTo(w * 0.80f, h * 0.56f)
            quadraticTo(w * 0.68f, h * 0.78f, w * 0.50f, h * 0.90f)
            quadraticTo(w * 0.32f, h * 0.78f, w * 0.20f, h * 0.56f)
            lineTo(w * 0.16f, h * 0.24f)
            close()
        }
        drawPath(outerShield, color = if (isActive) color else color.copy(alpha = 0.35f))
        drawPath(
            outerShield,
            color = if (isActive) Color.White else color,
            style = Stroke(width = w * 0.09f, join = StrokeJoin.Round)
        )

        // Inner shield crest divider
        drawLine(
            color = if (isActive) Color.White else color,
            start = Offset(w * 0.50f, h * 0.22f),
            end = Offset(w * 0.50f, h * 0.78f),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = if (isActive) Color.White else color,
            start = Offset(w * 0.26f, h * 0.44f),
            end = Offset(w * 0.74f, h * 0.44f),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun JumpIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Top chevron arrow
        val topChev = Path().apply {
            moveTo(w * 0.24f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.38f)
        }
        drawPath(
            topChev,
            color = color,
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Second boost chevron
        val midChev = Path().apply {
            moveTo(w * 0.30f, h * 0.62f)
            lineTo(w * 0.50f, h * 0.40f)
            lineTo(w * 0.70f, h * 0.62f)
        }
        drawPath(
            midChev,
            color = color.copy(alpha = 0.85f),
            style = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Ground launch platform bar
        drawLine(
            color = color.copy(alpha = 0.75f),
            start = Offset(w * 0.22f, h * 0.82f),
            end = Offset(w * 0.78f, h * 0.82f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun DashIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Double forward speed chevrons
        for (i in 0..1) {
            val ox = i * w * 0.24f
            val chev = Path().apply {
                moveTo(w * 0.32f + ox, h * 0.24f)
                lineTo(w * 0.58f + ox, h * 0.50f)
                lineTo(w * 0.32f + ox, h * 0.76f)
            }
            drawPath(
                chev,
                color = if (i == 1) color else color.copy(alpha = 0.72f),
                style = Stroke(width = w * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Speed wind streaks
        drawLine(
            color = color.copy(alpha = 0.85f),
            start = Offset(w * 0.10f, h * 0.36f),
            end = Offset(w * 0.28f, h * 0.36f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color.copy(alpha = 0.85f),
            start = Offset(w * 0.08f, h * 0.64f),
            end = Offset(w * 0.26f, h * 0.64f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SkillBoltIcon(
    color: Color,
    slotIndex: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (slotIndex % 3) {
            0 -> {
                // Crescent Sword Slash
                val blade = Path().apply {
                    moveTo(w * 0.18f, h * 0.82f)
                    lineTo(w * 0.78f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.24f)
                    lineTo(w * 0.30f, h * 0.84f)
                    close()
                }
                drawPath(blade, color = color)
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.18f, h * 0.64f),
                    end = Offset(w * 0.40f, h * 0.84f),
                    strokeWidth = w * 0.085f,
                    cap = StrokeCap.Round
                )
            }
            1 -> {
                // Lightning / Launcher Bolt
                val bolt = Path().apply {
                    moveTo(w * 0.58f, h * 0.12f)
                    lineTo(w * 0.26f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.54f)
                    lineTo(w * 0.40f, h * 0.88f)
                    lineTo(w * 0.76f, h * 0.44f)
                    lineTo(w * 0.52f, h * 0.44f)
                    close()
                }
                drawPath(bolt, color = color)
            }
            else -> {
                // Crystal Smash / Guard Break
                val crystal = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.82f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.88f)
                    lineTo(w * 0.18f, h * 0.48f)
                    close()
                }
                drawPath(crystal, color = color)
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = w * 0.10f,
                    center = Offset(w * 0.50f, h * 0.48f)
                )
            }
        }
    }
}

@Composable
fun UltimateBurstIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.44f
        val innerR = size.minDimension * 0.19f
        val points = 8
        val star = Path()
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val ang = (i * PI / points) - PI / 2.0
            val px = cx + cos(ang).toFloat() * r
            val py = cy + sin(ang).toFloat() * r
            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        star.close()
        drawPath(star, color = color)
        drawCircle(color = Color.White, radius = innerR * 0.65f, center = Offset(cx, cy))
    }
}
