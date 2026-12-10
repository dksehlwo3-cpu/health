package com.sanggi.shealth.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.MainViewModel
import com.sanggi.shealth.domain.ScienceEngine
import com.sanggi.shealth.ui.theme.AccentAmber
import com.sanggi.shealth.ui.theme.AccentCyan
import com.sanggi.shealth.ui.theme.AccentGreen
import com.sanggi.shealth.ui.theme.BorderSubtle
import com.sanggi.shealth.ui.theme.CardDark
import com.sanggi.shealth.ui.theme.CardElevated
import com.sanggi.shealth.ui.theme.TextMuted
import com.sanggi.shealth.ui.theme.TextPrimary
import com.sanggi.shealth.ui.theme.TextSecondary
import java.util.Calendar

@Composable
fun HomeScreen(vm: MainViewModel) {
    val data = vm.appData
    val profile = data.profile
    var chosenDuration by remember(profile.preferredDurationMin) {
        mutableIntStateOf(profile.preferredDurationMin)
    }

    val nextSplitIdx = ScienceEngine.nextSplitIndex(data)
    val nextSplitName = ScienceEngine.splitTitles[nextSplitIdx]
    val daysGap = ScienceEngine.daysSinceLastWorkout(data)

    // Weekly attendance calculation
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    val weekStartMillis = cal.timeInMillis
    val weekSessions = data.workoutSessions.filter { it.dateMillis >= weekStartMillis }
    val weekDaysCount = weekSessions.map {
        val c = Calendar.getInstance().apply { timeInMillis = it.dateMillis }
        c.get(Calendar.DAY_OF_YEAR)
    }.distinct().size
    val targetDays = profile.weeklyTargetDays.coerceAtLeast(1)
    val weekPct = ((weekDaysCount.toFloat() / targetDays.toFloat()) * 100f).toInt()

    // Monthly volume
    val monthCal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
    }
    val monthStart = monthCal.timeInMillis
    val monthSessions = data.workoutSessions.filter { it.dateMillis >= monthStart }
    val monthTotalVol = monthSessions.sumOf { it.totalVolumeKg.toDouble() }.toFloat()

    // Protein today
    val todayKey = vm.todayDateKey()
    val todayProtein = data.proteinLogs.filter { it.dateKey == todayKey }.sumOf { it.proteinGrams.toDouble() }.toFloat()
    val proteinGoal = (profile.weightKg * profile.goal.proteinPerKg).coerceAtLeast(60f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("상기s_헬스", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        if (profile.arrhythmiaSafe) "부정맥 안전 호흡 · 초절전 오프라인"
                        else "${profile.goal.label} · 초절전 오프라인",
                        fontSize = 12.sp,
                        color = AccentCyan
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardElevated)
                        .clickable { vm.selectedTab = 3 }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        "${ScienceEngine.formatKg(profile.weightKg)}kg · 통증 ${profile.painAreas.size}곳 보호",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        // Hero Start Workout Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AccentCyan.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FitnessCenter, null, tint = AccentCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("다음 순환 루틴", fontSize = 13.sp, color = AccentCyan, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(nextSplitName, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

                    if (daysGap != null && daysGap >= 7) {
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AccentAmber.copy(alpha = 0.15f))
                                .padding(10.dp)
                        ) {
                            Text(
                                "${daysGap}일 만의 복귀네요! 부상 방지를 위해 80% 안전 무게로 자동 조절됩니다.",
                                fontSize = 12.sp,
                                color = AccentAmber
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("오늘 운동 가능 시간", fontSize = 12.sp, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(20 to "20분 최소", 30 to "30분", 45 to "45분", 60 to "60분").forEach { (min, label) ->
                            val selected = chosenDuration == min
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) AccentCyan else CardElevated)
                                    .clickable { chosenDuration = min }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color(0xFF04131E) else TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { vm.startWorkout(chosenDuration) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF04131E), modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (vm.currentPlan != null) "진행 중인 운동 이어하기" else "오늘 운동 시작하기",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF04131E)
                        )
                    }
                }
            }
        }

        // Weekly Bonus Gauge & Volume Metaphor
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("이번 주 출석", fontSize = 12.sp, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                "${weekDaysCount}일",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (weekDaysCount >= targetDays) AccentGreen else TextPrimary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("/ 기준 ${targetDays}일", fontSize = 12.sp, color = TextMuted)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (weekDaysCount.toFloat() / targetDays.toFloat()).coerceIn(0f, 1f) },
                            color = if (weekDaysCount > targetDays) AccentAmber else AccentGreen,
                            trackColor = CardElevated,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (weekDaysCount > targetDays) "보너스 출석 ${weekPct}%!" else "달성률 ${weekPct}%",
                            fontSize = 11.sp,
                            color = if (weekDaysCount > targetDays) AccentAmber else AccentGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { vm.selectedTab = 2 }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("오늘 단백질", fontSize = 12.sp, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                "${todayProtein.toInt()}g",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (todayProtein >= proteinGoal) AccentGreen else AccentCyan
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("/ ${proteinGoal.toInt()}g", fontSize = 12.sp, color = TextMuted)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (todayProtein / proteinGoal).coerceIn(0f, 1f) },
                            color = if (todayProtein >= proteinGoal) AccentGreen else AccentCyan,
                            trackColor = CardElevated,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        val rem = (proteinGoal - todayProtein).coerceAtLeast(0f).toInt()
                        Text(
                            if (rem == 0) "목표 달성!" else "${rem}g 더 챙기기 →",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Fun Metaphor & Past vs Today Highlight
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bolt, null, tint = AccentAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("이번 달 총 운동량", fontSize = 13.sp, color = TextSecondary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${ScienceEngine.formatKg(monthTotalVol)} kg",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        ScienceEngine.volumeMetaphor(monthTotalVol),
                        fontSize = 13.sp,
                        color = AccentAmber,
                        fontWeight = FontWeight.Medium
                    )

                    val latestProg = data.exerciseProgress.values.maxByOrNull { it.lastDateMillis }
                    if (latestProg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "최근 성장: ${latestProg.lastWeightKg.toInt()}kg × ${latestProg.lastReps}회 기록 중",
                            fontSize = 12.sp,
                            color = AccentGreen
                        )
                    }
                }
            }
        }

        // Volume Trend Bar Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TrendingUp, null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("최근 운동 볼륨 그래프 (무게 × 횟수)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }
                    Spacer(Modifier.height(12.dp))
                    val recent = data.workoutSessions.takeLast(7)
                    if (recent.isEmpty()) {
                        Text(
                            "첫 운동을 완료하면 성장 그래프가 자동으로 그려집니다.",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    } else {
                        val maxVol = recent.maxOf { it.totalVolumeKg }.coerceAtLeast(100f)
                        Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                            val barW = size.width / (recent.size * 2f)
                            recent.forEachIndexed { idx, s ->
                                val ratio = (s.totalVolumeKg / maxVol).coerceIn(0.1f, 1f)
                                val barH = size.height * ratio
                                val x = idx * (barW * 2f) + barW * 0.5f
                                drawRoundRect(
                                    color = if (s.isMinimalMode) AccentAmber else AccentCyan,
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("파랑: 일반 운동 · 노랑: 20분 최소 출석", fontSize = 11.sp, color = TextMuted)
                    }
                }
            }
        }

        // Monthly Attendance Calendar
        item {
            MonthlyAttendanceCard(data.workoutSessions.map { it.dateMillis to it.isMinimalMode })
        }
    }
}

@Composable
private fun MonthlyAttendanceCard(sessionDays: List<Pair<Long, Boolean>>) {
    val now = Calendar.getInstance()
    val year = now.get(Calendar.YEAR)
    val month = now.get(Calendar.MONTH)
    val daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstCal = Calendar.getInstance().apply {
        set(year, month, 1)
    }
    val startOffset = firstCal.get(Calendar.DAY_OF_WEEK) - 1

    val dayStatus = mutableMapOf<Int, Boolean>() // dayOfMonth -> isMinimalOnly
    sessionDays.forEach { (millis, isMin) ->
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        if (c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month) {
            val d = c.get(Calendar.DAY_OF_MONTH)
            val prev = dayStatus[d]
            dayStatus[d] = if (prev == null) isMin else (prev && isMin)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("${month + 1}월 출석 도장 (20분 최소 모드도 인정!)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("일", "월", "화", "수", "목", "금", "토").forEach { d ->
                    Text(d, fontSize = 11.sp, color = TextMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(6.dp))
            val totalCells = startOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    for (c in 0 until 7) {
                        val cellIdx = r * 7 + c
                        val day = cellIdx - startOffset + 1
                        Box(
                            modifier = Modifier.weight(1f).aspectRatio(1.2f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day in 1..daysInMonth) {
                                val status = dayStatus[day]
                                val bg = when (status) {
                                    null -> Color.Transparent
                                    true -> AccentAmber.copy(alpha = 0.25f)
                                    false -> AccentGreen.copy(alpha = 0.28f)
                                }
                                val txtColor = when (status) {
                                    null -> TextSecondary
                                    true -> AccentAmber
                                    false -> AccentGreen
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$day", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = txtColor)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
