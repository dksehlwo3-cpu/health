package com.sanggi.shealth.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.model.DiagramType
import com.sanggi.shealth.ui.theme.AccentAmber
import com.sanggi.shealth.ui.theme.AccentCyan
import com.sanggi.shealth.ui.theme.AccentGreen
import com.sanggi.shealth.ui.theme.CardElevated
import com.sanggi.shealth.ui.theme.TextMuted

@Composable
fun ExerciseDiagramBox(
    diagramType: DiagramType,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardElevated)
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val startColor = TextMuted.copy(alpha = 0.55f)
            val endColor = AccentCyan
            val seatColor = Color(0xFF475569)
            val strokeThin = 5f
            val strokeMain = 7f

            fun stickHead(cx: Float, cy: Float, color: Color) {
                drawCircle(color = color, radius = w * 0.08f, center = Offset(cx, cy))
            }

            fun arrow(from: Offset, to: Offset) {
                drawLine(
                    color = AccentAmber,
                    start = from,
                    end = to,
                    strokeWidth = 4f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )
                drawCircle(color = AccentAmber, radius = 5f, center = to)
            }

            when (diagramType) {
                DiagramType.CHEST_PRESS, DiagramType.INCLINE_PRESS -> {
                    // Seat & backrest
                    drawLine(seatColor, Offset(w * 0.25f, h * 0.30f), Offset(w * 0.25f, h * 0.72f), strokeMain, StrokeCap.Round)
                    drawLine(seatColor, Offset(w * 0.25f, h * 0.72f), Offset(w * 0.48f, h * 0.72f), strokeMain, StrokeCap.Round)
                    // Torso & legs
                    stickHead(w * 0.33f, h * 0.27f, endColor)
                    drawLine(endColor, Offset(w * 0.33f, h * 0.36f), Offset(w * 0.33f, h * 0.67f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.33f, h * 0.67f), Offset(w * 0.52f, h * 0.67f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.52f, h * 0.67f), Offset(w * 0.52f, h * 0.88f), strokeMain, StrokeCap.Round)
                    // Start arm (bent)
                    drawLine(startColor, Offset(w * 0.33f, h * 0.42f), Offset(w * 0.42f, h * 0.48f), strokeThin, StrokeCap.Round)
                    // End arm (pushed forward)
                    val endY = if (diagramType == DiagramType.INCLINE_PRESS) h * 0.30f else h * 0.42f
                    drawLine(endColor, Offset(w * 0.33f, h * 0.42f), Offset(w * 0.78f, endY), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.45f, h * 0.45f), Offset(w * 0.78f, endY))
                }
                DiagramType.PEC_DECK -> {
                    stickHead(w * 0.50f, h * 0.20f, endColor)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.65f), strokeMain, StrokeCap.Round)
                    // Start wide arms
                    drawLine(startColor, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.18f, h * 0.40f), strokeThin, StrokeCap.Round)
                    drawLine(startColor, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.82f, h * 0.40f), strokeThin, StrokeCap.Round)
                    // End closed arms
                    drawLine(endColor, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.44f, h * 0.54f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.56f, h * 0.54f), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.20f, h * 0.45f), Offset(w * 0.42f, h * 0.54f))
                    arrow(Offset(w * 0.80f, h * 0.45f), Offset(w * 0.58f, h * 0.54f))
                }
                DiagramType.LAT_PULLDOWN -> {
                    // Top bar
                    drawLine(seatColor, Offset(w * 0.22f, h * 0.14f), Offset(w * 0.78f, h * 0.14f), strokeMain, StrokeCap.Round)
                    stickHead(w * 0.50f, h * 0.34f, endColor)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.42f), Offset(w * 0.50f, h * 0.76f), strokeMain, StrokeCap.Round)
                    // Start arms up
                    drawLine(startColor, Offset(w * 0.50f, h * 0.45f), Offset(w * 0.26f, h * 0.18f), strokeThin, StrokeCap.Round)
                    drawLine(startColor, Offset(w * 0.50f, h * 0.45f), Offset(w * 0.74f, h * 0.18f), strokeThin, StrokeCap.Round)
                    // End arms pulled down to collarbone
                    drawLine(endColor, Offset(w * 0.50f, h * 0.45f), Offset(w * 0.30f, h * 0.50f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.45f), Offset(w * 0.70f, h * 0.50f), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.26f, h * 0.22f), Offset(w * 0.30f, h * 0.48f))
                }
                DiagramType.SEATED_ROW, DiagramType.FACE_PULL -> {
                    stickHead(w * 0.58f, h * 0.26f, endColor)
                    drawLine(endColor, Offset(w * 0.58f, h * 0.34f), Offset(w * 0.58f, h * 0.68f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.58f, h * 0.68f), Offset(w * 0.24f, h * 0.68f), strokeMain, StrokeCap.Round)
                    // Start extended forward
                    val startY = if (diagramType == DiagramType.FACE_PULL) h * 0.28f else h * 0.46f
                    drawLine(startColor, Offset(w * 0.58f, h * 0.40f), Offset(w * 0.22f, startY), strokeThin, StrokeCap.Round)
                    // End pulled back
                    val endY = if (diagramType == DiagramType.FACE_PULL) h * 0.28f else h * 0.46f
                    drawLine(endColor, Offset(w * 0.58f, h * 0.40f), Offset(w * 0.72f, endY), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.24f, startY), Offset(w * 0.54f, endY))
                }
                DiagramType.SHOULDER_PRESS -> {
                    stickHead(w * 0.50f, h * 0.36f, endColor)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.50f, h * 0.78f), strokeMain, StrokeCap.Round)
                    // Start at ear height
                    drawLine(startColor, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.28f, h * 0.40f), strokeThin, StrokeCap.Round)
                    drawLine(startColor, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.72f, h * 0.40f), strokeThin, StrokeCap.Round)
                    // End overhead
                    drawLine(endColor, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.36f, h * 0.16f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.64f, h * 0.16f), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.28f, h * 0.38f), Offset(w * 0.36f, h * 0.16f))
                }
                DiagramType.LATERAL_RAISE -> {
                    stickHead(w * 0.50f, h * 0.22f, endColor)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.76f), strokeMain, StrokeCap.Round)
                    // Start arms down
                    drawLine(startColor, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.40f, h * 0.62f), strokeThin, StrokeCap.Round)
                    drawLine(startColor, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.60f, h * 0.62f), strokeThin, StrokeCap.Round)
                    // End arms out 90 deg
                    drawLine(endColor, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.18f, h * 0.36f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.82f, h * 0.36f), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.36f, h * 0.60f), Offset(w * 0.18f, h * 0.38f))
                    arrow(Offset(w * 0.64f, h * 0.60f), Offset(w * 0.82f, h * 0.38f))
                }
                DiagramType.LEG_PRESS -> {
                    drawLine(seatColor, Offset(w * 0.18f, h * 0.40f), Offset(w * 0.34f, h * 0.74f), strokeMain, StrokeCap.Round)
                    stickHead(w * 0.24f, h * 0.34f, endColor)
                    drawLine(endColor, Offset(w * 0.28f, h * 0.42f), Offset(w * 0.38f, h * 0.68f), strokeMain, StrokeCap.Round)
                    // Start bent knees
                    drawLine(startColor, Offset(w * 0.38f, h * 0.68f), Offset(w * 0.50f, h * 0.44f), strokeThin, StrokeCap.Round)
                    drawLine(startColor, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.66f, h * 0.36f), strokeThin, StrokeCap.Round)
                    // End pushed plate
                    drawLine(endColor, Offset(w * 0.38f, h * 0.68f), Offset(w * 0.80f, h * 0.38f), strokeMain, StrokeCap.Round)
                    drawLine(seatColor, Offset(w * 0.82f, h * 0.24f), Offset(w * 0.82f, h * 0.54f), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.56f, h * 0.42f), Offset(w * 0.78f, h * 0.38f))
                }
                DiagramType.LEG_EXTENSION, DiagramType.LEG_CURL -> {
                    stickHead(w * 0.34f, h * 0.24f, endColor)
                    drawLine(endColor, Offset(w * 0.34f, h * 0.32f), Offset(w * 0.34f, h * 0.62f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.34f, h * 0.62f), Offset(w * 0.58f, h * 0.62f), strokeMain, StrokeCap.Round)
                    if (diagramType == DiagramType.LEG_EXTENSION) {
                        drawLine(startColor, Offset(w * 0.58f, h * 0.62f), Offset(w * 0.58f, h * 0.88f), strokeThin, StrokeCap.Round)
                        drawLine(endColor, Offset(w * 0.58f, h * 0.62f), Offset(w * 0.84f, h * 0.62f), strokeMain, StrokeCap.Round)
                        arrow(Offset(w * 0.60f, h * 0.84f), Offset(w * 0.82f, h * 0.64f))
                    } else {
                        drawLine(startColor, Offset(w * 0.58f, h * 0.62f), Offset(w * 0.82f, h * 0.62f), strokeThin, StrokeCap.Round)
                        drawLine(endColor, Offset(w * 0.58f, h * 0.62f), Offset(w * 0.52f, h * 0.88f), strokeMain, StrokeCap.Round)
                        arrow(Offset(w * 0.80f, h * 0.64f), Offset(w * 0.54f, h * 0.86f))
                    }
                }
                DiagramType.HIP_ABDUCTION -> {
                    stickHead(w * 0.50f, h * 0.22f, endColor)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.56f), strokeMain, StrokeCap.Round)
                    drawLine(startColor, Offset(w * 0.50f, h * 0.56f), Offset(w * 0.44f, h * 0.84f), strokeThin, StrokeCap.Round)
                    drawLine(startColor, Offset(w * 0.50f, h * 0.56f), Offset(w * 0.56f, h * 0.84f), strokeThin, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.56f), Offset(w * 0.22f, h * 0.80f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.50f, h * 0.56f), Offset(w * 0.78f, h * 0.80f), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.42f, h * 0.78f), Offset(w * 0.22f, h * 0.78f))
                    arrow(Offset(w * 0.58f, h * 0.78f), Offset(w * 0.78f, h * 0.78f))
                }
                DiagramType.BICEP_CURL, DiagramType.TRICEP_PUSHDOWN -> {
                    stickHead(w * 0.42f, h * 0.22f, endColor)
                    drawLine(endColor, Offset(w * 0.42f, h * 0.30f), Offset(w * 0.42f, h * 0.74f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.42f, h * 0.36f), Offset(w * 0.48f, h * 0.54f), strokeMain, StrokeCap.Round)
                    if (diagramType == DiagramType.BICEP_CURL) {
                        drawLine(startColor, Offset(w * 0.48f, h * 0.54f), Offset(w * 0.54f, h * 0.78f), strokeThin, StrokeCap.Round)
                        drawLine(endColor, Offset(w * 0.48f, h * 0.54f), Offset(w * 0.56f, h * 0.32f), strokeMain, StrokeCap.Round)
                        arrow(Offset(w * 0.56f, h * 0.74f), Offset(w * 0.58f, h * 0.34f))
                    } else {
                        drawLine(startColor, Offset(w * 0.48f, h * 0.54f), Offset(w * 0.64f, h * 0.42f), strokeThin, StrokeCap.Round)
                        drawLine(endColor, Offset(w * 0.48f, h * 0.54f), Offset(w * 0.52f, h * 0.78f), strokeMain, StrokeCap.Round)
                        arrow(Offset(w * 0.64f, h * 0.44f), Offset(w * 0.54f, h * 0.76f))
                    }
                }
                DiagramType.CRUNCH_MACHINE -> {
                    stickHead(w * 0.44f, h * 0.24f, startColor)
                    drawLine(startColor, Offset(w * 0.44f, h * 0.32f), Offset(w * 0.44f, h * 0.64f), strokeThin, StrokeCap.Round)
                    stickHead(w * 0.62f, h * 0.34f, endColor)
                    drawLine(endColor, Offset(w * 0.60f, h * 0.42f), Offset(w * 0.44f, h * 0.64f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.44f, h * 0.64f), Offset(w * 0.68f, h * 0.64f), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.46f, h * 0.28f), Offset(w * 0.62f, h * 0.38f))
                }
                DiagramType.PLANK -> {
                    drawLine(seatColor, Offset(w * 0.14f, h * 0.72f), Offset(w * 0.86f, h * 0.72f), 4f, StrokeCap.Round)
                    stickHead(w * 0.24f, h * 0.44f, endColor)
                    drawLine(endColor, Offset(w * 0.28f, h * 0.48f), Offset(w * 0.78f, h * 0.64f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.28f, h * 0.48f), Offset(w * 0.26f, h * 0.70f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.26f, h * 0.70f), Offset(w * 0.36f, h * 0.70f), strokeMain, StrokeCap.Round)
                    drawLine(endColor, Offset(w * 0.78f, h * 0.64f), Offset(w * 0.80f, h * 0.72f), strokeMain, StrokeCap.Round)
                }
                DiagramType.INCLINE_WALK -> {
                    // Inclined belt
                    drawLine(seatColor, Offset(w * 0.14f, h * 0.80f), Offset(w * 0.86f, h * 0.64f), 6f, StrokeCap.Round)
                    stickHead(w * 0.50f, h * 0.22f, AccentGreen)
                    drawLine(AccentGreen, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.48f, h * 0.54f), strokeMain, StrokeCap.Round)
                    drawLine(AccentGreen, Offset(w * 0.48f, h * 0.54f), Offset(w * 0.36f, h * 0.74f), strokeMain, StrokeCap.Round)
                    drawLine(AccentGreen, Offset(w * 0.48f, h * 0.54f), Offset(w * 0.62f, h * 0.68f), strokeMain, StrokeCap.Round)
                    arrow(Offset(w * 0.26f, h * 0.68f), Offset(w * 0.74f, h * 0.56f))
                }
                DiagramType.BIKE -> {
                    drawCircle(seatColor, radius = w * 0.16f, center = Offset(w * 0.52f, h * 0.70f), style = Stroke(width = 5f))
                    stickHead(w * 0.40f, h * 0.22f, AccentGreen)
                    drawLine(AccentGreen, Offset(w * 0.42f, h * 0.30f), Offset(w * 0.38f, h * 0.58f), strokeMain, StrokeCap.Round)
                    drawLine(AccentGreen, Offset(w * 0.42f, h * 0.34f), Offset(w * 0.66f, h * 0.42f), strokeMain, StrokeCap.Round)
                    drawLine(AccentGreen, Offset(w * 0.38f, h * 0.58f), Offset(w * 0.52f, h * 0.70f), strokeMain, StrokeCap.Round)
                }
            }
        }
        Text(
            text = "자세 도식",
            fontSize = 9.sp,
            color = TextMuted,
            modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp)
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
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bodyColor = TextMuted.copy(alpha = 0.65f)
            // Head
            drawCircle(bodyColor, radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.12f))
            // Shoulders
            drawLine(bodyColor, Offset(w * 0.20f, h * 0.24f), Offset(w * 0.80f, h * 0.24f), 6f, StrokeCap.Round)
            // Torso outline
            drawLine(bodyColor, Offset(w * 0.26f, h * 0.24f), Offset(w * 0.34f, h * 0.56f), 5f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.74f, h * 0.24f), Offset(w * 0.66f, h * 0.56f), 5f, StrokeCap.Round)
            // Arms
            drawLine(bodyColor, Offset(w * 0.20f, h * 0.24f), Offset(w * 0.14f, h * 0.54f), 5f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.80f, h * 0.24f), Offset(w * 0.86f, h * 0.54f), 5f, StrokeCap.Round)
            // Hips & Legs
            drawLine(bodyColor, Offset(w * 0.34f, h * 0.56f), Offset(w * 0.28f, h * 0.66f), 5f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.66f, h * 0.56f), Offset(w * 0.72f, h * 0.66f), 5f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.36f, h * 0.66f), Offset(w * 0.36f, h * 0.94f), 6f, StrokeCap.Round)
            drawLine(bodyColor, Offset(w * 0.64f, h * 0.66f), Offset(w * 0.64f, h * 0.94f), 6f, StrokeCap.Round)

            val tapeColor = AccentAmber
            when (highlightPart) {
                "어깨" -> drawLine(tapeColor, Offset(w * 0.15f, h * 0.24f), Offset(w * 0.85f, h * 0.24f), 7f, StrokeCap.Round)
                "가슴" -> drawLine(tapeColor, Offset(w * 0.26f, h * 0.34f), Offset(w * 0.74f, h * 0.34f), 7f, StrokeCap.Round)
                "허리" -> drawLine(tapeColor, Offset(w * 0.32f, h * 0.49f), Offset(w * 0.68f, h * 0.49f), 7f, StrokeCap.Round)
                "엉덩이" -> drawLine(tapeColor, Offset(w * 0.27f, h * 0.62f), Offset(w * 0.73f, h * 0.62f), 7f, StrokeCap.Round)
                "팔" -> drawLine(tapeColor, Offset(w * 0.11f, h * 0.38f), Offset(w * 0.24f, h * 0.38f), 7f, StrokeCap.Round)
                "허벅지" -> drawLine(tapeColor, Offset(w * 0.28f, h * 0.75f), Offset(w * 0.44f, h * 0.75f), 7f, StrokeCap.Round)
            }
        }
    }
}
