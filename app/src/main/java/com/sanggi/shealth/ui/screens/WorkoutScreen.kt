package com.sanggi.shealth.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.MainViewModel
import com.sanggi.shealth.data.ExerciseCatalog
import com.sanggi.shealth.domain.ScienceEngine
import com.sanggi.shealth.domain.Zone2HrInfo
import com.sanggi.shealth.model.ActiveExerciseState
import com.sanggi.shealth.model.ExerciseFeedback
import com.sanggi.shealth.model.PainArea
import com.sanggi.shealth.ui.components.ExerciseDiagramBox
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

@Composable
fun WorkoutScreen(vm: MainViewModel) {
    val plan = vm.currentPlan
    val context = LocalContext.current
    val profile = vm.appData.profile
    val zone2 = ScienceEngine.zone2HeartRate(profile.age, profile.arrhythmiaSafe)

    var swapTargetIdx by remember { mutableStateOf<Int?>(null) }
    var painPromptIdx by remember { mutableStateOf<Int?>(null) }

    if (plan == null) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("진행 중인 운동이 없습니다", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text("오늘 순서에 맞는 과학적 루틴을 바로 시작할 수 있어요.", fontSize = 13.sp, color = TextSecondary)
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { vm.startWorkout() },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("오늘 운동 시작하기", color = Color(0xFF04131E), fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val totalSets = plan.exercises.sumOf { it.sets.size }.coerceAtLeast(1)
    val doneSets = plan.exercises.sumOf { ex -> ex.sets.count { it.completed } }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(plan.splitName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("${plan.subtitle} · $doneSets/$totalSets 세트", fontSize = 11.sp, color = AccentCyan)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { vm.cancelWorkout() }) {
                        Text("취소", color = TextMuted, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { vm.finishWorkout() },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("운동 완료", color = Color(0xFF041C0E), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { doneSets.toFloat() / totalSets.toFloat() },
                color = AccentGreen,
                trackColor = CardElevated,
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
            )

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("밀기", "당기기", "하체", "전신").forEachIndexed { idx, label ->
                    val sel = plan.splitIndex == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) AccentCyan.copy(alpha = 0.22f) else CardElevated)
                            .clickable { vm.switchSplitInWorkout(idx) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(label, fontSize = 11.sp, color = if (sel) AccentCyan else TextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (vm.restRemainingSec > 0) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentCyan.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        val m = vm.restRemainingSec / 60
                        val s = vm.restRemainingSec % 60
                        Text("휴식 ${m}:${String.format("%02d", s)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "+15초",
                            fontSize = 12.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardElevated)
                                .clickable { vm.adjustRestTimer(15) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                        Text(
                            "건너뛰기",
                            fontSize = 12.sp,
                            color = AccentAmber,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardElevated)
                                .clickable { vm.skipRestTimer() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (plan.deloadReason != null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentAmber.copy(alpha = 0.15f))
                            .padding(12.dp)
                    ) {
                        Text(plan.deloadReason, fontSize = 12.sp, color = AccentAmber)
                    }
                }
            }

            itemsIndexed(plan.exercises) { exIdx, exState ->
                ExerciseActiveCard(
                    exState = exState,
                    zone2 = zone2,
                    savedPhotoPath = vm.appData.machinePhotoPaths[exState.exercise.id],
                    onToggleSet = { setIdx -> vm.toggleSetCompleted(exIdx, setIdx) },
                    onAdjustWeight = { setIdx, d -> vm.adjustSetWeight(exIdx, setIdx, d) },
                    onAdjustReps = { setIdx, d -> vm.adjustSetReps(exIdx, setIdx, d) },
                    onSwapClick = { swapTargetIdx = exIdx },
                    onFeedbackClick = { fb ->
                        if (fb == ExerciseFeedback.PAIN) painPromptIdx = exIdx
                        else vm.setExerciseFeedback(exIdx, fb)
                    },
                    onYoutubeClick = {
                        val q = Uri.encode("${exState.exercise.nameKo} 정확한 자세")
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$q"))
                        runCatching { context.startActivity(intent) }
                    }
                )
            }
        }
    }

    val swapIdx = swapTargetIdx
    if (swapIdx != null && plan.exercises.getOrNull(swapIdx) != null) {
        val currentEx = plan.exercises[swapIdx].exercise
        val alts = currentEx.alternativeIds.mapNotNull { ExerciseCatalog.byId(it) }
        val sameCategory = ExerciseCatalog.all.filter { it.category == currentEx.category && it.id != currentEx.id }
        val options = (alts + sameCategory).distinctBy { it.id }

        AlertDialog(
            onDismissRequest = { swapTargetIdx = null },
            containerColor = CardDark,
            title = { Text("기구 교체 (${currentEx.nameKo})", color = TextPrimary, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("헬스장에 없거나 다른 사람이 쓰고 있다면 대체 종목을 선택하세요.", fontSize = 12.sp, color = TextSecondary)
                    options.forEach { alt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardElevated)
                                .clickable {
                                    vm.swapExercise(swapIdx, alt)
                                    swapTargetIdx = null
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alt.nameKo, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Text(alt.equipmentType.label, fontSize = 11.sp, color = AccentCyan)
                            }
                            Text("선택", fontSize = 12.sp, color = AccentGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { swapTargetIdx = null }) { Text("닫기", color = TextSecondary) }
            }
        )
    }

    val pIdx = painPromptIdx
    if (pIdx != null) {
        AlertDialog(
            onDismissRequest = { painPromptIdx = null },
            containerColor = CardDark,
            title = { Text("어느 부위가 불편하셨나요?", color = TextPrimary, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("선택하시면 주의 부위에 등록되어 다음부터 안전한 기구로 자동 대체됩니다.", fontSize = 12.sp, color = TextSecondary)
                    PainArea.entries.forEach { area ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardElevated)
                                .clickable {
                                    vm.setExerciseFeedback(pIdx, ExerciseFeedback.PAIN, area)
                                    painPromptIdx = null
                                }
                                .padding(12.dp)
                        ) {
                            Text(area.label, color = AccentAmber, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { painPromptIdx = null }) { Text("취소", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun ExerciseActiveCard(
    exState: ActiveExerciseState,
    zone2: Zone2HrInfo,
    savedPhotoPath: String?,
    onToggleSet: (Int) -> Unit,
    onAdjustWeight: (Int, Float) -> Unit,
    onAdjustReps: (Int, Int) -> Unit,
    onSwapClick: () -> Unit,
    onFeedbackClick: (ExerciseFeedback) -> Unit,
    onYoutubeClick: () -> Unit
) {
    val ex = exState.exercise
    var showFormDetail by remember { mutableStateOf(true) }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (exState.swappedFromName != null) {
                        Text("${exState.swappedFromName}에서 교체됨", fontSize = 11.sp, color = AccentAmber)
                    }
                    Text(ex.nameKo, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        "${ex.category.label} · ${ex.equipmentType.label} · 휴식 ${exState.restSec}초",
                        fontSize = 12.sp,
                        color = AccentCyan
                    )
                    Text(exState.weightHint, fontSize = 11.sp, color = AccentGreen)
                }
                OutlinedButton(
                    onClick = onSwapClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("기구 교체", fontSize = 11.sp, color = TextSecondary)
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExerciseDiagramBox(
                    diagramType = ex.diagramType,
                    modifier = Modifier.size(104.dp)
                )
                if (savedPhotoPath != null && File(savedPhotoPath).exists()) {
                    val bmp = remember(savedPhotoPath) { BitmapFactory.decodeFile(savedPhotoPath) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "내 기구 사진",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(104.dp).clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CardElevated)
                            .padding(10.dp)
                    ) {
                        Text("세팅: ${ex.setupTipKo}", fontSize = 12.sp, color = TextPrimary, lineHeight = 16.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (showFormDetail) "운동법 접기 ▲" else "운동법 펼치기 ▼",
                            fontSize = 11.sp,
                            color = AccentCyan,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentCyan.copy(alpha = 0.14f))
                                .clickable { showFormDetail = !showFormDetail }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentRed.copy(alpha = 0.16f))
                                .clickable { onYoutubeClick() }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayCircle, null, tint = AccentRed, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("유튜브 자세", fontSize = 11.sp, color = AccentRed, fontWeight = FontWeight.SemiBold)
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

            if (showFormDetail) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardElevated)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("동작 · 템포: ${ex.tempoGuide}", fontSize = 11.sp, color = AccentCyan, fontWeight = FontWeight.SemiBold)
                    Text("호흡법: ${ex.breathingGuide}", fontSize = 11.sp, color = AccentGreen, fontWeight = FontWeight.SemiBold)
                    Text("주의점: ${ex.mistakeGuide}", fontSize = 11.sp, color = AccentAmber)
                    Spacer(Modifier.height(2.dp))
                    ex.formCues.forEach { cue ->
                        Text(cue, fontSize = 11.sp, color = TextSecondary, lineHeight = 16.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                exState.sets.forEachIndexed { idx, setLog ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (setLog.completed) AccentGreen.copy(alpha = 0.14f) else CardElevated)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${setLog.setNumber}세트",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (setLog.completed) AccentGreen else TextSecondary,
                            modifier = Modifier.width(46.dp)
                        )

                        if (!ex.isCardio && ex.weightStepKg > 0f) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StepBtn("-") { onAdjustWeight(idx, -ex.weightStepKg) }
                                Text(
                                    "${ScienceEngine.formatKg(setLog.weightKg)}kg",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                StepBtn("+") { onAdjustWeight(idx, ex.weightStepKg) }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StepBtn("-") { onAdjustReps(idx, -1) }
                            val unit = if (ex.isCardio) "분" else if (ex.id == "forearm_plank") "초" else "회"
                            Text(
                                "${setLog.reps}$unit",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            StepBtn("+") { onAdjustReps(idx, 1) }
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (setLog.completed) AccentGreen else Color(0xFF283244))
                                .clickable { onToggleSet(idx) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                null,
                                tint = if (setLog.completed) Color(0xFF041C0E) else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(fb.label, fontSize = 11.sp, color = if (sel) color else TextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepBtn(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF283244))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}
