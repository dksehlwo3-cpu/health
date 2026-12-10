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
            dataFile.writeText(toJson(data), Charsets.UTF_8)
        } catch (_: Exception) {
        }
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
        }
        root.put("profile", pObj)
        root.put("ownedEquipmentIds", JSONArray(data.ownedEquipmentIds.toList()))

        val photoObj = JSONObject()
        data.machinePhotoPaths.forEach { (k, v) -> photoObj.put(k, v) }
        root.put("machinePhotoPaths", photoObj)

        val progArr = JSONArray()
        data.exerciseProgress.values.forEach { pr ->
            progArr.put(JSONObject().apply {
                put("exerciseId", pr.exerciseId)
                put("lastWeightKg", pr.lastWeightKg.toDouble())
                put("lastReps", pr.lastReps)
                put("lastDateMillis", pr.lastDateMillis)
                put("suggestIncrease", pr.suggestIncrease)
                put("suggestDecrease", pr.suggestDecrease)
                put("lastFeedback", pr.lastFeedback.name)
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
                    put("maxWeightKg", ex.maxWeightKg.toDouble())
                    put("feedback", ex.feedback?.name ?: "")
                })
            }
            sessArr.put(JSONObject().apply {
                put("id", s.id)
                put("dateMillis", s.dateMillis)
                put("splitIndex", s.splitIndex)
                put("splitName", s.splitName)
                put("durationMin", s.durationMin)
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
            legFocus = runCatching { BodyFocus.valueOf(pObj.optString("legFocus", "NORMAL")) }.getOrDefault(BodyFocus.NORMAL)
        )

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
                    lastWeightKg = o.optDouble("lastWeightKg", 0.0).toFloat(),
                    lastReps = o.optInt("lastReps", 10),
                    lastDateMillis = o.optLong("lastDateMillis", 0L),
                    suggestIncrease = o.optBoolean("suggestIncrease", false),
                    suggestDecrease = o.optBoolean("suggestDecrease", false),
                    lastFeedback = runCatching { ExerciseFeedback.valueOf(o.optString("lastFeedback", "GOOD")) }.getOrDefault(ExerciseFeedback.GOOD)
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
                                maxWeightKg = eo.optDouble("maxWeightKg", 0.0).toFloat(),
                                feedback = if (fbStr.isBlank()) null else runCatching { ExerciseFeedback.valueOf(fbStr) }.getOrNull()
                            )
                        )
                    }
                }
                sessions.add(
                    WorkoutSession(
                        id = o.getString("id"),
                        dateMillis = o.optLong("dateMillis", 0L),
                        splitIndex = o.optInt("splitIndex", 0),
                        splitName = o.optString("splitName", ""),
                        durationMin = o.optInt("durationMin", 45),
                        totalVolumeKg = o.optDouble("totalVolumeKg", 0.0).toFloat(),
                        isMinimalMode = o.optBoolean("isMinimalMode", false),
                        exercises = exList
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
