package com.gymledger.app

import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.engine.OverloadEngine
import com.gymledger.app.domain.engine.PrEngine
import com.gymledger.app.domain.engine.PriorExerciseSessionData
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.ExerciseType
import com.gymledger.app.domain.model.OverloadSuggestionType
import com.gymledger.app.domain.model.RecordType
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutExercise
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Shared Golden Test Vectors (LLD §9: GTV-01 through GTV-10).
 */
class GoldenTestVectorsTest {

    @Test
    fun gtv01_computeSessionVolume() {
        val sets = listOf(
            WorkoutSet("1", "we", 1, SetType.WARMUP, SetStatus.COMPLETED, weightKg = 60.0, enteredWeight = 60.0, enteredUnit = WeightUnit.KG, reps = 10),
            WorkoutSet("2", "we", 2, SetType.WORKING, SetStatus.COMPLETED, weightKg = 100.0, enteredWeight = 100.0, enteredUnit = WeightUnit.KG, reps = 5),
            WorkoutSet("3", "we", 3, SetType.WORKING, SetStatus.SKIPPED, weightKg = 100.0, enteredWeight = 100.0, enteredUnit = WeightUnit.KG, reps = 5),
            WorkoutSet("4", "we", 4, SetType.WORKING, SetStatus.COMPLETED, weightKg = 0.0, enteredWeight = 0.0, enteredUnit = WeightUnit.KG, reps = 12)
        )
        val res = GymCalculators.computeSessionVolume(sets)
        assertEquals(500.0, res.totalVolumeKg, 0.01)
        assertEquals(2, res.completedWorkingSets)
        assertEquals(17, res.totalWorkingReps)
        assertEquals(1, res.warmupSetsCount)
        assertEquals(1, res.skippedSetsCount)
        assertEquals(1, res.bodyweightWorkingSetsCount)
    }

    @Test
    fun gtv02_epley1rm_100x5() {
        val res = GymCalculators.calculateEpley1RM(100.0, 5)
        assertTrue(res is DomainResult.Success)
        val data = (res as DomainResult.Success).data
        assertEquals(116.67, data.e1rm, 0.01)
        assertFalse(data.isHighRepWarning)
        assertTrue(data.isPrEligible)
    }

    @Test
    fun gtv03_epley1rm_100x1_exact() {
        val res = GymCalculators.calculateEpley1RM(100.0, 1)
        assertTrue(res is DomainResult.Success)
        val data = (res as DomainResult.Success).data
        assertEquals(100.00, data.e1rm, 0.001)
        assertFalse(data.isHighRepWarning)
        assertTrue(data.isPrEligible)
    }

    @Test
    fun gtv04_epley1rm_60x15_warningAndIneligible() {
        val res = GymCalculators.calculateEpley1RM(60.0, 15)
        assertTrue(res is DomainResult.Success)
        val data = (res as DomainResult.Success).data
        assertEquals(90.00, data.e1rm, 0.01)
        assertTrue(data.isHighRepWarning)
        assertFalse(data.isPrEligible)
    }

    @Test
    fun gtv05_barbellPlates_exact100kg() {
        val res = GymCalculators.calculateBarbellPlates(
            targetWeight = 100.0,
            barWeight = 20.0,
            availablePlates = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
        )
        assertTrue(res is DomainResult.Success)
        val data = (res as DomainResult.Success).data
        assertEquals(listOf(25.0, 15.0), data.platesPerSide)
        assertEquals(100.0, data.achievedWeight, 0.01)
        assertTrue(data.isExact)
    }

    @Test
    fun gtv06_barbellPlates_inexact61kg() {
        val res = GymCalculators.calculateBarbellPlates(
            targetWeight = 61.0,
            barWeight = 20.0,
            availablePlates = listOf(20.0, 10.0, 5.0, 2.5)
        )
        assertTrue(res is DomainResult.Success)
        val data = (res as DomainResult.Success).data
        assertEquals(listOf(20.0), data.platesPerSide)
        assertEquals(60.0, data.achievedWeight, 0.01)
        assertEquals(1.0, data.remainderTotal, 0.01)
        assertFalse(data.isExact)
    }

    @Test
    fun barbellPlates_belowBarWeight_fails() {
        val res = GymCalculators.calculateBarbellPlates(15.0, 20.0, listOf(20.0, 10.0, 5.0))
        assertTrue(res is DomainResult.Failure)
    }

    @Test
    fun gtv07_overload_suggestWeightIncrease() {
        val now = 1_700_000_000_000L
        val threeDaysAgo = now - 3L * OverloadEngine.DAY_MS
        val prior = listOf(
            PriorExerciseSessionData(
                sessionId = "s1",
                completedAtMs = threeDaysAgo,
                workingSets = (1..3).map {
                    WorkoutSet("st$it", "we", it, SetType.WORKING, SetStatus.COMPLETED, 60.0, 60.0, WeightUnit.KG, 12)
                }
            )
        )
        val sug = OverloadEngine.evaluate(
            overloadHintsEnabled = true,
            exerciseType = ExerciseType.COMPOUND,
            targetRepMin = 8,
            targetRepMax = 12,
            displayUnit = WeightUnit.KG,
            priorSessionsNewestFirst = prior,
            nowMs = now
        )
        assertNotNull(sug)
        assertEquals(OverloadSuggestionType.SUGGEST_WEIGHT_INCREASE, sug!!.type)
        assertEquals(62.5, sug.suggestedWeightKg!!, 0.01)
    }

    @Test
    fun gtv08_overload_suppressedAfter25Days() {
        val now = 1_700_000_000_000L
        val twentyFiveDaysAgo = now - 25L * OverloadEngine.DAY_MS
        val prior = listOf(
            PriorExerciseSessionData(
                sessionId = "s1",
                completedAtMs = twentyFiveDaysAgo,
                workingSets = (1..3).map {
                    WorkoutSet("st$it", "we", it, SetType.WORKING, SetStatus.COMPLETED, 60.0, 60.0, WeightUnit.KG, 12)
                }
            )
        )
        val sug = OverloadEngine.evaluate(
            overloadHintsEnabled = true,
            exerciseType = ExerciseType.COMPOUND,
            targetRepMin = 8,
            targetRepMax = 12,
            displayUnit = WeightUnit.KG,
            priorSessionsNewestFirst = prior,
            nowMs = now
        )
        assertNull(sug)
    }

    @Test
    fun gtv09_unitRoundTrip_zeroDrift() {
        val enteredLb = 135.0
        val canonicalKg = GymCalculators.toCanonicalKg(enteredLb, WeightUnit.LB)
        val shownInLbFirst = GymCalculators.displayWeight(canonicalKg, enteredLb, WeightUnit.LB, WeightUnit.LB)
        val shownInKg = GymCalculators.displayWeight(canonicalKg, enteredLb, WeightUnit.LB, WeightUnit.KG)
        val shownInLbAgain = GymCalculators.displayWeight(canonicalKg, enteredLb, WeightUnit.LB, WeightUnit.LB)
        assertEquals(135.0, shownInLbFirst, 0.001)
        assertEquals(61.23, shownInKg, 0.02)
        assertEquals(135.0, shownInLbAgain, 0.001)
    }

    @Test
    fun gtv10_recomputePrsOnDelete_revertsTo80kg() {
        val s1 = WorkoutSession(
            id = "s1", name = "S1", status = SessionStatus.COMPLETED, startedAt = 1000L, completedAt = 2000L,
            exercises = listOf(
                WorkoutExercise(
                    "we1", "s1", "ex_bb_bench", 0,
                    sets = listOf(
                        WorkoutSet("a1", "we1", 1, SetType.WORKING, SetStatus.COMPLETED, 80.0, 80.0, WeightUnit.KG, 5)
                    )
                )
            )
        )
        val s2 = WorkoutSession(
            id = "s2", name = "S2", status = SessionStatus.COMPLETED, startedAt = 3000L, completedAt = 4000L,
            exercises = listOf(
                WorkoutExercise(
                    "we2", "s2", "ex_bb_bench", 0,
                    sets = listOf(
                        WorkoutSet("a2", "we2", 1, SetType.WARMUP, SetStatus.COMPLETED, 100.0, 100.0, WeightUnit.KG, 5),
                        WorkoutSet("a3", "we2", 2, SetType.WORKING, SetStatus.COMPLETED, 90.0, 90.0, WeightUnit.KG, 5)
                    )
                )
            )
        )
        // With s1 + s2: warm-up 100kg excluded; working 90kg wins
        val prsBoth = PrEngine.recomputePrsForExercise("ex_bb_bench", listOf(s1, s2))
        val maxWeightBoth = prsBoth.first { it.recordType == RecordType.MAX_WEIGHT }
        assertEquals(90.0, maxWeightBoth.value, 0.01)

        // After deleting s2: reverts deterministically to 80kg
        val prsAfterDelete = PrEngine.recomputePrsForExercise("ex_bb_bench", listOf(s1))
        val maxWeightAfter = prsAfterDelete.first { it.recordType == RecordType.MAX_WEIGHT }
        assertEquals(80.0, maxWeightAfter.value, 0.01)
        assertEquals("s1", maxWeightAfter.sessionId)
    }
}
