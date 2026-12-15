package com.sanggi.shealth.service

import com.sanggi.shealth.model.RestAlertMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 운동/휴식 타이머의 단일 진실 공급원.
 * 앱 화면(ViewModel)과 백그라운드 서비스(알림 버튼)가 같은 값을 본다.
 * 시간은 '남은 초'가 아니라 '끝나는 시각(epoch ms)'으로 저장 → 백그라운드에서도 정확.
 */
data class TimerSnapshot(
    val workoutActive: Boolean = false,
    val workoutTitle: String = "",
    val workoutStartMillis: Long = 0L,
    val restEndMillis: Long = 0L,
    val restTotalSec: Int = 0,
    val restLabel: String = "",
    val nextLabel: String = "",
    val alertMode: RestAlertMode = RestAlertMode.SOUND_VOICE,
    val alertVolume: Float = 0.9f,
    val preBeep: Boolean = true
) {
    val resting: Boolean get() = restEndMillis > 0L
}

object WorkoutTimerState {
    private val _state = MutableStateFlow(TimerSnapshot())
    val state: StateFlow<TimerSnapshot> = _state.asStateFlow()

    val current: TimerSnapshot get() = _state.value

    fun update(transform: (TimerSnapshot) -> TimerSnapshot) {
        _state.value = transform(_state.value)
    }
}
