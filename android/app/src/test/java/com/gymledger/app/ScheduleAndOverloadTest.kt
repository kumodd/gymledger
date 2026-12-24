package com.gymledger.app

import com.gymledger.app.domain.engine.OverloadEngine
import com.gymledger.app.domain.engine.PriorExerciseSessionData
import com.gymledger.app.domain.engine.ScheduleEngine
import com.gymledger.app.domain.model.ExerciseType
import com.gymledger.app.domain.model.OverloadSuggestionType
import com.gymledger.app.domain.model.ScheduleMode
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutSchedule
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ScheduleAndOverloadTest {

    @Test
    fun missedYesterday_detectedAndShiftWeekWorks() {
        val wednesday = LocalDate.of(2026, 12, 23) // Wednesday = dayOfWeek 3
        val tuesday = wednesday.minusDays(1) // Tuesday = 2
        val plan = WorkoutPlan("p1", "Push A")
        val sched = listOf(WorkoutSchedule("sc1", "p1", ScheduleMode.WEEKDAY, dayOfWeek = tuesday.dayOfWeek.value))

        val snap = ScheduleEngine.computeWeeklySnapshot(
            today = wednesday,
            plans = listOf(plan),
            schedules = sched,
            completedSessions = emptyList(),
            weeklyTargetDays = 3,
            dismissedMissedEpochDay = null,
            shiftDays = 0,
            shiftExpiresEpochDay = null,
            zoneId = ZoneOffset.UTC
        )
        assertNotNull(snap.missedYesterday)
        assertEquals("Push A", snap.missedYesterday!!.planName)
        assertNull(snap.todayPlanId)

        // Shifting forward by 1 day puts Push A on Wednesday
        val shiftedSnap = ScheduleEngine.computeWeeklySnapshot(
            today = wednesday,
            plans = listOf(plan),
            schedules = sched,
            completedSessions = emptyList(),
            weeklyTargetDays = 3,
            dismissedMissedEpochDay = null,
            shiftDays = 1,
            shiftExpiresEpochDay = wednesday.plusDays(4).toEpochDay(),
            zoneId = ZoneOffset.UTC
        )
        assertEquals("p1", shiftedSnap.todayPlanId)
    }

    @Test
    fun rotationMode_advancesAfterCompletedSession() {
        val p1 = WorkoutPlan("p1", "Push")
        val p2 = WorkoutPlan("p2", "Pull")
        val scheds = listOf(
            WorkoutSchedule("sc1", "p1", ScheduleMode.ROTATION, rotationOrder = 1),
            WorkoutSchedule("sc2", "p2", ScheduleMode.ROTATION, rotationOrder = 2)
        )
        val completed = listOf(
            WorkoutSession("s1", "p1", "Push", SessionStatus.COMPLETED, startedAt = 1000L, completedAt = 2000L)
        )
        val snap = ScheduleEngine.computeWeeklySnapshot(
            today = LocalDate.of(2026, 12, 24),
            plans = listOf(p1, p2),
            schedules = scheds,
            completedSessions = completed,
            weeklyTargetDays = 3,
            dismissedMissedEpochDay = null,
            shiftDays = 0,
            shiftExpiresEpochDay = null,
            zoneId = ZoneOffset.UTC
        )
        assertEquals("p2", snap.todayPlanId)
    }

    @Test
    fun overload_repProgressionAndPlateauAndIsolationIncrement() {
        val now = 1_700_000_000_000L
        val d1 = now - 2 * OverloadEngine.DAY_MS
        val d2 = now - 4 * OverloadEngine.DAY_MS
        val d3 = now - 6 * OverloadEngine.DAY_MS

        // Rep progression
        val repPrior = listOf(
            PriorExerciseSessionData("s1", d1, listOf(
                WorkoutSet("1", "we", 1, SetType.WORKING, SetStatus.COMPLETED, 50.0, 50.0, WeightUnit.KG, 8),
                WorkoutSet("2", "we", 2, SetType.WORKING, SetStatus.COMPLETED, 50.0, 50.0, WeightUnit.KG, 12)
            ))
        )
        val repSug = OverloadEngine.evaluate(true, ExerciseType.COMPOUND, 8, 12, WeightUnit.KG, repPrior, now)
        assertEquals(OverloadSuggestionType.SUGGEST_REP_INCREASE, repSug!!.type)

        // Plateau across 3 sessions
        val plateauPrior = listOf(d1, d2, d3).mapIndexed { i, ts ->
            PriorExerciseSessionData("s$i", ts, listOf(
                WorkoutSet("a$i", "we", 1, SetType.WORKING, SetStatus.COMPLETED, 50.0, 50.0, WeightUnit.KG, 9)
            ))
        }
        val plateauSug = OverloadEngine.evaluate(true, ExerciseType.COMPOUND, 8, 12, WeightUnit.KG, plateauPrior, now)
        assertEquals(OverloadSuggestionType.OBSERVE_PLATEAU, plateauSug!!.type)

        // Isolation increment (+1.25 kg)
        val isoPrior = listOf(
            PriorExerciseSessionData("s1", d1, listOf(
                WorkoutSet("1", "we", 1, SetType.WORKING, SetStatus.COMPLETED, 10.0, 10.0, WeightUnit.KG, 15)
            ))
        )
        val isoSug = OverloadEngine.evaluate(true, ExerciseType.ISOLATION, 12, 15, WeightUnit.KG, isoPrior, now)
        assertEquals(OverloadSuggestionType.SUGGEST_WEIGHT_INCREASE, isoSug!!.type)
        assertEquals(11.25, isoSug.suggestedWeightKg!!, 0.01)
    }
}
