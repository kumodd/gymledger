package com.gymledger.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymledger.app.domain.model.ScheduleMode
import com.gymledger.app.domain.model.SplitType
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutPlanExercise
import com.gymledger.app.domain.model.WorkoutSchedule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PlannerAndScheduleTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var app: GymLedgerApp

    @Before
    fun setup() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GymLedgerApp
        resetAppStateForTest(app)
    }

    /** TC-005 & TC-006: Create "Push A", validation checks, reorder, duplicate as "Push B". */
    @Test
    fun tc005_tc006_createReorderValidateAndDuplicateRoutine() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "nav_plans")
        composeRule.onNodeWithTag("nav_plans").performClick()

        // Create new routine
        waitForTag(composeRule, "planner_new_routine_btn")
        composeRule.onNodeWithTag("planner_new_routine_btn").performClick()
        waitForTag(composeRule, "editor_save_btn")

        // Validation: empty name blocked
        composeRule.onNodeWithTag("editor_save_btn").performClick()
        waitForTag(composeRule, "editor_validation_error")

        // Enter name, still 0 exercises -> blocked
        composeRule.onNodeWithTag("editor_name_input").performTextInput("Push A")
        composeRule.onNodeWithTag("editor_save_btn").performClick()
        composeRule.waitUntil(5000) {
            try {
                composeRule.onNodeWithText("Add at least one exercise before saving.").assertIsDisplayed()
                true
            } catch (_: AssertionError) { false }
        }

        // Add 2 exercises and reorder
        composeRule.onNodeWithTag("editor_add_exercise_btn").performClick()
        waitForTag(composeRule, "picker_search_input")
        composeRule.onNodeWithTag("picker_search_input").performTextInput("Barbell Bench Press")
        waitForTag(composeRule, "picker_item_Barbell Bench Press")
        composeRule.onNodeWithTag("picker_item_Barbell Bench Press").performClick()

        composeRule.onNodeWithTag("editor_add_exercise_btn").performClick()
        waitForTag(composeRule, "picker_search_input")
        composeRule.onNodeWithTag("picker_search_input").performTextInput("Dumbbell Lateral Raise")
        waitForTag(composeRule, "picker_item_Dumbbell Lateral Raise")
        composeRule.onNodeWithTag("picker_item_Dumbbell Lateral Raise").performClick()

        // Move index 1 (Lateral Raise) to index 0
        waitForTag(composeRule, "editor_move_up_1")
        composeRule.onNodeWithTag("editor_move_up_1").performClick()

        // Schedule Mon & Thu
        composeRule.onNodeWithTag("editor_day_1").performClick()
        composeRule.onNodeWithTag("editor_day_4").performClick()

        composeRule.onNodeWithTag("editor_save_btn").performClick()
        waitForTag(composeRule, "plan_card_Push A")

        // Confirm persistence & order
        runBlocking {
            val saved = app.planRepository.getAllActivePlans().first { it.name == "Push A" }
            assertEquals("ex_db_lateral_raise", saved.exercises[0].exerciseId)
            assertEquals("ex_bb_bench", saved.exercises[1].exerciseId)
        }

        // Duplicate routine (TC-006)
        composeRule.onNodeWithTag("plan_dup_Push A").performClick()
        waitForTag(composeRule, "plan_card_Push A (Copy)")
        composeRule.onNodeWithTag("plan_card_Push A (Copy)").assertIsDisplayed()
    }

    /** TC-007: Missed yesterday session banner -> Shift Week +1d. */
    @Test
    fun tc007_missedYesterdayBanner_andShiftWeek() {
        val yesterdayDow = LocalDate.now().minusDays(1).dayOfWeek.value
        runBlocking {
            val planId = UUID.randomUUID().toString()
            app.planRepository.savePlan(
                WorkoutPlan(
                    id = planId,
                    name = "Yesterday Push",
                    splitType = SplitType.PPL,
                    exercises = listOf(WorkoutPlanExercise(UUID.randomUUID().toString(), planId, "ex_bb_bench", 0, 3, 8, 10, 60.0, 120))
                ),
                assignedWeekdays = listOf(yesterdayDow)
            )
            app.database.planDao().upsertSchedules(
                listOf(
                    com.gymledger.app.data.db.WorkoutScheduleEntity(
                        UUID.randomUUID().toString(), planId, ScheduleMode.WEEKDAY.name, yesterdayDow, null, true
                    )
                )
            )
        }

        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "missed_session_card")
        composeRule.onNodeWithText("Missed Yesterday Push yesterday").assertIsDisplayed()

        composeRule.onNodeWithTag("missed_shift_week_btn").performClick()
        waitForTag(composeRule, "dashboard_start_today_btn")
        composeRule.onNodeWithText("Start Yesterday Push").assertIsDisplayed()
    }
}
