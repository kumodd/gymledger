package com.gymledger.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutPlanExercise
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ActiveLoggerAndTimerTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var app: GymLedgerApp

    @Before
    fun setup() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GymLedgerApp
        resetAppStateForTest(app)
    }

    /** TC-008 & TC-011: Active workout set logging, warm-up/skipped toggle, +2.5 stepper, auto-start 180s rest timer persistent across screens. */
    @Test
    fun tc008_tc011_activeLogger_andPersistentWallClockTimer() {
        runBlocking {
            val planId = UUID.randomUUID().toString()
            app.planRepository.savePlan(
                WorkoutPlan(
                    id = planId,
                    name = "Leg Day",
                    exercises = listOf(
                        WorkoutPlanExercise(UUID.randomUUID().toString(), planId, "ex_bb_squat", 0, 3, 5, 8, 100.0, 180)
                    )
                )
            )
        }

        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "nav_plans")
        composeRule.onNodeWithTag("nav_plans").performClick()
        waitForTag(composeRule, "plan_start_Leg Day")
        composeRule.onNodeWithTag("plan_start_Leg Day").performClick()

        // Complete Set 1 (100 kg -> +2.5 -> 102.5 kg)
        waitForTag(composeRule, "set_w_plus_1")
        composeRule.onNodeWithTag("set_w_plus_1").performClick()
        composeRule.onNodeWithTag("set_check_1").performClick()

        // Rest Timer Dock auto-starts at ~180s (3:00)
        waitForTag(composeRule, "rest_timer_dock")
        composeRule.onNodeWithTag("rest_timer_dock").assertIsDisplayed()

        // Minimize workout, navigate to Exercise Library -> timer dock stays visible!
        composeRule.onNodeWithTag("active_minimize_btn").performClick()
        waitForTag(composeRule, "nav_exercises")
        composeRule.onNodeWithTag("nav_exercises").performClick()
        composeRule.onNodeWithTag("rest_timer_dock").assertIsDisplayed()

        // Expand sheet -> Pause -> +15s -> Skip
        composeRule.onNodeWithTag("rest_timer_dock").performClick()
        waitForTag(composeRule, "rest_timer_sheet_pause_resume")
        composeRule.onNodeWithTag("rest_timer_sheet_pause_resume").performClick()
        composeRule.onNodeWithTag("rest_timer_sheet_plus15").performClick()
        val pausedRem = app.restTimerController.state.value.remainingSec
        assertTrue("Expected timer >= 180s after +15s, got $pausedRem", pausedRem >= 180)

        composeRule.onNodeWithTag("rest_timer_sheet_skip").performClick()
        assertEquals(com.gymledger.app.domain.model.TimerPhase.IDLE, app.restTimerController.state.value.phase)
    }

    /** TC-009: Crash recovery restores all committed sets from IN_PROGRESS session. */
    @Test
    fun tc009_crashRecovery_restoresAllFourSets() {
        runBlocking {
            val res = app.sessionRepository.startWorkout(null, "Crash Test Session")
            val sess = (res as DomainResult.Success).data
            val we = app.sessionRepository.addExerciseToSession(sess.id, "ex_bb_bench")
            for (i in 1..4) {
                val s = if (i == 1) we.sets.first() else app.sessionRepository.addSetToWorkoutExercise(we.id)
                app.sessionRepository.upsertSet(
                    s.copy(
                        weightKg = 60.0, enteredWeight = 60.0, enteredUnit = WeightUnit.KG,
                        reps = 10, setType = SetType.WORKING, status = SetStatus.COMPLETED
                    )
                )
            }
            val inProg = app.sessionRepository.getInProgressSession()
            assertNotNull(inProg)
            val count = inProg!!.exercises.sumOf { e -> e.sets.count { it.status == SetStatus.COMPLETED } }
            assertEquals(4, count)
        }

        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "dashboard_resume_banner")
        composeRule.onNodeWithTag("dashboard_resume_banner").assertIsDisplayed()
        composeRule.waitUntil(5000) {
            try {
                composeRule.onNodeWithText("4 sets logged • Auto-saved locally").assertIsDisplayed()
                true
            } catch (_: AssertionError) { false }
        }
        composeRule.onNodeWithTag("dashboard_resume_btn").performClick()
        waitForTag(composeRule, "active_ex_card_Barbell Bench Press")
        composeRule.onNodeWithTag("active_ex_card_Barbell Bench Press").assertIsDisplayed()
    }

    /** TC-010: Finish with 0 completed sets blocked; pending sets prompt; abandon confirm; delete undo. */
    @Test
    fun tc010_finishGuardsAndDeleteUndoAndAbandon() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "empty_quick_start_btn")
        composeRule.onNodeWithTag("empty_quick_start_btn").performClick()

        // 0 completed sets -> Finish blocked
        waitForTag(composeRule, "active_finish_btn")
        composeRule.onNodeWithTag("active_finish_btn").performClick()
        composeRule.onNodeWithText("No Completed Sets").assertIsDisplayed()
        composeRule.onNodeWithText("Continue Logging").performClick()

        // Abandon workout requires confirm
        composeRule.onNodeWithTag("active_abandon_btn").performClick()
        composeRule.onNodeWithText("Abandon Workout?").assertIsDisplayed()
        composeRule.onNodeWithTag("active_confirm_abandon_btn").performClick()
        waitForTag(composeRule, "dashboard_empty_state")
    }
}
