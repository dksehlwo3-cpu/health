package com.sanggi.shealth

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.sanggi.shealth.data.AppRepository
import com.sanggi.shealth.data.ExerciseCatalog
import com.sanggi.shealth.domain.InBodyOcrParsed
import com.sanggi.shealth.domain.ScienceEngine
import com.sanggi.shealth.domain.SplitPlan
import com.sanggi.shealth.model.ActiveExerciseState
import com.sanggi.shealth.model.AppData
import com.sanggi.shealth.model.BodyMeasurement
import com.sanggi.shealth.model.CompletedExerciseRecord
import com.sanggi.shealth.model.Exercise
import com.sanggi.shealth.model.ExerciseFeedback
import com.sanggi.shealth.model.ExerciseProgress
import com.sanggi.shealth.model.InBodyRecord
import com.sanggi.shealth.model.PainArea
import com.sanggi.shealth.model.ProteinCategory
import com.sanggi.shealth.model.ProteinLogEntry
import com.sanggi.shealth.model.ProteinProduct
import com.sanggi.shealth.model.UserProfile
import com.sanggi.shealth.model.WorkoutSession
import com.sanggi.shealth.service.ReminderReceiver
import com.sanggi.shealth.service.TimerSnapshot
import com.sanggi.shealth.service.WorkoutService
import com.sanggi.shealth.service.WorkoutTimerState
import com.sanggi.shealth.model.ExerciseSetting
import com.sanggi.shealth.model.SetLog
import com.sanggi.shealth.model.WeightUnit
import kotlinx.coroutines.launch
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repo = AppRepository(application)

    var appData by mutableStateOf(repo.load())
        private set

    var selectedTab by mutableIntStateOf(0)

    // Active workout state
    var currentPlan by mutableStateOf<SplitPlan?>(null)
        private set
    var workoutStartMillis by mutableStateOf(0L)
        private set

    // Rest timer (끝나는 시각 기준 — 백그라운드에서도 정확)
    var restEndMillis by mutableStateOf(0L)
        private set
    var restTotalSec by mutableIntStateOf(0)
        private set
    var restTargetName by mutableStateOf("")
        private set

    // OCR States
    var isOcrProcessing by mutableStateOf(false)
        private set
    var lastInBodyOcrResult by mutableStateOf<InBodyOcrParsed?>(null)
    var lastInBodyPhotoPath by mutableStateOf<String?>(null)

    var equipmentScanMatches by mutableStateOf<List<Exercise>>(emptyList())
    var equipmentScanPhotoPath by mutableStateOf<String?>(null)
    var equipmentScanNoMatchPrompt by mutableStateOf(false)

    var statusMessage by mutableStateOf<String?>(null)

    private val recognizer by lazy {
        TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
    }

    init {
        // 앱이 강제 종료됐다가 다시 열려도 진행 중 운동을 이어간다
        repo.loadActiveWorkout()?.let { snap ->
            currentPlan = snap.plan
            workoutStartMillis = snap.startMillis
            val stillResting = snap.restEndMillis > System.currentTimeMillis()
            restEndMillis = if (stillResting) snap.restEndMillis else 0L
            restTotalSec = snap.restTotalSec
            restTargetName = snap.restLabel
            pushTimerState(nextLabel = snap.nextLabel)
            WorkoutService.start(getApplication())
        }
        // 알림창 버튼(+15초/건너뛰기)이나 서비스의 종료 처리를 화면에 반영
        viewModelScope.launch {
            WorkoutTimerState.state.collect { s ->
                if (currentPlan != null && s.workoutActive) {
                    if (s.restEndMillis != restEndMillis) {
                        restEndMillis = s.restEndMillis
                        restTotalSec = s.restTotalSec
                        persistActive()
                    }
                }
            }
        }
    }

    fun todayDateKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).format(Date())
    }

    private fun updateAndSave(transform: (AppData) -> AppData) {
        appData = transform(appData)
        repo.save(appData)
    }

    fun updateProfile(profile: UserProfile) {
        updateAndSave { it.copy(profile = profile) }
        ReminderReceiver.scheduleDaily(
            getApplication(),
            profile.reminderEnabled,
            profile.reminderHour,
            profile.reminderMinute,
            profile.reminderDays
        )
        if (currentPlan != null) pushTimerState()
    }

    // ================= 타이머 동기화 =================
    private fun pushTimerState(nextLabel: String? = null) {
        val plan = currentPlan
        val p = appData.profile
        WorkoutTimerState.update {
            it.copy(
                workoutActive = plan != null,
                workoutTitle = plan?.let { pl -> ScienceEngine.templates[pl.templateKey]?.short ?: pl.splitName } ?: "",
                workoutStartMillis = workoutStartMillis,
                restEndMillis = restEndMillis,
                restTotalSec = restTotalSec,
                restLabel = restTargetName,
                nextLabel = nextLabel ?: it.nextLabel,
                alertMode = p.restAlertMode,
                alertVolume = p.restAlertVolume,
                preBeep = p.restPreBeep
            )
        }
    }

    private fun persistActive() {
        val plan = currentPlan ?: return
        repo.saveActiveWorkout(
            AppRepository.ActiveWorkoutSnapshot(
                plan = plan,
                startMillis = workoutStartMillis,
                restEndMillis = restEndMillis,
                restTotalSec = restTotalSec,
                restLabel = restTargetName,
                nextLabel = WorkoutTimerState.current.nextLabel
            )
        )
    }

    private fun setPlan(plan: SplitPlan) {
        currentPlan = plan
        persistActive()
    }

    private fun mutateExercise(exerciseIndex: Int, transform: (ActiveExerciseState) -> ActiveExerciseState) {
        val plan = currentPlan ?: return
        val list = plan.exercises.toMutableList()
        val old = list.getOrNull(exerciseIndex) ?: return
        list[exerciseIndex] = transform(old)
        setPlan(plan.copy(exercises = list))
    }

    // ================= 운동 진행 =================
    fun startWorkout(
        durationMin: Int = appData.profile.preferredDurationMin,
        splitIndex: Int? = null,
        deloadOverride: Boolean? = null
    ) {
        if (currentPlan != null) {
            selectedTab = 1
            return
        }
        val idx = splitIndex ?: ScienceEngine.nextSplitIndex(appData)
        val plan = ScienceEngine.buildWorkoutPlan(appData, idx, durationMin, deloadOverride)
        currentPlan = plan
        workoutStartMillis = System.currentTimeMillis()
        restEndMillis = 0L
        restTotalSec = 0
        restTargetName = ""
        pushTimerState(nextLabel = "")
        persistActive()
        WorkoutService.start(getApplication())
        selectedTab = 1
    }

    fun switchSplitInWorkout(splitIndex: Int) {
        val plan = currentPlan ?: return
        val anyDone = plan.exercises.any { e -> e.sets.any { it.completed } }
        if (anyDone) {
            statusMessage = "이미 완료한 세트가 있어 루틴을 통째로 바꿀 수 없어요. '운동 추가'로 종목을 더하세요."
            return
        }
        setPlan(ScienceEngine.buildWorkoutPlan(appData, splitIndex, plan.durationMin, plan.isDeloadSession))
        pushTimerState()
    }

    private fun nextLabelAfter(plan: SplitPlan, exIdx: Int, setIdx: Int): String {
        val ex = plan.exercises.getOrNull(exIdx) ?: return ""
        val nextSet = ex.sets.withIndex().firstOrNull { (i, st) -> i > setIdx && !st.completed }
        if (nextSet != null) {
            val st = nextSet.value
            val workIdx = ex.sets.take(nextSet.index + 1).count { !it.isWarmup }
            val w = if (ScienceEngine.isWeighted(ex.exercise)) " ${ScienceEngine.formatKg(st.weight)}${spokenUnit(ex.unit)}" else ""
            return if (st.isWarmup) "${ex.exercise.nameKo} 워밍업" else "${ex.exercise.nameKo} ${workIdx}세트$w"
        }
        val nextEx = plan.exercises.drop(exIdx + 1).firstOrNull { e -> e.sets.any { !it.completed } }
        return nextEx?.let { "다음 운동 ${it.exercise.nameKo}" } ?: "마지막 세트까지 끝났어요. 운동 완료를 눌러주세요"
    }

    private fun spokenUnit(u: WeightUnit) = when (u) {
        WeightUnit.KG -> "킬로"
        WeightUnit.LB -> "파운드"
        WeightUnit.STACK -> "칸"
    }

    // 휴식 자동 학습: 같은 운동의 본세트 완료 간격 = 실제 휴식 + 수행 시간
    private val lastWorkSetDoneAt = mutableMapOf<String, Long>()
    private val observedRest = mutableMapOf<String, MutableList<Int>>()

    private fun recordRestSample(exId: String, isWarmup: Boolean) {
        val now = System.currentTimeMillis()
        if (isWarmup) return
        val prev = lastWorkSetDoneAt[exId]
        if (prev != null) {
            val actual = ((now - prev) / 1000L).toInt() - 35 // 세트 수행 약 35초 제외
            if (actual in 20..400) observedRest.getOrPut(exId) { mutableListOf() }.add(actual)
        }
        lastWorkSetDoneAt[exId] = now
    }

    fun toggleSetCompleted(exerciseIndex: Int, setIndex: Int) {
        val plan = currentPlan ?: return
        val exState = plan.exercises.getOrNull(exerciseIndex) ?: return
        val s = exState.sets.getOrNull(setIndex) ?: return
        val newCompleted = !s.completed
        if (newCompleted) recordRestSample(exState.exercise.id, s.isWarmup)
        mutateExercise(exerciseIndex) { e ->
            e.copy(sets = e.sets.mapIndexed { i, st -> if (i == setIndex) st.copy(completed = newCompleted) else st })
        }
        if (newCompleted) {
            val updated = currentPlan ?: return
            val label = nextLabelAfter(updated, exerciseIndex, setIndex)
            val allDone = updated.exercises.all { e -> e.sets.all { it.completed } }
            if (!allDone && !exState.exercise.isCardio) {
                val rest = if (s.isWarmup) 45 else exState.restSec
                val workNo = exState.sets.take(setIndex + 1).count { !it.isWarmup }
                val doneName = if (s.isWarmup) "워밍업" else "${workNo}세트"
                startRestTimer("${exState.exercise.nameKo} $doneName 완료", rest, label)
            } else if (allDone) {
                skipRestTimer()
                statusMessage = "모든 세트 완료! 위의 '운동 완료'를 눌러 기록을 저장하세요."
            }
        }
    }

    /**
     * 무게 지정. 본세트 무게를 바꾸면 아래쪽 아직 안 한 본세트도 전부 같은 무게로 맞춘다.
     * (무게가 바뀔 때만 손대면 되도록) 워밍업 세트를 바꿀 땐 그 세트만 바뀐다.
     */
    fun setSetWeight(exerciseIndex: Int, setIndex: Int, value: Float) {
        mutateExercise(exerciseIndex) { e ->
            val target = e.sets.getOrNull(setIndex) ?: return@mutateExercise e
            val v = value.coerceIn(0f, 2000f)
            e.copy(sets = e.sets.mapIndexed { i, st ->
                when {
                    i == setIndex -> st.copy(weight = v)
                    !target.isWarmup && i > setIndex && !st.completed && !st.isWarmup -> st.copy(weight = v)
                    else -> st
                }
            })
        }
    }

    fun adjustSetWeight(exerciseIndex: Int, setIndex: Int, direction: Int) {
        val e = currentPlan?.exercises?.getOrNull(exerciseIndex) ?: return
        val st = e.sets.getOrNull(setIndex) ?: return
        val step = if (e.step > 0f) e.step else 1f
        setSetWeight(exerciseIndex, setIndex, (st.weight + direction * step).coerceAtLeast(0f))
    }

    fun setSetReps(exerciseIndex: Int, setIndex: Int, value: Int) {
        mutateExercise(exerciseIndex) { e ->
            e.copy(sets = e.sets.mapIndexed { i, st -> if (i == setIndex) st.copy(reps = value.coerceIn(1, 300)) else st })
        }
    }

    fun adjustSetReps(exerciseIndex: Int, setIndex: Int, delta: Int) {
        val st = currentPlan?.exercises?.getOrNull(exerciseIndex)?.sets?.getOrNull(setIndex) ?: return
        setSetReps(exerciseIndex, setIndex, st.reps + delta)
    }

    fun addSet(exerciseIndex: Int) {
        mutateExercise(exerciseIndex) { e ->
            val last = e.sets.lastOrNull { !it.isWarmup }
            val n = e.sets.count { !it.isWarmup } + 1
            e.copy(sets = e.sets + SetLog(n, last?.weight ?: e.recommendedWeight, last?.reps ?: e.targetRepMin))
        }
    }

    fun removeSet(exerciseIndex: Int) {
        mutateExercise(exerciseIndex) { e ->
            val idx = e.sets.indexOfLast { !it.completed }
            if (idx < 0 || e.sets.size <= 1) e else e.copy(sets = e.sets.filterIndexed { i, _ -> i != idx })
        }
    }

    fun addExercise(ex: Exercise) {
        val plan = currentPlan ?: return
        val st = ScienceEngine.toActiveState(ex, appData, plan.durationMin, plan.isDeloadSession)
        setPlan(plan.copy(exercises = plan.exercises + st))
        statusMessage = "'${ex.nameKo}' 추가됨"
    }

    fun removeExercise(exerciseIndex: Int) {
        val plan = currentPlan ?: return
        val e = plan.exercises.getOrNull(exerciseIndex) ?: return
        if (e.sets.any { it.completed }) {
            statusMessage = "이미 한 세트는 기록에 남겨둘게요. 남은 세트만 지우려면 '세트 -'를 누르세요."
            return
        }
        setPlan(plan.copy(exercises = plan.exercises.filterIndexed { i, _ -> i != exerciseIndex }))
    }

    fun moveExercise(exerciseIndex: Int, delta: Int) {
        val plan = currentPlan ?: return
        val to = exerciseIndex + delta
        if (to !in plan.exercises.indices || exerciseIndex !in plan.exercises.indices) return
        val list = plan.exercises.toMutableList()
        val item = list.removeAt(exerciseIndex)
        list.add(to, item)
        setPlan(plan.copy(exercises = list))
    }

    fun swapExercise(exerciseIndex: Int, newExercise: Exercise) {
        val plan = currentPlan ?: return
        val old = plan.exercises.getOrNull(exerciseIndex) ?: return
        val replaced = ScienceEngine.toActiveState(
            ex = newExercise,
            data = appData,
            durationMin = plan.durationMin,
            isDeload = plan.isDeloadSession,
            swappedFromName = old.exercise.nameKo
        )
        mutateExercise(exerciseIndex) { replaced }
    }

    private fun saveExerciseSetting(exId: String, transform: (ExerciseSetting) -> ExerciseSetting) {
        updateAndSave { d ->
            val cur = d.exerciseSettings[exId] ?: ExerciseSetting()
            d.copy(exerciseSettings = d.exerciseSettings + (exId to transform(cur)))
        }
    }

    /** 이 기구의 무게 단위 변경 (kg ↔ lb ↔ 칸). 다음에도 이 기구는 이 단위로 기억. */
    fun changeExerciseUnit(exerciseIndex: Int, unit: WeightUnit) {
        val e = currentPlan?.exercises?.getOrNull(exerciseIndex) ?: return
        if (e.unit == unit) return
        val newStep = ScienceEngine.defaultStep(e.exercise, unit)
        saveExerciseSetting(e.exercise.id) { it.copy(unit = unit, step = null) }
        mutateExercise(exerciseIndex) { st ->
            fun conv(w: Float): Float {
                val c = ScienceEngine.convert(w, st.unit, unit)
                return if (c != null) ScienceEngine.roundTo(c, newStep) else w
            }
            st.copy(
                unit = unit,
                step = newStep,
                recommendedWeight = conv(st.recommendedWeight),
                sets = st.sets.map { s -> s.copy(weight = conv(s.weight)) }
            )
        }
    }

    fun changeExerciseStep(exerciseIndex: Int, step: Float) {
        val e = currentPlan?.exercises?.getOrNull(exerciseIndex) ?: return
        if (step <= 0f) return
        saveExerciseSetting(e.exercise.id) { it.copy(unit = e.unit, step = step) }
        mutateExercise(exerciseIndex) { it.copy(step = step) }
    }

    /** 이 기구의 휴식 시간 변경 (remember=true면 다음에도 적용) */
    fun changeExerciseRest(exerciseIndex: Int, sec: Int, remember: Boolean) {
        val e = currentPlan?.exercises?.getOrNull(exerciseIndex) ?: return
        val v = sec.coerceIn(10, 600)
        if (remember) saveExerciseSetting(e.exercise.id) { it.copy(restSec = v, restManual = true) }
        mutateExercise(exerciseIndex) { it.copy(restSec = v) }
    }

    fun setExerciseFeedback(exerciseIndex: Int, feedback: ExerciseFeedback, joint: PainArea? = null) {
        mutateExercise(exerciseIndex) { it.copy(feedback = feedback, feedbackJoint = joint) }
        if (feedback == ExerciseFeedback.PAIN && joint != null) {
            val updatedPain = appData.profile.painAreas + joint
            updateProfile(appData.profile.copy(painAreas = updatedPain))
            statusMessage = "${joint.label} 주의가 설정에 반영되었습니다. 다음부터 안전한 기구로 대체됩니다."
        }
    }

    fun startRestTimer(label: String, seconds: Int, nextLabel: String = "") {
        restTargetName = label
        restTotalSec = seconds
        restEndMillis = System.currentTimeMillis() + seconds * 1000L
        pushTimerState(nextLabel = nextLabel)
        persistActive()
    }

    fun adjustRestTimer(deltaSec: Int) {
        if (restEndMillis <= 0L) return
        val next = restEndMillis + deltaSec * 1000L
        if (next <= System.currentTimeMillis() + 1000L) {
            skipRestTimer()
            return
        }
        restEndMillis = next
        restTotalSec = (restTotalSec + deltaSec).coerceAtLeast(1)
        pushTimerState()
        persistActive()
    }

    fun skipRestTimer() {
        restEndMillis = 0L
        pushTimerState()
        persistActive()
    }

    private fun endWorkoutSession() {
        currentPlan = null
        restEndMillis = 0L
        repo.clearActiveWorkout()
        WorkoutTimerState.update { TimerSnapshot() }
        selectedTab = 0
    }

    fun finishWorkout() {
        val plan = currentPlan ?: return
        val now = System.currentTimeMillis()
        val elapsedSec = ((now - workoutStartMillis) / 1000L).toInt().coerceAtLeast(60)

        val records = mutableListOf<CompletedExerciseRecord>()
        val newProg = appData.exerciseProgress.toMutableMap()
        var sessionVolume = 0f

        for (exState in plan.exercises) {
            val doneSets = exState.sets.filter { it.completed }
            if (doneSets.isEmpty()) continue
            val work = doneSets.filter { !it.isWarmup }.ifEmpty { doneSets }
            val vol = if (!ScienceEngine.isWeighted(exState.exercise)) 0f
            else work.sumOf { (ScienceEngine.toKg(it.weight, exState.unit) * it.reps).toDouble() }.toFloat()
            val maxW = work.maxOfOrNull { it.weight } ?: exState.recommendedWeight
            val avgReps = work.map { it.reps }.average().toInt()
            sessionVolume += vol

            records.add(
                CompletedExerciseRecord(
                    exerciseId = exState.exercise.id,
                    exerciseNameKo = exState.exercise.nameKo,
                    setsCount = work.size,
                    totalVolumeKg = vol,
                    maxWeight = maxW,
                    unit = exState.unit,
                    feedback = exState.feedback,
                    setsDetail = doneSets
                )
            )

            ScienceEngine.nextPrescription(exState, appData.exerciseProgress[exState.exercise.id], now)?.let {
                newProg[exState.exercise.id] = it
            }
        }

        if (records.isEmpty()) {
            endWorkoutSession()
            statusMessage = "완료한 세트가 없어 기록하지 않았어요."
            return
        }

        val session = WorkoutSession(
            id = UUID.randomUUID().toString(),
            dateMillis = now,
            splitIndex = plan.splitIndex,
            splitName = plan.splitName,
            templateKey = plan.templateKey,
            durationMin = (elapsedSec + 30) / 60,
            totalVolumeKg = sessionVolume,
            isMinimalMode = plan.durationMin <= 20 || records.size <= 2,
            exercises = records,
            startMillis = workoutStartMillis,
            durationSec = elapsedSec
        )

        // 신기록(추정 1RM) 확인
        val prs = mutableListOf<String>()
        for (rec in records) {
            val ex = ExerciseCatalog.byId(rec.exerciseId) ?: continue
            if (!ScienceEngine.isWeighted(ex) || !rec.unit.convertible) continue
            val today = rec.setsDetail.filter { !it.isWarmup }.maxOfOrNull { ScienceEngine.e1rmKg(it, rec.unit) } ?: continue
            val best = appData.workoutSessions.flatMap { it.exercises }
                .filter { it.exerciseId == rec.exerciseId && it.unit.convertible }
                .flatMap { r -> r.setsDetail.filter { !it.isWarmup }.map { ScienceEngine.e1rmKg(it, r.unit) } }
                .maxOrNull()
            if (best != null && today > best + 0.4f) prs.add(rec.exerciseNameKo.substringBefore(" ("))
        }

        // 휴식 자동 학습: 실제로 쉰 시간이 계획과 15초 이상 차이 나면 다음부터 반영
        val learned = mutableListOf<String>()
        var newSettings = appData.exerciseSettings
        if (appData.profile.autoLearnRest) {
            for (exState in plan.exercises) {
                val id = exState.exercise.id
                val samples = observedRest[id] ?: continue
                if (samples.size < 2 || exState.exercise.isCardio) continue
                val cur = newSettings[id] ?: ExerciseSetting()
                if (cur.restManual) continue
                val median = samples.sorted()[samples.size / 2]
                val rounded = (((median + 7) / 15) * 15).coerceIn(30, 300)
                if (kotlin.math.abs(rounded - exState.restSec) >= 15) {
                    newSettings = newSettings + (id to cur.copy(restSec = rounded))
                    learned.add("${exState.exercise.nameKo.substringBefore(" (")} ${exState.restSec}→${rounded}초")
                }
            }
        }
        observedRest.clear()
        lastWorkSetDoneAt.clear()

        updateAndSave {
            it.copy(
                workoutSessions = it.workoutSessions + session,
                exerciseProgress = newProg,
                exerciseSettings = newSettings
            )
        }
        endWorkoutSession()
        statusMessage = buildString {
            append("오늘 운동 완료! ${ScienceEngine.formatDuration(elapsedSec)} · 총 ${ScienceEngine.formatKg(sessionVolume)}kg")
            if (prs.isNotEmpty()) append("\n🏆 신기록: ${prs.joinToString()}")
            if (learned.isNotEmpty()) append("\n⏱ 휴식 자동 조정: ${learned.joinToString()}")
        }
    }

    fun cancelWorkout() {
        observedRest.clear()
        lastWorkSetDoneAt.clear()
        endWorkoutSession()
    }

    /** 이 운동을 지난번에 했을 때의 본세트들 (세트별 '지난번' 표시용) */
    fun lastSetsFor(exerciseId: String): Pair<List<SetLog>, WeightUnit>? {
        val rec = appData.workoutSessions.sortedByDescending { it.dateMillis }
            .firstNotNullOfOrNull { s -> s.exercises.firstOrNull { it.exerciseId == exerciseId && it.setsDetail.isNotEmpty() } }
            ?: return null
        return rec.setsDetail.filter { !it.isWarmup } to rec.unit
    }

    /** 운동별 최고 추정 1RM 추이 (kg) — 성장 그래프용 */
    fun e1rmHistory(exerciseId: String): List<Pair<Long, Float>> =
        appData.workoutSessions.sortedBy { it.dateMillis }.mapNotNull { s ->
            val r = s.exercises.firstOrNull { it.exerciseId == exerciseId && it.unit.convertible } ?: return@mapNotNull null
            val best = r.setsDetail.filter { !it.isWarmup }.maxOfOrNull { ScienceEngine.e1rmKg(it, r.unit) } ?: return@mapNotNull null
            if (best > 0f) s.dateMillis to best else null
        }

    fun deleteSession(id: String) {
        updateAndSave { it.copy(workoutSessions = it.workoutSessions.filterNot { s -> s.id == id }) }
    }

    private var testPlayer: com.sanggi.shealth.service.RestAlertPlayer? = null

    fun testRestAlert() {
        val p = appData.profile
        val player = testPlayer ?: com.sanggi.shealth.service.RestAlertPlayer(getApplication()).also { testPlayer = it }
        // TTS 엔진 준비 시간을 고려해 살짝 늦게 재생
        viewModelScope.launch {
            kotlinx.coroutines.delay(600L)
            player.playFinish(p.restAlertMode, p.restAlertVolume, "휴식 끝. 레그 프레스 2세트 시작하세요.")
        }
    }

    override fun onCleared() {
        testPlayer?.release()
        testPlayer = null
        super.onCleared()
    }

    // 판마 보상 버튼을 이미 누른 세션 (화면 표시용, 중복 지급은 게임이 막음)
    var claimedRewardIds by mutableStateOf(
        getApplication<Application>().getSharedPreferences("fm_reward", android.content.Context.MODE_PRIVATE)
            .getStringSet("claimed", emptySet())?.toSet() ?: emptySet()
    )
        private set

    fun markRewardClaimed(sessionId: String) {
        claimedRewardIds = claimedRewardIds + sessionId
        getApplication<Application>().getSharedPreferences("fm_reward", android.content.Context.MODE_PRIVATE)
            .edit().putStringSet("claimed", claimedRewardIds).apply()
    }

    /** 오늘 운동한 총 시간(초): 완료 기록 + 진행 중 운동 */
    fun todayWorkoutSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val dayStart = cal.timeInMillis
        val done = appData.workoutSessions.filter { it.dateMillis >= dayStart }.sumOf { it.durationSec }
        val live = if (currentPlan != null && workoutStartMillis > 0L) ((nowMillis - maxOf(workoutStartMillis, dayStart)) / 1000L).toInt().coerceAtLeast(0) else 0
        return done + live
    }

    // ================= Protein =================
    fun addProteinLog(label: String, grams: Float, proteinGrams: Float) {
        val entry = ProteinLogEntry(
            id = UUID.randomUUID().toString(),
            dateKey = todayDateKey(),
            label = label,
            grams = grams,
            proteinGrams = proteinGrams,
            timestampMillis = System.currentTimeMillis()
        )
        updateAndSave { it.copy(proteinLogs = it.proteinLogs + entry) }
    }

    fun deleteProteinLog(id: String) {
        updateAndSave { it.copy(proteinLogs = it.proteinLogs.filterNot { e -> e.id == id }) }
    }

    fun addCustomProteinProduct(name: String, servingGrams: Float, proteinPerServing: Float, category: ProteinCategory = ProteinCategory.POWDER) {
        val prod = ProteinProduct(
            id = "custom_${System.currentTimeMillis()}",
            name = name,
            servingGrams = servingGrams,
            proteinPerServing = proteinPerServing,
            category = category,
            isCustom = true
        )
        updateAndSave { it.copy(proteinProducts = it.proteinProducts + prod) }
    }

    // ================= InBody & Tape Measure =================
    fun processInBodyImage(uri: Uri) {
        val ctx = getApplication<Application>()
        val savedPath = repo.saveLocalImage(uri, "inbody")
        lastInBodyPhotoPath = savedPath
        isOcrProcessing = true
        try {
            val image = InputImage.fromFilePath(ctx, uri)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    isOcrProcessing = false
                    lastInBodyOcrResult = ScienceEngine.parseInBodyOcr(result.text)
                }
                .addOnFailureListener {
                    isOcrProcessing = false
                    lastInBodyOcrResult = InBodyOcrParsed(null, null, null)
                }
        } catch (_: Exception) {
            isOcrProcessing = false
        }
    }

    fun saveInBodyRecord(weightKg: Float, skeletalMuscleKg: Float, bodyFatPct: Float) {
        val rec = InBodyRecord(
            id = UUID.randomUUID().toString(),
            dateMillis = System.currentTimeMillis(),
            weightKg = weightKg,
            skeletalMuscleKg = skeletalMuscleKg,
            bodyFatPct = bodyFatPct,
            photoPath = lastInBodyPhotoPath
        )
        updateAndSave {
            it.copy(
                inBodyRecords = it.inBodyRecords + rec,
                profile = it.profile.copy(weightKg = weightKg, bodyFatPct = bodyFatPct)
            )
        }
        lastInBodyOcrResult = null
        lastInBodyPhotoPath = null
        statusMessage = "인바디 기록이 저장되었습니다."
    }

    fun saveBodyMeasurement(
        shoulderCm: Float,
        chestCm: Float,
        waistCm: Float,
        hipCm: Float,
        armCm: Float,
        thighCm: Float
    ) {
        val rec = BodyMeasurement(
            id = UUID.randomUUID().toString(),
            dateMillis = System.currentTimeMillis(),
            shoulderCm = shoulderCm,
            chestCm = chestCm,
            waistCm = waistCm,
            hipCm = hipCm,
            armCm = armCm,
            thighCm = thighCm
        )
        updateAndSave { it.copy(bodyMeasurements = it.bodyMeasurements + rec) }
        statusMessage = "줄자 체형 기록이 저장되었습니다."
    }

    // ================= Gym Equipment & Nameplate OCR =================
    fun toggleOwnedEquipment(exerciseId: String) {
        updateAndSave { data ->
            val current = data.ownedEquipmentIds.toMutableSet()
            if (exerciseId in current) current.remove(exerciseId) else current.add(exerciseId)
            data.copy(ownedEquipmentIds = current)
        }
    }

    fun processEquipmentImage(uri: Uri) {
        val ctx = getApplication<Application>()
        val savedPath = repo.saveLocalImage(uri, "machine")
        equipmentScanPhotoPath = savedPath
        isOcrProcessing = true
        equipmentScanMatches = emptyList()
        equipmentScanNoMatchPrompt = false
        try {
            val image = InputImage.fromFilePath(ctx, uri)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    isOcrProcessing = false
                    val matches = ScienceEngine.matchEquipmentOcr(result.text)
                    if (matches.isNotEmpty()) {
                        equipmentScanMatches = matches
                    } else {
                        equipmentScanNoMatchPrompt = true
                    }
                }
                .addOnFailureListener {
                    isOcrProcessing = false
                    equipmentScanNoMatchPrompt = true
                }
        } catch (_: Exception) {
            isOcrProcessing = false
            equipmentScanNoMatchPrompt = true
        }
    }

    fun confirmScannedEquipment(exercise: Exercise) {
        val photo = equipmentScanPhotoPath
        updateAndSave { data ->
            val nextOwned = data.ownedEquipmentIds + exercise.id
            val nextPhotos = if (photo != null) {
                data.machinePhotoPaths + (exercise.id to photo)
            } else data.machinePhotoPaths
            data.copy(ownedEquipmentIds = nextOwned, machinePhotoPaths = nextPhotos)
        }
        equipmentScanMatches = emptyList()
        equipmentScanPhotoPath = null
        equipmentScanNoMatchPrompt = false
        statusMessage = "'${exercise.nameKo}' 기구가 내 헬스장에 등록되었습니다."
    }

    fun dismissEquipmentScan() {
        equipmentScanMatches = emptyList()
        equipmentScanPhotoPath = null
        equipmentScanNoMatchPrompt = false
    }

    // ================= Backup =================
    fun exportBackupToUri(uri: Uri) {
        try {
            val json = repo.exportJsonString(appData)
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }
            statusMessage = "전체 기록 백업 파일이 저장되었습니다."
        } catch (_: Exception) {
            statusMessage = "백업 저장에 실패했습니다."
        }
    }

    fun importBackupFromUri(uri: Uri) {
        try {
            val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use { inp ->
                inp.bufferedReader(Charsets.UTF_8).readText()
            } ?: return
            val restored = repo.importJsonString(raw)
            if (restored != null) {
                appData = restored
                statusMessage = "백업에서 모든 기록을 복원했습니다."
            } else {
                statusMessage = "올바른 백업 파일이 아닙니다."
            }
        } catch (_: Exception) {
            statusMessage = "백업 복원에 실패했습니다."
        }
    }
}
