package com.sanggi.shealth.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.model.DiagramType
import com.sanggi.shealth.ui.theme.BorderSubtle
import com.sanggi.shealth.ui.theme.CardElevated
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ---------------- Data model (filled by MachineGuideData) ----------------

data class GPose(
    val hx: Float, val hy: Float,
    val torso: Float, val uarm: Float, val farm: Float,
    val thigh: Float, val shin: Float, val foot: Float
)

sealed class GShape {
    data class Line(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val w: Float) : GShape()
    data class Rect(val x: Float, val y: Float, val w: Float, val h: Float) : GShape()
    data class Circle(val x: Float, val y: Float, val r: Float) : GShape()
}

sealed class GProp {
    data class Cable(val px: Float, val py: Float) : GProp()
    data class Lever(val px: Float, val py: Float) : GProp()
    object LeverFromKnee : GProp()
    object Handle : GProp()
    data class Plate(val angle: Float, val len: Float) : GProp()
    data class Pad(val seg: String, val f: Float) : GProp()
}

data class GMarker(val x: Float, val y: Float, val label: String)

data class GuideSpec(
    val front: Boolean,
    val verb: String,
    val start: GPose,
    val end: GPose,
    val statics: List<GShape>,
    val props: List<GProp>,
    val markers: List<GMarker>,
    val twoLegs: Boolean,
    val cycle: Boolean,
    val ikArms: Boolean,
    val ikLegs: Boolean
)

// ---------------- Skeleton math (mirrors tools/poses.py) ----------------

private const val B_TORSO = 0.30f
private const val B_UARM = 0.17f
private const val B_FARM = 0.15f
private const val B_THIGH = 0.22f
private const val B_SHIN = 0.21f
private const val B_FOOT = 0.07f
private const val B_HEAD_OFF = 0.09f
private const val B_HEAD_R = 0.055f
private const val B_SH_HALF = 0.11f
private const val B_HIP_HALF = 0.06f

private data class Pt(val x: Float, val y: Float)

private fun add(p: Pt, angleDeg: Float, len: Float): Pt {
    val r = angleDeg * PI.toFloat() / 180f
    return Pt(p.x + cos(r) * len, p.y + sin(r) * len)
}

private fun lerpPt(a: Pt, b: Pt, t: Float) = Pt(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun lerpAngle(a: Float, b: Float, t: Float): Float {
    var d = (b - a + 180f) % 360f
    if (d < 0f) d += 360f
    d -= 180f
    return a + d * t
}

private fun lerpPose(a: GPose, b: GPose, t: Float) = GPose(
    hx = a.hx + (b.hx - a.hx) * t,
    hy = a.hy + (b.hy - a.hy) * t,
    torso = lerpAngle(a.torso, b.torso, t),
    uarm = lerpAngle(a.uarm, b.uarm, t),
    farm = lerpAngle(a.farm, b.farm, t),
    thigh = lerpAngle(a.thigh, b.thigh, t),
    shin = lerpAngle(a.shin, b.shin, t),
    foot = lerpAngle(a.foot, b.foot, t)
)

private class SideJ(
    val hip: Pt, val sh: Pt, val head: Pt,
    var el: Pt, var hand: Pt,
    var kn: Pt, var an: Pt, var toe: Pt
)

private fun sideJoints(p: GPose): SideJ {
    val hip = Pt(p.hx, p.hy)
    val sh = add(hip, p.torso, B_TORSO)
    val head = add(sh, p.torso, B_HEAD_OFF)
    val el = add(sh, p.uarm, B_UARM)
    val hand = add(el, p.farm, B_FARM)
    val kn = add(hip, p.thigh, B_THIGH)
    val an = add(kn, p.shin, B_SHIN)
    val toe = add(an, p.foot, B_FOOT)
    return SideJ(hip, sh, head, el, hand, kn, an, toe)
}

private fun ik2(root: Pt, target: Pt, l1: Float, l2: Float, bend: Float): Pt {
    val dx = target.x - root.x
    val dy = target.y - root.y
    val d = max(1e-6f, min(hypot(dx, dy), l1 + l2 - 1e-4f))
    val base = atan2(dy, dx)
    val cosA = ((l1 * l1 + d * d - l2 * l2) / (2f * l1 * d)).coerceIn(-1f, 1f)
    val a1 = base + bend * acos(cosA)
    return Pt(root.x + cos(a1) * l1, root.y + sin(a1) * l1)
}

private fun bendSign(root: Pt, mid: Pt, tip: Pt): Float {
    val cx = (mid.x - root.x) * (tip.y - root.y) - (mid.y - root.y) * (tip.x - root.x)
    return if (cx > 0f) -1f else 1f
}

private fun towards(from: Pt, to: Pt, len: Float): Pt {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val d = hypot(dx, dy).let { if (it < 1e-6f) 1f else it }
    return Pt(from.x + dx / d * len, from.y + dy / d * len)
}

private fun solveSide(spec: GuideSpec, t: Float): Pair<GPose, SideJ> {
    val pose = lerpPose(spec.start, spec.end, t)
    val j = sideJoints(pose)
    if (spec.ikArms || spec.ikLegs) {
        val js = sideJoints(spec.start)
        val je = sideJoints(spec.end)
        if (spec.ikArms) {
            val target = lerpPt(js.hand, je.hand, t)
            j.el = ik2(j.sh, target, B_UARM, B_FARM, bendSign(js.sh, js.el, js.hand))
            j.hand = towards(j.el, target, B_FARM)
        }
        if (spec.ikLegs) {
            val target = lerpPt(js.an, je.an, t)
            j.kn = ik2(j.hip, target, B_THIGH, B_SHIN, bendSign(js.hip, js.kn, js.an))
            j.an = towards(j.kn, target, B_SHIN)
            j.toe = add(j.an, pose.foot, B_FOOT)
        }
    }
    return pose to j
}

// ---------------- Drawing ----------------

private val ColBody = Color(0xFFE2E8F0)
private val ColFar = Color(0xFF78849A)
private val ColGhost = Color(0xFF38BDF8)
private val ColMachine = Color(0xFF475569)
private val ColLever = Color(0xFF64748B)
private val ColGrip = Color(0xFFF59E0B)
private val ColMarker = Color(0xFF38BDF8)

private class Mapper(val s: Float, val ox: Float) {
    fun o(p: Pt) = Offset(ox + p.x * s, p.y * s)
    fun o(x: Float, y: Float) = Offset(ox + x * s, y * s)
}

private fun DrawScope.limb(m: Mapper, a: Pt, b: Pt, w: Float, c: Color) {
    drawLine(c, m.o(a), m.o(b), strokeWidth = w * m.s, cap = StrokeCap.Round)
}

private fun DrawScope.drawStatics(m: Mapper, spec: GuideSpec) {
    spec.statics.forEach { g ->
        when (g) {
            is GShape.Line -> drawLine(ColMachine, m.o(g.x1, g.y1), m.o(g.x2, g.y2), strokeWidth = g.w * m.s, cap = StrokeCap.Round)
            is GShape.Rect -> drawRoundRect(
                ColMachine, topLeft = m.o(g.x, g.y), size = Size(g.w * m.s, g.h * m.s),
                cornerRadius = CornerRadius(0.015f * m.s, 0.015f * m.s)
            )
            is GShape.Circle -> drawCircle(ColMachine, radius = g.r * m.s, center = m.o(g.x, g.y), style = Stroke(0.012f * m.s))
        }
    }
}

private fun padPoint(seg: String, f: Float, a: Map<String, Pt>): Pt? {
    val pair = when (seg) {
        "shin" -> "kn" to "an"
        "uarm" -> "sh" to "el"
        "thigh" -> "hip" to "kn"
        "hip" -> return a["hip"]
        else -> return null
    }
    val p1 = a[pair.first] ?: return null
    val p2 = a[pair.second] ?: return null
    return lerpPt(p1, p2, f)
}

private fun DrawScope.drawSide(m: Mapper, spec: GuideSpec, t: Float, ghost: Boolean) {
    val (pose, j) = solveSide(spec, t)
    val body = if (ghost) ColGhost.copy(alpha = 0.22f) else ColBody
    if (!ghost) {
        spec.props.forEach { pr ->
            when (pr) {
                is GProp.Cable -> limb(m, Pt(pr.px, pr.py), j.hand, 0.006f, Color(0xFF94A3B8))
                is GProp.Lever -> limb(m, Pt(pr.px, pr.py), j.hand, 0.025f, ColLever)
                is GProp.LeverFromKnee -> limb(m, j.kn, add(j.kn, pose.shin, B_SHIN * 0.85f), 0.02f, ColLever)
                else -> Unit
            }
        }
    }
    if (spec.twoLegs && !ghost) {
        val p2 = lerpPose(spec.start, spec.end, 1f - t)
        val j2 = sideJoints(pose.copy(thigh = p2.thigh, shin = p2.shin, foot = p2.foot))
        limb(m, j2.hip, j2.kn, 0.05f, ColFar)
        limb(m, j2.kn, j2.an, 0.045f, ColFar)
        limb(m, j2.an, j2.toe, 0.03f, ColFar)
    }
    limb(m, j.hip, j.sh, 0.075f, body)
    limb(m, j.hip, j.kn, 0.055f, body)
    limb(m, j.kn, j.an, 0.048f, body)
    limb(m, j.an, j.toe, 0.03f, body)
    limb(m, j.sh, j.el, 0.045f, body)
    limb(m, j.el, j.hand, 0.04f, body)
    drawCircle(body, radius = B_HEAD_R * m.s, center = m.o(j.head))
    if (ghost) return
    val named = mapOf("hip" to j.hip, "sh" to j.sh, "el" to j.el, "kn" to j.kn, "an" to j.an)
    spec.props.forEach { pr ->
        when (pr) {
            is GProp.Handle -> drawCircle(ColGrip, radius = 0.025f * m.s, center = m.o(j.hand))
            is GProp.Plate -> {
                val half = pr.len / 2f
                val a = add(j.an, pr.angle, -half)
                val b = add(j.an, pr.angle, half)
                limb(m, a, b, 0.03f, ColGrip)
            }
            is GProp.Pad -> padPoint(pr.seg, pr.f, named)?.let {
                drawCircle(ColGrip, radius = 0.035f * m.s, center = m.o(it))
            }
            else -> Unit
        }
    }
}

private fun DrawScope.drawFront(m: Mapper, spec: GuideSpec, t: Float, ghost: Boolean) {
    val pose = lerpPose(spec.start, spec.end, t)
    val body = if (ghost) ColGhost.copy(alpha = 0.22f) else ColBody
    val hip = Pt(pose.hx, pose.hy)
    val shc = Pt(hip.x, hip.y - B_TORSO)
    val head = Pt(hip.x, shc.y - B_HEAD_OFF)
    limb(m, hip, shc, 0.10f, body)
    for (sgn in listOf(1f, -1f)) {
        fun mir(a: Float) = if (sgn > 0f) a else 180f - a
        val sh = Pt(shc.x + sgn * B_SH_HALF, shc.y)
        val hp = Pt(hip.x + sgn * B_HIP_HALF, hip.y)
        val el = add(sh, mir(pose.uarm), B_UARM)
        val hand = add(el, mir(pose.farm), B_FARM)
        val kn = add(hp, mir(pose.thigh), B_THIGH)
        val an = add(kn, mir(pose.shin), B_SHIN)
        val toe = add(an, mir(pose.foot), B_FOOT)
        limb(m, sh, shc, 0.05f, body)
        limb(m, hp, hip, 0.05f, body)
        limb(m, hp, kn, 0.055f, body)
        limb(m, kn, an, 0.048f, body)
        limb(m, an, toe, 0.03f, body)
        limb(m, sh, el, 0.045f, body)
        limb(m, el, hand, 0.04f, body)
        if (!ghost) {
            val named = mapOf("hip" to hp, "sh" to sh, "el" to el, "kn" to kn, "an" to an)
            spec.props.forEach { pr ->
                when (pr) {
                    is GProp.Handle -> drawCircle(ColGrip, radius = 0.025f * m.s, center = m.o(hand))
                    is GProp.Pad -> padPoint(pr.seg, pr.f, named)?.let {
                        drawCircle(ColGrip, radius = 0.035f * m.s, center = m.o(it))
                    }
                    else -> Unit
                }
            }
        }
    }
    drawCircle(body, radius = B_HEAD_R * m.s, center = m.o(head))
}

private fun DrawScope.drawMarkers(m: Mapper, spec: GuideSpec) {
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.rgb(4, 19, 30)
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = 0.055f * m.s
        isFakeBoldText = true
    }
    spec.markers.forEach { mk ->
        val c = m.o(mk.x, mk.y)
        drawCircle(ColMarker, radius = 0.045f * m.s, center = c)
        drawContext.canvas.nativeCanvas.drawText(mk.label, c.x, c.y + paint.textSize * 0.36f, paint)
    }
}

private fun easeInOut(x: Float): Float = 0.5f - 0.5f * cos(PI.toFloat() * x.coerceIn(0f, 1f))

/**
 * 기구 사용법 애니메이션. 템포(밀기 1초 · 멈춤 · 돌아오기 2초)에 맞춰 반복하고,
 * 파란 잔상은 '도착 자세', 번호(①②)는 아래 세팅 순서와 연결된다.
 */
@Composable
fun MachineGuideAnimation(
    diagramType: DiagramType,
    modifier: Modifier = Modifier,
    concentricSec: Float = 1f,
    eccentricSec: Float = 2f
) {
    val spec = MachineGuideData.specs[diagramType] ?: return
    val hold = 0.4f
    val rest = 0.6f
    val total = concentricSec + hold + eccentricSec + rest
    val transition = rememberInfiniteTransition(label = "machineGuide")
    val clock by transition.animateFloat(
        initialValue = 0f,
        targetValue = total,
        animationSpec = infiniteRepeatable(
            animation = tween((total * 1000f).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "clock"
    )
    val isometric = spec.verb == "버티기"
    val t: Float
    val label: String
    when {
        spec.cycle -> {
            t = 0.5f - 0.5f * cos(2f * PI.toFloat() * (clock / total) * 2f)
            label = "${spec.verb} · 일정한 속도 유지"
        }
        isometric -> {
            t = 0.5f - 0.5f * cos(2f * PI.toFloat() * (clock / total))
            label = "몸통 일직선 유지 · 숨은 참지 말고 천천히"
        }
        clock < concentricSec -> {
            t = easeInOut(clock / concentricSec)
            label = "① ${spec.verb} (${concentricSec.toInt()}초) · 후~ 내쉬기"
        }
        clock < concentricSec + hold -> {
            t = 1f
            label = "② 잠깐 멈춤 · 근육 조이기"
        }
        clock < concentricSec + hold + eccentricSec -> {
            t = 1f - easeInOut((clock - concentricSec - hold) / eccentricSec)
            label = "③ 천천히 돌아오기 (${eccentricSec.toInt()}초) · 들이마시기"
        }
        else -> {
            t = 0f
            label = "시작 자세"
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.6f)
            .clip(RoundedCornerShape(14.dp))
            .background(CardElevated)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = min(size.height, size.width / 1.6f)
            val m = Mapper(s, (size.width - 1.6f * s) / 2f)
            drawStatics(m, spec)
            if (!spec.cycle && !isometric) {
                if (spec.front) drawFront(m, spec, 1f, ghost = true) else drawSide(m, spec, 1f, ghost = true)
            }
            if (spec.front) drawFront(m, spec, t, ghost = false) else drawSide(m, spec, t, ghost = false)
            drawMarkers(m, spec)
        }
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFDE68A),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xAA0B0E14))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        )
        Text(
            if (spec.front) "정면에서 본 모습" else "옆에서 본 모습",
            fontSize = 9.sp,
            color = Color(0xFF94A3B8),
            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
        )
    }
}
