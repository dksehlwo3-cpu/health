package com.sanggi.shealth.domain

import com.sanggi.shealth.data.ExerciseCatalog
import com.sanggi.shealth.model.ActiveExerciseState
import com.sanggi.shealth.model.AppData
import com.sanggi.shealth.model.BodyFocus
import com.sanggi.shealth.model.BodyMeasurement
import com.sanggi.shealth.model.Exercise
import com.sanggi.shealth.model.ExerciseFeedback
import com.sanggi.shealth.model.FitnessGoal
import com.sanggi.shealth.model.Gender
import com.sanggi.shealth.model.MuscleCategory
import com.sanggi.shealth.model.SetLog
import com.sanggi.shealth.model.UserProfile
import com.sanggi.shealth.model.WeightUnit
import com.sanggi.shealth.model.EquipmentType
import com.sanggi.shealth.model.ExerciseProgress
import java.util.Locale
import kotlin.math.roundToInt

data class SplitPlan(
    val splitIndex: Int,
    val splitName: String,
    val subtitle: String,
    val exercises: List<ActiveExerciseState>,
    val isDeloadSession: Boolean,
    val deloadReason: String?,
    val rationale: List<String> = emptyList(),
    val estimatedMin: Int = 0,
    val durationMin: Int = 45,
    val templateKey: String = ""
)

data class BodyAnalysisResult(
    val shoulderToWaist: Float?,
    val waistToHeight: Float?,
    val summary: String,
    val recommendations: List<String>,
    val suggestedShoulderFocus: BodyFocus = BodyFocus.NORMAL,
    val suggestedBackFocus: BodyFocus = BodyFocus.NORMAL,
    val suggestedLegFocus: BodyFocus = BodyFocus.NORMAL
)

data class InBodyOcrParsed(
    val weightKg: Float?,
    val skeletalMuscleKg: Float?,
    val bodyFatPct: Float?
)

data class Zone2HrInfo(
    val maxHr: Int,
    val minBpm: Int,
    val maxBpm: Int,
    val guideText: String
)

object ScienceEngine {

    // ---------------- 주간 프로그램 ----------------
    data class DayTemplate(val key: String, val title: String, val short: String, val slots: List<List<String>>, val cardio: String)

    val templates: Map<String, DayTemplate> = listOf(
        DayTemplate("FULL_A", "전신 A (가슴 · 등 · 하체)", "전신A", listOf(
            listOf("chest_press_machine", "dumbbell_chest_press"),
            listOf("lat_pulldown", "assisted_pullup", "seated_cable_row"),
            listOf("leg_press"),
            listOf("lateral_raise_machine", "dumbbell_lateral_raise"),
            listOf("leg_curl"),
            listOf("dead_bug", "forearm_plank")
        ), "incline_treadmill"),
        DayTemplate("FULL_B", "전신 B (윗가슴 · 등중앙 · 엉덩이)", "전신B", listOf(
            listOf("incline_chest_press", "pec_deck_fly"),
            listOf("seated_cable_row", "chest_supported_row"),
            listOf("hip_thrust_machine", "leg_press"),
            listOf("cable_face_pull", "reverse_pec_deck"),
            listOf("leg_extension"),
            listOf("tricep_pushdown"),
            listOf("abdominal_crunch_machine", "dead_bug")
        ), "stationary_bike"),
        DayTemplate("FULL_C", "전신 C (어깨 · 등 · 하체 · 팔)", "전신C", listOf(
            listOf("shoulder_press_machine", "lateral_raise_machine"),
            listOf("chest_supported_row", "lat_pulldown"),
            listOf("leg_press"),
            listOf("pec_deck_fly", "cable_chest_fly"),
            listOf("leg_curl"),
            listOf("cable_hammer_curl", "bicep_curl_machine"),
            listOf("forearm_plank", "dead_bug")
        ), "incline_treadmill"),
        DayTemplate("UPPER_A", "상체 A (가슴 · 등 · 어깨 · 팔)", "상체A", listOf(
            listOf("chest_press_machine", "dumbbell_chest_press"),
            listOf("lat_pulldown", "assisted_pullup"),
            listOf("lateral_raise_machine", "dumbbell_lateral_raise"),
            listOf("seated_cable_row", "chest_supported_row"),
            listOf("tricep_pushdown"),
            listOf("cable_hammer_curl", "bicep_curl_machine"),
            listOf("abdominal_crunch_machine", "dead_bug")
        ), "incline_treadmill"),
        DayTemplate("UPPER_B", "상체 B (윗가슴 · 등 두께 · 후면어깨)", "상체B", listOf(
            listOf("incline_chest_press", "pec_deck_fly"),
            listOf("chest_supported_row", "seated_cable_row"),
            listOf("shoulder_press_machine", "lateral_raise_machine"),
            listOf("assisted_pullup", "lat_pulldown"),
            listOf("cable_face_pull", "reverse_pec_deck"),
            listOf("cable_overhead_tricep", "tricep_pushdown"),
            listOf("bicep_curl_machine", "cable_hammer_curl")
        ), "stationary_bike"),
        DayTemplate("LOWER_A", "하체 A (앞허벅지 · 햄스트링 · 코어)", "하체A", listOf(
            listOf("leg_press"),
            listOf("leg_curl"),
            listOf("hip_thrust_machine", "hip_abduction"),
            listOf("leg_extension"),
            listOf("calf_raise_machine"),
            listOf("forearm_plank", "dead_bug")
        ), "stationary_bike"),
        DayTemplate("LOWER_B", "하체 B (엉덩이 · 허벅지 · 종아리)", "하체B", listOf(
            listOf("hip_thrust_machine", "leg_press"),
            listOf("leg_press"),
            listOf("leg_curl"),
            listOf("hip_abduction"),
            listOf("leg_extension"),
            listOf("calf_raise_machine"),
            listOf("abdominal_crunch_machine", "dead_bug")
        ), "incline_treadmill"),
        DayTemplate("PUSH_A", "밀기 A (가슴 · 어깨 · 삼두)", "밀기A", listOf(
            listOf("chest_press_machine", "dumbbell_chest_press"),
            listOf("incline_chest_press", "pec_deck_fly"),
            listOf("lateral_raise_machine", "dumbbell_lateral_raise"),
            listOf("pec_deck_fly", "cable_chest_fly"),
            listOf("tricep_pushdown"),
            listOf("cable_overhead_tricep"),
            listOf("abdominal_crunch_machine", "dead_bug")
        ), "incline_treadmill"),
        DayTemplate("PUSH_B", "밀기 B (윗가슴 · 어깨 · 삼두)", "밀기B", listOf(
            listOf("incline_chest_press", "chest_press_machine"),
            listOf("shoulder_press_machine", "lateral_raise_machine"),
            listOf("cable_chest_fly", "pec_deck_fly"),
            listOf("dumbbell_lateral_raise", "lateral_raise_machine"),
            listOf("cable_overhead_tricep", "tricep_pushdown"),
            listOf("dead_bug", "forearm_plank")
        ), "incline_treadmill"),
        DayTemplate("PULL_A", "당기기 A (등 넓이 · 후면어깨 · 이두)", "당기기A", listOf(
            listOf("lat_pulldown", "assisted_pullup"),
            listOf("seated_cable_row", "chest_supported_row"),
            listOf("cable_face_pull", "reverse_pec_deck"),
            listOf("chest_supported_row", "seated_cable_row"),
            listOf("cable_hammer_curl", "bicep_curl_machine"),
            listOf("back_extension"),
            listOf("dead_bug", "forearm_plank")
        ), "stationary_bike"),
        DayTemplate("PULL_B", "당기기 B (등 두께 · 후면어깨 · 이두)", "당기기B", listOf(
            listOf("assisted_pullup", "lat_pulldown"),
            listOf("chest_supported_row", "seated_cable_row"),
            listOf("reverse_pec_deck", "cable_face_pull"),
            listOf("seated_cable_row", "lat_pulldown"),
            listOf("bicep_curl_machine", "cable_hammer_curl"),
            listOf("back_extension", "dead_bug")
        ), "stationary_bike"),
        DayTemplate("LEGS_A", "하체 A (앞허벅지 · 햄스트링)", "하체A", listOf(
            listOf("leg_press"),
            listOf("leg_curl"),
            listOf("hip_thrust_machine", "hip_abduction"),
            listOf("leg_extension"),
            listOf("calf_raise_machine"),
            listOf("forearm_plank", "dead_bug")
        ), "stationary_bike"),
        DayTemplate("LEGS_B", "하체 B (엉덩이 · 허벅지 · 종아리)", "하체B", listOf(
            listOf("hip_thrust_machine", "leg_press"),
            listOf("leg_press"),
            listOf("leg_curl"),
            listOf("hip_abduction"),
            listOf("leg_extension"),
            listOf("calf_raise_machine"),
            listOf("abdominal_crunch_machine", "dead_bug")
        ), "incline_treadmill")
    ).associateBy { it.key }

    data class Program(val days: Int, val name: String, val desc: String, val keys: List<String>)

    fun programFor(weeklyDays: Int): Program = when (weeklyDays.coerceIn(2, 6)) {
        2 -> Program(2, "주 2일 · 전신 A/B", "한 번 갈 때 온몸을 다 해서 부위마다 주 2회 자극", listOf("FULL_A", "FULL_B"))
        3 -> Program(3, "주 3일 · 전신 A/B/C", "초보 근성장에 가장 효율적인 주 3회 전신", listOf("FULL_A", "FULL_B", "FULL_C"))
        4 -> Program(4, "주 4일 · 상체/하체", "상체·하체 번갈아 부위마다 주 2회", listOf("UPPER_A", "LOWER_A", "UPPER_B", "LOWER_B"))
        5 -> Program(5, "주 5일 · 밀기/당기기/하체 + 상체/하체", "PPL 3일 + 상하체 2일, 부위마다 주 2회", listOf("PUSH_A", "PULL_A", "LEGS_A", "UPPER_B", "LOWER_B"))
        else -> Program(6, "주 6일 · 밀기/당기기/하체 ×2", "PPL을 주 2바퀴, 하루 운동량은 짧고 부위마다 주 2회", listOf("PUSH_A", "PULL_A", "LEGS_A", "PUSH_B", "PULL_B", "LEGS_B"))
    }

    fun templateAt(data: AppData, position: Int): DayTemplate {
        val keys = programFor(data.profile.weeklyTargetDays).keys
        return templates.getValue(keys[((position % keys.size) + keys.size) % keys.size])
    }

    fun templateTitle(key: String, fallback: String = ""): String = templates[key]?.title ?: fallback

    /** 다음 차례: 마지막으로 한 날의 '다음' 날. 프로그램을 바꿨으면 처음부터. */
    fun nextSplitIndex(data: AppData): Int {
        val keys = programFor(data.profile.weeklyTargetDays).keys
        val last = data.workoutSessions.maxByOrNull { it.dateMillis } ?: return 0
        val pos = keys.indexOf(last.templateKey)
        return if (pos < 0) 0 else (pos + 1) % keys.size
    }

    // ---------------- 단위 ----------------
    const val LB_PER_KG = 2.20462f

    fun isWeighted(ex: Exercise): Boolean = !ex.isCardio && ex.weightStepKg > 0f

    fun toKg(weight: Float, unit: WeightUnit): Float = when (unit) {
        WeightUnit.KG -> weight
        WeightUnit.LB -> weight / LB_PER_KG
        WeightUnit.STACK -> 0f
    }

    fun convert(weight: Float, from: WeightUnit, to: WeightUnit): Float? {
        if (from == to) return weight
        if (!from.convertible || !to.convertible) return null
        val kg = toKg(weight, from)
        return if (to == WeightUnit.KG) kg else kg * LB_PER_KG
    }

    fun roundTo(value: Float, step: Float): Float {
        if (step <= 0f) return value
        return (value / step).roundToInt() * step
    }

    fun defaultStep(ex: Exercise, unit: WeightUnit): Float = when (unit) {
        WeightUnit.KG -> if (ex.weightStepKg > 0f) ex.weightStepKg else 2.5f
        WeightUnit.LB -> when {
            ex.equipmentType == EquipmentType.DUMBBELL -> 5f
            ex.weightStepKg >= 5f -> 10f
            else -> 5f
        }
        WeightUnit.STACK -> 1f
    }

    fun resolveUnit(ex: Exercise, data: AppData): WeightUnit =
        data.exerciseSettings[ex.id]?.unit ?: data.profile.defaultUnit

    fun resolveStep(ex: Exercise, data: AppData, unit: WeightUnit): Float {
        val setting = data.exerciseSettings[ex.id]
        val custom = setting?.step
        val sameUnit = (setting?.unit ?: data.profile.defaultUnit) == unit
        return if (custom != null && custom > 0f && sameUnit) custom else defaultStep(ex, unit)
    }

    /** Epley 추정 1RM (kg 환산) */
    fun e1rmKg(set: SetLog, unit: WeightUnit): Float {
        val kg = toKg(set.weight, unit)
        if (kg <= 0f || set.reps <= 0) return 0f
        return kg * (1f + set.reps.coerceAtMost(20) / 30f)
    }

    fun formatWeight(value: Float, unit: WeightUnit): String = "${formatKg(value)}${unit.label}"

    // ---------------- 기록 ----------------

    fun daysSinceLastWorkout(data: AppData, nowMillis: Long = System.currentTimeMillis()): Int? {
        val last = data.workoutSessions.maxByOrNull { it.dateMillis } ?: return null
        val diff = nowMillis - last.dateMillis
        if (diff < 0) return 0
        return (diff / (1000L * 60L * 60L * 24L)).toInt()
    }

    /** 최근 7일 근육 부위별 완료 세트 수 */
    fun weeklySetsByCategory(data: AppData, nowMillis: Long = System.currentTimeMillis()): Map<MuscleCategory, Int> {
        val from = nowMillis - 7L * 24L * 3600_000L
        val out = mutableMapOf<MuscleCategory, Int>()
        data.workoutSessions.filter { it.dateMillis >= from }.forEach { s ->
            s.exercises.forEach { rec ->
                val cat = ExerciseCatalog.byId(rec.exerciseId)?.category ?: return@forEach
                out[cat] = (out[cat] ?: 0) + rec.setsCount
            }
        }
        return out
    }

    fun calculateInitialWeightKg(exercise: Exercise, profile: UserProfile): Float {
        if (!isWeighted(exercise)) return 0f
        val ratio = if (profile.gender == Gender.MALE) exercise.weightBodyRatioMale else exercise.weightBodyRatioFemale
        val ageFactor = when {
            profile.age >= 55 -> 0.80f
            profile.age >= 45 -> 0.90f
            else -> 1.0f
        }
        return profile.weightKg * ratio * ageFactor
    }

    private fun cardioMinutesFor(durationMin: Int, goal: FitnessGoal): Int {
        val fat = goal == FitnessGoal.FAT_LOSS
        return when {
            durationMin <= 20 -> 0
            durationMin <= 30 -> if (fat) 10 else 0
            durationMin <= 45 -> if (fat) 15 else 8
            durationMin <= 60 -> if (fat) 20 else 12
            else -> if (fat) 25 else 15
        }
    }

    /** 운동 1종목 예상 소요(분): 세트당 수행 40초 + 세트 사이 휴식 + 기구 이동·세팅 1분 */
    fun estimateMinutes(state: ActiveExerciseState): Float {
        if (state.exercise.isCardio) return state.targetRepMin.toFloat()
        val work = state.sets.count { !it.isWarmup }
        val warm = state.sets.count { it.isWarmup }
        return work * 0.67f + (work - 1).coerceAtLeast(0) * state.restSec / 60f + warm * (0.67f + 0.75f) + 1f
    }

    fun buildWorkoutPlan(
        data: AppData,
        splitIndex: Int,
        durationMin: Int,
        isDeloadOverride: Boolean? = null
    ): SplitPlan {
        val profile = data.profile
        val program = programFor(profile.weeklyTargetDays)
        val idx = ((splitIndex % program.keys.size) + program.keys.size) % program.keys.size
        val tpl = templates.getValue(program.keys[idx])
        val daysGap = daysSinceLastWorkout(data)
        val autoDeload = daysGap != null && daysGap >= 7
        val isDeload = isDeloadOverride ?: autoDeload
        val notes = mutableListOf<String>()

        val owned = data.ownedEquipmentIds
        val chosen = mutableListOf<Exercise>()
        for (slot in tpl.slots) {
            val cands = slot.mapNotNull { ExerciseCatalog.byId(it) }.filter { c -> chosen.none { it.id == c.id } }
            if (cands.isEmpty()) continue
            val ok = cands.firstOrNull { c ->
                c.cautionFor.none { it in profile.painAreas } && (owned.isEmpty() || c.id in owned)
            }
            if (ok != null) {
                if (ok.id != cands.first().id) {
                    val first = cands.first()
                    val why = if (first.cautionFor.any { it in profile.painAreas }) {
                        first.cautionFor.filter { it in profile.painAreas }.joinToString { it.label } + " 보호"
                    } else "내 헬스장에 없음"
                    notes.add("${first.nameKo} → ${ok.nameKo} ($why)")
                }
                chosen.add(ok)
                continue
            }
            val alt = pickSafeAlternative(cands.first(), profile, owned)
            if (alt.cautionFor.none { it in profile.painAreas } && chosen.none { it.id == alt.id }) {
                if (alt.id != cands.first().id) notes.add("${cands.first().nameKo} → ${alt.nameKo} (관절 보호)")
                chosen.add(alt)
            }
        }

        val cardioMin = cardioMinutesFor(durationMin, profile.goal)
        val budget = (durationMin - cardioMin).coerceAtLeast(10).toFloat()
        val states = mutableListOf<ActiveExerciseState>()
        var used = 0f
        var warmupsGiven = 0
        for (ex in chosen) {
            val withWarmup = profile.warmupSets && !isDeload && warmupsGiven < 2 && isWeighted(ex) &&
                ex.category != MuscleCategory.ARM_CORE
            val st = toActiveState(ex, data, durationMin, isDeload, withWarmup = withWarmup)
            val cost = estimateMinutes(st)
            if (states.size >= 2 && used + cost > budget) break
            states.add(st)
            used += cost
            if (withWarmup) warmupsGiven++
        }
        if (cardioMin > 0) {
            val cardio = ExerciseCatalog.byId(tpl.cardio)
            if (cardio != null) {
                val st = toActiveState(cardio, data, durationMin, isDeload)
                val sets = listOf(SetLog(1, 0f, cardioMin))
                states.add(st.copy(targetRepMin = cardioMin, targetRepMax = cardioMin, sets = sets))
                used += cardioMin
            }
        }

        val deloadReason = if (isDeload && daysGap != null && daysGap >= 7) {
            "${daysGap}일 만의 복귀라 부상 방지용 80% 가벼운 무게로 맞췄어요."
        } else if (isDeload) {
            "관절 보호 및 컨디션 회복을 위한 80% 가벼운 무게 모드입니다."
        } else null

        val rationale = mutableListOf<String>()
        rationale.add("${program.name}: ${program.desc}. 오늘은 ${idx + 1}/${program.keys.size}일차 '${tpl.short}'.")
        rationale.add("큰 근육 다관절 운동을 먼저, 작은 근육·코어는 뒤에 배치했어요.")
        rationale.add("자동 증량: 적힌 무게·횟수를 다 해내면 다음엔 1회 더, ${profile.goal.repRangeLabel} 상한에 닿으면 무게 한 칸 올리고 횟수는 다시 하한부터. 힘들면 무게나 횟수를 낮춰서 ✓ — 다음 처방에 그대로 반영돼요.")
        if (warmupsGiven > 0) rationale.add("첫 두 종목은 50% 무게 워밍업 1세트(W)로 관절을 데워요. 워밍업은 볼륨에 안 들어가요.")
        val weekly = weeklySetsByCategory(data)
        val todayByCat = states.filter { !it.exercise.isCardio }
            .groupBy { it.exercise.category }
            .mapValues { e -> e.value.sumOf { st -> st.sets.count { !it.isWarmup } } }
        todayByCat.entries.sortedByDescending { it.value }.take(3).forEach { (cat, n) ->
            val prev = weekly[cat] ?: 0
            rationale.add("${cat.label}: 최근 7일 ${prev}세트 + 오늘 ${n}세트 (주 10~20세트 권장)")
        }
        notes.forEach { rationale.add("교체: $it") }
        if (cardioMin > 0) rationale.add("마무리 유산소 ${cardioMin}분은 근력 뒤에 해야 근력 운동 질이 떨어지지 않아요.")

        val subtitle = when {
            durationMin <= 20 -> "20분 최소 출석 컷 · 핵심만 빠르게"
            profile.arrhythmiaSafe -> "부정맥 안전 호흡 · 중저중량 ${durationMin}분 루틴"
            else -> "${profile.goal.label} · ${durationMin}분 맞춤 루틴"
        }

        return SplitPlan(
            splitIndex = idx,
            splitName = tpl.title,
            templateKey = tpl.key,
            subtitle = subtitle,
            exercises = states,
            isDeloadSession = isDeload,
            deloadReason = deloadReason,
            rationale = rationale,
            estimatedMin = used.roundToInt(),
            durationMin = durationMin
        )
    }

    private fun pickSafeAlternative(
        exercise: Exercise,
        profile: UserProfile,
        owned: Set<String>
    ): Exercise {
        val hasPainConflict = exercise.cautionFor.any { it in profile.painAreas }
        val notOwnedConflict = owned.isNotEmpty() && exercise.id !in owned && !exercise.isCardio
        if (!hasPainConflict && !notOwnedConflict) return exercise

        val candidates = exercise.alternativeIds.mapNotNull { ExerciseCatalog.byId(it) }
        val safeAndOwned = candidates.firstOrNull { alt ->
            alt.cautionFor.none { it in profile.painAreas } &&
                (owned.isEmpty() || alt.id in owned || alt.isCardio)
        }
        if (safeAndOwned != null) return safeAndOwned

        val safeOnly = candidates.firstOrNull { alt ->
            alt.cautionFor.none { it in profile.painAreas }
        }
        return safeOnly ?: exercise
    }

    /**
     * 오늘 결과로 다음 처방을 정한다 (앱에 적힌 대로 따라하는 사람 기준).
     * - 적힌 대로 다 해냄 → 같은 무게 +1회, 상한 도달 시 무게 +1칸 & 하한 횟수
     * - 무게/횟수를 낮췄음 → 실제로 해낸 무게·횟수를 다음 처방으로
     * - 하한 횟수도 못 채움 2번 연속 / 관절 불편 → 무게 한 칸 다운
     */
    fun nextPrescription(
        state: ActiveExerciseState,
        prev: ExerciseProgress?,
        now: Long
    ): ExerciseProgress? {
        val ex = state.exercise
        if (ex.isCardio) return null
        val work = state.sets.filter { it.completed && !it.isWarmup }
        if (work.isEmpty()) return null
        val planned = state.sets.count { !it.isWarmup }
        val completedAll = work.size >= planned
        val repMin = state.targetRepMin
        val repMax = state.targetRepMax
        val step = if (state.step > 0f) state.step else 1f
        val fb = state.feedback ?: ExerciseFeedback.GOOD
        val weighted = isWeighted(ex)
        val topW = if (weighted) work.maxOf { it.weight } else 0f
        val atTop = if (weighted) work.filter { it.weight == topW } else work
        val minReps = atTop.minOf { it.reps }
        var fail = 0
        var nextW = topW
        var nextR: Int
        val trend: String
        when {
            fb == ExerciseFeedback.PAIN -> {
                nextW = if (weighted) (topW - step).coerceAtLeast(step) else 0f
                nextR = repMin; trend = "DOWN"
            }
            fb == ExerciseFeedback.TOO_HEAVY -> {
                nextW = if (weighted) (topW - step).coerceAtLeast(step) else 0f
                nextR = minReps.coerceIn(repMin, repMax); trend = "DOWN"
            }
            minReps < repMin -> {
                fail = (prev?.failStreak ?: 0) + 1
                if (fail >= 2 && weighted) {
                    nextW = (topW - step).coerceAtLeast(step); nextR = repMin; trend = "DOWN"; fail = 0
                } else {
                    nextR = repMin; trend = "HOLD"
                }
            }
            completedAll && minReps >= repMax && weighted -> {
                nextW = topW + step; nextR = repMin; trend = "UP_WEIGHT"
            }
            completedAll -> {
                nextR = (minReps + 1).coerceAtMost(repMax)
                trend = if (nextR > minReps) "UP_REPS" else "HOLD"
            }
            else -> {
                nextR = minReps.coerceIn(repMin, repMax); trend = "HOLD"
            }
        }
        return ExerciseProgress(
            exerciseId = ex.id,
            lastWeight = topW,
            unit = state.unit,
            lastReps = minReps,
            lastDateMillis = now,
            suggestIncrease = trend == "UP_WEIGHT",
            suggestDecrease = trend == "DOWN",
            lastFeedback = fb,
            nextWeight = nextW,
            nextReps = nextR,
            failStreak = fail,
            trend = trend
        )
    }

    fun restSecFor(ex: Exercise, data: AppData): Int {
        val profile = data.profile
        data.exerciseSettings[ex.id]?.restSec?.let { return it }
        if (ex.isCardio) return 30
        if (!profile.autoRest) return profile.defaultRestSec
        return when {
            profile.arrhythmiaSafe -> (ex.defaultRestSec + 15).coerceAtMost(120)
            profile.goal == FitnessGoal.FAT_LOSS -> (ex.defaultRestSec - 15).coerceAtLeast(45)
            else -> ex.defaultRestSec
        }
    }

    fun toActiveState(
        ex: Exercise,
        data: AppData,
        durationMin: Int,
        isDeload: Boolean,
        swappedFromName: String? = null,
        withWarmup: Boolean = false
    ): ActiveExerciseState {
        val profile = data.profile
        val progress = data.exerciseProgress[ex.id]
        val unit = if (isWeighted(ex)) resolveUnit(ex, data) else WeightUnit.KG
        val step = if (isWeighted(ex)) resolveStep(ex, data, unit) else 0f

        val (goalRepMin, goalRepMax) = when {
            ex.isCardio -> {
                val m = cardioMinutesFor(durationMin, profile.goal).coerceAtLeast(10)
                m to m
            }
            ex.id == "forearm_plank" -> 30 to 45
            ex.weightStepKg <= 0f -> ex.repMin to ex.repMax
            profile.goal == FitnessGoal.FAT_LOSS -> 12 to 15
            profile.goal == FitnessGoal.STRENGTH -> 8 to 10
            else -> ex.repMin to ex.repMax
        }

        val focusDelta = when (ex.category) {
            MuscleCategory.SHOULDER -> focusToDelta(profile.shoulderFocus)
            MuscleCategory.CHEST -> focusToDelta(profile.chestFocus)
            MuscleCategory.BACK -> focusToDelta(profile.backFocus)
            MuscleCategory.LEG -> focusToDelta(profile.legFocus)
            else -> 0
        }
        val baseSets = when {
            ex.isCardio -> 1
            durationMin <= 20 -> 2
            durationMin >= 60 -> (ex.defaultSets + 1 + focusDelta).coerceIn(2, 5)
            else -> (ex.defaultSets + focusDelta).coerceIn(2, 4)
        }

        val rest = restSecFor(ex, data)

        var rec = 0f
        var targetReps = goalRepMin
        val hint: String
        val hasPlan = progress != null && progress.nextReps > 0
        if (!isWeighted(ex)) {
            if (!ex.isCardio && hasPlan) targetReps = progress!!.nextReps.coerceIn(goalRepMin, goalRepMax)
            hint = when {
                ex.isCardio -> "대화 가능한 속도로 꾸준히 진행"
                hasPlan && progress!!.trend == "UP_REPS" -> "지난번 성공 → 오늘 ${targetReps}${if (ex.id == "forearm_plank") "초" else "회"}"
                else -> "맨몸 · 적힌 횟수/시간대로"
            }
        } else if (hasPlan && progress!!.nextWeight > 0f && convert(progress.nextWeight, progress.unit, unit) != null) {
            val pr = progress
            val nw = convert(pr.nextWeight, pr.unit, unit)!!.let { if (pr.unit == unit) it else roundTo(it, step).coerceAtLeast(step) }
            rec = if (isDeload) roundTo(nw * 0.8f, step).coerceAtLeast(step) else nw
            targetReps = if (isDeload) goalRepMin else pr.nextReps.coerceIn(goalRepMin, goalRepMax)
            val w = formatWeight(rec, unit)
            hint = when {
                isDeload -> "복귀 안전 80% 무게 · 횟수는 ${goalRepMin}회부터"
                pr.trend == "UP_WEIGHT" -> "🔺 지난번 ${goalRepMax}회 성공! 오늘 무게 UP → $w × ${targetReps}회"
                pr.trend == "UP_REPS" -> "▲ 지난번 다 성공 → 오늘 $w × ${targetReps}회 (1회 더)"
                pr.trend == "DOWN" -> "▼ 최근 힘들었음 → 한 칸 낮춰서 $w × ${targetReps}회"
                else -> "＝ 지난번과 같게 $w × ${targetReps}회 · 다 해내면 다음에 올라가요"
            }
        } else {
            val last: Float? = progress?.let { pr ->
                convert(pr.lastWeight, pr.unit, unit)?.let { if (pr.unit == unit) it else roundTo(it, step) }
            }
            if (progress != null && last != null && last > 0f) {
                rec = when {
                    isDeload -> roundTo(last * 0.8f, step).coerceAtLeast(step)
                    progress.suggestIncrease -> last + step
                    progress.suggestDecrease -> (last - step).coerceAtLeast(step)
                    else -> last
                }
                hint = when {
                    isDeload -> "복귀 안전 80% 무게 (기존 ${formatWeight(last, unit)})"
                    progress.suggestIncrease -> "지난번 목표 횟수 달성! +${formatWeight(step, unit)} 증량"
                    progress.suggestDecrease -> "지난번 무거웠음 → 한 칸 낮춘 안전 무게"
                    else -> "지난 기록: ${formatWeight(last, unit)} × ${progress.lastReps}회"
                }
            } else if (unit == WeightUnit.STACK) {
                rec = 3f
                hint = "칸(핀) 번호는 헬스장 기구마다 달라요. 가벼운 칸부터 맞춰 기록하면 다음부터 기억해요."
            } else {
                val kg = calculateInitialWeightKg(ex, profile) * (if (isDeload) 0.8f else 1f)
                val inUnit = if (unit == WeightUnit.LB) kg * LB_PER_KG else kg
                rec = roundTo(inUnit, step).coerceAtLeast(step)
                hint = "첫 기록용 추천 무게 (체중·성별·나이 기준) · 10회가 힘들면 바로 낮추세요"
            }
        }

        val work = (1..baseSets).map { i -> SetLog(setNumber = i, weight = rec, reps = targetReps) }
        val sets = if (withWarmup && rec > 0f) {
            val wu = roundTo(rec * 0.5f, step).coerceAtLeast(if (unit == WeightUnit.STACK) 1f else step)
            listOf(SetLog(setNumber = 0, weight = wu, reps = 10, isWarmup = true)) + work
        } else work

        return ActiveExerciseState(
            exercise = ex,
            unit = unit,
            step = step,
            recommendedWeight = rec,
            targetRepMin = goalRepMin,
            targetRepMax = goalRepMax,
            restSec = rest,
            prescribedReps = targetReps,
            isDeloadRecommended = isDeload,
            weightHint = hint,
            sets = sets,
            swappedFromName = swappedFromName
        )
    }

    private fun focusToDelta(focus: BodyFocus): Int = when (focus) {
        BodyFocus.INCREASE -> 1
        BodyFocus.NORMAL -> 0
        BodyFocus.REDUCE -> -1
    }

    fun analyzeBodyProportions(profile: UserProfile, m: BodyMeasurement?): BodyAnalysisResult {
        if (m == null) {
            return BodyAnalysisResult(
                shoulderToWaist = null,
                waistToHeight = null,
                summary = "줄자로 어깨·허리·가슴 둘레를 재서 입력하면 부족한 부위와 운동 비중을 분석해 드립니다.",
                recommendations = listOf(
                    "첫 측정 시 숨을 편히 내쉰 상태에서 배꼽 높이로 허리를 재세요.",
                    "2~4주 간격으로 같은 위치에서 변화를 추적하면 거울 변화가 잘 보입니다."
                )
            )
        }
        val sw = if (m.waistCm > 0f && m.shoulderCm > 0f) m.shoulderCm / m.waistCm else null
        val wh = if (profile.heightCm > 0f && m.waistCm > 0f) m.waistCm / profile.heightCm else null

        val recs = mutableListOf<String>()
        var sugShoulder = BodyFocus.NORMAL
        var sugBack = BodyFocus.NORMAL
        var sugLeg = BodyFocus.NORMAL
        if (sw != null) {
            if (sw < 1.35f) {
                sugShoulder = BodyFocus.INCREASE
                sugBack = BodyFocus.INCREASE
                recs.add("어깨·등 비율 보강 추천: 사이드 레터럴 레이즈와 랫 풀다운 세트를 +1 늘리면 상체 라인이 살아납니다.")
            } else {
                recs.add("어깨/허리 비율(${String.format(Locale.US, "%.2f", sw)})이 균형 잡혀 가고 있습니다.")
            }
        }
        if (wh != null) {
            if (wh >= 0.52f) {
                recs.add("복부 감량 우선 추천: 근력 후 인클라인 걷기(경사 6~8%) 15~20분과 식단 단백질 비중을 유지하세요.")
            } else {
                recs.add("키 대비 허리 비율(${String.format(Locale.US, "%.2f", wh)})이 양호한 범위입니다.")
            }
        }
        if (m.thighCm > 0f && m.waistCm > 0f && m.thighCm > m.waistCm * 0.72f) {
            sugLeg = BodyFocus.REDUCE
            recs.add("하체 볼륨이 이미 충분한 편이라 '하체 줄이기(-1세트)'로 상체 집중 비중을 추천합니다.")
        }
        if (recs.isEmpty()) {
            recs.add("꾸준히 2~4주 간격으로 측정해 전후 변화를 비교해 보세요.")
        }

        val summary = buildString {
            if (sw != null) append("어깨/허리 비율 ${String.format(Locale.US, "%.2f", sw)}")
            if (sw != null && wh != null) append(" · ")
            if (wh != null) append("허리/키 비율 ${String.format(Locale.US, "%.2f", wh)}")
        }
        return BodyAnalysisResult(sw, wh, summary, recs, sugShoulder, sugBack, sugLeg)
    }

    fun parseInBodyOcr(rawText: String): InBodyOcrParsed {
        val normalized = rawText.replace(",", ".")
        val lines = normalized.lines().map { it.trim() }.filter { it.isNotEmpty() }

        fun findNearKeyword(keywords: List<String>, min: Float, max: Float): Float? {
            for (i in lines.indices) {
                val line = lines[i].lowercase()
                if (keywords.any { line.contains(it.lowercase()) }) {
                    val window = buildString {
                        append(lines[i]).append(" ")
                        if (i + 1 < lines.size) append(lines[i + 1]).append(" ")
                    }
                    val nums = Regex("""\d{2,3}(?:\.\d{1,2})?""").findAll(window)
                        .mapNotNull { it.value.toFloatOrNull() }
                        .filter { it in min..max }
                        .toList()
                    if (nums.isNotEmpty()) return nums.first()
                }
            }
            return null
        }

        val weight = findNearKeyword(listOf("체중", "weight"), 35f, 180f)
        val muscle = findNearKeyword(listOf("골격근량", "skeletal", "smm"), 12f, 65f)
        val fatPct = findNearKeyword(listOf("체지방률", "percent body fat", "pbf", "지방률"), 4f, 60f)

        return InBodyOcrParsed(weight, muscle, fatPct)
    }

    fun matchEquipmentOcr(rawText: String): List<Exercise> {
        val upper = rawText.uppercase(Locale.US).replace(Regex("[^A-Z0-9\\s가-힣]"), " ")
        if (upper.isBlank()) return emptyList()

        val scored = ExerciseCatalog.all.mapNotNull { ex ->
            var score = 0
            for (kw in ex.keywordsEn) {
                if (upper.contains(kw)) {
                    score += kw.length * 3
                } else {
                    val parts = kw.split(" ")
                    val hits = parts.count { it.length >= 3 && upper.contains(it) }
                    score += hits * 4
                }
            }
            if (score > 0) ex to score else null
        }.sortedByDescending { it.second }

        return scored.map { it.first }.take(3)
    }

    fun zone2HeartRate(age: Int, arrhythmiaSafe: Boolean): Zone2HrInfo {
        val maxHr = (208.0 - 0.7 * age.coerceIn(15, 90)).roundToInt()
        val lowPct = if (arrhythmiaSafe) 0.55f else 0.60f
        val highPct = if (arrhythmiaSafe) 0.65f else 0.70f
        val minBpm = (maxHr * lowPct).roundToInt()
        val maxBpm = (maxHr * highPct).roundToInt()
        val guide = if (arrhythmiaSafe) {
            "부정맥 안전 Zone 2 (${age}세 기준 최대심박 ${maxHr}의 55~65%) · 코로 숨 쉬며 짧은 문장 대화 가능한 속도"
        } else {
            "표준 Zone 2 (${age}세 기준 최대심박 ${maxHr}의 60~70%) · 옆 사람과 짧은 대화가 가능한 유산소 강도"
        }
        return Zone2HrInfo(maxHr, minBpm, maxBpm, guide)
    }

    fun recommendedDuration(goal: FitnessGoal): Pair<Int, String> = when (goal) {
        FitnessGoal.FAT_LOSS -> 55 to "체지방 감량 추천 55분 (근력 35분 + 인클라인 20분)"
        FitnessGoal.HYPERTROPHY -> 50 to "근비대 추천 50분 (근력 집중 + 마무리 15분)"
        FitnessGoal.STRENGTH -> 40 to "기초 근력·체력 추천 40분 (관절 안전)"
    }

    // ---------------- 판타지 마스터즈 보상 (게임과 같은 공식) ----------------
    data class RewardInfo(
        val mult: Float,
        val reason: String,
        val weekDone: Int,
        val weekTarget: Int,
        val weekGoal: Boolean,
        val sets: Int,
        val gp: Int,
        val sp: Int,
        val tokens: Int,
        val code: String,
        val uri: String
    )

    private fun mondayCal(millis: Long): java.util.Calendar = java.util.Calendar.getInstance().apply {
        firstDayOfWeek = java.util.Calendar.MONDAY
        minimalDaysInFirstWeek = 4
        timeInMillis = millis
    }

    fun dayStart(millis: Long): Long = java.util.Calendar.getInstance().apply {
        timeInMillis = millis
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun calendarDaysBetween(from: Long, to: Long): Int =
        ((dayStart(to) - dayStart(from) + 12 * 3600_000L) / (24 * 3600_000L)).toInt()

    fun weekKey(millis: Long): String {
        val c = mondayCal(millis)
        return "${c.weekYear}-W${c.get(java.util.Calendar.WEEK_OF_YEAR)}"
    }

    /** 월요일 시작 주의 몇 번째 날인지 (월=1 … 일=7) */
    private fun mondayIndex(millis: Long): Int {
        val d = mondayCal(millis).get(java.util.Calendar.DAY_OF_WEEK)
        return if (d == java.util.Calendar.SUNDAY) 7 else d - 1
    }

    /** 배율 규칙: 직전 운동과 3일 이상 벌어지면 0.5x, 주간 목표 페이스를 지키면 1.5x, 그 외 1.0x */
    fun multiplierAt(data: AppData, atMillis: Long, excludeId: String? = null): Triple<Float, String, Int> {
        val wk = weekKey(atMillis)
        val others = data.workoutSessions.filter { it.id != excludeId }
        val prev = others.filter { it.dateMillis < atMillis }.maxByOrNull { it.dateMillis }
        val gap = prev?.let { calendarDaysBetween(it.dateMillis, atMillis) }
        val doneDays = others.filter { it.dateMillis <= atMillis && weekKey(it.dateMillis) == wk }
            .map { dayStart(it.dateMillis) }.toMutableSet()
        doneDays.add(dayStart(atMillis))
        val target = data.profile.weeklyTargetDays.coerceIn(1, 7)
        val expected = kotlin.math.ceil(target * mondayIndex(atMillis) / 7.0).toInt()
        return when {
            gap != null && gap >= 3 -> Triple(0.5f, "직전 운동 후 ${gap}일 쉬어서 0.5x", doneDays.size)
            doneDays.size >= expected -> Triple(1.5f, "주간 페이스 유지 중 1.5x", doneDays.size)
            else -> Triple(1.0f, "기본 1.0x (이번 주 ${doneDays.size}/${target}일)", doneDays.size)
        }
    }

    fun rewardFor(data: AppData, session: com.sanggi.shealth.model.WorkoutSession): RewardInfo {
        val (mult, reason, weekDone) = multiplierAt(data, session.dateMillis, excludeId = session.id)
        val target = data.profile.weeklyTargetDays.coerceIn(1, 7)
        val sets = session.exercises.sumOf { it.setsCount }
        val gp = ((50 + sets * 4).coerceAtMost(200) * mult).roundToInt()
        val sp = ((2000 + sets * 150) * mult).roundToInt()
        val weekGoal = weekDone >= target
        // 근성 토큰: 게임(fit.js)과 같은 공식
        val tokens = 2 + (if (mult >= 1.5f) 1 else 0) + sets / 15 + (if (weekGoal) 5 else 0)
        val id6 = session.id.replace("-", "").take(6).uppercase(Locale.US)
        val m10 = (mult * 10).roundToInt()
        val code = "FIT-$id6-${sets}S-M$m10" + if (weekGoal) "-W" else ""
        val wk = weekKey(session.dateMillis)
        val uri = "fmchronicle://reward?id=$id6&sets=$sets&vol=${session.totalVolumeKg.toInt()}&dur=${session.durationSec}" +
            "&mult=$m10&wd=$weekDone&wt=$target&wg=${if (weekGoal) 1 else 0}&wk=$wk&code=$code"
        return RewardInfo(mult, reason, weekDone, target, weekGoal, sets, gp, sp, tokens, code, uri)
    }

    fun formatDuration(totalSec: Int): String {
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        return when {
            h > 0 -> "${h}시간 ${m}분"
            m > 0 -> "${m}분"
            else -> "${totalSec}초"
        }
    }

    /** 01:23:45 또는 23:45 */
    fun formatClock(totalSec: Int): String {
        val sec = totalSec.coerceAtLeast(0)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%d:%02d", m, s)
    }

    fun formatKg(value: Float): String {
        return if (value % 1f == 0f) value.toInt().toString()
        else String.format(Locale.US, "%.1f", value)
    }

    fun volumeMetaphor(totalKg: Float): String {
        return when {
            totalKg <= 0f -> "오늘 첫 세트를 기록해 보세요!"
            totalKg < 500f -> "성인 ${String.format(Locale.US, "%.1f", totalKg / 70f)}명 무게를 들어 올렸어요"
            totalKg < 2000f -> "대형 냉장고 ${String.format(Locale.US, "%.1f", totalKg / 120f)}대 분량을 들어 올렸어요"
            else -> "소형차(약 1톤) ${String.format(Locale.US, "%.1f", totalKg / 1000f)}대를 번쩍 들었어요!"
        }
    }
}
