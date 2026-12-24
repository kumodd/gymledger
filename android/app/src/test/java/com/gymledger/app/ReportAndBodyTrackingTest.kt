package com.gymledger.app

import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.engine.BackupPayloadV1
import com.gymledger.app.domain.engine.BackupSerializer
import com.gymledger.app.domain.engine.ReportEngine
import com.gymledger.app.domain.model.BodyMeasurement
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.PersonalRecord
import com.gymledger.app.domain.model.RecordType
import com.gymledger.app.domain.model.ReportPeriod
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.UserProfile
import com.gymledger.app.domain.model.UserSettings
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutExercise
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.domain.model.WorkoutSet
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ReportAndBodyTrackingTest {

    private fun epochUtc(dateStr: String, hour: Int = 10): Long =
        LocalDate.parse(dateStr).atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun makeSession(
        id: String,
        dateStr: String,
        volumeKg: Double,
        reps: Int = 10,
        durationSec: Int = 2400
    ): WorkoutSession = WorkoutSession(
        id = id,
        name = "Session $id",
        status = SessionStatus.COMPLETED,
        startedAt = epochUtc(dateStr, 9),
        completedAt = epochUtc(dateStr, 10),
        durationSec = durationSec,
        totalVolumeKg = volumeKg,
        exercises = listOf(
            WorkoutExercise(
                id = "we_$id",
                sessionId = id,
                exerciseId = "ex_bb_bench",
                orderIndex = 0,
                sets = listOf(
                    WorkoutSet(
                        id = "st_$id",
                        workoutExerciseId = "we_$id",
                        setNumber = 1,
                        setType = SetType.WORKING,
                        status = SetStatus.COMPLETED,
                        weightKg = volumeKg / reps,
                        enteredWeight = volumeKg / reps,
                        enteredUnit = WeightUnit.KG,
                        reps = reps
                    )
                )
            )
        )
    )

    @Test
    fun bmiAndHeightConverters_computeCorrectly() {
        val bmi = GymCalculators.calculateBmi(78.5, 178.0)
        assertNotNull(bmi)
        assertEquals(24.8, bmi!!.bmi, 0.01)
        assertEquals("Normal", bmi.category)

        val under = GymCalculators.calculateBmi(50.0, 178.0)
        assertEquals("Underweight", under!!.category)

        val over = GymCalculators.calculateBmi(85.0, 178.0)
        assertEquals("Overweight", over!!.category)

        val obese = GymCalculators.calculateBmi(105.0, 178.0)
        assertEquals("Obese", obese!!.category)

        assertNull(GymCalculators.calculateBmi(null, 178.0))
        assertNull(GymCalculators.calculateBmi(78.0, 30.0))

        val (ft, inch) = GymCalculators.cmToFeetInches(178.0)
        assertEquals(5, ft)
        assertEquals(10.1, inch, 0.1)
        assertEquals(178.0, GymCalculators.feetInchesToCm(5, 10.08), 0.2)

        assertEquals("178 cm", GymCalculators.formatHeight(178.0, WeightUnit.KG))
        assertTrue(GymCalculators.formatHeight(178.0, WeightUnit.LB).startsWith("5'"))
        assertEquals("84 cm", GymCalculators.formatLength(84.0, WeightUnit.KG))
        assertEquals("33.07 in", GymCalculators.formatLength(84.0, WeightUnit.LB))
    }

    @Test
    fun validationBounds_rejectInvalidBodyData() {
        assertNotNull(GymCalculators.validateBodySpecs(age = 5, heightCm = 175.0, targetWeightKg = 72.0))
        assertNotNull(GymCalculators.validateBodySpecs(age = 29, heightCm = 300.0, targetWeightKg = 72.0))
        assertNotNull(GymCalculators.validateBodySpecs(age = 29, heightCm = 175.0, targetWeightKg = 5.0))
        assertNull(GymCalculators.validateBodySpecs(age = 29, heightCm = 175.0, targetWeightKg = 72.0))

        assertNotNull(GymCalculators.validateBodyMeasurement(BodyMeasurement(id = "empty", recordedAt = 1L)))
        assertNotNull(GymCalculators.validateBodyMeasurement(BodyMeasurement(id = "bad_bf", recordedAt = 1L, bodyFatPct = 85.0)))
        assertNull(GymCalculators.validateBodyMeasurement(BodyMeasurement(id = "ok", recordedAt = 1L, weightKg = 76.0, waistCm = 82.0)))
    }

    @Test
    fun reportEngine_allFivePeriods_computeRangesBucketsAndDeltas() {
        val today = LocalDate.of(2026, 12, 24) // Thursday, Q4 2026
        val profile = UserProfile(
            displayName = "Alex",
            weeklyTargetDays = 3,
            onboardingCompleted = true,
            age = 29,
            heightCm = 178.0,
            targetWeightKg = 75.0
        )

        val sessions = listOf(
            // Current week (Dec 21–27, 2026)
            makeSession("w1", "2026-12-21", 1000.0),
            makeSession("w2", "2026-12-24", 1500.0),
            // Previous week (Dec 14–20, 2026)
            makeSession("pw1", "2026-12-16", 2000.0),
            // Earlier in Q4 (Oct & Nov)
            makeSession("nov1", "2026-11-10", 3000.0),
            makeSession("oct1", "2026-10-05", 2500.0),
            // Earlier in 2026 (Mar)
            makeSession("mar1", "2026-03-15", 1800.0)
        )

        val prs = listOf(
            PersonalRecord("pr1", "ex_bb_bench", RecordType.MAX_WEIGHT, 100.0, 0.0, epochUtc("2026-12-24"), "w2"),
            PersonalRecord("pr2", "ex_bb_bench", RecordType.EST_1RM, 116.7, 0.0, epochUtc("2026-11-10"), "nov1")
        )

        val measurements = listOf(
            BodyMeasurement("m1", epochUtc("2026-12-01"), weightKg = 80.0, enteredWeight = 80.0, waistCm = 86.0, armsCm = 36.0),
            BodyMeasurement("m2", epochUtc("2026-12-21"), weightKg = 79.0, enteredWeight = 79.0, waistCm = 85.0, armsCm = 36.5),
            BodyMeasurement("m3", epochUtc("2026-12-24"), weightKg = 78.5, enteredWeight = 78.5, waistCm = 84.0, armsCm = 37.0)
        )

        // DAILY
        val daily = ReportEngine.buildPeriodReport(
            ReportPeriod.DAILY, 0, today, profile, sessions, prs, measurements, WeightUnit.KG, ZoneOffset.UTC
        )
        assertEquals("Dec 24, 2026", daily.rangeLabel)
        assertEquals(1, daily.workoutsCount)
        assertEquals(1500.0, daily.totalVolumeKg, 0.01)
        assertEquals(1, daily.prsAchievedCount)
        assertEquals(78.5, daily.latestWeightKg!!, 0.01)
        assertEquals(24.8, daily.bmi!!.bmi, 0.01)

        // WEEKLY (current: 2500 vs prev: 2000 => +25.0%)
        val weekly = ReportEngine.buildPeriodReport(
            ReportPeriod.WEEKLY, 0, today, profile, sessions, prs, measurements, WeightUnit.KG, ZoneOffset.UTC
        )
        assertEquals("Dec 21–27, 2026", weekly.rangeLabel)
        assertEquals(7, weekly.volumeBuckets.size)
        assertEquals(2, weekly.workoutsCount)
        assertEquals(2500.0, weekly.totalVolumeKg, 0.01)
        assertEquals(25.0, weekly.volumeDeltaPct!!, 0.01)
        assertEquals(-0.5, weekly.weightDeltaKg!!, 0.01)
        assertEquals(2, weekly.checkInsCount)
        assertEquals(67, weekly.consistencyPct)

        // Previous WEEK (offset -1)
        val prevWeek = ReportEngine.buildPeriodReport(
            ReportPeriod.WEEKLY, -1, today, profile, sessions, prs, measurements, WeightUnit.KG, ZoneOffset.UTC
        )
        assertEquals("Dec 14–20, 2026", prevWeek.rangeLabel)
        assertEquals(1, prevWeek.workoutsCount)
        assertEquals(2000.0, prevWeek.totalVolumeKg, 0.01)

        // MONTHLY
        val monthly = ReportEngine.buildPeriodReport(
            ReportPeriod.MONTHLY, 0, today, profile, sessions, prs, measurements, WeightUnit.KG, ZoneOffset.UTC
        )
        assertEquals("December 2026", monthly.rangeLabel)
        assertEquals(3, monthly.workoutsCount)
        assertEquals(4500.0, monthly.totalVolumeKg, 0.01)
        assertEquals(-1.5, monthly.weightDeltaKg!!, 0.01)
        val waistRow = monthly.measurementDeltas.first { it.metricName == "Waist" }
        assertEquals("-2 cm", waistRow.deltaDisplay)
        val armsRow = monthly.measurementDeltas.first { it.metricName == "Arms" }
        assertEquals("+1 cm", armsRow.deltaDisplay)

        // QUARTERLY
        val quarterly = ReportEngine.buildPeriodReport(
            ReportPeriod.QUARTERLY, 0, today, profile, sessions, prs, measurements, WeightUnit.KG, ZoneOffset.UTC
        )
        assertEquals("Q4 2026", quarterly.rangeLabel)
        assertEquals(3, quarterly.volumeBuckets.size)
        assertEquals(5, quarterly.workoutsCount)
        assertEquals(10000.0, quarterly.totalVolumeKg, 0.01)
        assertEquals(2, quarterly.prsAchievedCount)

        // YEARLY
        val yearly = ReportEngine.buildPeriodReport(
            ReportPeriod.YEARLY, 0, today, profile, sessions, prs, measurements, WeightUnit.KG, ZoneOffset.UTC
        )
        assertEquals("2026", yearly.rangeLabel)
        assertEquals(12, yearly.volumeBuckets.size)
        assertEquals(6, yearly.workoutsCount)
        assertEquals(11800.0, yearly.totalVolumeKg, 0.01)

        val plain = ReportEngine.formatReportAsPlainText(weekly, WeightUnit.KG)
        assertTrue(plain.contains("GymLedger Weekly Report"))
        assertTrue(plain.contains("BMI: 24.8"))
    }

    @Test
    fun weeklyCheckInStatus_tracksCurrentWeekAndStreak() {
        val today = LocalDate.of(2026, 12, 24)
        val list = listOf(
            BodyMeasurement("m1", epochUtc("2026-12-22"), weightKg = 78.0),
            BodyMeasurement("m2", epochUtc("2026-12-16"), weightKg = 78.4),
            BodyMeasurement("m3", epochUtc("2026-12-09"), weightKg = 79.0)
        )
        val status = ReportEngine.computeWeeklyCheckInStatus(list, today, ZoneOffset.UTC)
        assertTrue(status.loggedThisWeek)
        assertEquals(3, status.weeklyStreak)
        assertEquals(2, status.daysSinceLastLog)

        val staleOnly = listOf(BodyMeasurement("m_old", epochUtc("2026-12-16"), weightKg = 78.4))
        val staleStatus = ReportEngine.computeWeeklyCheckInStatus(staleOnly, today, ZoneOffset.UTC)
        assertFalse(staleStatus.loggedThisWeek)
        assertEquals(1, staleStatus.weeklyStreak)
    }

    @Test
    fun backupRoundTrip_includesBodyMeasurements_andLegacyV1RemainsCompatible() {
        val payload = BackupPayloadV1(
            profile = UserProfile(displayName = "Riya", onboardingCompleted = true, age = 28, heightCm = 166.0, targetWeightKg = 60.0),
            settings = UserSettings(),
            bodyMeasurements = listOf(
                BodyMeasurement("bm1", epochUtc("2026-12-24"), weightKg = 62.5, enteredWeight = 62.5, enteredUnit = WeightUnit.KG, waistCm = 72.0, notes = "Morning weigh-in")
            )
        )
        val raw = BackupSerializer.serializeBackup(payload, "2026-12-24T08:00:00Z")
        val parsed = BackupSerializer.parseAndValidate(raw)
        assertTrue(parsed is DomainResult.Success)
        val preview = (parsed as DomainResult.Success).data
        assertEquals(1, preview.bodyMeasurementsCount)
        assertEquals(28, preview.backup.payload.profile.age)
        assertEquals(166.0, preview.backup.payload.profile.heightCm!!, 0.01)
        assertEquals(62.5, preview.backup.payload.bodyMeasurements.first().weightKg!!, 0.01)

        val csv = BackupSerializer.exportBodyMeasurementsToCsv(payload.bodyMeasurements)
        assertTrue(csv.startsWith("\uFEFFrecorded_at_utc,weight_kg,entered_weight"))
        assertTrue(csv.contains("62.5"))
        assertTrue(csv.contains("Morning weigh-in"))

        // Legacy v1.0 payload WITHOUT bodyMeasurements, age, heightCm, targetWeightKg
        val legacyJson = Json { encodeDefaults = false }
        val legacyPayloadObj = buildJsonObject {
            put("profile", buildJsonObject {
                put("id", "local_user")
                put("displayName", "LegacyUser")
                put("experienceLevel", "BEGINNER")
                put("primaryGoal", "GENERAL")
                put("weeklyTargetDays", 3)
                put("onboardingCompleted", true)
                put("createdAt", 1700000000000L)
            })
            put("settings", legacyJson.encodeToJsonElement(UserSettings()))
        }
        val legacyChecksum = BackupSerializer.sha256Hex(legacyPayloadObj.toString())
        val legacyEnvelope = buildJsonObject {
            put("schemaVersion", "1.0")
            put("exportedAt", "2026-01-01T00:00:00Z")
            put("sourcePlatform", "android")
            put("checksumSha256", legacyChecksum)
            put("payload", legacyPayloadObj)
        }
        val legacyRes = BackupSerializer.parseAndValidate(legacyEnvelope.toString())
        assertTrue("Legacy v1.0 backup should import cleanly", legacyRes is DomainResult.Success)
        val legacyData = (legacyRes as DomainResult.Success).data
        assertEquals("LegacyUser", legacyData.backup.payload.profile.displayName)
        assertEquals(0, legacyData.bodyMeasurementsCount)
        assertNull(legacyData.backup.payload.profile.age)
    }
}
