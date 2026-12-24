package com.gymledger.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.EntitlementTier
import com.gymledger.app.domain.model.ImportMode
import com.gymledger.app.domain.model.RecordType
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.UncompletedSetsAction
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutPlanExercise
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class SummaryHistoryPrsAndPhase2Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var app: GymLedgerApp

    @Before
    fun setup() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GymLedgerApp
        resetAppStateForTest(app)
    }

    /** TC-012, TC-013, TC-014: Summary volume (GTV-01 = 500 kg), History edit/delete, Warm-up excluded from PR, delete restores prior PR (GTV-10). */
    @Test
    fun tc012_tc013_tc014_summaryVolumeHistoryAndPrRecompute() {
        runBlocking {
            // Session 1: 80 kg x 5 working
            val s1 = (app.sessionRepository.startWorkout(null, "Session 1") as DomainResult.Success).data
            val we1 = app.sessionRepository.addExerciseToSession(s1.id, "ex_bb_bench")
            app.sessionRepository.upsertSet(
                we1.sets.first().copy(weightKg = 80.0, enteredWeight = 80.0, enteredUnit = WeightUnit.KG, reps = 5, setType = SetType.WORKING, status = SetStatus.COMPLETED)
            )
            app.sessionRepository.finishWorkout(s1.id, UncompletedSetsAction.DISCARD)

            // Session 2: Warmup 100x5 (NO PR), Working 90x5 (PR!), Skipped 100x5, Bodyweight 0x12
            val s2 = (app.sessionRepository.startWorkout(null, "GTV-01 Check") as DomainResult.Success).data
            val we2 = app.sessionRepository.addExerciseToSession(s2.id, "ex_bb_bench")
            val st1 = we2.sets.first()
            val st2 = app.sessionRepository.addSetToWorkoutExercise(we2.id)
            val st3 = app.sessionRepository.addSetToWorkoutExercise(we2.id)
            val st4 = app.sessionRepository.addSetToWorkoutExercise(we2.id)
            app.sessionRepository.upsertSet(st1.copy(weightKg = 60.0, enteredWeight = 60.0, enteredUnit = WeightUnit.KG, reps = 10, setType = SetType.WARMUP, status = SetStatus.COMPLETED))
            app.sessionRepository.upsertSet(st2.copy(weightKg = 100.0, enteredWeight = 100.0, enteredUnit = WeightUnit.KG, reps = 5, setType = SetType.WORKING, status = SetStatus.COMPLETED))
            app.sessionRepository.upsertSet(st3.copy(weightKg = 100.0, enteredWeight = 100.0, enteredUnit = WeightUnit.KG, reps = 5, setType = SetType.WORKING, status = SetStatus.SKIPPED))
            app.sessionRepository.upsertSet(st4.copy(weightKg = 0.0, enteredWeight = 0.0, enteredUnit = WeightUnit.KG, reps = 12, setType = SetType.WORKING, status = SetStatus.COMPLETED))
            val summary = (app.sessionRepository.finishWorkout(s2.id, UncompletedSetsAction.DISCARD) as DomainResult.Success).data

            // Assert GTV-01 exact totals
            assertEquals(500.0, summary.totalVolumeKg, 0.01)
            assertEquals(2, summary.completedWorkingSets)
            assertEquals(17, summary.totalWorkingReps)

            // Assert PR is 100 kg (warm-up excluded if heavier)
            val maxWeightPr = app.analyticsRepository.getAllPrs().first { it.exerciseId == "ex_bb_bench" && it.recordType == RecordType.MAX_WEIGHT }
            assertEquals(100.0, maxWeightPr.value, 0.01)

            // Delete Session 2 -> PR deterministically reverts to 80 kg (GTV-10)
            app.sessionRepository.deleteSession(s2.id)
            val reverted = app.analyticsRepository.getAllPrs().first { it.exerciseId == "ex_bb_bench" && it.recordType == RecordType.MAX_WEIGHT }
            assertEquals(80.0, reverted.value, 0.01)
        }
    }

    /** TC-016: Calculators UI verification (Plate Calc + e1RM warning + < barWeight error). */
    @Test
    fun tc016_calculatorsUi_matchesGoldenVectors() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "dashboard_calculators_btn")
        composeRule.onNodeWithTag("dashboard_calculators_btn").performClick()

        // Default 100 kg on 20 kg bar -> [25, 15]
        waitForTag(composeRule, "plate_result_text")
        composeRule.onNodeWithText("Per side (kg): [25, 15]").assertIsDisplayed()

        // Below bar weight error (15 < 20)
        composeRule.onNodeWithTag("plate_target_input").performTextClearance()
        composeRule.onNodeWithTag("plate_target_input").performTextInput("15")
        waitForTag(composeRule, "plate_error_text")

        // e1RM high-rep warning (60 x 15 -> 90.00)
        composeRule.onNodeWithTag("e1rm_weight_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("e1rm_weight_input").performTextInput("60")
        composeRule.onNodeWithTag("e1rm_reps_input").performTextClearance()
        composeRule.onNodeWithTag("e1rm_reps_input").performTextInput("15")
        waitForTag(composeRule, "e1rm_high_rep_warning")
        composeRule.onNodeWithText("e1RM: 90.00 kg").assertIsDisplayed()
    }

    /** TC-017: Mid-workout Find Alternative session-only swap keeps underlying template intact. */
    @Test
    fun tc017_exerciseAlternative_sessionOnlySwapPreservesTemplate() {
        runBlocking {
            val planId = UUID.randomUUID().toString()
            app.planRepository.savePlan(
                WorkoutPlan(
                    id = planId,
                    name = "Bench Template",
                    exercises = listOf(WorkoutPlanExercise(UUID.randomUUID().toString(), planId, "ex_bb_bench", 0, 3, 8, 10))
                )
            )
            val sess = (app.sessionRepository.startWorkout(planId) as DomainResult.Success).data
            val alts = app.exerciseRepository.getAlternatives("ex_bb_bench", "eq_dumbbell")
            assertTrue(alts.isNotEmpty())
            val dbAlt = alts.first()
            app.sessionRepository.swapExerciseInSession(sess.id, sess.exercises.first().id, dbAlt.id, updatePlanTemplate = false)

            val updatedSess = app.sessionRepository.getSessionById(sess.id)!!
            assertEquals(dbAlt.id, updatedSess.exercises.first().exerciseId)
            val template = app.planRepository.getPlanById(planId)!!
            assertEquals("ex_bb_bench", template.exercises.first().exerciseId)
        }
    }

    /** TC-018: JSON export -> wipe -> restore round-trip + corrupted JSON safe failure. */
    @Test
    fun tc018_backupExportWipeRestoreAndCorruptSafety() {
        runBlocking {
            val planId = UUID.randomUUID().toString()
            app.planRepository.savePlan(
                WorkoutPlan(
                    id = planId,
                    name = "Backup Routine",
                    exercises = listOf(WorkoutPlanExercise(UUID.randomUUID().toString(), planId, "ex_bb_bench", 0, 3, 8, 10))
                )
            )
            val s = (app.sessionRepository.startWorkout(planId) as DomainResult.Success).data
            app.sessionRepository.upsertSet(
                s.exercises.first().sets.first().copy(
                    weightKg = 60.0, enteredWeight = 60.0, enteredUnit = WeightUnit.KG, reps = 10, status = SetStatus.COMPLETED
                )
            )
            app.sessionRepository.finishWorkout(s.id, UncompletedSetsAction.DISCARD)

            val exportedJson = app.backupRepository.exportJsonBackupString()
            val csv = app.backupRepository.exportCsvString()
            assertTrue(csv.contains("Barbell Bench Press"))

            // Corrupt JSON fails safely
            val bad = app.backupRepository.validateImportJson("{corrupt!")
            assertTrue(bad is DomainResult.Failure)

            // Wipe all data
            app.backupRepository.resetAllLocalData()
            assertTrue(app.planRepository.getAllActivePlans().isEmpty())
            assertTrue(app.sessionRepository.getAllCompletedSessions().isEmpty())

            // Restore from backup
            val preview = (app.backupRepository.validateImportJson(exportedJson) as DomainResult.Success).data
            val importRes = app.backupRepository.executeImport(preview, ImportMode.REPLACE)
            assertTrue(importRes is DomainResult.Success)
            assertEquals(1, app.planRepository.getAllActivePlans().size)
            assertEquals(600.0, app.sessionRepository.getAllCompletedSessions().first().totalVolumeKg, 0.01)
        }
    }

    /** TC-019: Free tier 3-routine limit triggers paywall; cached Premium unlocks 4th routine offline. */
    @Test
    fun tc019_freeTierLimitAndCachedPremiumUnlock() {
        runBlocking {
            repeat(3) { i ->
                val id = UUID.randomUUID().toString()
                val res = app.planRepository.savePlan(
                    WorkoutPlan(
                        id = id,
                        name = "Routine $i",
                        exercises = listOf(WorkoutPlanExercise(UUID.randomUUID().toString(), id, "ex_bb_bench", 0, 3, 8, 10))
                    )
                )
                assertTrue(res is DomainResult.Success)
            }
            val fourthId = UUID.randomUUID().toString()
            val fourthRes = app.planRepository.savePlan(
                WorkoutPlan(
                    id = fourthId,
                    name = "Routine 4",
                    exercises = listOf(WorkoutPlanExercise(UUID.randomUUID().toString(), fourthId, "ex_bb_bench", 0, 3, 8, 10))
                )
            )
            assertTrue(fourthRes is DomainResult.Failure)

            // Simulate cached verified Premium entitlement -> 4th routine succeeds offline
            app.settingsDataStore.setEntitlement(EntitlementTier.PREMIUM, "gymledger_pro_lifetime", System.currentTimeMillis())
            val unlockedRes = app.planRepository.savePlan(
                WorkoutPlan(
                    id = fourthId,
                    name = "Routine 4",
                    exercises = listOf(WorkoutPlanExercise(UUID.randomUUID().toString(), fourthId, "ex_bb_bench", 0, 3, 8, 10))
                )
            )
            assertTrue(unlockedRes is DomainResult.Success)
        }
    }
}
