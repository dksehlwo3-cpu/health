package com.sanggi.shealth.data

import android.content.Context
import android.net.Uri
import com.sanggi.shealth.model.AppData
import com.sanggi.shealth.model.BodyFocus
import com.sanggi.shealth.model.BodyMeasurement
import com.sanggi.shealth.model.CompletedExerciseRecord
import com.sanggi.shealth.model.ExerciseFeedback
import com.sanggi.shealth.model.ExerciseProgress
import com.sanggi.shealth.model.FitnessGoal
import com.sanggi.shealth.model.Gender
import com.sanggi.shealth.model.InBodyRecord
import com.sanggi.shealth.model.PainArea
import com.sanggi.shealth.model.ProteinCategory
import com.sanggi.shealth.model.ProteinLogEntry
import com.sanggi.shealth.model.ProteinProduct
import com.sanggi.shealth.model.UserProfile
import com.sanggi.shealth.model.WorkoutSession
import com.sanggi.shealth.model.WeightUnit
import com.sanggi.shealth.model.RestAlertMode
import com.sanggi.shealth.model.ExerciseSetting
import com.sanggi.shealth.model.SetLog
import com.sanggi.shealth.model.ActiveExerciseState
import com.sanggi.shealth.domain.SplitPlan
import com.sanggi.shealth.model.defaultProteinProducts
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class AppRepository(private val context: Context) {

    private val dataFile: File
        get() = File(context.filesDir, "sanggi_s_health_data.json")

    fun load(): AppData {
        if (!dataFile.exists()) return AppData()
        return try {
            fromJson(dataFile.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            AppData()
        }
    }

    fun save(data: AppData) {
        try {
            val tmp = File(context.filesDir, "sanggi_s_health_data.json.tmp")
            tmp.writeText(toJson(data), Charsets.UTF_8)
            if (!tmp.renameTo(dataFile)) {
                dataFile.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        } catch (_: Exception) {
        }
    }

    // ================= 진행 중 운동 (앱이 강제 종료돼도 이어하기) =================
    private val activeFile: File
        get() = File(context.filesDir, "active_workout.json")

    data class ActiveWorkoutSnapshot(val plan: SplitPlan, val startMillis: Long, val restEndMillis: Long, val restTotalSec: Int, val restLabel: String, val nextLabel: String)

    fun saveActiveWorkout(snap: ActiveWorkoutSnapshot) {
        try {
            val p = snap.plan
            val exArr = JSONArray()
            p.exercises.forEach { e ->
                exArr.put(JSONObject().apply {
                    put("exerciseId", e.exercise.id)
                    put("unit", e.unit.name)
                    put("step", e.step.toDouble())
                    put("rec", e.recommendedWeight.toDouble())
                    put("repMin", e.targetRepMin)
                    put("repMax", e.targetRepMax)
                    put("rest", e.restSec)
                    put("prescribedReps", e.prescribedReps)
                    put("deload", e.isDeloadRecommended)
                    put("hint", e.weightHint)
                    put("feedback", e.feedback?.name ?: "")
                    put("joint", e.feedbackJoint?.name ?: "")
                    put("swappedFrom", e.swappedFromName ?: "")
                    put("sets", setsToJson(e.sets))
                })
            }
            val root = JSONObject().apply {
                put("splitIndex", p.splitIndex)
                put("splitName", p.splitName)
                put("subtitle", p.subtitle)
                put("isDeload", p.isDeloadSession)
                put("deloadReason", p.deloadReason ?: "")
                put("rationale", JSONArray(p.rationale))
                put("estimatedMin", p.estimatedMin)
                put("durationMin", p.durationMin)
                put("templateKey", p.templateKey)
                put("exercises", exArr)
                put("startMillis", snap.startMillis)
                put("restEndMillis", snap.restEndMillis)
                put("restTotalSec", snap.restTotalSec)
                put("restLabel", snap.restLabel)
                put("nextLabel", snap.nextLabel)
            }
            activeFile.writeText(root.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    fun loadActiveWorkout(): ActiveWorkoutSnapshot? {
        if (!activeFile.exists()) return null
        return try {
            val o = JSONObject(activeFile.readText(Charsets.UTF_8))
            val exArr = o.getJSONArray("exercises")
            val list = mutableListOf<ActiveExerciseState>()
            for (i in 0 until exArr.length()) {
                val e = exArr.getJSONObject(i)
                val ex = ExerciseCatalog.byId(e.getString("exerciseId")) ?: continue
                val fb = e.optString("feedback", "")
                val jt = e.optString("joint", "")
                val sw = e.optString("swappedFrom", "")
                list.add(
                    ActiveExerciseState(
                        exercise = ex,
                        unit = runCatching { WeightUnit.valueOf(e.optString("unit", "KG")) }.getOrDefault(WeightUnit.KG),
                        step = e.optDouble("step", 2.5).toFloat(),
                        recommendedWeight = e.optDouble("rec", 0.0).toFloat(),
                        targetRepMin = e.optInt("repMin", 8),
                        targetRepMax = e.optInt("repMax", 12),
                        restSec = e.optInt("rest", 90),
                        prescribedReps = e.optInt("prescribedReps", 0),
                        isDeloadRecommended = e.optBoolean("deload", false),
                        weightHint = e.optString("hint", ""),
                        sets = setsFromJson(e.optJSONArray("sets")),
                        feedback = if (fb.isBlank()) null else runCatching { ExerciseFeedback.valueOf(fb) }.getOrNull(),
                        feedbackJoint = if (jt.isBlank()) null else runCatching { PainArea.valueOf(jt) }.getOrNull(),
                        swappedFromName = sw.ifBlank { null }
                    )
                )
            }
            val rat = mutableListOf<String>()
            o.optJSONArray("rationale")?.let { a -> for (i in 0 until a.length()) rat.add(a.getString(i)) }
            val reason = o.optString("deloadReason", "")
            val plan = SplitPlan(
                splitIndex = o.optInt("splitIndex", 0),
                splitName = o.optString("splitName", ""),
                subtitle = o.optString("subtitle", ""),
                exercises = list,
                isDeloadSession = o.optBoolean("isDeload", false),
                deloadReason = reason.ifBlank { null },
                rationale = rat,
                estimatedMin = o.optInt("estimatedMin", 0),
                durationMin = o.optInt("durationMin", 45),
                templateKey = o.optString("templateKey", "")
            )
            ActiveWorkoutSnapshot(
                plan = plan,
                startMillis = o.optLong("startMillis", System.currentTimeMillis()),
                restEndMillis = o.optLong("restEndMillis", 0L),
                restTotalSec = o.optInt("restTotalSec", 0),
                restLabel = o.optString("restLabel", ""),
                nextLabel = o.optString("nextLabel", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearActiveWorkout() {
        runCatching { activeFile.delete() }
    }

    private fun setsToJson(sets: List<SetLog>): JSONArray {
        val arr = JSONArray()
        sets.forEach { st ->
            arr.put(JSONObject().apply {
                put("n", st.setNumber)
                put("w", st.weight.toDouble())
                put("r", st.reps)
                put("c", st.completed)
                put("wu", st.isWarmup)
            })
        }
        return arr
    }

    private fun setsFromJson(arr: JSONArray?): List<SetLog> {
        if (arr == null) return emptyList()
        val out = mutableListOf<SetLog>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(SetLog(o.optInt("n", i + 1), o.optDouble("w", 0.0).toFloat(), o.optInt("r", 10), o.optBoolean("c", false), o.optBoolean("wu", false)))
        }
        return out
    }

    fun exportJsonString(data: AppData): String = toJson(data)

    fun importJsonString(json: String): AppData? {
        return try {
            val parsed = fromJson(json)
            save(parsed)
            parsed
        } catch (_: Exception) {
            null
        }
    }

    fun saveLocalImage(uri: Uri, prefix: String): String? {
        return try {
            val dir = File(context.filesDir, "images").apply { mkdirs() }
            val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun createTempCameraUri(prefix: String): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    private fun toJson(data: AppData): String {
        val root = JSONObject()

        val p = data.profile
        val pObj = JSONObject().apply {
            put("gender", p.gender.name)
            put("age", p.age)
            put("heightCm", p.heightCm.toDouble())
            put("weightKg", p.weightKg.toDouble())
            put("bodyFatPct", p.bodyFatPct.toDouble())
            put("goal", p.goal.name)
            put("weeklyTargetDays", p.weeklyTargetDays)
            put("preferredDurationMin", p.preferredDurationMin)
            put("arrhythmiaSafe", p.arrhythmiaSafe)
            put("painAreas", JSONArray(p.painAreas.map { it.name }))
            put("reminderEnabled", p.reminderEnabled)
            put("reminderHour", p.reminderHour)
            put("reminderMinute", p.reminderMinute)
            put("reminderDays", JSONArray(p.reminderDays.toList()))
            put("shoulderFocus", p.shoulderFocus.name)
            put("chestFocus", p.chestFocus.name)
            put("backFocus", p.backFocus.name)
            put("legFocus", p.legFocus.name)
            put("defaultUnit", p.defaultUnit.name)
            put("autoRest", p.autoRest)
            put("defaultRestSec", p.defaultRestSec)
            put("restAlertMode", p.restAlertMode.name)
            put("restAlertVolume", p.restAlertVolume.toDouble())
            put("restPreBeep", p.restPreBeep)
            put("warmupSets", p.warmupSets)
            put("autoLearnRest", p.autoLearnRest)
            put("keepScreenOn", p.keepScreenOn)
        }
        root.put("profile", pObj)
        root.put("ownedEquipmentIds", JSONArray(data.ownedEquipmentIds.toList()))

        val photoObj = JSONObject()
        data.machinePhotoPaths.forEach { (k, v) -> photoObj.put(k, v) }
        root.put("machinePhotoPaths", photoObj)

        val settingsObj = JSONObject()
        data.exerciseSettings.forEach { (k, v) ->
            settingsObj.put(k, JSONObject().apply {
                put("unit", v.unit?.name ?: "")
                put("step", (v.step ?: 0f).toDouble())
                put("restSec", v.restSec ?: 0)
                put("restManual", v.restManual)
            })
        }
        root.put("exerciseSettings", settingsObj)

        val progArr = JSONArray()
        data.exerciseProgress.values.forEach { pr ->
            progArr.put(JSONObject().apply {
                put("exerciseId", pr.exerciseId)
                put("lastWeight", pr.lastWeight.toDouble())
                put("unit", pr.unit.name)
                put("lastReps", pr.lastReps)
                put("lastDateMillis", pr.lastDateMillis)
                put("suggestIncrease", pr.suggestIncrease)
                put("suggestDecrease", pr.suggestDecrease)
                put("lastFeedback", pr.lastFeedback.name)
                put("nextWeight", pr.nextWeight.toDouble())
                put("nextReps", pr.nextReps)
                put("failStreak", pr.failStreak)
                put("trend", pr.trend)
            })
        }
        root.put("exerciseProgress", progArr)

        val sessArr = JSONArray()
        data.workoutSessions.forEach { s ->
            val exArr = JSONArray()
            s.exercises.forEach { ex ->
                exArr.put(JSONObject().apply {
                    put("exerciseId", ex.exerciseId)
                    put("exerciseNameKo", ex.exerciseNameKo)
                    put("setsCount", ex.setsCount)
                    put("totalVolumeKg", ex.totalVolumeKg.toDouble())
                    put("maxWeight", ex.maxWeight.toDouble())
                    put("unit", ex.unit.name)
                    put("feedback", ex.feedback?.name ?: "")
                    put("sets", setsToJson(ex.setsDetail))
                })
            }
            sessArr.put(JSONObject().apply {
                put("id", s.id)
                put("dateMillis", s.dateMillis)
                put("splitIndex", s.splitIndex)
                put("splitName", s.splitName)
                put("durationMin", s.durationMin)
                put("startMillis", s.startMillis)
                put("durationSec", s.durationSec)
                put("templateKey", s.templateKey)
                put("totalVolumeKg", s.totalVolumeKg.toDouble())
                put("isMinimalMode", s.isMinimalMode)
                put("exercises", exArr)
            })
        }
        root.put("workoutSessions", sessArr)

        val inBodyArr = JSONArray()
        data.inBodyRecords.forEach { r ->
            inBodyArr.put(JSONObject().apply {
                put("id", r.id)
                put("dateMillis", r.dateMillis)
                put("weightKg", r.weightKg.toDouble())
                put("skeletalMuscleKg", r.skeletalMuscleKg.toDouble())
                put("bodyFatPct", r.bodyFatPct.toDouble())
                put("photoPath", r.photoPath ?: "")
            })
        }
        root.put("inBodyRecords", inBodyArr)

        val bodyArr = JSONArray()
        data.bodyMeasurements.forEach { m ->
            bodyArr.put(JSONObject().apply {
                put("id", m.id)
                put("dateMillis", m.dateMillis)
                put("shoulderCm", m.shoulderCm.toDouble())
                put("chestCm", m.chestCm.toDouble())
                put("waistCm", m.waistCm.toDouble())
                put("hipCm", m.hipCm.toDouble())
                put("armCm", m.armCm.toDouble())
                put("thighCm", m.thighCm.toDouble())
            })
        }
        root.put("bodyMeasurements", bodyArr)

        val prodArr = JSONArray()
        data.proteinProducts.forEach { pr ->
            prodArr.put(JSONObject().apply {
                put("id", pr.id)
                put("name", pr.name)
                put("servingGrams", pr.servingGrams.toDouble())
                put("proteinPerServing", pr.proteinPerServing.toDouble())
                put("category", pr.category.name)
                put("isCustom", pr.isCustom)
            })
        }
        root.put("proteinProducts", prodArr)

        val logArr = JSONArray()
        data.proteinLogs.forEach { l ->
            logArr.put(JSONObject().apply {
                put("id", l.id)
                put("dateKey", l.dateKey)
                put("label", l.label)
                put("grams", l.grams.toDouble())
                put("proteinGrams", l.proteinGrams.toDouble())
                put("timestampMillis", l.timestampMillis)
            })
        }
        root.put("proteinLogs", logArr)

        return root.toString(2)
    }

    private fun fromJson(raw: String): AppData {
        val root = JSONObject(raw)
        val pObj = root.optJSONObject("profile") ?: JSONObject()
        val painSet = mutableSetOf<PainArea>()
        val painArr = pObj.optJSONArray("painAreas")
        if (painArr != null) {
            for (i in 0 until painArr.length()) {
                runCatching { PainArea.valueOf(painArr.getString(i)) }.getOrNull()?.let { painSet.add(it) }
            }
        } else {
            painSet.addAll(setOf(PainArea.SHOULDER, PainArea.WRIST, PainArea.NECK))
        }

        val profile = UserProfile(
            gender = runCatching { Gender.valueOf(pObj.optString("gender", "MALE")) }.getOrDefault(Gender.MALE),
            age = pObj.optInt("age", 32),
            heightCm = pObj.optDouble("heightCm", 175.0).toFloat(),
            weightKg = pObj.optDouble("weightKg", 75.0).toFloat(),
            bodyFatPct = pObj.optDouble("bodyFatPct", 22.0).toFloat(),
            goal = runCatching { FitnessGoal.valueOf(pObj.optString("goal", "HYPERTROPHY")) }.getOrDefault(FitnessGoal.HYPERTROPHY),
            weeklyTargetDays = pObj.optInt("weeklyTargetDays", 3),
            preferredDurationMin = pObj.optInt("preferredDurationMin", 45),
            arrhythmiaSafe = pObj.optBoolean("arrhythmiaSafe", true),
            painAreas = painSet,
            reminderEnabled = pObj.optBoolean("reminderEnabled", false),
            reminderHour = pObj.optInt("reminderHour", 19),
            reminderMinute = pObj.optInt("reminderMinute", 0),
            reminderDays = run {
                val arr = pObj.optJSONArray("reminderDays")
                if (arr != null) {
                    (0 until arr.length()).map { arr.getInt(it) }.toSet()
                } else setOf(2, 3, 4, 5, 6)
            },
            shoulderFocus = runCatching { BodyFocus.valueOf(pObj.optString("shoulderFocus", "NORMAL")) }.getOrDefault(BodyFocus.NORMAL),
            chestFocus = runCatching { BodyFocus.valueOf(pObj.optString("chestFocus", "NORMAL")) }.getOrDefault(BodyFocus.NORMAL),
            backFocus = runCatching { BodyFocus.valueOf(pObj.optString("backFocus", "NORMAL")) }.getOrDefault(BodyFocus.NORMAL),
            legFocus = runCatching { BodyFocus.valueOf(pObj.optString("legFocus", "NORMAL")) }.getOrDefault(BodyFocus.NORMAL),
            defaultUnit = runCatching { WeightUnit.valueOf(pObj.optString("defaultUnit", "KG")) }.getOrDefault(WeightUnit.KG),
            autoRest = pObj.optBoolean("autoRest", true),
            defaultRestSec = pObj.optInt("defaultRestSec", 90),
            restAlertMode = runCatching { RestAlertMode.valueOf(pObj.optString("restAlertMode", "SOUND_VOICE")) }.getOrDefault(RestAlertMode.SOUND_VOICE),
            restAlertVolume = pObj.optDouble("restAlertVolume", 0.9).toFloat(),
            restPreBeep = pObj.optBoolean("restPreBeep", true),
            warmupSets = pObj.optBoolean("warmupSets", true),
            autoLearnRest = pObj.optBoolean("autoLearnRest", true),
            keepScreenOn = pObj.optBoolean("keepScreenOn", true)
        )

        val settings = mutableMapOf<String, ExerciseSetting>()
        root.optJSONObject("exerciseSettings")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val so = obj.optJSONObject(k) ?: continue
                val u = so.optString("unit", "")
                val st = so.optDouble("step", 0.0).toFloat()
                val rs = so.optInt("restSec", 0)
                settings[k] = ExerciseSetting(
                    unit = if (u.isBlank()) null else runCatching { WeightUnit.valueOf(u) }.getOrNull(),
                    step = if (st > 0f) st else null,
                    restSec = if (rs > 0) rs else null,
                    restManual = so.optBoolean("restManual", false)
                )
            }
        }

        val owned = mutableSetOf<String>()
        root.optJSONArray("ownedEquipmentIds")?.let { arr ->
            for (i in 0 until arr.length()) owned.add(arr.getString(i))
        }

        val photoMap = mutableMapOf<String, String>()
        root.optJSONObject("machinePhotoPaths")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                photoMap[k] = obj.getString(k)
            }
        }

        val progMap = mutableMapOf<String, ExerciseProgress>()
        root.optJSONArray("exerciseProgress")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val pr = ExerciseProgress(
                    exerciseId = o.getString("exerciseId"),
                    lastWeight = o.optDouble("lastWeight", o.optDouble("lastWeightKg", 0.0)).toFloat(),
                    unit = runCatching { WeightUnit.valueOf(o.optString("unit", "KG")) }.getOrDefault(WeightUnit.KG),
                    lastReps = o.optInt("lastReps", 10),
                    lastDateMillis = o.optLong("lastDateMillis", 0L),
                    suggestIncrease = o.optBoolean("suggestIncrease", false),
                    suggestDecrease = o.optBoolean("suggestDecrease", false),
                    lastFeedback = runCatching { ExerciseFeedback.valueOf(o.optString("lastFeedback", "GOOD")) }.getOrDefault(ExerciseFeedback.GOOD),
                    nextWeight = o.optDouble("nextWeight", 0.0).toFloat(),
                    nextReps = o.optInt("nextReps", 0),
                    failStreak = o.optInt("failStreak", 0),
                    trend = o.optString("trend", "")
                )
                progMap[pr.exerciseId] = pr
            }
        }

        val sessions = mutableListOf<WorkoutSession>()
        root.optJSONArray("workoutSessions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val exList = mutableListOf<CompletedExerciseRecord>()
                o.optJSONArray("exercises")?.let { ea ->
                    for (j in 0 until ea.length()) {
                        val eo = ea.getJSONObject(j)
                        val fbStr = eo.optString("feedback", "")
                        exList.add(
                            CompletedExerciseRecord(
                                exerciseId = eo.getString("exerciseId"),
                                exerciseNameKo = eo.getString("exerciseNameKo"),
                                setsCount = eo.optInt("setsCount", 3),
                                totalVolumeKg = eo.optDouble("totalVolumeKg", 0.0).toFloat(),
                                maxWeight = eo.optDouble("maxWeight", eo.optDouble("maxWeightKg", 0.0)).toFloat(),
                                unit = runCatching { WeightUnit.valueOf(eo.optString("unit", "KG")) }.getOrDefault(WeightUnit.KG),
                                feedback = if (fbStr.isBlank()) null else runCatching { ExerciseFeedback.valueOf(fbStr) }.getOrNull(),
                                setsDetail = setsFromJson(eo.optJSONArray("sets"))
                            )
                        )
                    }
                }
                val dMillis = o.optLong("dateMillis", 0L)
                val dMin = o.optInt("durationMin", 45)
                val dSec = o.optInt("durationSec", dMin * 60)
                sessions.add(
                    WorkoutSession(
                        id = o.getString("id"),
                        dateMillis = dMillis,
                        splitIndex = o.optInt("splitIndex", 0),
                        splitName = o.optString("splitName", ""),
                        durationMin = dMin,
                        totalVolumeKg = o.optDouble("totalVolumeKg", 0.0).toFloat(),
                        isMinimalMode = o.optBoolean("isMinimalMode", false),
                        exercises = exList,
                        startMillis = o.optLong("startMillis", dMillis - dSec * 1000L),
                        durationSec = dSec,
                        templateKey = o.optString("templateKey", "")
                    )
                )
            }
        }

        val inBodies = mutableListOf<InBodyRecord>()
        root.optJSONArray("inBodyRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val path = o.optString("photoPath", "")
                inBodies.add(
                    InBodyRecord(
                        id = o.getString("id"),
                        dateMillis = o.optLong("dateMillis", 0L),
                        weightKg = o.optDouble("weightKg", 0.0).toFloat(),
                        skeletalMuscleKg = o.optDouble("skeletalMuscleKg", 0.0).toFloat(),
                        bodyFatPct = o.optDouble("bodyFatPct", 0.0).toFloat(),
                        photoPath = if (path.isBlank()) null else path
                    )
                )
            }
        }

        val measurements = mutableListOf<BodyMeasurement>()
        root.optJSONArray("bodyMeasurements")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                measurements.add(
                    BodyMeasurement(
                        id = o.getString("id"),
                        dateMillis = o.optLong("dateMillis", 0L),
                        shoulderCm = o.optDouble("shoulderCm", 0.0).toFloat(),
                        chestCm = o.optDouble("chestCm", 0.0).toFloat(),
                        waistCm = o.optDouble("waistCm", 0.0).toFloat(),
                        hipCm = o.optDouble("hipCm", 0.0).toFloat(),
                        armCm = o.optDouble("armCm", 0.0).toFloat(),
                        thighCm = o.optDouble("thighCm", 0.0).toFloat()
                    )
                )
            }
        }

        val products = mutableListOf<ProteinProduct>()
        root.optJSONArray("proteinProducts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                products.add(
                    ProteinProduct(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        servingGrams = o.optDouble("servingGrams", 30.0).toFloat(),
                        proteinPerServing = o.optDouble("proteinPerServing", 24.0).toFloat(),
                        category = runCatching { ProteinCategory.valueOf(o.optString("category", "POWDER")) }.getOrDefault(ProteinCategory.POWDER),
                        isCustom = o.optBoolean("isCustom", false)
                    )
                )
            }
        }
        if (products.isEmpty()) products.addAll(defaultProteinProducts())

        val logs = mutableListOf<ProteinLogEntry>()
        root.optJSONArray("proteinLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                logs.add(
                    ProteinLogEntry(
                        id = o.getString("id"),
                        dateKey = o.getString("dateKey"),
                        label = o.getString("label"),
                        grams = o.optDouble("grams", 0.0).toFloat(),
                        proteinGrams = o.optDouble("proteinGrams", 0.0).toFloat(),
                        timestampMillis = o.optLong("timestampMillis", 0L)
                    )
                )
            }
        }

        return AppData(
            profile = profile,
            ownedEquipmentIds = owned,
            exerciseSettings = settings,
            machinePhotoPaths = photoMap,
            exerciseProgress = progMap,
            workoutSessions = sessions,
            inBodyRecords = inBodies,
            bodyMeasurements = measurements,
            proteinProducts = products,
            proteinLogs = logs
        )
    }
}
