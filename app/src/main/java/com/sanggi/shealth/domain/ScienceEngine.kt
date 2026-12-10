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
import java.util.Locale
import kotlin.math.roundToInt

data class SplitPlan(
    val splitIndex: Int,
    val splitName: String,
    val subtitle: String,
    val exercises: List<ActiveExerciseState>,
    val isDeloadSession: Boolean,
    val deloadReason: String?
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


    val splitTitles = listOf(
        "상체 밀기 (가슴 · 어깨 · 팔뒤)",
        "상체 당기기 (등 · 후면어깨 · 이두)",
        "하체 · 코어 · 인클라인 유산소",
        "전신 순환 · 체형 밸런스 & 유산소"
    )

    fun nextSplitIndex(data: AppData): Int {
        val last = data.workoutSessions.maxByOrNull { it.dateMillis } ?: return 0
        return (last.splitIndex + 1) % splitTitles.size
    }

    fun daysSinceLastWorkout(data: AppData, nowMillis: Long = System.currentTimeMillis()): Int? {
        val last = data.workoutSessions.maxByOrNull { it.dateMillis } ?: return null
        val diff = nowMillis - last.dateMillis
        if (diff < 0) return 0
        return (diff / (1000L * 60L * 60L * 24L)).toInt()
    }

    fun calculateInitialWeight(exercise: Exercise, profile: UserProfile): Float {
        if (exercise.isCardio || exercise.weightStepKg <= 0f) return 0f
        val ratio = if (profile.gender == Gender.MALE) {
            exercise.weightBodyRatioMale
        } else {
            exercise.weightBodyRatioFemale
        }
        val ageFactor = when {
            profile.age >= 55 -> 0.80f
            profile.age >= 45 -> 0.90f
            else -> 1.0f
        }
        val raw = profile.weightKg * ratio * ageFactor
        val step = exercise.weightStepKg
        val rounded = ((raw / step).roundToInt() * step).coerceAtLeast(step)
        return rounded
    }

    fun buildWorkoutPlan(
        data: AppData,
        splitIndex: Int,
        durationMin: Int,
        isDeloadOverride: Boolean? = null
    ): SplitPlan {
        val profile = data.profile
        val daysGap = daysSinceLastWorkout(data)
        val autoDeload = daysGap != null && daysGap >= 7
        val isDeload = isDeloadOverride ?: autoDeload

        val rawIds = when (splitIndex % 4) {
            0 -> listOf(
                "chest_press_machine",
                "pec_deck_fly",
                "lateral_raise_machine",
                "tricep_pushdown",
                "incline_treadmill"
            )
            1 -> listOf(
                "lat_pulldown",
                "seated_cable_row",
                "cable_face_pull",
                "cable_hammer_curl",
                "stationary_bike"
            )
            2 -> listOf(
                "leg_press",
                "leg_curl",
                "hip_abduction",
                "forearm_plank",
                "incline_treadmill"
            )
            else -> listOf(
                "chest_press_machine",
                "chest_supported_row",
                "lateral_raise_machine",
                "leg_press",
                "incline_treadmill"
            )
        }

        val owned = data.ownedEquipmentIds
        val safeExercises = rawIds.mapNotNull { id ->
            val base = ExerciseCatalog.byId(id) ?: return@mapNotNull null
            pickSafeAlternative(base, profile, owned)
        }.distinctBy { it.id }.toMutableList()

        // Scale exercise count by user-selected duration (20 / 30 / 45 / 60 min)
        val maxStrengthCount = when {
            durationMin <= 20 -> 2
            durationMin <= 30 -> 3
            durationMin <= 45 -> 4
            else -> 4
        }
        val cardioItems = safeExercises.filter { it.isCardio }
        val strengthItems = safeExercises.filter { !it.isCardio }.take(maxStrengthCount)
        val finalExercises = if (durationMin <= 20) {
            // 20분 최소 모드: 핵심 근력 2개 + 짧은 유산소 1개(또는 근력 3개)
            strengthItems + cardioItems.take(1)
        } else {
            strengthItems + cardioItems
        }

        val activeStates = finalExercises.map { ex ->
            toActiveState(ex, data, durationMin, isDeload)
        }

        val deloadReason = if (isDeload && daysGap != null && daysGap >= 7) {
            "${daysGap}일 만의 복귀라 부상 방지용 80% 가벼운 무게로 맞췄어요."
        } else if (isDeload) {
            "관절 보호 및 컨디션 회복을 위한 80% 가벼운 무게 모드입니다."
        } else null

        val subtitle = when {
            durationMin <= 20 -> "20분 최소 출석 컷 · 핵심만 빠르게"
            profile.arrhythmiaSafe -> "부정맥 안전 호흡 · 중저중량 ${durationMin}분 루틴"
            else -> "${profile.goal.label} · ${durationMin}분 맞춤 루틴"
        }

        return SplitPlan(
            splitIndex = splitIndex % 4,
            splitName = splitTitles[splitIndex % 4],
            subtitle = subtitle,
            exercises = activeStates,
            isDeloadSession = isDeload,
            deloadReason = deloadReason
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

    fun toActiveState(
        ex: Exercise,
        data: AppData,
        durationMin: Int,
        isDeload: Boolean,
        swappedFromName: String? = null
    ): ActiveExerciseState {
        val profile = data.profile
        val progress = data.exerciseProgress[ex.id]

        val (goalRepMin, goalRepMax) = when {
            ex.isCardio -> {
                val cardioMin = when {
                    durationMin <= 20 -> 10
                    durationMin <= 30 -> 12
                    durationMin >= 60 -> 25
                    else -> 18
                }
                cardioMin to cardioMin
            }
            ex.id == "forearm_plank" -> 30 to 45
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

        val baseRest = when {
            ex.isCardio -> 30
            profile.arrhythmiaSafe -> (ex.defaultRestSec + 15).coerceAtMost(120)
            profile.goal == FitnessGoal.FAT_LOSS -> (ex.defaultRestSec - 15).coerceAtLeast(45)
            else -> ex.defaultRestSec
        }

        val (recWeight, hint) = if (ex.isCardio || ex.weightStepKg <= 0f) {
            0f to if (ex.isCardio) "대화 가능한 속도로 꾸준히 진행" else "맨몸/시간 유지"
        } else if (progress != null) {
            val step = ex.weightStepKg
            val adjusted = when {
                isDeload -> (((progress.lastWeightKg * 0.8f) / step).roundToInt() * step).coerceAtLeast(step)
                progress.suggestIncrease -> progress.lastWeightKg + step
                progress.suggestDecrease -> (progress.lastWeightKg - step).coerceAtLeast(step)
                else -> progress.lastWeightKg
            }
            val msg = when {
                isDeload -> "복귀 안전 80% 무게 (기존 ${formatKg(progress.lastWeightKg)}kg)"
                progress.suggestIncrease -> "지난번 ${goalRepMax}회 달성! +${formatKg(step)}kg 증량 추천"
                progress.suggestDecrease -> "지난번 무거웠음 → 1단계 낮춘 안전 무게"
                else -> "지난 기록: ${formatKg(progress.lastWeightKg)}kg × ${progress.lastReps}회"
            }
            adjusted to msg
        } else {
            val initW = calculateInitialWeight(ex, profile)
            val finalInit = if (isDeload) {
                val step = ex.weightStepKg
                (((initW * 0.8f) / step).roundToInt() * step).coerceAtLeast(step)
            } else initW
            finalInit to "체중·성별·연령 기반 초보자 시작 무게"
        }

        val targetReps = if (ex.isCardio) goalRepMin else goalRepMin
        val sets = (1..baseSets).map { idx ->
            SetLog(setNumber = idx, weightKg = recWeight, reps = targetReps, completed = false)
        }

        return ActiveExerciseState(
            exercise = ex,
            recommendedWeightKg = recWeight,
            targetRepMin = goalRepMin,
            targetRepMax = goalRepMax,
            restSec = baseRest,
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
