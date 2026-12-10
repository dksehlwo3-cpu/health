package com.sanggi.shealth.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.MainViewModel
import com.sanggi.shealth.domain.ScienceEngine
import com.sanggi.shealth.ui.theme.AccentAmber
import com.sanggi.shealth.ui.theme.AccentCyan
import com.sanggi.shealth.ui.theme.AccentGreen
import com.sanggi.shealth.ui.theme.CardDark
import com.sanggi.shealth.ui.theme.CardElevated
import com.sanggi.shealth.ui.theme.TextMuted
import com.sanggi.shealth.ui.theme.TextPrimary
import com.sanggi.shealth.ui.theme.TextSecondary

@Composable
fun ProteinScreen(vm: MainViewModel) {
    val data = vm.appData
    val profile = data.profile
    val todayKey = vm.todayDateKey()
    val todayLogs = data.proteinLogs.filter { it.dateKey == todayKey }.sortedByDescending { it.timestampMillis }
    val totalProtein = todayLogs.sumOf { it.proteinGrams.toDouble() }.toFloat()
    val goalProtein = (profile.weightKg * profile.goal.proteinPerKg).coerceAtLeast(60f)
    val remaining = (goalProtein - totalProtein).coerceAtLeast(0f)

    var selectedProdId by remember { mutableStateOf(data.proteinProducts.firstOrNull()?.id ?: "mypro_soy") }
    val selectedProd = data.proteinProducts.find { it.id == selectedProdId } ?: data.proteinProducts.first()
    var chosenGrams by remember(selectedProdId) { mutableFloatStateOf(selectedProd.servingGrams) }
    var showAddProduct by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("오늘 단백질 섭취 분석", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "ISSN 권장 기준 (${ScienceEngine.formatKg(profile.weightKg)}kg × ${profile.goal.proteinPerKg}g)",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            "${totalProtein.toInt()}g",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (remaining <= 0f) AccentGreen else AccentCyan
                        )
                        Text("목표 ${goalProtein.toInt()}g", fontSize = 14.sp, color = TextMuted)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (totalProtein / goalProtein).coerceIn(0f, 1f) },
                        color = if (remaining <= 0f) AccentGreen else AccentCyan,
                        trackColor = CardElevated,
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (remaining <= 0f) "오늘 목표 단백질 달성 완료!"
                        else "${remaining.toInt()}g 부족 (예: 프로틴 ${(remaining / 24f).coerceAtLeast(0.5f).let { String.format("%.1f", it) }}잔 또는 달걀 ${(remaining / 6f).toInt()}개)",
                        fontSize = 12.sp,
                        color = if (remaining <= 0f) AccentGreen else AccentAmber
                    )
                }
            }
        }

        // Protein Product + Grams Picker
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("프로틴 · 음료 선택", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        TextButton(onClick = { showAddProduct = true }) {
                            Icon(Icons.Rounded.Add, null, tint = AccentCyan)
                            Text("제품 추가", color = AccentCyan, fontSize = 12.sp)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(data.proteinProducts) { prod ->
                            val sel = prod.id == selectedProd.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) AccentCyan.copy(alpha = 0.2f) else CardElevated)
                                    .border(1.dp, if (sel) AccentCyan else Color.Transparent, RoundedCornerShape(10.dp))
                                    .clickable { selectedProdId = prod.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column {
                                    Text(prod.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (sel) AccentCyan else TextPrimary)
                                    Text(
                                        "${prod.servingGrams.toInt()}g당 단백질 ${prod.proteinPerServing.toInt()}g",
                                        fontSize = 10.sp,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("먹은 그람(g / ml) 선택", fontSize = 12.sp, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    val gramOptions = if (selectedProd.servingGrams >= 100f) {
                        listOf(100f, 150f, 200f, 250f, 300f)
                    } else {
                        listOf(15f, 25f, 30f, 40f, 50f, 60f)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(gramOptions) { g ->
                            val sel = chosenGrams == g
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) AccentGreen else CardElevated)
                                    .clickable { chosenGrams = g }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    "${g.toInt()}g",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) Color(0xFF041C0E) else TextSecondary
                                )
                            }
                        }
                    }

                    val calcProt = chosenGrams * selectedProd.proteinPerGram
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            vm.addProteinLog(selectedProd.name, chosenGrams, calcProt)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "${selectedProd.name} ${chosenGrams.toInt()}g 추가 (+${String.format("%.1f", calcProt)}g 단백질)",
                            color = Color(0xFF04131E),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Quick Foods & Company Meal Presets
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("단품 & 회사 식사 원터치 추가", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))

                    val quickFoods = listOf(
                        Triple("달걀 1개", 55f, 6f),
                        Triple("달걀 2개", 110f, 12f),
                        Triple("닭다리살 100g", 100f, 19f),
                        Triple("닭다리살 150g", 150f, 28f),
                        Triple("닭가슴살 100g", 100f, 23f),
                        Triple("회사식 가벼운 한 끼(면/김밥)", 300f, 12f),
                        Triple("회사식 일반 백반/한식", 400f, 20f),
                        Triple("회사식 고기·생선 위주", 450f, 30f)
                    )

                    quickFoods.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (label, g, p) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CardElevated)
                                        .clickable { vm.addProteinLog(label, g, p) }
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                        Text("+${p.toInt()}g 단백질", fontSize = 11.sp, color = AccentGreen)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Today's Logs
        item {
            Text("오늘 기록 내역 (${todayLogs.size}건)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        }
        items(todayLogs, key = { it.id }) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardDark)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("${entry.grams.toInt()}g · 단백질 ${String.format("%.1f", entry.proteinGrams)}g", fontSize = 11.sp, color = AccentCyan)
                }
                IconButton(onClick = { vm.deleteProteinLog(entry.id) }) {
                    Icon(Icons.Rounded.Delete, null, tint = TextMuted)
                }
            }
        }
    }

    if (showAddProduct) {
        var name by remember { mutableStateOf("") }
        var serving by remember { mutableStateOf("30") }
        var prot by remember { mutableStateOf("24") }

        AlertDialog(
            onDismissRequest = { showAddProduct = false },
            containerColor = CardDark,
            title = { Text("프로틴 제품 추가", color = TextPrimary, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("봉지 영양성분표의 '1회 제공량' 또는 '100g' 기준을 그대로 넣으시면 1g당 함량을 자동 계산합니다.", fontSize = 11.sp, color = TextSecondary)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("제품명 (예: 마이프로틴 초코)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = serving,
                        onValueChange = { serving = it },
                        label = { Text("기준 무게 (g, 예: 30 또는 100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = prot,
                        onValueChange = { prot = it },
                        label = { Text("해당 무게당 단백질 (g, 예: 24)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val s = serving.toFloatOrNull() ?: 30f
                    val p = prot.toFloatOrNull() ?: 24f
                    if (name.isNotBlank() && s > 0f && p > 0f) {
                        vm.addCustomProteinProduct(name.trim(), s, p)
                        showAddProduct = false
                    }
                }) {
                    Text("저장")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProduct = false }) {
                    Text("취소", color = TextSecondary)
                }
            }
        )
    }
}
