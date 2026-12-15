package com.sanggi.shealth.model

enum class Gender(val label: String) {
    MALE("남성"),
    FEMALE("여성")
}

enum class FitnessGoal(
    val label: String,
    val desc: String,
    val repRangeLabel: String,
    val proteinPerKg: Float
) {
    HYPERTROPHY("근비대 (근육 키우기)", "8~12회 · 균형 잡힌 체형", "8~12회", 1.6f),
    FAT_LOSS("체지방 감량 · 라인", "12~15회 · 인클라인 유산소 강화", "12~15회", 1.8f),
    STRENGTH("기초 근력 · 체력", "8~10회 · 관절 안전 중심", "8~10회", 1.5f)
}

enum class PainArea(val label: String) {
    SHOULDER("어깨"),
    WRIST("손목"),
    NECK("목 · 승모"),
    LOWER_BACK("허리"),
    KNEE("무릎")
}

enum class MuscleCategory(val label: String) {
    CHEST("가슴"),
    BACK("등"),
    SHOULDER("어깨"),
    LEG("하체"),
    ARM_CORE("팔 · 코어"),
    CARDIO("유산소")
}

enum class EquipmentType(val label: String) {
    MACHINE("머신"),
    CABLE("케이블"),
    DUMBBELL("덤벨"),
    CARDIO("유산소 기구")
}

enum class DiagramType {
    CHEST_PRESS,
    PEC_DECK,
    INCLINE_PRESS,
    LAT_PULLDOWN,
    SEATED_ROW,
    SHOULDER_PRESS,
    LATERAL_RAISE,
    FACE_PULL,
    LEG_PRESS,
    LEG_EXTENSION,
    LEG_CURL,
    HIP_ABDUCTION,
    BICEP_CURL,
    TRICEP_PUSHDOWN,
    CRUNCH_MACHINE,
    PLANK,
    INCLINE_WALK,
    BIKE,
    CALF_RAISE,
    HIP_THRUST,
    BACK_EXTENSION,
    DEAD_BUG,
    OVERHEAD_TRICEP,
    REVERSE_FLY
}

enum class ExerciseFeedback(val label: String) {
    GOOD("딱 좋았음"),
    TOO_HEAVY("무거웠음"),
    PAIN("관절 불편")
}

enum class BodyFocus(val label: String) {
    INCREASE("집중(+1세트)"),
    NORMAL("보통"),
    REDUCE("줄이기(-1세트)")
}

enum class WeightUnit(val label: String, val convertible: Boolean) {
    KG("kg", true),
    LB("lb", true),
    STACK("칸", false)
}

enum class RestAlertMode(val label: String, val desc: String) {
    SOUND_VOICE("소리 + 음성", "삐삐 소리 후 '휴식 끝, 다음 세트' 음성 안내"),
    SOUND("소리만", "이어폰/스피커로 삐삐 소리"),
    VIBRATE("진동만", "소리 없이 진동")
}

/** 기구별로 기억하는 개인 설정 (헬스장마다 단위·눈금이 다르기 때문) */
data class ExerciseSetting(
    val unit: WeightUnit? = null,
    val step: Float? = null,
    val restSec: Int? = null,
    /** 사용자가 직접 정한 휴식이면 자동 학습이 덮어쓰지 않음 */
    val restManual: Boolean = false
)

enum class ProteinCategory(val label: String) {
    POWDER("프로틴 파우더"),
    DRINK("우유 · 두유 · 음료"),
    MEAT_EGG("닭고기 · 달걀"),
    COMPANY_MEAL("회사 식사 · 한 끼")
}

data class UserProfile(
    val gender: Gender = Gender.MALE,
    val age: Int = 32,
    val heightCm: Float = 175f,
    val weightKg: Float = 75f,
    val bodyFatPct: Float = 22f,
    val goal: FitnessGoal = FitnessGoal.HYPERTROPHY,
    val weeklyTargetDays: Int = 3,
    val preferredDurationMin: Int = 45,
    val arrhythmiaSafe: Boolean = true,
    val painAreas: Set<PainArea> = setOf(PainArea.SHOULDER, PainArea.WRIST, PainArea.NECK),
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val reminderDays: Set<Int> = setOf(2, 3, 4, 5, 6), // Calendar.MONDAY..FRIDAY
    val shoulderFocus: BodyFocus = BodyFocus.NORMAL,
    val chestFocus: BodyFocus = BodyFocus.NORMAL,
    val backFocus: BodyFocus = BodyFocus.NORMAL,
    val legFocus: BodyFocus = BodyFocus.NORMAL,
    val defaultUnit: WeightUnit = WeightUnit.KG,
    val autoRest: Boolean = true,
    val defaultRestSec: Int = 90,
    val restAlertMode: RestAlertMode = RestAlertMode.SOUND_VOICE,
    val restAlertVolume: Float = 0.9f,
    val restPreBeep: Boolean = true,
    val warmupSets: Boolean = true,
    val autoLearnRest: Boolean = true,
    val keepScreenOn: Boolean = true
)

data class Exercise(
    val id: String,
    val nameKo: String,
    val nameEn: String,
    val category: MuscleCategory,
    val equipmentType: EquipmentType,
    val keywordsEn: List<String>,
    val setupTipKo: String,
    val formCues: List<String>,
    val diagramType: DiagramType,
    val defaultSets: Int = 3,
    val repMin: Int = 8,
    val repMax: Int = 12,
    val defaultRestSec: Int = 90,
    val weightBodyRatioMale: Float = 0.35f,
    val weightBodyRatioFemale: Float = 0.22f,
    val weightStepKg: Float = 2.5f,
    val isCardio: Boolean = false,
    val defaultMinutes: Int = 15,
    val cautionFor: Set<PainArea> = emptySet(),
    val arrhythmiaSafe: Boolean = true,
    val alternativeIds: List<String> = emptyList(),
    val tempoGuide: String = "1초 밀고(당기고) · 2초 천천히 버티며 돌아오기",
    val breathingGuide: String = "힘을 줄 때 입으로 '후~' 내쉬고, 돌아올 때 코로 마시기",
    val mistakeGuide: String = "반동을 쓰거나 어깨가 귀 쪽으로 으쓱 올라가지 않게 주의"
)

data class ExerciseProgress(
    val exerciseId: String,
    val lastWeight: Float,
    val unit: WeightUnit = WeightUnit.KG,
    val lastReps: Int,
    val lastDateMillis: Long,
    val suggestIncrease: Boolean = false,
    val suggestDecrease: Boolean = false,
    val lastFeedback: ExerciseFeedback = ExerciseFeedback.GOOD,
    /** 다음 처방 (0이면 예전 방식으로 계산) */
    val nextWeight: Float = 0f,
    val nextReps: Int = 0,
    val failStreak: Int = 0,
    /** UP_REPS / UP_WEIGHT / HOLD / DOWN */
    val trend: String = ""
)

data class SetLog(
    val setNumber: Int,
    val weight: Float,
    val reps: Int,
    val completed: Boolean = false,
    val isWarmup: Boolean = false
)

data class ActiveExerciseState(
    val exercise: Exercise,
    val unit: WeightUnit,
    val step: Float,
    val recommendedWeight: Float,
    val targetRepMin: Int,
    val targetRepMax: Int,
    val restSec: Int,
    val prescribedReps: Int = 0,
    val isDeloadRecommended: Boolean = false,
    val weightHint: String = "",
    val sets: List<SetLog>,
    val feedback: ExerciseFeedback? = null,
    val feedbackJoint: PainArea? = null,
    val swappedFromName: String? = null
)

data class CompletedExerciseRecord(
    val exerciseId: String,
    val exerciseNameKo: String,
    val setsCount: Int,
    val totalVolumeKg: Float,
    val maxWeight: Float,
    val unit: WeightUnit = WeightUnit.KG,
    val feedback: ExerciseFeedback? = null,
    val setsDetail: List<SetLog> = emptyList()
)

data class WorkoutSession(
    val id: String,
    val dateMillis: Long,
    val splitIndex: Int,
    val splitName: String,
    val durationMin: Int,
    val totalVolumeKg: Float,
    val isMinimalMode: Boolean,
    val exercises: List<CompletedExerciseRecord>,
    val startMillis: Long = dateMillis - durationMin * 60_000L,
    val durationSec: Int = durationMin * 60,
    val templateKey: String = ""
)

data class InBodyRecord(
    val id: String,
    val dateMillis: Long,
    val weightKg: Float,
    val skeletalMuscleKg: Float,
    val bodyFatPct: Float,
    val photoPath: String? = null
)

data class BodyMeasurement(
    val id: String,
    val dateMillis: Long,
    val shoulderCm: Float,
    val chestCm: Float,
    val waistCm: Float,
    val hipCm: Float,
    val armCm: Float,
    val thighCm: Float
)

data class ProteinProduct(
    val id: String,
    val name: String,
    val servingGrams: Float,
    val proteinPerServing: Float,
    val category: ProteinCategory = ProteinCategory.POWDER,
    val isCustom: Boolean = false
) {
    val proteinPerGram: Float
        get() = if (servingGrams > 0f) proteinPerServing / servingGrams else 0f
}

data class ProteinLogEntry(
    val id: String,
    val dateKey: String,
    val label: String,
    val grams: Float,
    val proteinGrams: Float,
    val timestampMillis: Long
)

data class AppData(
    val profile: UserProfile = UserProfile(),
    val ownedEquipmentIds: Set<String> = emptySet(),
    val exerciseSettings: Map<String, ExerciseSetting> = emptyMap(),
    val machinePhotoPaths: Map<String, String> = emptyMap(),
    val exerciseProgress: Map<String, ExerciseProgress> = emptyMap(),
    val workoutSessions: List<WorkoutSession> = emptyList(),
    val inBodyRecords: List<InBodyRecord> = emptyList(),
    val bodyMeasurements: List<BodyMeasurement> = emptyList(),
    val proteinProducts: List<ProteinProduct> = defaultProteinProducts(),
    val proteinLogs: List<ProteinLogEntry> = emptyList()
)

fun defaultProteinProducts(): List<ProteinProduct> = listOf(
    ProteinProduct("mypro_soy", "마이프로틴 소이프로틴 (평균)", 30f, 24f, ProteinCategory.POWDER, false),
    ProteinProduct("whey_std", "일반 유청 프로틴 (WPC/WPI)", 30f, 24f, ProteinCategory.POWDER, false),
    ProteinProduct("milk_200", "우유 (1팩 200ml)", 200f, 6f, ProteinCategory.DRINK, false),
    ProteinProduct("soymilk_190", "두유 (1팩 190ml)", 190f, 7f, ProteinCategory.DRINK, false),
    ProteinProduct("protein_rtd", "편의점 단백질 음료 (250ml)", 250f, 20f, ProteinCategory.DRINK, false),
    ProteinProduct("egg_1", "달걀 (1개 55g)", 55f, 6f, ProteinCategory.MEAT_EGG, false),
    ProteinProduct("chicken_thigh", "닭다리살 (구이/조리 100g)", 100f, 19f, ProteinCategory.MEAT_EGG, false),
    ProteinProduct("chicken_breast", "닭가슴살 (100g)", 100f, 23f, ProteinCategory.MEAT_EGG, false),
    ProteinProduct("meal_light", "회사식 가벼운 한 끼 (면/김밥)", 300f, 12f, ProteinCategory.COMPANY_MEAL, false),
    ProteinProduct("meal_normal", "회사식 일반 백반/한식", 400f, 20f, ProteinCategory.COMPANY_MEAL, false),
    ProteinProduct("meal_meat", "회사식 고기·생선 위주 한 끼", 450f, 30f, ProteinCategory.COMPANY_MEAL, false)
)
