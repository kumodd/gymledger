package com.gymledger.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymledger.app.data.db.GymLedgerDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BodyTrackingAndReportsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var app: GymLedgerApp

    @Before
    fun setup() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GymLedgerApp
        resetAppStateForTest(app)
    }

    @Test
    fun migration1to2_preservesProfileAndCreatesBodyMeasurementsTable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "migration_test_1_2.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `user_profile` (" +
                            "`id` TEXT NOT NULL, `display_name` TEXT, `experience_level` TEXT NOT NULL, " +
                            "`primary_goal` TEXT NOT NULL, `weekly_target_days` INTEGER NOT NULL, " +
                            "`onboarding_completed` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`id`))"
                    )
                    db.execSQL(
                        "INSERT INTO `user_profile` VALUES ('local_user', 'Sam', 'INTERMEDIATE', 'STRENGTH', 4, 1, 1700000000000)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val sqliteDb = helper.writableDatabase
        GymLedgerDatabase.MIGRATION_1_2.migrate(sqliteDb)

        // Existing row preserved with nullable new columns
        sqliteDb.query("SELECT display_name, age, height_cm, target_weight_kg FROM user_profile WHERE id='local_user'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Sam", c.getString(0))
            assertTrue(c.isNull(1))
            assertTrue(c.isNull(2))
            assertTrue(c.isNull(3))
        }

        // New body_measurements table accepts rows cleanly
        sqliteDb.execSQL(
            "INSERT INTO `body_measurements` (`id`, `recorded_at`, `weight_kg`, `entered_weight`, `entered_unit`, `height_cm`, `waist_cm`) " +
                "VALUES ('bm1', 1735000000000, 78.5, 78.5, 'KG', 178.0, 84.0)"
        )
        sqliteDb.query("SELECT COUNT(*) FROM body_measurements").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun bodyTrackingAndReports_endToEndFlow() {
        waitForTag(composeRule, "onb_skip_btn")
        composeRule.onNodeWithTag("onb_skip_btn").performClick()
        waitForTag(composeRule, "dashboard_open_reports_btn")

        // Open Reports & Body screen from Dashboard card
        composeRule.onNodeWithTag("dashboard_open_reports_btn").performScrollTo().performClick()
        waitForTag(composeRule, "body_log_tab_btn")

        // Switch to Body Log tab & set Persona Specs
        composeRule.onNodeWithTag("body_log_tab_btn").performClick()
        waitForTag(composeRule, "edit_persona_specs_btn")
        composeRule.onNodeWithTag("edit_persona_specs_btn").performClick()

        waitForTag(composeRule, "input_persona_age")
        composeRule.onNodeWithTag("input_persona_age").performTextReplacement("29")
        composeRule.onNodeWithTag("input_persona_height").performTextReplacement("178")
        composeRule.onNodeWithTag("input_persona_target_weight").performTextReplacement("75")
        composeRule.onNodeWithTag("save_persona_specs_btn").performClick()

        composeRule.waitUntil(5000) {
            runBlocking { app.database.userProfileDao().getProfile()?.age == 29 }
        }

        // Log a Body Check-In
        waitForTag(composeRule, "log_checkin_btn")
        composeRule.onNodeWithTag("log_checkin_btn").performClick()
        waitForTag(composeRule, "input_body_weight")
        composeRule.onNodeWithTag("input_body_weight").performTextInput("78.5")
        composeRule.onNodeWithTag("input_body_waist").performScrollTo().performTextInput("84")
        composeRule.onNodeWithTag("input_body_arms").performScrollTo().performTextInput("37")
        composeRule.onNodeWithTag("save_body_measurement_btn").performClick()

        composeRule.waitUntil(5000) {
            runBlocking { app.bodyTrackingRepository.getAllMeasurements().isNotEmpty() }
        }
        composeRule.onNodeWithText("Logged this week ✓").assertIsDisplayed()
        composeRule.onNodeWithText("24.8 • Normal", substring = true).assertIsDisplayed()

        // Switch to Reports tab and cycle all 5 periods + Prev button
        composeRule.onNodeWithTag("reports_tab_btn").performClick()
        waitForTag(composeRule, "report_recap_card")

        listOf("DAILY", "WEEKLY", "MONTHLY", "QUARTERLY", "YEARLY").forEach { period ->
            composeRule.onNodeWithTag("report_period_row").performScrollToNode(hasTestTag("report_period_$period"))
            composeRule.onNodeWithTag("report_period_$period").performClick()
            composeRule.onNodeWithTag("reports_list").performScrollToNode(hasTestTag("report_range_label"))
            composeRule.onNodeWithTag("report_range_label").assertIsDisplayed()
            composeRule.onNodeWithTag("reports_list").performScrollToNode(hasTestTag("report_body_snapshot_card"))
            composeRule.onNodeWithTag("report_body_snapshot_card").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("report_period_row").performScrollToNode(hasTestTag("report_period_WEEKLY"))
        composeRule.onNodeWithTag("report_period_WEEKLY").performClick()
        composeRule.onNodeWithTag("reports_list").performScrollToNode(hasTestTag("report_prev_btn"))
        composeRule.onNodeWithTag("report_prev_btn").performClick()
        composeRule.onNodeWithText("Weekly Report").assertIsDisplayed()
    }
}
