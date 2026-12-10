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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.sanggi.shealth.model.ProteinCategory
import com.sanggi.shealth.ui.theme.AccentAmber
import com.sanggi.shealth.ui.theme.AccentCyan
import com.sanggi.shealth.ui.theme.AccentGreen
import com.sanggi.shealth.ui.theme.BorderSubtle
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

    var selectedCategory by remember { mutableStateOf<ProteinCategory?>(null) }
    var categoryDropdownOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var selectedProdId by remember { mutableStateOf(data.proteinProducts.firstOrNull()?.id ?: "mypro_soy") }
    val selectedProd = data.proteinProducts.find { it.id == selectedProdId } ?: data.proteinProducts.first()
    var chosenGrams by remember(selectedProdId) { mutableFloatStateOf(selectedProd.servingGrams) }
    var showAddProduct by remember { mutableStateOf(false) }

    val filteredProducts = data.proteinProducts.filter { p ->
        val catOk = selectedCategory == null || p.category == selectedCategory
        val qOk = searchQuery.isBlank() || p.name.contains(searchQuery, ignoreCase = true)
        catOk && qOk
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Summary Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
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

        // Category Dropdown + Search + Vertical Product Selector
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("식품 · 프로틴 선택", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        TextButton(onClick = { showAddProduct = true }) {
                            Icon(Icons.Rounded.Add, null, tint = AccentCyan)
                            Text("제품 추가", color = AccentCyan, fontSize = 12.sp)
                        }
                    }

                    // Category Dropdown + Search Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CardElevated)
                                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                                    .clickable { categoryDropdownOpen = true }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    selectedCategory?.label ?: "전체 계열",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AccentCyan
                                )
                                Icon(Icons.Rounded.ArrowDropDown, null, tint = AccentCyan)
                            }
                            DropdownMenu(
                                expanded = categoryDropdownOpen,
                                onDismissRequest = { categoryDropdownOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("전체 계열") },
                                    onClick = {
                                        selectedCategory = null
                                        categoryDropdownOpen = false
                                    }
                                )
                                ProteinCategory.entries.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.label) },
                                        onClick = {
                                            selectedCategory = cat
                                            categoryDropdownOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("제품 검색", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TextMuted) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Vertical List of Matching Products
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredProducts.forEach { prod ->
                            val sel = prod.id == selectedProd.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) AccentCyan.copy(alpha = 0.16f) else CardElevated)
                                    .border(1.dp, if (sel) AccentCyan else Color.Transparent, RoundedCornerShape(10.dp))
                                    .clickable { selectedProdId = prod.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        prod.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (sel) AccentCyan else TextPrimary
                                    )
                                    Text(
                                        "${prod.category.label} · ${prod.servingGrams.toInt()}g당 단백질 ${prod.proteinPerServing.toInt()}g",
                                        fontSize = 11.sp,
                                        color = TextMuted
                                    )
                                }
                                if (sel) {
                                    Text("선택됨", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
                                }
                            }
                        }
                    }

                    // Grams / Serving Adjuster
                    Text("먹은 양 (${chosenGrams.toInt()}g / ml)", fontSize = 12.sp, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val step = if (selectedProd.servingGrams >= 100f) 50f else 5f
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardElevated)
                                .clickable { chosenGrams = (chosenGrams - step).coerceAtLeast(step) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("-${step.toInt()}g", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardElevated)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val calcProt = chosenGrams * selectedProd.proteinPerGram
                            Text(
                                "${chosenGrams.toInt()}g → 단백질 ${String.format("%.1f", calcProt)}g",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentGreen
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardElevated)
                                .clickable { chosenGrams += step }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("+${step.toInt()}g", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                    }

                    val calcProt = chosenGrams * selectedProd.proteinPerGram
                    Button(
                        onClick = { vm.addProteinLog(selectedProd.name, chosenGrams, calcProt) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "${selectedProd.name} ${chosenGrams.toInt()}g 추가 (+${String.format("%.1f", calcProt)}g)",
                            color = Color(0xFF04131E),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Today's Logs
        item {
            Text("오늘 섭취 기록 (${todayLogs.size}건)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        }
        items(todayLogs, key = { it.id }) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardDark)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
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
        var newCat by remember { mutableStateOf(ProteinCategory.POWDER) }

        AlertDialog(
            onDismissRequest = { showAddProduct = false },
            containerColor = CardDark,
            title = { Text("프로틴 · 식품 직접 추가", color = TextPrimary, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("영양성분표의 '1회 제공량' 또는 '100g' 기준을 입력하시면 자동 계산됩니다.", fontSize = 11.sp, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ProteinCategory.entries.forEach { cat ->
                            val sel = newCat == cat
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) AccentCyan.copy(alpha = 0.22f) else CardElevated)
                                    .clickable { newCat = cat }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cat.label.substringBefore(" "), fontSize = 10.sp, color = if (sel) AccentCyan else TextSecondary)
                            }
                        }
                    }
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
                        vm.addCustomProteinProduct(name.trim(), s, p, newCat)
                        showAddProduct = false
                    }
                }) {
                    Text("저장")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProduct = false }) { Text("취소", color = TextSecondary) }
            }
        )
    }
}
