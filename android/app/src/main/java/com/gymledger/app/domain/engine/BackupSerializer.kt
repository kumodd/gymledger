package com.gymledger.app.domain.engine

import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.BodyMeasurement
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.domain.model.ExerciseNote
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.UserProfile
import com.gymledger.app.domain.model.UserSettings
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutSchedule
import com.gymledger.app.domain.model.WorkoutSession
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Serializable
data class BackupPayloadV1(
    val profile: UserProfile,
    val settings: UserSettings,
    val customExercises: List<Exercise> = emptyList(),
    val workoutPlans: List<WorkoutPlan> = emptyList(),
    val workoutSchedules: List<WorkoutSchedule> = emptyList(),
    val workoutSessions: List<WorkoutSession> = emptyList(),
    val exerciseNotes: List<ExerciseNote> = emptyList(),
    val bodyMeasurements: List<BodyMeasurement> = emptyList()
)

@Serializable
data class GymLedgerBackupV1(
    val schemaVersion: String = BackupSerializer.CURRENT_SCHEMA_VERSION,
    val exportedAt: String,
    val sourcePlatform: String = "android",
    val checksumSha256: String,
    val payload: BackupPayloadV1
)

data class BackupPreview(
    val backup: GymLedgerBackupV1,
    val customExercisesCount: Int,
    val routinesCount: Int,
    val workoutsCount: Int,
    val notesCount: Int,
    val bodyMeasurementsCount: Int = 0
)

object BackupSerializer {
    const val CURRENT_SCHEMA_VERSION = "1.0"
    const val MAX_BACKUP_BYTES = 50L * 1024L * 1024L // 50 MB

    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sanitizeText(value: String, maxLen: Int): String {
        val cleaned = value.filter { ch ->
            ch == '\n' || ch == '\t' || (ch.code >= 0x20 && ch.code != 0x7F)
        }
        return cleaned.trim().take(maxLen)
    }

    fun serializeBackup(payload: BackupPayloadV1, exportedAtIso: String? = null): String {
        val completedOnlyPayload = payload.copy(
            workoutSessions = payload.workoutSessions.filter { it.status == SessionStatus.COMPLETED }
        )
        val payloadJson = json.encodeToString(completedOnlyPayload)
        val checksum = sha256Hex(payloadJson)
        val envelope = GymLedgerBackupV1(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAt = exportedAtIso ?: DateTimeFormatter.ISO_INSTANT.format(Instant.now()),
            sourcePlatform = "android",
            checksumSha256 = checksum,
            payload = completedOnlyPayload
        )
        return json.encodeToString(envelope)
    }

    fun parseAndValidate(rawJson: String): DomainResult<BackupPreview> {
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return DomainResult.Failure(
                DomainError.CorruptImport("Backup file exceeds the 50 MB maximum size.")
            )
        }
        val envelope = try {
            json.decodeFromString<GymLedgerBackupV1>(rawJson)
        } catch (e: Exception) {
            return DomainResult.Failure(
                DomainError.CorruptImport("Malformed JSON backup file: ${e.message ?: "invalid syntax"}")
            )
        }

        if (envelope.schemaVersion != CURRENT_SCHEMA_VERSION) {
            return DomainResult.Failure(
                DomainError.CorruptImport("Unsupported schema version '${envelope.schemaVersion}'. Expected '$CURRENT_SCHEMA_VERSION'.")
            )
        }

        val recomputed = sha256Hex(json.encodeToString(envelope.payload))
        val rawPayloadChecksum = runCatching {
            json.parseToJsonElement(rawJson).jsonObject["payload"]?.toString()?.let { sha256Hex(it) }
        }.getOrNull()
        val checksumMatches = recomputed.equals(envelope.checksumSha256, ignoreCase = true) ||
            (rawPayloadChecksum != null && rawPayloadChecksum.equals(envelope.checksumSha256, ignoreCase = true))
        if (!checksumMatches) {
            return DomainResult.Failure(
                DomainError.CorruptImport("Backup checksum mismatch — file may be corrupted or modified.")
            )
        }

        // Validate bounds and sanitize strings (SEC-006)
        val p = envelope.payload
        GymCalculators.validateBodySpecs(p.profile.age, p.profile.heightCm, p.profile.targetWeightKg)?.let { err ->
            return DomainResult.Failure(DomainError.CorruptImport("Invalid profile body spec: ${err.message}"))
        }
        for (bm in p.bodyMeasurements) {
            GymCalculators.validateBodyMeasurement(bm)?.let { err ->
                return DomainResult.Failure(DomainError.CorruptImport("Invalid body measurement: ${err.message}"))
            }
        }
        for (ex in p.customExercises) {
            if (ex.name.isBlank()) {
                return DomainResult.Failure(DomainError.CorruptImport("Custom exercise has an empty name."))
            }
        }
        for (plan in p.workoutPlans) {
            if (plan.name.isBlank()) {
                return DomainResult.Failure(DomainError.CorruptImport("Routine has an empty name."))
            }
            for (pe in plan.exercises) {
                if (pe.targetSets < 1 || pe.targetRepMin < 1 || pe.targetRepMax < pe.targetRepMin) {
                    return DomainResult.Failure(DomainError.CorruptImport("Routine '${plan.name}' has invalid set/rep targets."))
                }
                if (pe.targetWeightKg != null && (!pe.targetWeightKg.isFinite() || pe.targetWeightKg < 0.0)) {
                    return DomainResult.Failure(DomainError.CorruptImport("Routine '${plan.name}' has invalid target weight."))
                }
            }
        }
        for (session in p.workoutSessions) {
            for (we in session.exercises) {
                for (s in we.sets) {
                    if (!s.weightKg.isFinite() || s.weightKg < 0.0 || s.weightKg > GymCalculators.MAX_WEIGHT_KG) {
                        return DomainResult.Failure(DomainError.CorruptImport("Invalid weight value found in session '${session.name}'."))
                    }
                    if (!s.enteredWeight.isFinite() || s.enteredWeight < 0.0) {
                        return DomainResult.Failure(DomainError.CorruptImport("Invalid entered weight value found in session '${session.name}'."))
                    }
                    if (s.reps < 0 || s.reps > GymCalculators.MAX_REPS) {
                        return DomainResult.Failure(DomainError.CorruptImport("Invalid reps value found in session '${session.name}'."))
                    }
                }
            }
        }

        val sanitizedPayload = p.copy(
            profile = p.profile.copy(
                displayName = p.profile.displayName?.let { sanitizeText(it, 50) }
            ),
            customExercises = p.customExercises.map {
                it.copy(
                    name = sanitizeText(it.name, 100),
                    startingPosition = it.startingPosition?.let { sp -> sanitizeText(sp, 500) },
                    isCustom = true
                )
            },
            workoutPlans = p.workoutPlans.map {
                it.copy(
                    name = sanitizeText(it.name, 80),
                    notes = it.notes?.let { n -> sanitizeText(n, 1000) }
                )
            },
            workoutSessions = p.workoutSessions
                .filter { it.status == SessionStatus.COMPLETED }
                .map { s ->
                    s.copy(
                        name = sanitizeText(s.name, 80),
                        notes = s.notes?.let { n -> sanitizeText(n, 1000) },
                        exercises = s.exercises.map { we ->
                            we.copy(notes = we.notes?.let { n -> sanitizeText(n, 500) })
                        }
                    )
                },
            exerciseNotes = p.exerciseNotes.map {
                it.copy(content = sanitizeText(it.content, 500))
            },
            bodyMeasurements = p.bodyMeasurements.map {
                it.copy(notes = it.notes?.let { n -> sanitizeText(n, 500) })
            }
        )

        val cleanEnvelope = envelope.copy(payload = sanitizedPayload)
        return DomainResult.Success(
            BackupPreview(
                backup = cleanEnvelope,
                customExercisesCount = sanitizedPayload.customExercises.size,
                routinesCount = sanitizedPayload.workoutPlans.size,
                workoutsCount = sanitizedPayload.workoutSessions.size,
                notesCount = sanitizedPayload.exerciseNotes.size,
                bodyMeasurementsCount = sanitizedPayload.bodyMeasurements.size
            )
        )
    }

    /**
     * Flat RFC 4180 CSV export (UTF-8 with BOM for Excel compatibility, LLD §3.3).
     */
    fun exportSessionsToCsv(
        sessions: List<WorkoutSession>,
        exercisesById: Map<String, Exercise>,
        musclesById: Map<String, String>,
        equipmentById: Map<String, String>
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM
        sb.appendLine("session_date_utc,session_name,duration_min,exercise_name,primary_muscle,equipment,set_number,set_type,weight_kg,entered_weight,entered_unit,reps,rpe,rir,set_volume_kg,set_notes")

        val completed = sessions.filter { it.status == SessionStatus.COMPLETED }.sortedByDescending { it.startedAt }
        for (session in completed) {
            val dateUtc = Instant.ofEpochMilli(session.startedAt).atOffset(ZoneOffset.UTC)
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            val durationMin = GymCalculators.round2(session.durationSec / 60.0)
            for (we in session.exercises.sortedBy { it.orderIndex }) {
                val ex = exercisesById[we.exerciseId]
                val exName = ex?.name ?: we.exerciseId
                val muscleName = ex?.let { musclesById[it.primaryMuscleId] } ?: ""
                val eqName = ex?.let { equipmentById[it.equipmentId] } ?: ""
                for (s in we.sets.filter { it.status == SetStatus.COMPLETED }.sortedBy { it.setNumber }) {
                    val setVol = if (s.setType.name == "WORKING") GymCalculators.round2(s.weightKg * s.reps) else 0.0
                    val row = listOf(
                        dateUtc,
                        session.name,
                        durationMin.toString(),
                        exName,
                        muscleName,
                        eqName,
                        s.setNumber.toString(),
                        s.setType.name,
                        s.weightKg.toString(),
                        s.enteredWeight.toString(),
                        s.enteredUnit.name,
                        s.reps.toString(),
                        s.rpe?.toString() ?: "",
                        s.rir?.toString() ?: "",
                        setVol.toString(),
                        we.notes ?: ""
                    ).joinToString(",") { escapeCsv(it) }
                    sb.appendLine(row)
                }
            }
        }
        return sb.toString()
    }

    fun exportBodyMeasurementsToCsv(measurements: List<BodyMeasurement>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("recorded_at_utc,weight_kg,entered_weight,entered_unit,height_cm,body_fat_pct,chest_cm,waist_cm,hips_cm,arms_cm,thighs_cm,notes")
        for (m in measurements.sortedByDescending { it.recordedAt }) {
            val dateUtc = Instant.ofEpochMilli(m.recordedAt).atOffset(ZoneOffset.UTC)
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            val row = listOf(
                dateUtc,
                m.weightKg?.toString() ?: "",
                m.enteredWeight?.toString() ?: "",
                m.enteredUnit.name,
                m.heightCm?.toString() ?: "",
                m.bodyFatPct?.toString() ?: "",
                m.chestCm?.toString() ?: "",
                m.waistCm?.toString() ?: "",
                m.hipsCm?.toString() ?: "",
                m.armsCm?.toString() ?: "",
                m.thighsCm?.toString() ?: "",
                m.notes ?: ""
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
