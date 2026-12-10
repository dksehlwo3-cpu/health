package com.sanggi.shealth.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.model.DiagramType
import com.sanggi.shealth.ui.theme.AccentAmber
import com.sanggi.shealth.ui.theme.AccentCyan
import com.sanggi.shealth.ui.theme.AccentGreen
import com.sanggi.shealth.ui.theme.BorderSubtle
import com.sanggi.shealth.ui.theme.CardElevated
import com.sanggi.shealth.ui.theme.TextMuted

@Composable
fun ExerciseDiagramBox(
    diagramType: DiagramType,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "exercise_motion")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "t"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF192232), Color(0xFF0F1520))
                )
            )
            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val machineFrame = Color(0xFF334155)
            val machinePad = Color(0xFF475569)
            val bodyBase = Color(0xFFCBD5E1)
            val muscleGlow = AccentCyan.copy(alpha = 0.85f)
            val muscleHalo = AccentCyan.copy(alpha = 0.22f)

            fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f

            fun limb(from: Offset, to: Offset, thickness: Float, color: Color = bodyBase) {
                drawLine(color, from, to, strokeWidth = thickness, cap = StrokeCap.Round)
            }

            fun head(cx: Float, cy: Float) {
                drawCircle(bodyBase, radius = w * 0.078f, center = Offset(cx, cy))
            }

            fun muscleSpot(cx: Float, cy: Float, r: Float) {
                drawCircle(muscleHalo, radius = r * 1.65f, center = Offset(cx, cy))
                drawCircle(muscleGlow, radius = r, center = Offset(cx, cy))
            }

            // Floor baseline
            drawLine(machineFrame.copy(alpha = 0.5f), Offset(w * 0.08f, h * 0.90f), Offset(w * 0.92f, h * 0.90f), 3f, StrokeCap.Round)

            when (diagramType) {
                DiagramType.CHEST_PRESS, DiagramType.INCLINE_PRESS -> {
                    // Machine frame & seat
                    drawRoundRect(machineFrame, Offset(w * 0.16f, h * 0.22f), Size(w * 0.08f, h * 0.68f), CornerRadius(6f, 6f))
                    drawRoundRect(machinePad, Offset(w * 0.22f, h * 0.32f), Size(w * 0.07f, h * 0.36f), CornerRadius(6f, 6f))
                    drawRoundRect(machinePad, Offset(w * 0.24f, h * 0.66f), Size(w * 0.26f, h * 0.07f), CornerRadius(6f, 6f))
                    // Body
                    head(w * 0.35f, h * 0.25f)
                    limb(Offset(w * 0.34f, h * 0.34f), Offset(w * 0.34f, h * 0.64f), w * 0.11f)
                    limb(Offset(w * 0.36f, h * 0.64f), Offset(w * 0.52f, h * 0.64f), w * 0.085f)
                    limb(Offset(w * 0.52f, h * 0.64f), Offset(w * 0.52f, h * 0.88f), w * 0.075f)
                    // Chest highlight
                    muscleSpot(w * 0.38f, h * 0.41f, w * 0.055f)
                    // Animated arm & handle
                    val handX = lerp(w * 0.44f, w * 0.78f, t)
                    val handY = if (diagramType == DiagramType.INCLINE_PRESS) lerp(h * 0.44f, h * 0.28f, t) else h * 0.42f
                    val elbowX = lerp(w * 0.28f, w * 0.56f, t)
                    val elbowY = lerp(h * 0.48f, h * 0.43f, t)
                    limb(Offset(w * 0.36f, h * 0.39f), Offset(elbowX, elbowY), w * 0.06f, AccentCyan)
                    limb(Offset(elbowX, elbowY), Offset(handX, handY), w * 0.055f, AccentCyan)
                    drawCircle(AccentAmber, radius = w * 0.035f, center = Offset(handX, handY))
                }
                DiagramType.PEC_DECK -> {
                    drawRoundRect(machinePad, Offset(w * 0.44f, h * 0.28f), Size(w * 0.12f, h * 0.40f), CornerRadius(8f, 8f))
                    head(w * 0.50f, h * 0.19f)
                    limb(Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.64f), w * 0.13f)
                    muscleSpot(w * 0.45f, h * 0.38f, w * 0.045f)
                    muscleSpot(w * 0.55f, h * 0.38f, w * 0.045f)
                    val spread = lerp(w * 0.30f, w * 0.06f, t)
                    val armY = lerp(h * 0.38f, h * 0.48f, t)
                    limb(Offset(w * 0.44f, h * 0.34f), Offset(w * 0.50f - spread, armY), w * 0.055f, AccentCyan)
                    limb(Offset(w * 0.56f, h * 0.34f), Offset(w * 0.50f + spread, armY), w * 0.055f, AccentCyan)
                    drawCircle(AccentAmber, w * 0.032f, Offset(w * 0.50f - spread, armY))
                    drawCircle(AccentAmber, w * 0.032f, Offset(w * 0.50f + spread, armY))
                }
                DiagramType.LAT_PULLDOWN -> {
                    // Overhead pulley frame
                    drawLine(machineFrame, Offset(w * 0.16f, h * 0.12f), Offset(w * 0.84f, h * 0.12f), 8f, StrokeCap.Round)
                    drawRoundRect(machinePad, Offset(w * 0.36f, h * 0.72f), Size(w * 0.28f, h * 0.07f), CornerRadius(6f, 6f))
                    head(w * 0.50f, h * 0.35f)
                    limb(Offset(w * 0.50f, h * 0.44f), Offset(w * 0.50f, h * 0.72f), w * 0.12f)
                    muscleSpot(w * 0.43f, h * 0.50f, w * 0.05f)
                    muscleSpot(w * 0.57f, h * 0.50f, w * 0.05f)
                    val barY = lerp(h * 0.18f, h * 0.44f, t)
                    drawLine(AccentAmber, Offset(w * 0.22f, barY), Offset(w * 0.78f, barY), 6f, StrokeCap.Round)
                    limb(Offset(w * 0.43f, h * 0.44f), Offset(w * 0.26f, barY), w * 0.055f, AccentCyan)
                    limb(Offset(w * 0.57f, h * 0.44f), Offset(w * 0.74f, barY), w * 0.055f, AccentCyan)
                }
                DiagramType.SEATED_ROW, DiagramType.FACE_PULL -> {
                    drawRoundRect(machineFrame, Offset(w * 0.12f, h * 0.20f), Size(w * 0.07f, h * 0.70f), CornerRadius(6f, 6f))
                    drawRoundRect(machinePad, Offset(w * 0.46f, h * 0.66f), Size(w * 0.28f, h * 0.07f), CornerRadius(6f, 6f))
                    head(w * 0.60f, h * 0.25f)
                    limb(Offset(w * 0.60f, h * 0.34f), Offset(w * 0.60f, h * 0.65f), w * 0.11f)
                    limb(Offset(w * 0.60f, h * 0.65f), Offset(w * 0.24f, h * 0.72f), w * 0.08f)
                    muscleSpot(w * 0.62f, h * 0.42f, w * 0.055f)
                    val targetY = if (diagramType == DiagramType.FACE_PULL) h * 0.26f else h * 0.46f
                    val handX = lerp(w * 0.24f, w * 0.56f, t)
                    drawLine(machinePad, Offset(w * 0.18f, targetY), Offset(handX, targetY), 3f)
                    limb(Offset(w * 0.58f, h * 0.39f), Offset(handX, targetY), w * 0.058f, AccentCyan)
                    drawCircle(AccentAmber, w * 0.035f, Offset(handX, targetY))
                }
                DiagramType.SHOULDER_PRESS -> {
                    drawRoundRect(machinePad, Offset(w * 0.42f, h * 0.40f), Size(w * 0.16f, h * 0.34f), CornerRadius(8f, 8f))
                    head(w * 0.50f, h * 0.33f)
                    limb(Offset(w * 0.50f, h * 0.42f), Offset(w * 0.50f, h * 0.74f), w * 0.12f)
                    muscleSpot(w * 0.41f, h * 0.42f, w * 0.048f)
                    muscleSpot(w * 0.59f, h * 0.42f, w * 0.048f)
                    val handY = lerp(h * 0.36f, h * 0.14f, t)
                    val handOffset = lerp(w * 0.22f, w * 0.14f, t)
                    limb(Offset(w * 0.43f, h * 0.44f), Offset(w * 0.50f - handOffset, handY), w * 0.055f, AccentCyan)
                    limb(Offset(w * 0.57f, h * 0.44f), Offset(w * 0.50f + handOffset, handY), w * 0.055f, AccentCyan)
                    drawCircle(AccentAmber, w * 0.034f, Offset(w * 0.50f - handOffset, handY))
                    drawCircle(AccentAmber, w * 0.034f, Offset(w * 0.50f + handOffset, handY))
                }
                DiagramType.LATERAL_RAISE -> {
                    head(w * 0.50f, h * 0.20f)
                    limb(Offset(w * 0.50f, h * 0.29f), Offset(w * 0.50f, h * 0.64f), w * 0.12f)
                    limb(Offset(w * 0.46f, h * 0.64f), Offset(w * 0.44f, h * 0.88f), w * 0.07f)
                    limb(Offset(w * 0.54f, h * 0.64f), Offset(w * 0.56f, h * 0.88f), w * 0.07f)
                    muscleSpot(w * 0.40f, h * 0.34f, w * 0.05f)
                    muscleSpot(w * 0.60f, h * 0.34f, w * 0.05f)
                    val armX = lerp(w * 0.12f, w * 0.33f, t)
                    val armY = lerp(h * 0.58f, h * 0.33f, t)
                    limb(Offset(w * 0.43f, h * 0.34f), Offset(w * 0.50f - armX, armY), w * 0.055f, AccentCyan)
                    limb(Offset(w * 0.57f, h * 0.34f), Offset(w * 0.50f + armX, armY), w * 0.055f, AccentCyan)
                    drawCircle(AccentAmber, w * 0.035f, Offset(w * 0.50f - armX, armY))
                    drawCircle(AccentAmber, w * 0.035f, Offset(w * 0.50f + armX, armY))
                }
                DiagramType.LEG_PRESS -> {
                    drawRoundRect(machineFrame, Offset(w * 0.12f, h * 0.42f), Size(w * 0.30f, h * 0.46f), CornerRadius(10f, 10f))
                    head(w * 0.22f, h * 0.34f)
                    limb(Offset(w * 0.26f, h * 0.42f), Offset(w * 0.38f, h * 0.66f), w * 0.11f)
                    val kneeX = lerp(w * 0.46f, w * 0.62f, t)
                    val kneeY = lerp(h * 0.42f, h * 0.50f, t)
                    val footX = lerp(w * 0.66f, w * 0.82f, t)
                    val footY = lerp(h * 0.36f, h * 0.28f, t)
                    muscleSpot((w * 0.38f + kneeX) / 2f, (h * 0.66f + kneeY) / 2f, w * 0.06f)
                    limb(Offset(w * 0.38f, h * 0.66f), Offset(kneeX, kneeY), w * 0.085f, AccentCyan)
                    limb(Offset(kneeX, kneeY), Offset(footX, footY), w * 0.075f, AccentCyan)
                    drawLine(AccentAmber, Offset(footX + 4f, footY - 14f), Offset(footX + 4f, footY + 14f), 8f, StrokeCap.Round)
                }
                DiagramType.LEG_EXTENSION, DiagramType.LEG_CURL -> {
                    drawRoundRect(machinePad, Offset(w * 0.28f, h * 0.58f), Size(w * 0.32f, h * 0.08f), CornerRadius(6f, 6f))
                    head(w * 0.34f, h * 0.24f)
                    limb(Offset(w * 0.34f, h * 0.33f), Offset(w * 0.34f, h * 0.58f), w * 0.11f)
                    limb(Offset(w * 0.34f, h * 0.58f), Offset(w * 0.58f, h * 0.58f), w * 0.085f)
                    muscleSpot(w * 0.47f, h * 0.58f, w * 0.055f)
                    val ankleX = if (diagramType == DiagramType.LEG_EXTENSION) lerp(w * 0.58f, w * 0.84f, t) else lerp(w * 0.84f, w * 0.52f, t)
                    val ankleY = if (diagramType == DiagramType.LEG_EXTENSION) lerp(h * 0.86f, h * 0.58f, t) else lerp(h * 0.58f, h * 0.86f, t)
                    limb(Offset(w * 0.58f, h * 0.58f), Offset(ankleX, ankleY), w * 0.075f, AccentCyan)
                    drawCircle(AccentAmber, w * 0.036f, Offset(ankleX, ankleY))
                }
                DiagramType.HIP_ABDUCTION -> {
                    head(w * 0.50f, h * 0.20f)
                    limb(Offset(w * 0.50f, h * 0.29f), Offset(w * 0.50f, h * 0.55f), w * 0.12f)
                    muscleSpot(w * 0.44f, h * 0.55f, w * 0.05f)
                    muscleSpot(w * 0.56f, h * 0.55f, w * 0.05f)
                    val spread = lerp(w * 0.07f, w * 0.28f, t)
                    limb(Offset(w * 0.47f, h * 0.55f), Offset(w * 0.50f - spread, h * 0.84f), w * 0.075f, AccentCyan)
                    limb(Offset(w * 0.53f, h * 0.55f), Offset(w * 0.50f + spread, h * 0.84f), w * 0.075f, AccentCyan)
                }
                DiagramType.BICEP_CURL, DiagramType.TRICEP_PUSHDOWN -> {
                    head(w * 0.42f, h * 0.21f)
                    limb(Offset(w * 0.42f, h * 0.30f), Offset(w * 0.42f, h * 0.64f), w * 0.11f)
                    limb(Offset(w * 0.42f, h * 0.64f), Offset(w * 0.42f, h * 0.88f), w * 0.08f)
                    limb(Offset(w * 0.45f, h * 0.35f), Offset(w * 0.50f, h * 0.54f), w * 0.065f)
                    muscleSpot(w * 0.48f, h * 0.44f, w * 0.048f)
                    val handY = if (diagramType == DiagramType.BICEP_CURL) lerp(h * 0.76f, h * 0.32f, t) else lerp(h * 0.40f, h * 0.78f, t)
                    val handX = lerp(w * 0.64f, w * 0.56f, t)
                    limb(Offset(w * 0.50f, h * 0.54f), Offset(handX, handY), w * 0.055f, AccentCyan)
                    drawCircle(AccentAmber, w * 0.035f, Offset(handX, handY))
                }
                DiagramType.CRUNCH_MACHINE -> {
                    drawRoundRect(machinePad, Offset(w * 0.36f, h * 0.62f), Size(w * 0.26f, h * 0.07f), CornerRadius(6f, 6f))
                    val headX = lerp(w * 0.42f, w * 0.62f, t)
                    val headY = lerp(h * 0.24f, h * 0.38f, t)
                    head(headX, headY)
                    muscleSpot(w * 0.48f, h * 0.52f, w * 0.06f)
                    limb(Offset(headX, headY + w * 0.07f), Offset(w * 0.44f, h * 0.62f), w * 0.11f, AccentCyan)
                    limb(Offset(w * 0.44f, h * 0.62f), Offset(w * 0.68f, h * 0.62f), w * 0.08f)
                }
                DiagramType.PLANK -> {
                    head(w * 0.22f, h * 0.44f)
                    muscleSpot(w * 0.52f, h * 0.56f, w * 0.065f)
                    limb(Offset(w * 0.28f, h * 0.48f), Offset(w * 0.78f, h * 0.66f), w * 0.10f, AccentCyan)
                    limb(Offset(w * 0.28f, h * 0.48f), Offset(w * 0.26f, h * 0.74f), w * 0.06f)
                    limb(Offset(w * 0.26f, h * 0.74f), Offset(w * 0.38f, h * 0.74f), w * 0.055f)
                    limb(Offset(w * 0.78f, h * 0.66f), Offset(w * 0.80f, h * 0.76f), w * 0.06f)
                }
                DiagramType.INCLINE_WALK -> {
                    drawLine(machineFrame, Offset(w * 0.12f, h * 0.82f), Offset(w * 0.88f, h * 0.64f), 9f, StrokeCap.Round)
                    head(w * 0.48f, h * 0.22f)
                    limb(Offset(w * 0.48f, h * 0.30f), Offset(w * 0.46f, h * 0.54f), w * 0.10f, AccentGreen)
                    val stride = lerp(-w * 0.12f, w * 0.12f, t)
                    limb(Offset(w * 0.46f, h * 0.54f), Offset(w * 0.46f - stride, h * 0.74f), w * 0.07f, AccentCyan)
                    limb(Offset(w * 0.46f, h * 0.54f), Offset(w * 0.46f + stride, h * 0.72f), w * 0.07f, AccentGreen)
                    muscleSpot(w * 0.46f, h * 0.62f, w * 0.05f)
                }
                DiagramType.BIKE -> {
                    drawCircle(machineFrame, radius = w * 0.16f, center = Offset(w * 0.52f, h * 0.70f), style = Stroke(width = 7f))
                    head(w * 0.38f, h * 0.22f)
                    limb(Offset(w * 0.40f, h * 0.30f), Offset(w * 0.38f, h * 0.58f), w * 0.10f, AccentGreen)
                    limb(Offset(w * 0.40f, h * 0.34f), Offset(w * 0.66f, h * 0.42f), w * 0.055f)
                    val pedalY = lerp(h * 0.62f, h * 0.78f, t)
                    limb(Offset(w * 0.38f, h * 0.58f), Offset(w * 0.52f, pedalY), w * 0.075f, AccentCyan)
                    muscleSpot(w * 0.44f, h * 0.60f, w * 0.05f)
                }
            }
        }
        Text(
            text = "LIVE",
            fontSize = 8.sp,
            color = AccentCyan,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
        )
    }
}

@Composable
fun BodyTapeGuideDiagram(
    highlightPart: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(110.dp, 160.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CardElevated)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bodyColor = TextMuted.copy(alpha = 0.65f)
            drawCircle(bodyColor, radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.12f))
            drawLine(bodyColor, Offset(w * 0.20f, h * 0.24f), Offset(w * 0.80f, h * 0.24f), 7f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.26f, h * 0.24f), Offset(w * 0.34f, h * 0.56f), 6f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.74f, h * 0.24f), Offset(w * 0.66f, h * 0.56f), 6f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.20f, h * 0.24f), Offset(w * 0.14f, h * 0.54f), 6f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.80f, h * 0.24f), Offset(w * 0.86f, h * 0.54f), 6f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.34f, h * 0.56f), Offset(w * 0.28f, h * 0.66f), 6f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.66f, h * 0.56f), Offset(w * 0.72f, h * 0.66f), 6f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.36f, h * 0.66f), Offset(w * 0.36f, h * 0.94f), 7f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.64f, h * 0.66f), Offset(w * 0.64f, h * 0.94f), 7f, StrokeCap.Round)

            val tapeColor = AccentAmber
            when (highlightPart) {
                "어깨" -> drawLine(tapeColor, Offset(w * 0.14f, h * 0.24f), Offset(w * 0.86f, h * 0.24f), 8f, StrokeCap.Round)
                "가슴" -> drawLine(tapeColor, Offset(w * 0.25f, h * 0.34f), Offset(w * 0.75f, h * 0.34f), 8f, StrokeCap.Round)
                "허리" -> drawLine(tapeColor, Offset(w * 0.31f, h * 0.49f), Offset(w * 0.69f, h * 0.49f), 8f, StrokeCap.Round)
                "엉덩이" -> drawLine(tapeColor, Offset(w * 0.26f, h * 0.62f), Offset(w * 0.74f, h * 0.62f), 8f, StrokeCap.Round)
                "팔" -> drawLine(tapeColor, Offset(w * 0.10f, h * 0.38f), Offset(w * 0.24f, h * 0.38f), 8f, StrokeCap.Round)
                "허벅지" -> drawLine(tapeColor, Offset(w * 0.28f, h * 0.75f), Offset(w * 0.44f, h * 0.75f), 8f, StrokeCap.Round)
            }
        }
    }
}
