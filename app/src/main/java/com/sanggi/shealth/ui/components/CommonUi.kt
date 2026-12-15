package com.sanggi.shealth.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanggi.shealth.ui.theme.AccentCyan
import com.sanggi.shealth.ui.theme.CardDark
import com.sanggi.shealth.ui.theme.CardElevated
import com.sanggi.shealth.ui.theme.TextPrimary
import com.sanggi.shealth.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/** 주기적으로 갱신되는 현재 시각 (타이머 표시용) */
@Composable
fun rememberNowMillis(periodMs: Long = 500L): Long {
    val now by produceState(initialValue = System.currentTimeMillis(), periodMs) {
        while (true) {
            value = System.currentTimeMillis()
            delay(periodMs)
        }
    }
    return now
}

@Composable
fun SChip(
    text: String,
    selected: Boolean = false,
    color: Color = AccentCyan,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) color.copy(alpha = 0.22f) else CardElevated)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text, fontSize = 12.sp, color = if (selected) color else TextSecondary, fontWeight = FontWeight.SemiBold)
    }
}

/** 숫자 직접 입력 다이얼로그 (무게 · 횟수 · 휴식 등) */
@Composable
fun NumberInputDialog(
    title: String,
    initial: String,
    suffix: String,
    allowDecimal: Boolean,
    helper: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (Float) -> Unit
) {
    var field by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val parsed = field.text.replace(",", ".").toFloatOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = { Text(title, color = TextPrimary, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = field,
                    onValueChange = { field = it },
                    singleLine = true,
                    suffix = { Text(suffix) },
                    keyboardOptions = KeyboardOptions(keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus)
                )
                if (helper != null) Text(helper, fontSize = 11.sp, color = TextSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (parsed != null && parsed >= 0f) onConfirm(parsed) },
                enabled = parsed != null && parsed >= 0f,
                colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
            ) { Text("확인", color = Color(0xFF04131E), fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소", color = TextSecondary) } }
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    confirmColor: Color,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = { Text(title, color = TextPrimary, fontSize = 16.sp) },
        text = { Text(message, color = TextSecondary, fontSize = 13.sp) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = confirmColor)) {
                Text(confirmText, color = Color(0xFF0B0E14), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소", color = TextSecondary) } }
    )
}

@Composable
fun ChipRow(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { content() }
}
