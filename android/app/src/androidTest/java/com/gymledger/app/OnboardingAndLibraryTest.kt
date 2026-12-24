package com.gymledger.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymledger.app.domain.model.ExerciseCategory
import com.gymledger.app.domain.model.ExerciseType
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutSet
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingAndLibraryTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var app: GymLedgerApp

    @Before
    fun setup() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GymLedgerApp
        resetAppStateForTest(app)
    }

    /** TC-001: 4-step onboarding with Upper/Lower starter split, zero login prompts. */
    @Test
    fun tc001_fullOnboarding_withStarterSplit() {
        waitForTag(composeRule, "onb_name_input")
        composeRule.onNodeWithTag("onb_name_input").performTextInput("Priya")
        composeRule.onNodeWithTag("onb_level_INTERMEDIATE").performScrollTo().performClick()
        composeRule.onNodeWithTag("onb_continue_btn").performClick()

        waitForTag(composeRule, "onb_goal_STRENGTH")
        composeRule.onNodeWithTag("onb_goal_STRENGTH").performClick()
        composeRule.onNodeWithTag("onb_unit_KG").performClick()
        composeRule.onNodeWithTag("onb_continue_btn").performClick()

        waitForTag(composeRule, "onb_target_4")
        composeRule.onNodeWithTag("onb_target_4").performClick()
        composeRule.onNodeWithTag("onb_continue_btn").performClick()

        waitForTag(composeRule, "onb_split_split_upper_lower")
        composeRule.onNodeWithTag("onb_split_split_upper_lower").performScrollTo().performClick()
        composeRule.onNodeWithTag("onb_finish_btn").performClick()

        waitForTag(composeRule, "nav_plans")
        composeRule.onNodeWithText("Hi, Priya").assertIsDisplayed()

        // Confirm starter routines appear in Planner
        composeRule.onNodeWithTag("nav_plans").performClick()
        waitForTag(composeRule, "plan_card_Upper Body A")
        composeRule.onNodeWithTag("plan_card_Upper Body A").assertIsDisplayed()
    }

    /** TC-002: Skip onboarding -> defaults applied & empty state CTAs shown. */
    @Test
    fun tc002_skipOnboarding_showsEmptyStateCtas() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()

        waitForTag(composeRule, "dashboard_empty_state")
        composeRule.onNodeWithTag("empty_create_routine_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_quick_start_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_browse_library_btn").assertIsDisplayed()

        runBlocking {
            val profile = app.database.userProfileDao().getProfile()
            assertEquals("BEGINNER", profile?.experienceLevel)
            assertEquals("GENERAL", profile?.primaryGoal)
            assertEquals(3, profile?.weeklyTargetDays)
            assertEquals(WeightUnit.KG, app.settingsDataStore.getSettings().weightUnit)
        }
    }

    /** TC-003: Exercise library search "bench" + simultaneous multi-filter. */
    @Test
    fun tc003_exerciseLibrary_searchAndMultiFilter() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "nav_exercises")
        composeRule.onNodeWithTag("nav_exercises").performClick()

        waitForTag(composeRule, "lib_search_input")
        val startMs = System.currentTimeMillis()
        composeRule.onNodeWithTag("lib_search_input").performTextInput("bench")
        composeRule.onNodeWithTag("lib_cat_CHEST").performClick()
        composeRule.onNodeWithTag("lib_eq_Dumbbell").performClick()
        composeRule.onNodeWithTag("lib_type_COMPOUND").performClick()
        waitForTag(composeRule, "lib_item_Dumbbell Bench Press")
        val elapsedMs = System.currentTimeMillis() - startMs

        composeRule.onNodeWithTag("lib_item_Dumbbell Bench Press").assertIsDisplayed()
        // Open detail screen & verify instructions
        composeRule.onNodeWithTag("lib_item_Dumbbell Bench Press").performClick()
        waitForTag(composeRule, "exercise_detail_list")
        composeRule.onNodeWithTag("exercise_detail_list").performScrollToNode(hasText("Execution Steps"))
        composeRule.onNodeWithText("Execution Steps").assertIsDisplayed()
        composeRule.onNodeWithTag("exercise_detail_list").performScrollToNode(hasText("Common Mistakes"))
        composeRule.onNodeWithText("Common Mistakes").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        // Verify domain search matches exact multi-filter
        runBlocking {
            val filtered = app.exerciseRepository.search("bench", ExerciseCategory.CHEST, "eq_dumbbell", ExerciseType.COMPOUND)
            assertTrue(filtered.isNotEmpty())
            assertTrue(filtered.all { it.category == ExerciseCategory.CHEST && it.equipmentId == "eq_dumbbell" && it.exerciseType == ExerciseType.COMPOUND })
            assertTrue("Expected fast offline search, took ${elapsedMs}ms", elapsedMs < 5000L)
        }
    }

    /** TC-004: Create custom exercise "Landmine Press", log it, archive it -> history preserved. */
    @Test
    fun tc004_customExercise_createLogArchivePreservesHistory() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "nav_exercises")
        composeRule.onNodeWithTag("nav_exercises").performClick()

        waitForTag(composeRule, "lib_create_custom_btn")
        composeRule.onNodeWithTag("lib_create_custom_btn").performClick()
        waitForTag(composeRule, "custom_ex_name_input")
        composeRule.onNodeWithTag("custom_ex_name_input").performTextInput("Landmine Press")
        composeRule.onNodeWithTag("custom_ex_save_btn").performClick()

        waitForTag(composeRule, "lib_search_input")
        composeRule.onNodeWithTag("lib_search_input").performTextInput("Landmine Press")
        waitForTag(composeRule, "lib_item_Landmine Press")
        composeRule.onNodeWithTag("lib_item_Landmine Press").assertIsDisplayed()

        // Log 1 workout with custom exercise, then archive it
        runBlocking {
            val customEx = app.exerciseRepository.search("Landmine Press").first()
            val startRes = app.sessionRepository.startWorkout(null, "Custom Test")
            val sess = (startRes as com.gymledger.app.domain.model.DomainResult.Success).data
            val we = app.sessionRepository.addExerciseToSession(sess.id, customEx.id)
            val s = we.sets.first().copy(
                weightKg = 40.0, enteredWeight = 40.0, enteredUnit = WeightUnit.KG,
                reps = 10, setType = SetType.WORKING, status = SetStatus.COMPLETED
            )
            app.sessionRepository.upsertSet(s)
            app.sessionRepository.finishWorkout(sess.id, com.gymledger.app.domain.model.UncompletedSetsAction.DISCARD)

            app.exerciseRepository.setArchived(customEx.id, true)
            val activeSearch = app.exerciseRepository.search("Landmine Press", includeArchived = false)
            assertTrue("Archived exercise should be hidden from active picker", activeSearch.isEmpty())

            val history = app.sessionRepository.getAllCompletedSessions()
            assertEquals(SessionStatus.COMPLETED, history.first().status)
            assertEquals(customEx.id, history.first().exercises.first().exerciseId)
        }
    }
}
