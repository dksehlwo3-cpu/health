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
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.model.DiagramType
import com.sanggi.shealth.ui.theme.BorderSubtle
import com.sanggi.shealth.ui.theme.CardElevated

private enum class MuscleZone {
    CHEST, UPPER_CHEST, FRONT_DELT, SIDE_DELT, REAR_DELT,
    BICEPS, TRICEPS, ABS, LATS, UPPER_BACK,
    GLUTES, QUADS, HAMSTRINGS, CALVES, HEART
}

private data class MuscleTargetSpec(
    val isBackView: Boolean,
    val labelKo: String,
    val primary: Set<MuscleZone>,
    val secondary: Set<MuscleZone> = emptySet()
)

private fun targetSpecFor(type: DiagramType): MuscleTargetSpec = when (type) {
    DiagramType.CHEST_PRESS -> MuscleTargetSpec(false, "대흉근 · 삼두", setOf(MuscleZone.CHEST), setOf(MuscleZone.FRONT_DELT, MuscleZone.TRICEPS))
    DiagramType.PEC_DECK -> MuscleTargetSpec(false, "대흉근 안쪽", setOf(MuscleZone.CHEST), setOf(MuscleZone.FRONT_DELT))
    DiagramType.INCLINE_PRESS -> MuscleTargetSpec(false, "윗가슴 · 전면어깨", setOf(MuscleZone.UPPER_CHEST), setOf(MuscleZone.CHEST, MuscleZone.FRONT_DELT))
    DiagramType.LAT_PULLDOWN -> MuscleTargetSpec(true, "광배근 · 이두", setOf(MuscleZone.LATS), setOf(MuscleZone.UPPER_BACK, MuscleZone.BICEPS))
    DiagramType.SEATED_ROW -> MuscleTargetSpec(true, "등중앙 · 광배", setOf(MuscleZone.UPPER_BACK, MuscleZone.LATS), setOf(MuscleZone.REAR_DELT))
    DiagramType.SHOULDER_PRESS -> MuscleTargetSpec(false, "전면·측면 삼각근", setOf(MuscleZone.FRONT_DELT, MuscleZone.SIDE_DELT), setOf(MuscleZone.TRICEPS))
    DiagramType.LATERAL_RAISE -> MuscleTargetSpec(false, "측면 삼각근", setOf(MuscleZone.SIDE_DELT), setOf(MuscleZone.UPPER_BACK))
    DiagramType.FACE_PULL -> MuscleTargetSpec(true, "후면어깨 · 승모", setOf(MuscleZone.REAR_DELT, MuscleZone.UPPER_BACK), emptySet())
    DiagramType.LEG_PRESS -> MuscleTargetSpec(false, "대퇴사두 · 둔근", setOf(MuscleZone.QUADS), setOf(MuscleZone.GLUTES, MuscleZone.CALVES))
    DiagramType.LEG_EXTENSION -> MuscleTargetSpec(false, "대퇴사두(앞허벅지)", setOf(MuscleZone.QUADS), emptySet())
    DiagramType.LEG_CURL -> MuscleTargetSpec(true, "햄스트링(뒷허벅지)", setOf(MuscleZone.HAMSTRINGS), setOf(MuscleZone.CALVES))
    DiagramType.HIP_ABDUCTION -> MuscleTargetSpec(true, "중둔근 · 엉덩이", setOf(MuscleZone.GLUTES), emptySet())
    DiagramType.BICEP_CURL -> MuscleTargetSpec(false, "상완이두근", setOf(MuscleZone.BICEPS), emptySet())
    DiagramType.TRICEP_PUSHDOWN -> MuscleTargetSpec(true, "상완삼두근", setOf(MuscleZone.TRICEPS), emptySet())
    DiagramType.CRUNCH_MACHINE -> MuscleTargetSpec(false, "복직근(코어)", setOf(MuscleZone.ABS), emptySet())
    DiagramType.PLANK -> MuscleTargetSpec(false, "코어 전체", setOf(MuscleZone.ABS), setOf(MuscleZone.FRONT_DELT, MuscleZone.QUADS))
    DiagramType.INCLINE_WALK -> MuscleTargetSpec(true, "둔근 · 종아리 · 심폐", setOf(MuscleZone.GLUTES, MuscleZone.CALVES), setOf(MuscleZone.HAMSTRINGS, MuscleZone.HEART))
    DiagramType.BIKE -> MuscleTargetSpec(false, "대퇴사두 · 심폐", setOf(MuscleZone.QUADS, MuscleZone.HEART), setOf(MuscleZone.CALVES))
    DiagramType.CALF_RAISE -> MuscleTargetSpec(true, "종아리(비복근)", setOf(MuscleZone.CALVES), emptySet())
    DiagramType.HIP_THRUST -> MuscleTargetSpec(true, "대둔근 · 햄스트링", setOf(MuscleZone.GLUTES), setOf(MuscleZone.HAMSTRINGS))
    DiagramType.BACK_EXTENSION -> MuscleTargetSpec(true, "척추기립근 · 둔근", setOf(MuscleZone.UPPER_BACK, MuscleZone.GLUTES), setOf(MuscleZone.HAMSTRINGS))
    DiagramType.DEAD_BUG -> MuscleTargetSpec(false, "복부 깊은 코어", setOf(MuscleZone.ABS), emptySet())
    DiagramType.OVERHEAD_TRICEP -> MuscleTargetSpec(true, "삼두 장두", setOf(MuscleZone.TRICEPS), emptySet())
    DiagramType.REVERSE_FLY -> MuscleTargetSpec(true, "후면어깨 · 능형근", setOf(MuscleZone.REAR_DELT), setOf(MuscleZone.UPPER_BACK))
}

@Composable
fun ExerciseDiagramBox(
    diagramType: DiagramType,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "musclePulse")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val spec = targetSpecFor(diagramType)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(CardElevated, Color(0xFF10141D))
                )
            )
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f

            val bodyFill = Color(0xFF283244)
            val bodyStroke = Color(0xFF475569)
            val primaryColor = Color(0xFFEF4444).copy(alpha = pulse)
            val secondaryColor = Color(0xFFF59E0B).copy(alpha = 0.72f)

            fun zoneColor(z: MuscleZone): Color? = when {
                z in spec.primary -> primaryColor
                z in spec.secondary -> secondaryColor
                else -> null
            }

            // Head
            drawCircle(color = bodyFill, radius = w * 0.085f, center = Offset(cx, h * 0.12f))
            drawCircle(color = bodyStroke, radius = w * 0.085f, center = Offset(cx, h * 0.12f), style = Stroke(1.5f))

            // Torso base
            drawRoundRect(
                color = bodyFill,
                topLeft = Offset(cx - w * 0.17f, h * 0.21f),
                size = Size(w * 0.34f, h * 0.30f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            // Arms base
            drawRoundRect(color = bodyFill, topLeft = Offset(cx - w * 0.28f, h * 0.22f), size = Size(w * 0.085f, h * 0.26f), cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = bodyFill, topLeft = Offset(cx + w * 0.195f, h * 0.22f), size = Size(w * 0.085f, h * 0.26f), cornerRadius = CornerRadius(8f, 8f))
            // Legs base
            drawRoundRect(color = bodyFill, topLeft = Offset(cx - w * 0.15f, h * 0.52f), size = Size(w * 0.125f, h * 0.34f), cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = bodyFill, topLeft = Offset(cx + w * 0.025f, h * 0.52f), size = Size(w * 0.125f, h * 0.34f), cornerRadius = CornerRadius(8f, 8f))

            if (!spec.isBackView) {
                zoneColor(MuscleZone.UPPER_CHEST)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.14f, h * 0.22f), Size(w * 0.28f, h * 0.055f), CornerRadius(6f, 6f))
                }
                zoneColor(MuscleZone.CHEST)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.14f, h * 0.25f), Size(w * 0.13f, h * 0.08f), CornerRadius(6f, 6f))
                    drawRoundRect(c, Offset(cx + w * 0.01f, h * 0.25f), Size(w * 0.13f, h * 0.08f), CornerRadius(6f, 6f))
                }
                (zoneColor(MuscleZone.FRONT_DELT) ?: zoneColor(MuscleZone.SIDE_DELT))?.let { c ->
                    drawCircle(c, radius = w * 0.055f, center = Offset(cx - w * 0.22f, h * 0.25f))
                    drawCircle(c, radius = w * 0.055f, center = Offset(cx + w * 0.22f, h * 0.25f))
                }
                zoneColor(MuscleZone.BICEPS)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.275f, h * 0.29f), Size(w * 0.075f, h * 0.10f), CornerRadius(6f, 6f))
                    drawRoundRect(c, Offset(cx + w * 0.20f, h * 0.29f), Size(w * 0.075f, h * 0.10f), CornerRadius(6f, 6f))
                }
                zoneColor(MuscleZone.ABS)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.08f, h * 0.34f), Size(w * 0.16f, h * 0.14f), CornerRadius(6f, 6f))
                }
                zoneColor(MuscleZone.QUADS)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.14f, h * 0.54f), Size(w * 0.11f, h * 0.17f), CornerRadius(6f, 6f))
                    drawRoundRect(c, Offset(cx + w * 0.03f, h * 0.54f), Size(w * 0.11f, h * 0.17f), CornerRadius(6f, 6f))
                }
                zoneColor(MuscleZone.CALVES)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.13f, h * 0.73f), Size(w * 0.09f, h * 0.11f), CornerRadius(5f, 5f))
                    drawRoundRect(c, Offset(cx + w * 0.04f, h * 0.73f), Size(w * 0.09f, h * 0.11f), CornerRadius(5f, 5f))
                }
                zoneColor(MuscleZone.HEART)?.let { c ->
                    drawCircle(c, radius = w * 0.05f, center = Offset(cx + w * 0.04f, h * 0.29f))
                }
            } else {
                zoneColor(MuscleZone.UPPER_BACK)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.13f, h * 0.22f), Size(w * 0.26f, h * 0.10f), CornerRadius(6f, 6f))
                }
                zoneColor(MuscleZone.LATS)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.155f, h * 0.29f), Size(w * 0.13f, h * 0.14f), CornerRadius(6f, 6f))
                    drawRoundRect(c, Offset(cx + w * 0.025f, h * 0.29f), Size(w * 0.13f, h * 0.14f), CornerRadius(6f, 6f))
                }
                zoneColor(MuscleZone.REAR_DELT)?.let { c ->
                    drawCircle(c, radius = w * 0.055f, center = Offset(cx - w * 0.22f, h * 0.25f))
                    drawCircle(c, radius = w * 0.055f, center = Offset(cx + w * 0.22f, h * 0.25f))
                }
                zoneColor(MuscleZone.TRICEPS)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.275f, h * 0.29f), Size(w * 0.075f, h * 0.10f), CornerRadius(6f, 6f))
                    drawRoundRect(c, Offset(cx + w * 0.20f, h * 0.29f), Size(w * 0.075f, h * 0.10f), CornerRadius(6f, 6f))
                }
                zoneColor(MuscleZone.GLUTES)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.14f, h * 0.47f), Size(w * 0.13f, h * 0.08f), CornerRadius(7f, 7f))
                    drawRoundRect(c, Offset(cx + w * 0.01f, h * 0.47f), Size(w * 0.13f, h * 0.08f), CornerRadius(7f, 7f))
                }
                zoneColor(MuscleZone.HAMSTRINGS)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.14f, h * 0.56f), Size(w * 0.11f, h * 0.15f), CornerRadius(6f, 6f))
                    drawRoundRect(c, Offset(cx + w * 0.03f, h * 0.56f), Size(w * 0.11f, h * 0.15f), CornerRadius(6f, 6f))
                }
                zoneColor(MuscleZone.CALVES)?.let { c ->
                    drawRoundRect(c, Offset(cx - w * 0.13f, h * 0.73f), Size(w * 0.09f, h * 0.11f), CornerRadius(5f, 5f))
                    drawRoundRect(c, Offset(cx + w * 0.04f, h * 0.73f), Size(w * 0.09f, h * 0.11f), CornerRadius(5f, 5f))
                }
            }
        }

        Column(modifier = Modifier.align(Alignment.TopStart)) {
            Text(
                text = if (spec.isBackView) "후면" else "전면",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF94A3B8)
            )
        }
        Text(
            text = spec.labelKo,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFCA5A5),
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/** 줄자 측정 위치 안내 (어깨 · 가슴 · 허리 · 엉덩이 · 팔 · 허벅지) */
@Composable
fun BodyTapeGuideDiagram(highlightPart: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 86.dp, height = 130.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CardElevated)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val body = Color(0xFF283244)
            drawCircle(body, radius = w * 0.11f, center = Offset(cx, h * 0.09f))
            drawRoundRect(body, Offset(cx - w * 0.24f, h * 0.18f), Size(w * 0.48f, h * 0.36f), CornerRadius(12f, 12f))
            drawRoundRect(body, Offset(cx - w * 0.38f, h * 0.19f), Size(w * 0.12f, h * 0.30f), CornerRadius(10f, 10f))
            drawRoundRect(body, Offset(cx + w * 0.26f, h * 0.19f), Size(w * 0.12f, h * 0.30f), CornerRadius(10f, 10f))
            drawRoundRect(body, Offset(cx - w * 0.21f, h * 0.53f), Size(w * 0.19f, h * 0.44f), CornerRadius(10f, 10f))
            drawRoundRect(body, Offset(cx + w * 0.02f, h * 0.53f), Size(w * 0.19f, h * 0.44f), CornerRadius(10f, 10f))
            val tape = Color(0xFFF59E0B)
            val dim = Color(0xFF64748B)
            fun band(part: String, y: Float, x1: Float, x2: Float) {
                val c = if (part == highlightPart) tape else dim
                drawLine(c, Offset(x1, y), Offset(x2, y), strokeWidth = if (part == highlightPart) 6f else 2.5f)
            }
            band("어깨", h * 0.20f, cx - w * 0.40f, cx + w * 0.40f)
            band("가슴", h * 0.29f, cx - w * 0.25f, cx + w * 0.25f)
            band("허리", h * 0.43f, cx - w * 0.25f, cx + w * 0.25f)
            band("엉덩이", h * 0.55f, cx - w * 0.25f, cx + w * 0.25f)
            band("팔", h * 0.30f, cx + w * 0.25f, cx + w * 0.39f)
            band("허벅지", h * 0.66f, cx + w * 0.01f, cx + w * 0.22f)
        }
    }
}
