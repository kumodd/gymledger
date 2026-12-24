package com.gymledger.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymledger.app.domain.model.ThemePalette
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutPlanExercise
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RedesignAndThemesTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var app: GymLedgerApp

    @Before
    fun setup() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GymLedgerApp
        resetAppStateForTest(app)
    }

    @Test
    fun themeStudio_switchesAndPersistsDarkAndLightPalettes() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "nav_settings")
        composeRule.onNodeWithTag("nav_settings").performClick()

        waitForTag(composeRule, "theme_palette_CRIMSON_IRON")
        composeRule.onNodeWithTag("theme_palette_CRIMSON_IRON").performScrollTo().performClick()
        composeRule.waitUntil(5000) {
            runBlocking { app.settingsDataStore.getSettings().themePalette == ThemePalette.CRIMSON_IRON }
        }
        assertEquals(ThemePalette.CRIMSON_IRON, runBlocking { app.settingsDataStore.getSettings().themePalette })

        // Scroll horizontal palette row to light theme & select WARM_SAND
        composeRule.onNodeWithTag("theme_palette_row").performScrollToNode(hasTestTag("theme_palette_WARM_SAND"))
        composeRule.onNodeWithTag("theme_palette_WARM_SAND").performClick()
        composeRule.waitUntil(5000) {
            runBlocking { app.settingsDataStore.getSettings().themePalette == ThemePalette.WARM_SAND }
        }
        assertEquals(ThemePalette.WARM_SAND, runBlocking { app.settingsDataStore.getSettings().themePalette })

        // Switch back to OBSIDIAN_ELECTRIC
        composeRule.onNodeWithTag("theme_palette_row").performScrollToNode(hasTestTag("theme_palette_OBSIDIAN_ELECTRIC"))
        composeRule.onNodeWithTag("theme_palette_OBSIDIAN_ELECTRIC").performClick()
        composeRule.waitUntil(5000) {
            runBlocking { app.settingsDataStore.getSettings().themePalette == ThemePalette.OBSIDIAN_ELECTRIC }
        }
    }

    @Test
    fun organizedLibrary_andFullScreenBeginnerDemoControls() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "nav_exercises")
        composeRule.onNodeWithTag("nav_exercises").performClick()

        // Organized mode shows Browse by Muscle Group & Beginner Essentials
        waitForTag(composeRule, "lib_card_cat_CHEST")
        composeRule.onNodeWithText("Browse by Muscle Group").assertIsDisplayed()
        composeRule.onNodeWithTag("lib_card_cat_CHEST").performClick()

        // Search and open Barbell Bench Press into full-screen ExerciseDetailScreen
        composeRule.onNodeWithTag("lib_search_input").performTextInput("Barbell Bench Press")
        waitForTag(composeRule, "lib_item_Barbell Bench Press")
        composeRule.onNodeWithTag("lib_item_Barbell Bench Press").performClick()

        // Verify offline animated Video/GIF demo player + controls
        waitForTag(composeRule, "exercise_demo_player")
        composeRule.onNodeWithTag("exercise_demo_player").assertIsDisplayed()
        composeRule.onNodeWithTag("demo_speed_toggle").performClick()
        composeRule.onNodeWithText("0.5×").assertIsDisplayed()
        composeRule.onNodeWithTag("demo_play_pause_btn").performClick()
        composeRule.onNodeWithText("PAUSED").assertIsDisplayed()

        // Jump to alternative exercise
        composeRule.onNodeWithTag("exercise_detail_list").performScrollToNode(hasText("Alternative Exercises"))
        composeRule.onNodeWithTag("detail_alt_Dumbbell Bench Press").performClick()
        waitForTag(composeRule, "exercise_demo_player")
        composeRule.onNodeWithText("Dumbbell Bench Press").assertIsDisplayed()
    }

    @Test
    fun activeWorkout_opensFormDemoMidSession() {
        runBlocking {
            val planId = UUID.randomUUID().toString()
            app.planRepository.savePlan(
                WorkoutPlan(
                    id = planId,
                    name = "Demo Check",
                    exercises = listOf(
                        WorkoutPlanExercise(UUID.randomUUID().toString(), planId, "ex_bb_squat", 0, 3, 5, 8)
                    )
                )
            )
        }
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "nav_plans")
        composeRule.onNodeWithTag("nav_plans").performClick()
        waitForTag(composeRule, "plan_start_Demo Check")
        composeRule.onNodeWithTag("plan_start_Demo Check").performClick()

        waitForTag(composeRule, "ex_demo_0")
        composeRule.onNodeWithTag("ex_demo_0").performClick()
        waitForTag(composeRule, "exercise_demo_player")
        composeRule.onNodeWithTag("exercise_demo_player").assertIsDisplayed()
        waitForTag(composeRule, "exercise_detail_close_btn")
        composeRule.onNodeWithTag("exercise_detail_close_btn").performClick()
        waitForTag(composeRule, "active_ex_card_Barbell Squat")
    }

    @Test
    fun videoMapping_playsCachedRealVideoAndShowsPlaceholderForMissing() {
        // Pre-seed cache with a test asset or real cached clip check if available
        val cached = com.gymledger.app.data.media.ExerciseVideoCache.getCachedFile(app, "barbell-bench-press.mp4")

        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "nav_exercises")
        composeRule.onNodeWithTag("nav_exercises").performClick()

        // 1. Mapped exercise: Barbell Bench Press -> shows HD VIDEO (if cached) or graceful OFFLINE DEMO fallback
        waitForTag(composeRule, "lib_search_input")
        composeRule.onNodeWithTag("lib_search_input").performTextInput("Barbell Bench Press")
        waitForTag(composeRule, "lib_item_Barbell Bench Press")
        composeRule.onNodeWithTag("lib_item_Barbell Bench Press").performClick()
        waitForTag(composeRule, "demo_source_badge")
        if (cached != null) {
            composeRule.waitUntil(5_000) {
                try {
                    composeRule.onNodeWithText("HD VIDEO • CACHED OFFLINE").assertIsDisplayed()
                    true
                } catch (_: AssertionError) { false }
            }
        } else {
            composeRule.waitUntil(10_000) {
                try {
                    composeRule.onNodeWithText("HD VIDEO • CACHED OFFLINE").assertIsDisplayed()
                    true
                } catch (_: AssertionError) {
                    try {
                        composeRule.onNodeWithText("OFFLINE DEMO • VIDEO READY ONLINE").assertIsDisplayed()
                        true
                    } catch (_: AssertionError) { false }
                }
            }
        }
        composeRule.onNodeWithTag("exercise_detail_close_btn").performClick()

        // 2. Missing exercise: Plank -> clearly labeled PLACEHOLDER DEMO
        waitForTag(composeRule, "lib_search_input")
        composeRule.onNodeWithTag("lib_search_input").performTextReplacement("Plank")
        waitForTag(composeRule, "lib_item_Plank")
        composeRule.onNodeWithTag("lib_item_Plank").performClick()
        waitForTag(composeRule, "demo_source_badge")
        composeRule.onNodeWithText("PLACEHOLDER DEMO • NO VIDEO").assertIsDisplayed()
    }
}
