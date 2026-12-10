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
import com.sanggi.shealth.service.RestTimerNotifier
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    var restRemainingSec by mutableIntStateOf(0)
        private set
    var restTargetName by mutableStateOf("")
        private set
    private var restTimerJob: Job? = null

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
    }

    fun startWorkout(durationMin: Int = appData.profile.preferredDurationMin, deloadOverride: Boolean? = null) {
        val nextIdx = ScienceEngine.nextSplitIndex(appData)
        val plan = ScienceEngine.buildWorkoutPlan(appData, nextIdx, durationMin, deloadOverride)
        currentPlan = plan
        workoutStartMillis = System.currentTimeMillis()
        selectedTab = 1
    }

    fun switchSplitInWorkout(splitIndex: Int) {
        val duration = appData.profile.preferredDurationMin
        currentPlan = ScienceEngine.buildWorkoutPlan(appData, splitIndex, duration, currentPlan?.isDeloadSession)
    }

    fun toggleSetCompleted(exerciseIndex: Int, setIndex: Int) {
        val plan = currentPlan ?: return
        val exList = plan.exercises.toMutableList()
        val exState = exList.getOrNull(exerciseIndex) ?: return
        val sets = exState.sets.toMutableList()
        val s = sets.getOrNull(setIndex) ?: return
        val newCompleted = !s.completed
        sets[setIndex] = s.copy(completed = newCompleted)
        exList[exerciseIndex] = exState.copy(sets = sets)
        currentPlan = plan.copy(exercises = exList)

        if (newCompleted) {
            startRestTimer(exState.exercise.nameKo, exState.restSec)
        }
    }

    fun adjustSetWeight(exerciseIndex: Int, setIndex: Int, delta: Float) {
        val plan = currentPlan ?: return
        val exList = plan.exercises.toMutableList()
        val exState = exList.getOrNull(exerciseIndex) ?: return
        val sets = exState.sets.toMutableList()
        val s = sets.getOrNull(setIndex) ?: return
        val updated = (s.weightKg + delta).coerceAtLeast(0f)
        sets[setIndex] = s.copy(weightKg = updated)
        exList[exerciseIndex] = exState.copy(sets = sets)
        currentPlan = plan.copy(exercises = exList)
    }

    fun adjustSetReps(exerciseIndex: Int, setIndex: Int, delta: Int) {
        val plan = currentPlan ?: return
        val exList = plan.exercises.toMutableList()
        val exState = exList.getOrNull(exerciseIndex) ?: return
        val sets = exState.sets.toMutableList()
        val s = sets.getOrNull(setIndex) ?: return
        val updated = (s.reps + delta).coerceIn(1, 120)
        sets[setIndex] = s.copy(reps = updated)
        exList[exerciseIndex] = exState.copy(sets = sets)
        currentPlan = plan.copy(exercises = exList)
    }

    fun swapExercise(exerciseIndex: Int, newExercise: Exercise) {
        val plan = currentPlan ?: return
        val exList = plan.exercises.toMutableList()
        val old = exList.getOrNull(exerciseIndex) ?: return
        val replaced = ScienceEngine.toActiveState(
            ex = newExercise,
            data = appData,
            durationMin = appData.profile.preferredDurationMin,
            isDeload = plan.isDeloadSession,
            swappedFromName = old.exercise.nameKo
        )
        exList[exerciseIndex] = replaced
        currentPlan = plan.copy(exercises = exList)
    }

    fun setExerciseFeedback(exerciseIndex: Int, feedback: ExerciseFeedback, joint: PainArea? = null) {
        val plan = currentPlan ?: return
        val exList = plan.exercises.toMutableList()
        val old = exList.getOrNull(exerciseIndex) ?: return
        exList[exerciseIndex] = old.copy(feedback = feedback, feedbackJoint = joint)
        currentPlan = plan.copy(exercises = exList)

        if (feedback == ExerciseFeedback.PAIN && joint != null) {
            val updatedPain = appData.profile.painAreas + joint
            updateProfile(appData.profile.copy(painAreas = updatedPain))
            statusMessage = "${joint.label} 주의가 설정에 반영되었습니다. 다음부터 안전한 기구로 대체됩니다."
        }
    }

    fun startRestTimer(exerciseName: String, seconds: Int) {
        restTimerJob?.cancel()
        restTargetName = exerciseName
        restRemainingSec = seconds
        val ctx = getApplication<Application>()
        restTimerJob = viewModelScope.launch {
            while (restRemainingSec > 0) {
                RestTimerNotifier.showCountdown(ctx, exerciseName, restRemainingSec)
                delay(1000L)
                restRemainingSec -= 1
            }
            RestTimerNotifier.showRestFinished(ctx, exerciseName)
        }
    }

    fun adjustRestTimer(deltaSec: Int) {
        val next = (restRemainingSec + deltaSec).coerceAtLeast(0)
        if (next == 0) {
            skipRestTimer()
        } else {
            restRemainingSec = next
            RestTimerNotifier.showCountdown(getApplication(), restTargetName, next)
        }
    }

    fun skipRestTimer() {
        restTimerJob?.cancel()
        restRemainingSec = 0
        RestTimerNotifier.cancel(getApplication())
    }

    fun finishWorkout() {
        val plan = currentPlan ?: return
        skipRestTimer()
        val now = System.currentTimeMillis()
        val elapsedMin = ((now - workoutStartMillis) / 60000L).toInt().coerceAtLeast(1)

        val records = mutableListOf<CompletedExerciseRecord>()
        val newProg = appData.exerciseProgress.toMutableMap()
        var sessionVolume = 0f

        for (exState in plan.exercises) {
            val doneSets = exState.sets.filter { it.completed }
            if (doneSets.isEmpty()) continue
            val vol = if (exState.exercise.isCardio) 0f else doneSets.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()
            val maxW = doneSets.maxOfOrNull { it.weightKg } ?: exState.recommendedWeightKg
            val avgReps = doneSets.map { it.reps }.average().toInt()
            sessionVolume += vol

            records.add(
                CompletedExerciseRecord(
                    exerciseId = exState.exercise.id,
                    exerciseNameKo = exState.exercise.nameKo,
                    setsCount = doneSets.size,
                    totalVolumeKg = vol,
                    maxWeightKg = maxW,
                    feedback = exState.feedback
                )
            )

            val allHitTop = !exState.exercise.isCardio && doneSets.all { it.reps >= exState.targetRepMax }
            val fb = exState.feedback ?: ExerciseFeedback.GOOD
            newProg[exState.exercise.id] = ExerciseProgress(
                exerciseId = exState.exercise.id,
                lastWeightKg = maxW,
                lastReps = avgReps,
                lastDateMillis = now,
                suggestIncrease = allHitTop && fb == ExerciseFeedback.GOOD,
                suggestDecrease = fb == ExerciseFeedback.TOO_HEAVY || fb == ExerciseFeedback.PAIN,
                lastFeedback = fb
            )
        }

        if (records.isEmpty()) {
            currentPlan = null
            selectedTab = 0
            return
        }

        val session = WorkoutSession(
            id = UUID.randomUUID().toString(),
            dateMillis = now,
            splitIndex = plan.splitIndex,
            splitName = plan.splitName,
            durationMin = elapsedMin,
            totalVolumeKg = sessionVolume,
            isMinimalMode = appData.profile.preferredDurationMin <= 20 || records.size <= 2,
            exercises = records
        )

        updateAndSave {
            it.copy(
                workoutSessions = it.workoutSessions + session,
                exerciseProgress = newProg
            )
        }
        currentPlan = null
        selectedTab = 0
        statusMessage = "오늘 운동 완료! 총 ${ScienceEngine.formatKg(sessionVolume)}kg 기록되었습니다."
    }

    fun cancelWorkout() {
        skipRestTimer()
        currentPlan = null
        selectedTab = 0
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
