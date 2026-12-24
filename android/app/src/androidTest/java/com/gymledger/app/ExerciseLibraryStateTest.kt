package com.gymledger.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymledger.app.domain.model.ExerciseCategory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseLibraryStateTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var app: GymLedgerApp

    @Before
    fun setup() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GymLedgerApp
        resetAppStateForTest(app)
    }

    @Test
    fun exerciseLibrary_persistsFiltersAcrossDetailAndTabSwitches() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "nav_exercises")
        composeRule.onNodeWithTag("nav_exercises").performClick()

        // Apply multi-filter + search
        waitForTag(composeRule, "lib_search_input")
        composeRule.onNodeWithTag("lib_search_input").performTextInput("Bench")
        composeRule.onNodeWithTag("lib_cat_CHEST").performClick()
        composeRule.onNodeWithTag("lib_eq_Dumbbell").performClick()
        waitForTag(composeRule, "lib_item_Dumbbell Bench Press")

        // Open detail & close -> search & filters remain active
        composeRule.onNodeWithTag("lib_item_Dumbbell Bench Press").performClick()
        waitForTag(composeRule, "exercise_detail_close_btn")
        composeRule.onNodeWithTag("exercise_detail_close_btn").performClick()
        waitForTag(composeRule, "lib_item_Dumbbell Bench Press")
        composeRule.onNodeWithTag("lib_item_Dumbbell Bench Press").assertIsDisplayed()

        // Switch to Plans tab and back -> filters & search STILL preserved
        composeRule.onNodeWithTag("nav_plans").performClick()
        waitForTag(composeRule, "nav_exercises")
        composeRule.onNodeWithTag("nav_exercises").performClick()
        waitForTag(composeRule, "lib_item_Dumbbell Bench Press")
        composeRule.onNodeWithTag("lib_item_Dumbbell Bench Press").assertIsDisplayed()

        // Confirm persisted in DataStore after debounce
        composeRule.waitUntil(5000) {
            runBlocking {
                val st = app.settingsDataStore.getExerciseLibraryState()
                st.query == "Bench" && st.selectedCategory == ExerciseCategory.CHEST && st.selectedEquipmentId == "eq_dumbbell"
            }
        }

        // Clear filters via summary strip button
        waitForTag(composeRule, "lib_clear_filters_btn")
        composeRule.onNodeWithTag("lib_clear_filters_btn").performClick()

        // Collapse Chest accordion & collapse Filter Tray
        composeRule.onNodeWithTag("lib_list").performScrollToNode(hasTestTag("lib_section_CHEST"))
        composeRule.onNodeWithTag("lib_section_CHEST").performClick()
        composeRule.onNodeWithTag("lib_filters_toggle_btn").performClick()

        // Switch tabs and return -> collapsed accordion & filter tray state persist
        composeRule.onNodeWithTag("nav_home").performClick()
        waitForTag(composeRule, "nav_exercises")
        composeRule.onNodeWithTag("nav_exercises").performClick()

        composeRule.waitUntil(5000) {
            runBlocking {
                val st = app.settingsDataStore.getExerciseLibraryState()
                !st.filtersExpanded && ExerciseCategory.CHEST in st.collapsedCategories
            }
        }
        val persisted = runBlocking { app.settingsDataStore.getExerciseLibraryState() }
        assertFalse(persisted.filtersExpanded)
        assertTrue(ExerciseCategory.CHEST in persisted.collapsedCategories)
        assertEquals("", persisted.query)

        // Expand filter tray & verify HD Video filter hides Plank (placeholder-only) while keeping Side Plank (HD video)
        composeRule.onNodeWithTag("lib_filters_toggle_btn").performClick()
        waitForTag(composeRule, "lib_type_row")
        composeRule.onNodeWithTag("lib_type_row").performScrollToNode(hasTestTag("lib_filter_video"))
        composeRule.onNodeWithTag("lib_filter_video").performClick()
        composeRule.onNodeWithTag("lib_search_input").performTextInput("Plank")
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithTag("lib_item_Plank").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("lib_item_Side Plank").assertIsDisplayed()

        // Search placeholder-only exercise under HD Video filter -> empty state card appears
        composeRule.onNodeWithTag("lib_clear_search_btn").performClick()
        composeRule.onNodeWithTag("lib_search_input").performTextInput("Mountain Climber")
        composeRule.onNodeWithTag("lib_filters_toggle_btn").performClick()
        waitForTag(composeRule, "lib_list")
        composeRule.onNodeWithTag("lib_list").performScrollToNode(hasText("No exercises match your filters"))
        composeRule.onNodeWithText("No exercises match your filters").assertIsDisplayed()
    }
}
