package com.sanggi.shealth.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.MainViewModel
import com.sanggi.shealth.data.ExerciseCatalog
import com.sanggi.shealth.domain.ScienceEngine
import com.sanggi.shealth.domain.Zone2HrInfo
import com.sanggi.shealth.model.ActiveExerciseState
import com.sanggi.shealth.model.ExerciseFeedback
import com.sanggi.shealth.model.MuscleCategory
import com.sanggi.shealth.model.PainArea
import com.sanggi.shealth.model.WeightUnit
import com.sanggi.shealth.ui.components.ConfirmDialog
import com.sanggi.shealth.ui.components.ExerciseDiagramBox
import com.sanggi.shealth.ui.components.GuideSteps
import com.sanggi.shealth.ui.components.MachineGuideAnimation
import com.sanggi.shealth.ui.components.NumberInputDialog
import com.sanggi.shealth.ui.components.SChip
import com.sanggi.shealth.ui.components.rememberNowMillis
import com.sanggi.shealth.ui.theme.AccentAmber
import com.sanggi.shealth.ui.theme.AccentCyan
import com.sanggi.shealth.ui.theme.AccentGreen
import com.sanggi.shealth.ui.theme.AccentRed
import com.sanggi.shealth.ui.theme.BorderSubtle
import com.sanggi.shealth.ui.theme.CardDark
import com.sanggi.shealth.ui.theme.CardElevated
import com.sanggi.shealth.ui.theme.TextMuted
import com.sanggi.shealth.ui.theme.TextPrimary
import com.sanggi.shealth.ui.theme.TextSecondary
import java.io.File

private sealed class WDialog {
    data class Weight(val ex: Int, val set: Int) : WDialog()
    data class Reps(val ex: Int, val set: Int) : WDialog()
    data class UnitPick(val ex: Int) : WDialog()
    data class Step(val ex: Int) : WDialog()
    data class Rest(val ex: Int) : WDialog()
    data class Swap(val ex: Int) : WDialog()
    data class Pain(val ex: Int) : WDialog()
    data class RemoveEx(val ex: Int) : WDialog()
    object AddEx : WDialog()
    object Finish : WDialog()
    object Cancel : WDialog()
}

@Composable
fun WorkoutScreen(vm: MainViewModel) {
    val plan = vm.currentPlan
    val context = LocalContext.current
    val profile = vm.appData.profile
    val zone2 = ScienceEngine.zone2HeartRate(profile.age, profile.arrhythmiaSafe)
    var dialog by remember { mutableStateOf<WDialog?>(null) }
    var showWhy by remember { mutableStateOf(false) }

    if (plan == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("진행 중인 운동이 없습니다", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text("홈에서 시간을 고르거나 바로 시작하세요.", fontSize = 13.sp, color = TextSecondary)
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { vm.startWorkout() },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("오늘 운동 시작하기", color = Color(0xFF04131E), fontWeight = FontWeight.Bold) }
            }
        }
        return
    }

    val now = rememberNowMillis(250L)
    val elapsedSec = ((now - vm.workoutStartMillis) / 1000L).toInt().coerceAtLeast(0)
    val totalSets = plan.exercises.sumOf { it.sets.size }.coerceAtLeast(1)
    val doneSets = plan.exercises.sumOf { ex -> ex.sets.count { it.completed } }
    val anyDone = doneSets > 0
    val todaySec = vm.todayWorkoutSeconds(now)

    Column(modifier = Modifier.fillMaxSize()) {
        // ---------- 상단 고정 헤더 ----------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(plan.splitName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(ScienceEngine.formatClock(elapsedSec), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = AccentCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("오늘 총 ${ScienceEngine.formatDuration(todaySec)}", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Text("$doneSets/$totalSets 세트 · 예상 ${plan.estimatedMin}분", fontSize = 11.sp, color = AccentGreen)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Button(
                        onClick = {
                            val incomplete = plan.exercises.any { e -> e.sets.any { !it.completed } }
                            if (incomplete) dialog = WDialog.Finish else vm.finishWorkout()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) { Text("운동 완료", color = Color(0xFF041C0E), fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    TextButton(onClick = { dialog = WDialog.Cancel }) { Text("취소", color = TextMuted, fontSize = 12.sp) }
                }
            }
            LinearProgressIndicator(
                progress = { doneSets.toFloat() / totalSets.toFloat() },
                color = AccentGreen,
                trackColor = CardElevated,
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
            )

            // ---------- 휴식 타이머 ----------
            val restRemainMs = vm.restEndMillis - now
            if (vm.restEndMillis > 0L && restRemainMs > 0L) {
                val remainSec = ((restRemainMs + 999L) / 1000L).toInt()
                val frac = if (vm.restTotalSec > 0) (restRemainMs / 1000f / vm.restTotalSec).coerceIn(0f, 1f) else 0f
                val urgent = remainSec <= 5
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background((if (urgent) AccentAmber else AccentCyan).copy(alpha = 0.16f))
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, null, tint = if (urgent) AccentAmber else AccentCyan, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            ScienceEngine.formatClock(remainSec),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (urgent) AccentAmber else AccentCyan
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("휴식 중", fontSize = 11.sp, color = TextSecondary)
                            Text(vm.restTargetName, fontSize = 11.sp, color = TextPrimary, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { frac },
                        color = if (urgent) AccentAmber else AccentCyan,
                        trackColor = CardElevated,
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RestBtn("-15초", Modifier.weight(1f)) { vm.adjustRestTimer(-15) }
                        RestBtn("+15초", Modifier.weight(1f)) { vm.adjustRestTimer(15) }
                        RestBtn("+30초", Modifier.weight(1f)) { vm.adjustRestTimer(30) }
                        RestBtn("건너뛰기", Modifier.weight(1.3f), AccentAmber) { vm.skipRestTimer() }
                    }
                    Text(
                        "화면을 꺼도, 유튜브를 봐도 끝나면 이어폰으로 알려드려요 (${profile.restAlertMode.label})",
                        fontSize = 10.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!anyDone) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        ScienceEngine.programFor(profile.weeklyTargetDays).keys.forEachIndexed { idx, key ->
                            val label = ScienceEngine.templates[key]?.short ?: key
                            SChip(label, selected = plan.templateKey == key) { vm.switchSplitInWorkout(idx) }
                        }
                    }
                }
            }
            if (plan.deloadReason != null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentAmber.copy(alpha = 0.15f))
                            .padding(12.dp)
                    ) { Text(plan.deloadReason, fontSize = 12.sp, color = AccentAmber) }
                }
            }
            if (plan.rationale.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardDark)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            .clickable { showWhy = !showWhy }
                            .padding(12.dp)
                    ) {
                        Text(
                            if (showWhy) "왜 이 루틴인가요? ▲" else "왜 이 루틴인가요? ▼  (${plan.subtitle})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentCyan
                        )
                        if (showWhy) {
                            Spacer(Modifier.height(6.dp))
                            plan.rationale.forEach { line ->
                                Text("• $line", fontSize = 11.sp, color = TextSecondary, lineHeight = 16.sp)
                            }
                        }
                    }
                }
            }

            itemsIndexed(plan.exercises, key = { idx, e -> "${idx}_${e.exercise.id}" }) { exIdx, exState ->
                val isFirstTime = vm.appData.exerciseProgress[exState.exercise.id] == null
                val firstOpenIdx = plan.exercises.indexOfFirst { e -> e.sets.any { !it.completed } }
                ExerciseActiveCard(
                    exState = exState,
                    previous = vm.lastSetsFor(exState.exercise.id),
                    index = exIdx,
                    count = plan.exercises.size,
                    zone2 = zone2,
                    guideInitiallyOpen = isFirstTime && exIdx == firstOpenIdx,
                    savedPhotoPath = vm.appData.machinePhotoPaths[exState.exercise.id],
                    onToggleSet = { setIdx -> vm.toggleSetCompleted(exIdx, setIdx) },
                    onAdjustWeight = { setIdx, d -> vm.adjustSetWeight(exIdx, setIdx, d) },
                    onAdjustReps = { setIdx, d -> vm.adjustSetReps(exIdx, setIdx, d) },
                    onTapWeight = { setIdx -> dialog = WDialog.Weight(exIdx, setIdx) },
                    onTapReps = { setIdx -> dialog = WDialog.Reps(exIdx, setIdx) },
                    onUnitClick = { dialog = WDialog.UnitPick(exIdx) },
                    onStepClick = { dialog = WDialog.Step(exIdx) },
                    onRestClick = { dialog = WDialog.Rest(exIdx) },
                    onAddSet = { vm.addSet(exIdx) },
                    onRemoveSet = { vm.removeSet(exIdx) },
                    onMoveUp = { vm.moveExercise(exIdx, -1) },
                    onMoveDown = { vm.moveExercise(exIdx, 1) },
                    onRemove = { dialog = WDialog.RemoveEx(exIdx) },
                    onSwapClick = { dialog = WDialog.Swap(exIdx) },
                    onFeedbackClick = { fb ->
                        if (fb == ExerciseFeedback.PAIN) dialog = WDialog.Pain(exIdx) else vm.setExerciseFeedback(exIdx, fb)
                    },
                    onYoutubeClick = {
                        val q = Uri.encode("${exState.exercise.nameKo} 사용법 자세")
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$q"))
                        runCatching { context.startActivity(intent) }
                    }
                )
            }

            item {
                OutlinedButton(
                    onClick = { dialog = WDialog.AddEx },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, tint = AccentCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("운동 추가", color = AccentCyan, fontWeight = FontWeight.Bold)
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    // ---------------- 다이얼로그 ----------------
    when (val d = dialog) {
        null -> Unit
        is WDialog.Weight -> {
            val e = plan.exercises.getOrNull(d.ex)
            val st = e?.sets?.getOrNull(d.set)
            if (e == null || st == null) dialog = null else {
                NumberInputDialog(
                    title = "${e.exercise.nameKo} 무게",
                    initial = ScienceEngine.formatKg(st.weight),
                    suffix = e.unit.label,
                    allowDecimal = true,
                    helper = if (e.unit == WeightUnit.STACK) "기구 핀을 꽂은 칸 번호를 적으세요." else "기구에 적힌 숫자 그대로 입력하세요. 단위가 다르면 카드의 '단위'를 바꾸세요.",
                    onDismiss = { dialog = null },
                    onConfirm = { v -> vm.setSetWeight(d.ex, d.set, v); dialog = null }
                )
            }
        }
        is WDialog.Reps -> {
            val e = plan.exercises.getOrNull(d.ex)
            val st = e?.sets?.getOrNull(d.set)
            if (e == null || st == null) dialog = null else {
                NumberInputDialog(
                    title = "${e.exercise.nameKo} ${if (e.exercise.isCardio) "시간" else "횟수"}",
                    initial = st.reps.toString(),
                    suffix = repUnit(e),
                    allowDecimal = false,
                    onDismiss = { dialog = null },
                    onConfirm = { v -> vm.setSetReps(d.ex, d.set, v.toInt()); dialog = null }
                )
            }
        }
        is WDialog.UnitPick -> {
            val e = plan.exercises.getOrNull(d.ex)
            if (e == null) dialog = null else {
                AlertDialog(
                    onDismissRequest = { dialog = null },
                    containerColor = CardDark,
                    title = { Text("이 기구의 무게 단위", color = TextPrimary, fontSize = 16.sp) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("헬스장 기구에 적힌 단위를 고르세요. 이 기구는 다음에도 이 단위로 기억해요.", fontSize = 12.sp, color = TextSecondary)
                            OptionRow("kg (킬로그램)", "대부분의 국내 기구", e.unit == WeightUnit.KG) { vm.changeExerciseUnit(d.ex, WeightUnit.KG); dialog = null }
                            OptionRow("lb (파운드)", "해머스트렝스·라이프피트니스 등 수입 기구 (1lb ≈ 0.45kg)", e.unit == WeightUnit.LB) { vm.changeExerciseUnit(d.ex, WeightUnit.LB); dialog = null }
                            OptionRow("칸 (핀 번호)", "숫자 없이 1·2·3… 칸만 있는 기구", e.unit == WeightUnit.STACK) { vm.changeExerciseUnit(d.ex, WeightUnit.STACK); dialog = null }
                        }
                    },
                    confirmButton = { TextButton(onClick = { dialog = null }) { Text("닫기", color = TextSecondary) } }
                )
            }
        }
        is WDialog.Step -> {
            val e = plan.exercises.getOrNull(d.ex)
            if (e == null) dialog = null else {
                var custom by remember(d) { mutableStateOf(false) }
                if (custom) {
                    NumberInputDialog(
                        title = "무게 한 칸(눈금) 직접 입력",
                        initial = ScienceEngine.formatKg(e.step),
                        suffix = e.unit.label,
                        allowDecimal = true,
                        helper = "+/- 버튼을 누를 때마다 바뀌는 양이에요. 기구 무게판 간격을 보고 적으세요.",
                        onDismiss = { dialog = null },
                        onConfirm = { v -> if (v > 0f) vm.changeExerciseStep(d.ex, v); dialog = null }
                    )
                } else {
                    val options = when (e.unit) {
                        WeightUnit.KG -> listOf(1f, 1.25f, 2f, 2.5f, 4.5f, 5f, 7f, 10f)
                        WeightUnit.LB -> listOf(2.5f, 5f, 7.5f, 10f, 12.5f, 15f, 20f)
                        WeightUnit.STACK -> listOf(0.5f, 1f)
                    }
                    AlertDialog(
                        onDismissRequest = { dialog = null },
                        containerColor = CardDark,
                        title = { Text("+/- 한 번에 바뀌는 무게", color = TextPrimary, fontSize = 16.sp) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("기구 무게판(스택) 한 장 간격에 맞추면 정확해요.", fontSize = 12.sp, color = TextSecondary)
                                options.chunked(4).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        row.forEach { o ->
                                            SChip("${ScienceEngine.formatKg(o)}${e.unit.label}", selected = o == e.step) {
                                                vm.changeExerciseStep(d.ex, o); dialog = null
                                            }
                                        }
                                    }
                                }
                                SChip("직접 입력…", color = AccentAmber) { custom = true }
                            }
                        },
                        confirmButton = { TextButton(onClick = { dialog = null }) { Text("닫기", color = TextSecondary) } }
                    )
                }
            }
        }
        is WDialog.Rest -> {
            val e = plan.exercises.getOrNull(d.ex)
            if (e == null) dialog = null else {
                RestPickerDialog(
                    title = "${e.exercise.nameKo} 휴식 시간",
                    current = e.restSec,
                    onDismiss = { dialog = null },
                    onConfirm = { sec, keep -> vm.changeExerciseRest(d.ex, sec, keep); dialog = null }
                )
            }
        }
        is WDialog.Swap -> {
            val e = plan.exercises.getOrNull(d.ex)
            if (e == null) dialog = null else {
                val currentEx = e.exercise
                val alts = currentEx.alternativeIds.mapNotNull { ExerciseCatalog.byId(it) }
                val sameCategory = ExerciseCatalog.all.filter { it.category == currentEx.category && it.id != currentEx.id }
                val options = (alts + sameCategory).distinctBy { it.id }
                ExercisePickerDialog(
                    title = "기구 교체 (${currentEx.nameKo})",
                    subtitle = "헬스장에 없거나 다른 사람이 쓰고 있다면 대체 종목을 고르세요.",
                    options = options,
                    painAreas = profile.painAreas,
                    onDismiss = { dialog = null },
                    onPick = { vm.swapExercise(d.ex, it); dialog = null }
                )
            }
        }
        is WDialog.AddEx -> {
            ExercisePickerDialog(
                title = "운동 추가",
                subtitle = "오늘 루틴 맨 아래에 추가돼요.",
                options = ExerciseCatalog.all.sortedBy { it.category.ordinal },
                painAreas = profile.painAreas,
                onDismiss = { dialog = null },
                onPick = { vm.addExercise(it); dialog = null }
            )
        }
        is WDialog.Pain -> {
            AlertDialog(
                onDismissRequest = { dialog = null },
                containerColor = CardDark,
                title = { Text("어느 부위가 불편하셨나요?", color = TextPrimary, fontSize = 16.sp) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("선택하시면 주의 부위에 등록되어 다음부터 안전한 기구로 자동 대체됩니다. 통증이 계속되면 운동을 멈추고 전문가와 상담하세요.", fontSize = 12.sp, color = TextSecondary)
                        PainArea.entries.forEach { area ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CardElevated)
                                    .clickable { vm.setExerciseFeedback(d.ex, ExerciseFeedback.PAIN, area); dialog = null }
                                    .padding(12.dp)
                            ) { Text(area.label, color = AccentAmber, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("취소", color = TextSecondary) } }
            )
        }
        is WDialog.RemoveEx -> {
            val e = plan.exercises.getOrNull(d.ex)
            if (e == null) dialog = null else {
                ConfirmDialog(
                    title = "운동 빼기",
                    message = "'${e.exercise.nameKo}'을(를) 오늘 루틴에서 뺄까요?",
                    confirmText = "빼기",
                    confirmColor = AccentRed,
                    onDismiss = { dialog = null },
                    onConfirm = { vm.removeExercise(d.ex); dialog = null }
                )
            }
        }
        is WDialog.Finish -> {
            ConfirmDialog(
                title = "운동을 마칠까요?",
                message = "아직 안 한 세트가 있어요. 완료(✓)한 세트만 기록돼요.\n오늘 운동 시간: ${ScienceEngine.formatDuration(elapsedSec)}",
                confirmText = "완료하고 저장",
                confirmColor = AccentGreen,
                onDismiss = { dialog = null },
                onConfirm = { dialog = null; vm.finishWorkout() }
            )
        }
        is WDialog.Cancel -> {
            ConfirmDialog(
                title = "운동 취소",
                message = if (anyDone) "완료한 ${doneSets}세트가 기록되지 않고 사라져요. 정말 취소할까요?" else "오늘 운동을 취소할까요?",
                confirmText = "기록 없이 취소",
                confirmColor = AccentRed,
                onDismiss = { dialog = null },
                onConfirm = { dialog = null; vm.cancelWorkout() }
            )
        }
    }
}

private fun repUnit(e: ActiveExerciseState): String = when {
    e.exercise.isCardio -> "분"
    e.exercise.id == "forearm_plank" -> "초"
    else -> "회"
}

@Composable
private fun RestBtn(label: String, modifier: Modifier, color: Color = TextPrimary, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(CardElevated)
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, fontSize = 12.sp, color = color, fontWeight = FontWeight.Bold) }
}

@Composable
private fun OptionRow(title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AccentCyan.copy(alpha = 0.18f) else CardElevated)
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (selected) AccentCyan else TextPrimary)
        Text(desc, fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
fun RestPickerDialog(
    title: String,
    current: Int,
    showRemember: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (Int, Boolean) -> Unit
) {
    var sec by remember { mutableStateOf(current) }
    var keepForExercise by remember { mutableStateOf(true) }
    var customText by remember { mutableStateOf("") }
    val presets = listOf(30, 45, 60, 75, 90, 120, 150, 180, 240)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = { Text(title, color = TextPrimary, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ScienceEngine.formatClock(sec), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = AccentCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SChip("-15초") { sec = (sec - 15).coerceAtLeast(10) }
                    SChip("+15초") { sec = (sec + 15).coerceAtMost(600) }
                }
                presets.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { p ->
                            SChip(if (p < 60) "${p}초" else if (p % 60 == 0) "${p / 60}분" else "${p / 60}분 ${p % 60}초", selected = p == sec) { sec = p }
                        }
                    }
                }
                OutlinedTextField(
                    value = customText,
                    onValueChange = { v ->
                        customText = v.filter { it.isDigit() }.take(3)
                        customText.toIntOrNull()?.let { sec = it.coerceIn(10, 600) }
                    },
                    singleLine = true,
                    label = { Text("직접 입력 (초)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showRemember) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { keepForExercise = !keepForExercise }) {
                        Checkbox(checked = keepForExercise, onCheckedChange = { keepForExercise = it }, colors = CheckboxDefaults.colors(checkedColor = AccentCyan))
                        Text("이 기구는 다음에도 이 휴식 시간 사용", fontSize = 12.sp, color = TextSecondary)
                    }
                }
                Text("근비대 60~120초 · 무거운 복합운동 2~3분 · 체지방 감량 45~75초가 일반적이에요.", fontSize = 10.sp, color = TextMuted)
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(sec, keepForExercise) }, colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)) {
                Text("적용", color = Color(0xFF04131E), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소", color = TextSecondary) } }
    )
}

@Composable
private fun ExercisePickerDialog(
    title: String,
    subtitle: String,
    options: List<com.sanggi.shealth.model.Exercise>,
    painAreas: Set<PainArea>,
    onDismiss: () -> Unit,
    onPick: (com.sanggi.shealth.model.Exercise) -> Unit
) {
    var filter by remember { mutableStateOf<MuscleCategory?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = { Text(title, color = TextPrimary, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(subtitle, fontSize = 12.sp, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    SChip("전체", selected = filter == null) { filter = null }
                    MuscleCategory.entries.forEach { c -> SChip(c.label, selected = filter == c) { filter = c } }
                }
                Column(
                    modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.filter { filter == null || it.category == filter }.forEach { alt ->
                        val caution = alt.cautionFor.filter { it in painAreas }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardElevated)
                                .clickable { onPick(alt) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExerciseDiagramBox(alt.diagramType, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alt.nameKo, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Text("${alt.category.label} · ${alt.equipmentType.label}", fontSize = 11.sp, color = AccentCyan)
                                if (caution.isNotEmpty()) Text("${caution.joinToString { it.label }} 주의", fontSize = 10.sp, color = AccentAmber)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("닫기", color = TextSecondary) } }
    )
}

@Composable
private fun ExerciseActiveCard(
    exState: ActiveExerciseState,
    previous: Pair<List<com.sanggi.shealth.model.SetLog>, WeightUnit>?,
    index: Int,
    count: Int,
    zone2: Zone2HrInfo,
    guideInitiallyOpen: Boolean,
    savedPhotoPath: String?,
    onToggleSet: (Int) -> Unit,
    onAdjustWeight: (Int, Int) -> Unit,
    onAdjustReps: (Int, Int) -> Unit,
    onTapWeight: (Int) -> Unit,
    onTapReps: (Int) -> Unit,
    onUnitClick: () -> Unit,
    onStepClick: () -> Unit,
    onRestClick: () -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onSwapClick: () -> Unit,
    onFeedbackClick: (ExerciseFeedback) -> Unit,
    onYoutubeClick: () -> Unit
) {
    val ex = exState.exercise
    var showGuide by remember(ex.id) { mutableStateOf(guideInitiallyOpen) }
    val weighted = ScienceEngine.isWeighted(ex)
    val allDone = exState.sets.isNotEmpty() && exState.sets.all { it.completed }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, if (allDone) AccentGreen.copy(alpha = 0.6f) else BorderSubtle, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // 제목 줄
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    if (exState.swappedFromName != null) {
                        Text("${exState.swappedFromName}에서 교체됨", fontSize = 11.sp, color = AccentAmber)
                    }
                    Text("${index + 1}. ${ex.nameKo}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (allDone) AccentGreen else TextPrimary)
                    Text("${ex.category.label} · ${ex.equipmentType.label} · 목표 ${exState.targetRepMin}${if (exState.targetRepMax != exState.targetRepMin) "~${exState.targetRepMax}" else ""}${repUnit(exState)}", fontSize = 12.sp, color = AccentCyan)
                    if (exState.weightHint.isNotBlank()) Text(exState.weightHint, fontSize = 11.sp, color = AccentGreen, lineHeight = 15.sp)
                }
                ExerciseDiagramBox(diagramType = ex.diagramType, modifier = Modifier.size(64.dp))
            }

            // 도구 줄: 사용법 / 교체 / 순서 / 삭제
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                SChip(if (showGuide) "사용법 접기 ▲" else "기구 사용법 ▼", selected = showGuide, color = AccentAmber) { showGuide = !showGuide }
                SmallIconChip(Icons.Rounded.SwapHoriz, "교체", onSwapClick)
                if (index > 0) SmallIconChip(Icons.Rounded.KeyboardArrowUp, "위로", onMoveUp)
                if (index < count - 1) SmallIconChip(Icons.Rounded.KeyboardArrowDown, "아래로", onMoveDown)
                SmallIconChip(Icons.Rounded.Delete, "빼기", onRemove)
            }

            if (showGuide) {
                Spacer(Modifier.height(10.dp))
                MachineGuideAnimation(diagramType = ex.diagramType)
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardElevated)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("세팅 순서 (그림의 번호)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    GuideSteps.forType(ex.diagramType).forEach { line ->
                        Text(line, fontSize = 12.sp, color = TextPrimary, lineHeight = 17.sp)
                    }
                    Text("TIP: ${ex.setupTipKo}", fontSize = 11.sp, color = AccentCyan, lineHeight = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("동작 · 템포: ${ex.tempoGuide}", fontSize = 11.sp, color = AccentCyan, fontWeight = FontWeight.SemiBold)
                    Text("호흡법: ${ex.breathingGuide}", fontSize = 11.sp, color = AccentGreen, fontWeight = FontWeight.SemiBold)
                    Text("주의점: ${ex.mistakeGuide}", fontSize = 11.sp, color = AccentAmber)
                    ex.formCues.forEach { cue -> Text(cue, fontSize = 11.sp, color = TextSecondary, lineHeight = 16.sp) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentRed.copy(alpha = 0.16f))
                                .clickable { onYoutubeClick() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayCircle, null, tint = AccentRed, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("유튜브 영상으로 보기", fontSize = 11.sp, color = AccentRed, fontWeight = FontWeight.SemiBold)
                        }
                        if (savedPhotoPath != null && File(savedPhotoPath).exists()) {
                            val bmp = remember(savedPhotoPath) { runCatching { BitmapFactory.decodeFile(savedPhotoPath) }.getOrNull() }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "내 기구 사진",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                }
            }

            if (ex.isCardio) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentGreen.copy(alpha = 0.12f))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Favorite, null, tint = AccentGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("목표 심박수: ${zone2.minBpm} ~ ${zone2.maxBpm} bpm", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AccentGreen)
                        Text(zone2.guideText, fontSize = 11.sp, color = TextSecondary)
                    }
                }
            }

            // 단위 · 눈금 · 휴식
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                if (weighted) {
                    SChip("단위 ${exState.unit.label} ▾", selected = true, onClick = onUnitClick)
                    SChip("한 칸 ${ScienceEngine.formatKg(exState.step)}${exState.unit.label} ▾", onClick = onStepClick)
                }
                if (!ex.isCardio) SChip("휴식 ${ScienceEngine.formatClock(exState.restSec)} ▾", selected = true, color = AccentGreen, onClick = onRestClick)
            }

            // 세트 표
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                Text("세트", fontSize = 10.sp, color = TextMuted, modifier = Modifier.width(38.dp))
                if (weighted) Text("무게 (탭해서 입력)", fontSize = 10.sp, color = TextMuted, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                Text(if (ex.isCardio) "시간" else "횟수", fontSize = 10.sp, color = TextMuted, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(Modifier.width(44.dp))
            }
            Spacer(Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                var workNo = 0
                exState.sets.forEachIndexed { idx, setLog ->
                    if (!setLog.isWarmup) workNo++
                    val label = if (setLog.isWarmup) "W" else "$workNo"
                    val prevSet = if (setLog.isWarmup) null else previous?.first?.getOrNull(workNo - 1)
                    Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    setLog.completed -> AccentGreen.copy(alpha = 0.14f)
                                    setLog.isWarmup -> AccentAmber.copy(alpha = 0.08f)
                                    else -> CardElevated
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                setLog.completed -> AccentGreen
                                setLog.isWarmup -> AccentAmber
                                else -> TextSecondary
                            },
                            modifier = Modifier.width(30.dp),
                            textAlign = TextAlign.Center
                        )
                        if (weighted) {
                            Row(
                                modifier = Modifier.weight(1.2f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                StepBtn("−") { onAdjustWeight(idx, -1) }
                                Text(
                                    ScienceEngine.formatWeight(setLog.weight, exState.unit),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onTapWeight(idx) }
                                        .padding(vertical = 6.dp)
                                )
                                StepBtn("+") { onAdjustWeight(idx, 1) }
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            StepBtn("−") { onAdjustReps(idx, -1) }
                            Text(
                                "${setLog.reps}${repUnit(exState)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onTapReps(idx) }
                                    .padding(vertical = 6.dp)
                            )
                            StepBtn("+") { onAdjustReps(idx, 1) }
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (setLog.completed) AccentGreen else Color(0xFF283244))
                                .clickable { onToggleSet(idx) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "세트 완료",
                                tint = if (setLog.completed) Color(0xFF041C0E) else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    if (prevSet != null && !setLog.completed) {
                        val pu = previous?.second ?: exState.unit
                        val prevText = if (weighted) "지난번 ${ScienceEngine.formatWeight(prevSet.weight, pu)} × ${prevSet.reps}" else "지난번 ${prevSet.reps}${repUnit(exState)}"
                        Text(prevText, fontSize = 10.sp, color = TextMuted, modifier = Modifier.padding(start = 40.dp, top = 1.dp))
                    }
                    }
                }
            }
            if (weighted && exState.sets.count { !it.isWarmup } > 1) {
                Text("1세트 무게를 바꾸면 아래 세트도 같이 바뀌어요. 무게가 달라질 때만 그 세트를 고치세요.", fontSize = 10.sp, color = TextMuted, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SChip("세트 +", onClick = onAddSet)
                SChip("세트 −", onClick = onRemoveSet)
            }

            if (!ex.isCardio) {
                Spacer(Modifier.height(10.dp))
                Text("이 운동 어땠나요? (다음 무게 추천에 반영)", fontSize = 10.sp, color = TextMuted)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseFeedback.entries.forEach { fb ->
                        val sel = exState.feedback == fb
                        val color = when (fb) {
                            ExerciseFeedback.GOOD -> AccentGreen
                            ExerciseFeedback.TOO_HEAVY -> AccentAmber
                            ExerciseFeedback.PAIN -> AccentRed
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) color.copy(alpha = 0.22f) else CardElevated)
                                .border(1.dp, if (sel) color else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { onFeedbackClick(fb) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(fb.label, fontSize = 11.sp, color = if (sel) color else TextSecondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallIconChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(CardElevated)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
private fun StepBtn(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF283244))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}
