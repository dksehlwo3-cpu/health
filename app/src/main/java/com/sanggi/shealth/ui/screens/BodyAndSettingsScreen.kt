package com.sanggi.shealth.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import android.app.TimePickerDialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.MainViewModel
import com.sanggi.shealth.data.ExerciseCatalog
import com.sanggi.shealth.domain.ScienceEngine
import com.sanggi.shealth.model.BodyFocus
import com.sanggi.shealth.model.FitnessGoal
import com.sanggi.shealth.model.Gender
import com.sanggi.shealth.model.PainArea
import com.sanggi.shealth.model.RestAlertMode
import com.sanggi.shealth.model.WeightUnit
import com.sanggi.shealth.ui.components.SChip
import androidx.compose.material3.Slider
import com.sanggi.shealth.ui.components.BodyTapeGuideDiagram
import com.sanggi.shealth.ui.components.ExerciseDiagramBox
import com.sanggi.shealth.ui.theme.AccentAmber
import com.sanggi.shealth.ui.theme.AccentCyan
import com.sanggi.shealth.ui.theme.AccentGreen
import com.sanggi.shealth.ui.theme.AccentRed
import com.sanggi.shealth.ui.theme.CardDark
import com.sanggi.shealth.ui.theme.CardElevated
import com.sanggi.shealth.ui.theme.TextMuted
import com.sanggi.shealth.ui.theme.TextPrimary
import com.sanggi.shealth.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BodyAndSettingsScreen(vm: MainViewModel) {
    var subTab by remember { mutableIntStateOf(0) } // 0: 내 정보/안전, 1: 인바디/줄자, 2: 헬스장 기구

    var pendingCameraTarget by remember { mutableStateOf("") } // "inbody" or "machine"
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = tempCameraUri
        if (success && uri != null) {
            if (pendingCameraTarget == "inbody") vm.processInBodyImage(uri)
            else if (pendingCameraTarget == "machine") vm.processEquipmentImage(uri)
        }
    }

    val inBodyGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.processInBodyImage(uri)
    }

    val machineGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.processEquipmentImage(uri)
    }

    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackupToUri(uri)
    }

    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackupFromUri(uri)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("내 정보 · 안전", "인바디 · 줄자", "헬스장 기구").forEachIndexed { idx, title ->
                val sel = subTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) AccentCyan else CardElevated)
                        .clickable { subTab = idx }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) Color(0xFF04131E) else TextSecondary
                    )
                }
            }
        }

        if (vm.isOcrProcessing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AccentCyan.copy(alpha = 0.14f))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AccentCyan)
                Spacer(Modifier.width(8.dp))
                Text("사진에서 글자를 오프라인 분석 중...", fontSize = 12.sp, color = AccentCyan)
            }
        }

        when (subTab) {
            0 -> ProfileSafetySection(
                vm = vm,
                onExport = { backupExportLauncher.launch("sanggi_s_health_backup.json") },
                onImport = { backupImportLauncher.launch(arrayOf("application/json", "*/*")) }
            )
            1 -> InBodyAndTapeSection(
                vm = vm,
                onTakeInBodyCamera = {
                    val (uri, _) = vm.repo.createTempCameraUri("inbody")
                    tempCameraUri = uri
                    pendingCameraTarget = "inbody"
                    cameraLauncher.launch(uri)
                },
                onPickInBodyGallery = { inBodyGalleryLauncher.launch("image/*") }
            )
            2 -> GymEquipmentSection(
                vm = vm,
                onTakeMachineCamera = {
                    val (uri, _) = vm.repo.createTempCameraUri("machine")
                    tempCameraUri = uri
                    pendingCameraTarget = "machine"
                    cameraLauncher.launch(uri)
                },
                onPickMachineGallery = { machineGalleryLauncher.launch("image/*") }
            )
        }
    }

    // OCR Equipment Match Confirmation Dialog
    if (vm.equipmentScanMatches.isNotEmpty()) {
        val top = vm.equipmentScanMatches.first()
        AlertDialog(
            onDismissRequest = { vm.dismissEquipmentScan() },
            containerColor = CardDark,
            title = { Text("기구 이름표 인식 완료", color = TextPrimary, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "가장 일치하는 기구는 '${top.nameKo}' 입니다. 내 헬스장 기구로 등록하고 루틴에 적용할까요?",
                        fontSize = 13.sp,
                        color = AccentCyan
                    )
                    vm.equipmentScanMatches.forEach { ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardElevated)
                                .clickable { vm.confirmScannedEquipment(ex) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExerciseDiagramBox(ex.diagramType, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.nameKo, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(ex.nameEn, fontSize = 10.sp, color = TextMuted)
                            }
                            Text("적용", fontSize = 12.sp, color = AccentGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { vm.confirmScannedEquipment(top) }) {
                    Text("대표 기구 적용")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissEquipmentScan() }) {
                    Text("취소", color = TextSecondary)
                }
            }
        )
    }

    // No Nameplate / Manual Diagram Picker Dialog
    if (vm.equipmentScanNoMatchPrompt) {
        AlertDialog(
            onDismissRequest = { vm.dismissEquipmentScan() },
            containerColor = CardDark,
            title = { Text("이름표가 안 보이나요?", color = TextPrimary, fontSize = 16.sp) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            "찍으신 사진과 가장 닮은 그림을 아래에서 고르시면 사진과 함께 내 헬스장 기구로 등록됩니다.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    items(ExerciseCatalog.all.size) { i ->
                        val ex = ExerciseCatalog.all[i]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardElevated)
                                .clickable { vm.confirmScannedEquipment(ex) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExerciseDiagramBox(ex.diagramType, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(ex.nameKo, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Text(ex.category.label, fontSize = 11.sp, color = AccentCyan)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.dismissEquipmentScan() }) {
                    Text("닫기", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProfileSafetySection(
    vm: MainViewModel,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    val p = vm.appData.profile
    var ageStr by remember(p.age) { mutableStateOf(p.age.toString()) }
    var heightStr by remember(p.heightCm) { mutableStateOf(ScienceEngine.formatKg(p.heightCm)) }
    var weightStr by remember(p.weightKg) { mutableStateOf(ScienceEngine.formatKg(p.weightKg)) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 운동 · 타이머 설정
        item {
            WorkoutPrefsCard(vm)
        }

        // Basic Body Info
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("신체 정보 (첫 무게·단백질 계산 기준)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Gender.entries.forEach { g ->
                            val sel = p.gender == g
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) AccentCyan else CardElevated)
                                    .clickable { vm.updateProfile(p.copy(gender = g)) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(g.label, fontWeight = FontWeight.Bold, color = if (sel) Color(0xFF04131E) else TextSecondary)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ageStr,
                            onValueChange = {
                                ageStr = it
                                it.toIntOrNull()?.let { v -> vm.updateProfile(p.copy(age = v.coerceIn(15, 90))) }
                            },
                            label = { Text("나이") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = heightStr,
                            onValueChange = {
                                heightStr = it
                                it.toFloatOrNull()?.let { v -> vm.updateProfile(p.copy(heightCm = v.coerceIn(120f, 220f))) }
                            },
                            label = { Text("키(cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = weightStr,
                            onValueChange = {
                                weightStr = it
                                it.toFloatOrNull()?.let { v -> vm.updateProfile(p.copy(weightKg = v.coerceIn(35f, 180f))) }
                            },
                            label = { Text("체중(kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }
        }

        // Goal & Weekly Target
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("운동 목표 & 주간 기준", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    FitnessGoal.entries.forEach { goal ->
                        val sel = p.goal == goal
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) AccentCyan.copy(alpha = 0.16f) else CardElevated)
                                .border(1.dp, if (sel) AccentCyan else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { vm.updateProfile(p.copy(goal = goal)) }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(goal.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (sel) AccentCyan else TextPrimary)
                                Text(goal.desc, fontSize = 11.sp, color = TextSecondary)
                            }
                            if (sel) Icon(Icons.Rounded.CheckCircle, null, tint = AccentCyan)
                        }
                    }

                    Text("주 몇 일 운동할까요? (일수에 맞춰 루틴 구성이 바뀌어요)", fontSize = 12.sp, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (2..6).forEach { d ->
                            val sel = p.weeklyTargetDays == d
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) AccentGreen else CardElevated)
                                    .clickable { vm.updateProfile(p.copy(weeklyTargetDays = d)) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${d}일", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color(0xFF041C0E) else TextSecondary)
                            }
                        }
                    }
                    val prog = ScienceEngine.programFor(p.weeklyTargetDays)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AccentGreen.copy(alpha = 0.10f))
                            .padding(10.dp)
                    ) {
                        Text(prog.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AccentGreen)
                        Text(prog.desc, fontSize = 11.sp, color = TextSecondary)
                        Text(prog.keys.mapIndexed { i, k -> "${i + 1}일 ${ScienceEngine.templates[k]?.short ?: k}" }.joinToString(" → "), fontSize = 11.sp, color = TextPrimary)
                        if (p.weeklyTargetDays >= 5) Text("주 5~6일은 하루 시간을 40~50분으로 짧게 잡는 게 오래 가요. 피곤한 날은 20분 컷도 출석으로 인정!", fontSize = 10.sp, color = TextMuted)
                    }
                }
            }
        }

        // Health & Pain Filter
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("건강 · 통증 보호 설정", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("부정맥 · 심혈관 안전 모드", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text("고중량 숨참기·HIIT 제외, 충분한 휴식 & 일정 호흡", fontSize = 11.sp, color = TextSecondary)
                        }
                        Switch(
                            checked = p.arrhythmiaSafe,
                            onCheckedChange = { vm.updateProfile(p.copy(arrhythmiaSafe = it)) }
                        )
                    }

                    Text("조심할 통증 부위 (체크 시 안전 기구로 자동 교체)", fontSize = 12.sp, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PainArea.entries.forEach { area ->
                            val sel = area in p.painAreas
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) AccentRed.copy(alpha = 0.22f) else CardElevated)
                                    .border(1.dp, if (sel) AccentRed else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable {
                                        val next = if (sel) p.painAreas - area else p.painAreas + area
                                        vm.updateProfile(p.copy(painAreas = next))
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(area.label, fontSize = 10.sp, color = if (sel) AccentRed else TextSecondary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Body Focus Manual Override
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("부위별 운동 비중 조절", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    FocusRow("어깨", p.shoulderFocus) { vm.updateProfile(p.copy(shoulderFocus = it)) }
                    FocusRow("가슴", p.chestFocus) { vm.updateProfile(p.copy(chestFocus = it)) }
                    FocusRow("등", p.backFocus) { vm.updateProfile(p.copy(backFocus = it)) }
                    FocusRow("하체", p.legFocus) { vm.updateProfile(p.copy(legFocus = it)) }
                }
            }
        }

        // Workout Reminder Alarm
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("매일 운동 시간 리마인더", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("설정 시간: ${String.format("%02d:%02d", p.reminderHour, p.reminderMinute)}", fontSize = 12.sp, color = AccentCyan)
                        }
                        Switch(
                            checked = p.reminderEnabled,
                            onCheckedChange = { vm.updateProfile(p.copy(reminderEnabled = it)) }
                        )
                    }
                    val ctx = LocalContext.current
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                ctx,
                                { _, h, m -> vm.updateProfile(p.copy(reminderHour = h, reminderMinute = m)) },
                                p.reminderHour,
                                p.reminderMinute,
                                true
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("알림 시간 직접 선택 (${String.format("%02d:%02d", p.reminderHour, p.reminderMinute)})", color = AccentCyan, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(1 to "일", 2 to "월", 3 to "화", 4 to "수", 5 to "목", 6 to "금", 7 to "토").forEach { (dayNum, dayLbl) ->
                            val sel = dayNum in p.reminderDays
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) AccentCyan.copy(alpha = 0.24f) else CardElevated)
                                    .clickable {
                                        val next = if (sel) p.reminderDays - dayNum else p.reminderDays + dayNum
                                        vm.updateProfile(p.copy(reminderDays = next))
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(dayLbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) AccentCyan else TextMuted)
                            }
                        }
                    }
                }
            }
        }

        // Backup & Restore
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("전체 기록 백업 · 복원", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("앱 업데이트나 폰 교체 시 운동·인바디·단백질 기록을 안전하게 보관하세요.", fontSize = 11.sp, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) {
                            Text("백업 파일 저장", fontSize = 12.sp, color = AccentCyan)
                        }
                        OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
                            Text("백업 불러오기", fontSize = 12.sp, color = AccentGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusRow(label: String, current: BodyFocus, onSelect: (BodyFocus) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.width(48.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            BodyFocus.entries.forEach { f ->
                val sel = current == f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) AccentCyan.copy(alpha = 0.2f) else CardElevated)
                        .clickable { onSelect(f) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(f.label, fontSize = 11.sp, color = if (sel) AccentCyan else TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun InBodyAndTapeSection(
    vm: MainViewModel,
    onTakeInBodyCamera: () -> Unit,
    onPickInBodyGallery: () -> Unit
) {
    val data = vm.appData
    val ocr = vm.lastInBodyOcrResult

    var wStr by remember { mutableStateOf(ScienceEngine.formatKg(data.profile.weightKg)) }
    var smmStr by remember { mutableStateOf("") }
    var pbfStr by remember { mutableStateOf(ScienceEngine.formatKg(data.profile.bodyFatPct)) }

    LaunchedEffect(ocr) {
        if (ocr != null) {
            ocr.weightKg?.let { wStr = ScienceEngine.formatKg(it) }
            ocr.skeletalMuscleKg?.let { smmStr = ScienceEngine.formatKg(it) }
            ocr.bodyFatPct?.let { pbfStr = ScienceEngine.formatKg(it) }
        }
    }

    val latestMeasure = data.bodyMeasurements.maxByOrNull { it.dateMillis }
    var shStr by remember(latestMeasure) { mutableStateOf(latestMeasure?.shoulderCm?.takeIf { it > 0f }?.toString() ?: "") }
    var chStr by remember(latestMeasure) { mutableStateOf(latestMeasure?.chestCm?.takeIf { it > 0f }?.toString() ?: "") }
    var waStr by remember(latestMeasure) { mutableStateOf(latestMeasure?.waistCm?.takeIf { it > 0f }?.toString() ?: "") }
    var hiStr by remember(latestMeasure) { mutableStateOf(latestMeasure?.hipCm?.takeIf { it > 0f }?.toString() ?: "") }
    var arStr by remember(latestMeasure) { mutableStateOf(latestMeasure?.armCm?.takeIf { it > 0f }?.toString() ?: "") }
    var thStr by remember(latestMeasure) { mutableStateOf(latestMeasure?.thighCm?.takeIf { it > 0f }?.toString() ?: "") }
    var activeTapePart by remember { mutableStateOf("허리") }

    val analysis = ScienceEngine.analyzeBodyProportions(data.profile, latestMeasure)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // InBody OCR Card
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("인바디 기록 (사진 자동 인식)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        "권장 주기: 2~4주 간격 · 퇴근 후 헬스장에서 재실 땐 반드시 '운동 시작 전'에 측정하세요.",
                        fontSize = 11.sp,
                        color = AccentAmber
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onTakeInBodyCamera, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.CameraAlt, null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("용지 촬영", fontSize = 12.sp, color = AccentCyan)
                        }
                        OutlinedButton(onClick = onPickInBodyGallery, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.PhotoLibrary, null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("갤러리", fontSize = 12.sp, color = AccentCyan)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wStr,
                            onValueChange = { wStr = it },
                            label = { Text("체중(kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = smmStr,
                            onValueChange = { smmStr = it },
                            label = { Text("골격근(kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = pbfStr,
                            onValueChange = { pbfStr = it },
                            label = { Text("체지방(%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Button(
                        onClick = {
                            val w = wStr.toFloatOrNull() ?: data.profile.weightKg
                            val smm = smmStr.toFloatOrNull() ?: 0f
                            val pbf = pbfStr.toFloatOrNull() ?: data.profile.bodyFatPct
                            vm.saveInBodyRecord(w, smm, pbf)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("인바디 저장", color = Color(0xFF04131E), fontWeight = FontWeight.Bold)
                    }

                    if (data.inBodyRecords.isNotEmpty()) {
                        val fmt = SimpleDateFormat("MM/dd", Locale.KOREA)
                        data.inBodyRecords.takeLast(3).reversed().forEach { r ->
                            Text(
                                "${fmt.format(Date(r.dateMillis))} · 체중 ${r.weightKg}kg · 골격근 ${r.skeletalMuscleKg}kg · 체지방 ${r.bodyFatPct}%",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Tape Measure Body Tracker + Guide Diagram
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("줄자 체형 측정 & 비율 분석", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BodyTapeGuideDiagram(highlightPart = activeTapePart)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("측정 위치: $activeTapePart", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AccentAmber)
                            val tip = when (activeTapePart) {
                                "어깨" -> "양팔을 편히 내린 상태에서 양쪽 어깨 가장 튀어나온 끝을 감싸 수평 측정"
                                "가슴" -> "겨드랑이 바로 아래, 가슴(젖꼭지) 가장 넓은 부분을 수평으로 측정"
                                "허리" -> "힘주지 말고 숨을 편히 내쉰 뒤 배꼽 높이를 수평으로 측정"
                                "엉덩이" -> "발을 모으고 엉덩이에서 가장 튀어나온 부분을 수평 측정"
                                "팔" -> "팔꿈치를 자연스럽게 내린 상태에서 이두 가장 두꺼운 곳 측정"
                                else -> "서 있는 상태에서 허벅지 위쪽 가장 굵은 부위를 수평 측정"
                            }
                            Text(tip, fontSize = 11.sp, color = TextSecondary, lineHeight = 16.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("어깨", "가슴", "허리", "엉덩이", "팔", "허벅지").chunked(3).forEach { grp ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                        grp.forEach { part ->
                                            val sel = activeTapePart == part
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (sel) AccentAmber.copy(alpha = 0.25f) else CardElevated)
                                                    .clickable { activeTapePart = part }
                                                    .padding(vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(part, fontSize = 10.sp, color = if (sel) AccentAmber else TextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = shStr, onValueChange = { shStr = it; activeTapePart = "어깨" }, label = { Text("어깨cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = chStr, onValueChange = { chStr = it; activeTapePart = "가슴" }, label = { Text("가슴cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = waStr, onValueChange = { waStr = it; activeTapePart = "허리" }, label = { Text("허리cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hiStr, onValueChange = { hiStr = it; activeTapePart = "엉덩이" }, label = { Text("엉덩이cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = arStr, onValueChange = { arStr = it; activeTapePart = "팔" }, label = { Text("팔cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = thStr, onValueChange = { thStr = it; activeTapePart = "허벅지" }, label = { Text("허벅지cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }

                    Button(
                        onClick = {
                            vm.saveBodyMeasurement(
                                shStr.toFloatOrNull() ?: 0f,
                                chStr.toFloatOrNull() ?: 0f,
                                waStr.toFloatOrNull() ?: 0f,
                                hiStr.toFloatOrNull() ?: 0f,
                                arStr.toFloatOrNull() ?: 0f,
                                thStr.toFloatOrNull() ?: 0f
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("체형 둘레 저장 & 분석", color = Color(0xFF041C0E), fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CardElevated)
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(analysis.summary, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
                            analysis.recommendations.forEach { rec ->
                                Text("• $rec", fontSize = 11.sp, color = TextSecondary, lineHeight = 16.sp)
                            }
                            if (latestMeasure != null) {
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        vm.updateProfile(
                                            data.profile.copy(
                                                shoulderFocus = analysis.suggestedShoulderFocus,
                                                backFocus = analysis.suggestedBackFocus,
                                                legFocus = analysis.suggestedLegFocus
                                            )
                                        )
                                        vm.statusMessage = "체형 분석 추천 비중(어깨·등·하체)을 루틴에 바로 적용했습니다!"
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("분석된 추천 비중 루틴에 바로 적용", fontSize = 12.sp, color = AccentCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GymEquipmentSection(
    vm: MainViewModel,
    onTakeMachineCamera: () -> Unit,
    onPickMachineGallery: () -> Unit
) {
    val owned = vm.appData.ownedEquipmentIds
    val photos = vm.appData.machinePhotoPaths

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("우리 헬스장 기구 스캔 · 등록", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        "기구 영문 이름표(CHEST PRESS 등)를 찍으면 자동으로 기구를 찾아 적용해 드립니다. 이름표가 없으면 기구 그림에서 골라 사진과 함께 등록할 수 있어요.",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onTakeMachineCamera,
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, null, tint = Color(0xFF04131E), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("기구 촬영", color = Color(0xFF04131E), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onPickMachineGallery, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.PhotoLibrary, null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("사진 선택", color = AccentCyan, fontSize = 12.sp)
                        }
                    }
                    Text(
                        if (owned.isEmpty()) "현재: 전체 기본 기구 사용 중 (체크하면 체크된 기구 우선 추천)"
                        else "등록된 기구: ${owned.size}개",
                        fontSize = 11.sp,
                        color = AccentGreen
                    )
                }
            }
        }

        items(ExerciseCatalog.all.size) { idx ->
            val ex = ExerciseCatalog.all[idx]
            val isOwned = ex.id in owned
            val photoPath = photos[ex.id]

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isOwned) AccentCyan.copy(alpha = 0.14f) else CardDark)
                    .border(1.dp, if (isOwned) AccentCyan else Color.Transparent, RoundedCornerShape(14.dp))
                    .clickable { vm.toggleOwnedEquipment(ex.id) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExerciseDiagramBox(ex.diagramType, modifier = Modifier.size(54.dp))
                if (photoPath != null && File(photoPath).exists()) {
                    val bmp = remember(photoPath) { BitmapFactory.decodeFile(photoPath) }
                    if (bmp != null) {
                        Spacer(Modifier.width(6.dp))
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(ex.nameKo, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("${ex.category.label} · ${ex.nameEn}", fontSize = 11.sp, color = TextMuted)
                }
                Text(
                    if (isOwned) "보유중" else "선택",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isOwned) AccentCyan else TextMuted
                )
            }
        }
    }
}

@Composable
private fun WorkoutPrefsCard(vm: MainViewModel) {
    val p = vm.appData.profile
    var restDialog by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("운동 · 휴식 타이머 설정", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

            Text("기본 무게 단위 (기구마다 운동 화면에서 따로 바꿀 수 있어요)", fontSize = 12.sp, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WeightUnit.entries.forEach { u ->
                    SChip(
                        when (u) { WeightUnit.KG -> "kg"; WeightUnit.LB -> "lb (파운드)"; WeightUnit.STACK -> "칸(핀 번호)" },
                        selected = p.defaultUnit == u
                    ) { vm.updateProfile(p.copy(defaultUnit = u)) }
                }
            }

            Text("휴식 시간", fontSize = 12.sp, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SChip("운동별 자동 추천", selected = p.autoRest) { vm.updateProfile(p.copy(autoRest = true)) }
                SChip("항상 ${ScienceEngine.formatClock(p.defaultRestSec)} ▾", selected = !p.autoRest) { restDialog = true }
            }

            Text("휴식 끝 알림 방식", fontSize = 12.sp, color = TextSecondary)
            RestAlertMode.entries.forEach { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (p.restAlertMode == m) AccentCyan.copy(alpha = 0.16f) else CardElevated)
                        .clickable { vm.updateProfile(p.copy(restAlertMode = m)) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (p.restAlertMode == m) AccentCyan else TextPrimary)
                        Text(m.desc, fontSize = 11.sp, color = TextSecondary)
                    }
                    if (p.restAlertMode == m) Icon(Icons.Rounded.CheckCircle, null, tint = AccentCyan)
                }
            }

            Text("알림 소리 크기 ${(p.restAlertVolume * 100).toInt()}%", fontSize = 12.sp, color = TextSecondary)
            Slider(
                value = p.restAlertVolume,
                onValueChange = { vm.updateProfile(p.copy(restAlertVolume = it)) },
                valueRange = 0.2f..1f
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("휴식 시간 자동 학습", fontSize = 13.sp, color = TextPrimary)
                    Text("실제로 쉰 시간을 보고 운동별 휴식을 알아서 맞춰요 (직접 정한 운동은 그대로)", fontSize = 10.sp, color = TextMuted)
                }
                Switch(checked = p.autoLearnRest, onCheckedChange = { vm.updateProfile(p.copy(autoLearnRest = it)) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("운동 중 화면 꺼짐 방지", fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                Switch(checked = p.keepScreenOn, onCheckedChange = { vm.updateProfile(p.copy(keepScreenOn = it)) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("끝나기 3초 전부터 틱 소리", fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                Switch(checked = p.restPreBeep, onCheckedChange = { vm.updateProfile(p.copy(restPreBeep = it)) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("첫 두 종목 워밍업 세트 자동 추가", fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                Switch(checked = p.warmupSets, onCheckedChange = { vm.updateProfile(p.copy(warmupSets = it)) })
            }
            OutlinedButton(onClick = { vm.testRestAlert() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                Text("🎧 이어폰 끼고 알림음 테스트", color = AccentCyan)
            }
            Text(
                "소리는 '내비게이션 안내' 음량으로 나와요. 안 들리면 미디어 음량을 올리고, 휴대폰 설정 > 배터리에서 이 앱을 '제한 없음'으로 두면 더 확실해요.",
                fontSize = 10.sp,
                color = TextMuted
            )
        }
    }
    if (restDialog) {
        RestPickerDialog(
            title = "모든 운동 기본 휴식 시간",
            current = p.defaultRestSec,
            showRemember = false,
            onDismiss = { restDialog = false },
            onConfirm = { sec, _ -> vm.updateProfile(p.copy(autoRest = false, defaultRestSec = sec)); restDialog = false }
        )
    }
}
