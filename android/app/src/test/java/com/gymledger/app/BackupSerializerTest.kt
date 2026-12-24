package com.gymledger.app

import com.gymledger.app.domain.engine.BackupPayloadV1
import com.gymledger.app.domain.engine.BackupSerializer
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.domain.model.ExerciseCategory
import com.gymledger.app.domain.model.ExerciseType
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.UserProfile
import com.gymledger.app.domain.model.UserSettings
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutExercise
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutPlanExercise
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializerTest {

    private fun samplePayload(): BackupPayloadV1 {
        val plan = WorkoutPlan(
            id = "p1", name = "Upper Body A",
            exercises = listOf(WorkoutPlanExercise("pe1", "p1", "ex_bb_bench", 0, 3, 8, 10, 60.0, 120))
        )
        val session = WorkoutSession(
            id = "s1", planId = "p1", name = "Upper Body A", status = SessionStatus.COMPLETED,
            startedAt = 1_700_000_000_000L, completedAt = 1_700_000_360_000L, durationSec = 360, totalVolumeKg = 600.0,
            exercises = listOf(
                WorkoutExercise(
                    "we1", "s1", "ex_bb_bench", 0,
                    sets = listOf(
                        WorkoutSet("st1", "we1", 1, SetType.WORKING, SetStatus.COMPLETED, 60.0, 60.0, WeightUnit.KG, 10)
                    )
                )
            )
        )
        return BackupPayloadV1(
            profile = UserProfile(displayName = "Priya", onboardingCompleted = true),
            settings = UserSettings(),
            workoutPlans = listOf(plan),
            workoutSessions = listOf(session)
        )
    }

    @Test
    fun roundTrip_validJson_succeeds() {
        val raw = BackupSerializer.serializeBackup(samplePayload(), "2026-12-24T08:00:00Z")
        val res = BackupSerializer.parseAndValidate(raw)
        assertTrue(res is DomainResult.Success)
        val preview = (res as DomainResult.Success).data
        assertEquals(1, preview.routinesCount)
        assertEquals(1, preview.workoutsCount)
        assertEquals("Upper Body A", preview.backup.payload.workoutPlans.first().name)
    }

    @Test
    fun tamperedChecksum_failsSafely() {
        val raw = BackupSerializer.serializeBackup(samplePayload(), "2026-12-24T08:00:00Z")
        val tampered = raw.replace("Upper Body A", "Hacked Plan!")
        val res = BackupSerializer.parseAndValidate(tampered)
        assertTrue(res is DomainResult.Failure)
    }

    @Test
    fun malformedJson_failsSafely() {
        val res = BackupSerializer.parseAndValidate("{not valid json!!!")
        assertTrue(res is DomainResult.Failure)
    }

    @Test
    fun sanitizeText_stripsControlCharsAndClamps() {
        val clean = BackupSerializer.sanitizeText("Hello\u0000\u0007World" + "A".repeat(120), 50)
        assertEquals(50, clean.length)
        assertTrue(!clean.contains('\u0000'))
    }

    @Test
    fun csvExport_hasBomAndExactHeader() {
        val p = samplePayload()
        val ex = Exercise("ex_bb_bench", "Barbell Bench Press", ExerciseCategory.CHEST, "mg_chest", emptyList(), "eq_barbell", ExerciseType.COMPOUND)
        val csv = BackupSerializer.exportSessionsToCsv(
            sessions = p.workoutSessions,
            exercisesById = mapOf(ex.id to ex),
            musclesById = mapOf("mg_chest" to "Chest"),
            equipmentById = mapOf("eq_barbell" to "Barbell")
        )
        assertTrue(csv.startsWith("\uFEFFsession_date_utc,session_name,duration_min,exercise_name"))
        assertTrue(csv.contains("Barbell Bench Press"))
        assertTrue(csv.contains("600.0"))
    }
}
