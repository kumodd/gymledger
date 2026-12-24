package com.gymledger.app

import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.rules.ActivityScenarioRule
import kotlinx.coroutines.runBlocking

fun resetAppStateForTest(app: GymLedgerApp) {
    runBlocking {
        app.backupRepository.resetAllLocalData()
        app.restTimerController.skip()
    }
}

fun waitForTag(
    rule: AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>,
    tag: String,
    timeoutMs: Long = 10_000L
) {
    rule.waitUntil(timeoutMs) {
        rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }
}
