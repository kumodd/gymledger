package com.gymledger.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.engine.OverloadEngine
import com.gymledger.app.domain.engine.PriorExerciseSessionData
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.ExerciseType
import com.gymledger.app.domain.model.ImportMode
import com.gymledger.app.domain.model.RecordType
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.SplitType
import com.gymledger.app.domain.model.UncompletedSetsAction
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutPlanExercise
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * Full 6-Act Gym-Floor End-to-End Walkthrough (user_walthrough_qa.md §6).
 */
@RunWith(AndroidJUnit4::class)
class GymFloorWalkthroughE2ETest {

    private lateinit var app: GymLedgerApp

    @Before
    fun setup() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GymLedgerApp
        resetAppStateForTest(app)
    }

    @Test
    fun fullSixActGymFloorWalkthrough() = runBlocking {
        // Act 2: Build "Upper Body A"
        val planId = UUID.randomUUID().toString()
        val plan = WorkoutPlan(
            id = planId,
            name = "Upper Body A",
            splitType = SplitType.UPPER_LOWER,
            exercises = listOf(
                WorkoutPlanExercise(UUID.randomUUID().toString(), planId, "ex_bb_bench", 0, 3, 8, 10, 60.0, 120),
                WorkoutPlanExercise(UUID.randomUUID().toString(), planId, "ex_seated_cable_row", 1, 3, 10, 12, 45.0, 90),
                WorkoutPlanExercise(UUID.randomUUID().toString(), planId, "ex_db_lateral_raise", 2, 3, 12, 15, 7.5, 60)
            )
        )
        assertTrue(app.planRepository.savePlan(plan) is DomainResult.Success)

        // Act 3: Start session, log warm-up + working sets, swap Seated Cable Row -> One-Arm DB Row (session-only)
        val sess = (app.sessionRepository.startWorkout(planId) as DomainResult.Success).data
        val benchWe = sess.exercises[0]
        val rowWe = sess.exercises[1]
        val latWe = sess.exercises[2]

        // Bench: 1 warm-up (40x10) + 3 working (60x10 = 1800 kg)
        val bWarm = app.sessionRepository.addSetToWorkoutExercise(benchWe.id)
        app.sessionRepository.upsertSet(bWarm.copy(setType = SetType.WARMUP, status = SetStatus.COMPLETED, weightKg = 40.0, enteredWeight = 40.0, enteredUnit = WeightUnit.KG, reps = 10))
        benchWe.sets.forEach { st ->
            app.sessionRepository.upsertSet(st.copy(setType = SetType.WORKING, status = SetStatus.COMPLETED, weightKg = 60.0, enteredWeight = 60.0, enteredUnit = WeightUnit.KG, reps = 10))
        }

        // Swap Seated Cable Row -> One-Arm Dumbbell Row (session only) & log 3x12 @ 20 kg = 720 kg
        app.sessionRepository.swapExerciseInSession(sess.id, rowWe.id, "ex_one_arm_db_row", updatePlanTemplate = false)
        rowWe.sets.forEach { st ->
            app.sessionRepository.upsertSet(st.copy(setType = SetType.WORKING, status = SetStatus.COMPLETED, weightKg = 20.0, enteredWeight = 20.0, enteredUnit = WeightUnit.KG, reps = 12))
        }

        // Lateral Raise: 1 skipped, 2 working @ 7.5 x 15 = 225 kg
        latWe.sets.forEachIndexed { idx, st ->
            app.sessionRepository.upsertSet(
                st.copy(
                    setType = SetType.WORKING,
                    status = if (idx == 0) SetStatus.SKIPPED else SetStatus.COMPLETED,
                    weightKg = 7.5, enteredWeight = 7.5, enteredUnit = WeightUnit.KG, reps = 15
                )
            )
        }
        app.sessionRepository.updateSessionNotes(sess.id, "Bench felt strong")

        // Act 4: Verify exact summary total = 1800 + 720 + 225 = 2,745 kg
        val summary = (app.sessionRepository.finishWorkout(sess.id, UncompletedSetsAction.DISCARD) as DomainResult.Success).data
        assertEquals(2745.0, summary.totalVolumeKg, 0.01)

        // Typo edit: 60 kg -> 600 kg -> back to 60 kg -> false PR disappears
        val benchSetToEdit = summary.session.exercises[0].sets.first { it.setType == SetType.WORKING }
        app.sessionRepository.editHistoricalSet(sess.id, benchSetToEdit.copy(weightKg = 600.0, enteredWeight = 600.0))
        val inflatedPr = app.analyticsRepository.getAllPrs().first { it.exerciseId == "ex_bb_bench" && it.recordType == RecordType.MAX_WEIGHT }
        assertEquals(600.0, inflatedPr.value, 0.01)

        app.sessionRepository.editHistoricalSet(sess.id, benchSetToEdit.copy(weightKg = 60.0, enteredWeight = 60.0))
        val restoredPr = app.analyticsRepository.getAllPrs().first { it.exerciseId == "ex_bb_bench" && it.recordType == RecordType.MAX_WEIGHT }
        assertEquals(60.0, restoredPr.value, 0.01)
        assertEquals(2745.0, app.sessionRepository.getSessionById(sess.id)!!.totalVolumeKg, 0.01)

        // Act 5: Progressive overload suggests 62.5 kg & Plate Calc shows [20, 1.25]
        val priors = app.sessionRepository.getPriorSessionsForExercise("ex_bb_bench")
        val sug = OverloadEngine.evaluate(true, ExerciseType.COMPOUND, 8, 10, WeightUnit.KG, priors)
        assertEquals(62.5, sug!!.suggestedWeightKg!!, 0.01)

        val plateRes = (GymCalculators.calculateBarbellPlates(62.5, 20.0, listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)) as DomainResult.Success).data
        assertEquals(listOf(20.0, 1.25), plateRes.platesPerSide)

        // Act 6: Export JSON -> Wipe -> Restore -> confirm 2,745 kg restored identically
        val backupJson = app.backupRepository.exportJsonBackupString()
        app.backupRepository.resetAllLocalData()
        assertTrue(app.sessionRepository.getAllCompletedSessions().isEmpty())

        val preview = (app.backupRepository.validateImportJson(backupJson) as DomainResult.Success).data
        assertTrue(app.backupRepository.executeImport(preview, ImportMode.REPLACE) is DomainResult.Success)
        val restoredSess = app.sessionRepository.getAllCompletedSessions().first()
        assertEquals("Upper Body A", restoredSess.name)
        assertEquals(2745.0, restoredSess.totalVolumeKg, 0.01)
        assertEquals("Bench felt strong", restoredSess.notes)
    }
}
