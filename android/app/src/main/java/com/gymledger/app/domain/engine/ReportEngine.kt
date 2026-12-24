package com.gymledger.app.domain.engine

import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.BodyDeltaRow
import com.gymledger.app.domain.model.BodyMeasurement
import com.gymledger.app.domain.model.BodyWeightPoint
import com.gymledger.app.domain.model.PeriodReport
import com.gymledger.app.domain.model.PersonalRecord
import com.gymledger.app.domain.model.ReportPeriod
import com.gymledger.app.domain.model.ReportVolumeBucket
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.UserProfile
import com.gymledger.app.domain.model.WeeklyCheckInStatus
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutSession
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure-Kotlin deterministic multi-period reporting engine (100% offline, zero AI/cloud).
 */
object ReportEngine {

    private val shortDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val fullDateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    private val monthYearFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

    fun computeRange(
        period: ReportPeriod,
        today: LocalDate,
        periodOffset: Int
    ): Pair<LocalDate, LocalDate> {
        val offset = periodOffset.coerceAtMost(0).toLong()
        return when (period) {
            ReportPeriod.DAILY -> {
                val d = today.plusDays(offset)
                d to d
            }
            ReportPeriod.WEEKLY -> {
                val anchor = today.plusWeeks(offset)
                val start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val end = start.plusDays(6)
                start to end
            }
            ReportPeriod.MONTHLY -> {
                val ym = YearMonth.from(today).plusMonths(offset)
                ym.atDay(1) to ym.atEndOfMonth()
            }
            ReportPeriod.QUARTERLY -> {
                val currentQuarterStartMonth = ((today.monthValue - 1) / 3) * 3 + 1
                val baseStart = LocalDate.of(today.year, currentQuarterStartMonth, 1)
                val start = baseStart.plusMonths(offset * 3L)
                val end = start.plusMonths(2).with(TemporalAdjusters.lastDayOfMonth())
                start to end
            }
            ReportPeriod.YEARLY -> {
                val year = today.year + offset.toInt()
                LocalDate.of(year, 1, 1) to LocalDate.of(year, 12, 31)
            }
        }
    }

    fun formatRangeLabel(period: ReportPeriod, start: LocalDate, end: LocalDate): String {
        return when (period) {
            ReportPeriod.DAILY -> start.format(fullDateFmt)
            ReportPeriod.WEEKLY -> {
                if (start.year == end.year && start.month == end.month) {
                    "${start.format(shortDateFmt)}–${end.dayOfMonth}, ${end.year}"
                } else if (start.year == end.year) {
                    "${start.format(shortDateFmt)} – ${end.format(shortDateFmt)}, ${end.year}"
                } else {
                    "${start.format(fullDateFmt)} – ${end.format(fullDateFmt)}"
                }
            }
            ReportPeriod.MONTHLY -> start.format(monthYearFmt)
            ReportPeriod.QUARTERLY -> {
                val q = ((start.monthValue - 1) / 3) + 1
                "Q$q ${start.year}"
            }
            ReportPeriod.YEARLY -> start.year.toString()
        }
    }

    fun buildPeriodReport(
        period: ReportPeriod,
        periodOffset: Int,
        today: LocalDate,
        profile: UserProfile?,
        completedSessions: List<WorkoutSession>,
        personalRecords: List<PersonalRecord>,
        bodyMeasurements: List<BodyMeasurement>,
        displayUnit: WeightUnit,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PeriodReport {
        val (startDate, endDate) = computeRange(period, today, periodOffset)
        val (prevStart, prevEnd) = computeRange(period, today, periodOffset - 1)
        val rangeLabel = formatRangeLabel(period, startDate, endDate)

        fun toLocalDate(epochMs: Long): LocalDate =
            Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()

        val completedOnly = completedSessions.filter { it.status == SessionStatus.COMPLETED }
        val inPeriodSessions = completedOnly.filter { s ->
            val d = toLocalDate(s.completedAt ?: s.startedAt)
            !d.isBefore(startDate) && !d.isAfter(endDate)
        }.sortedBy { it.completedAt ?: it.startedAt }

        val prevPeriodSessions = completedOnly.filter { s ->
            val d = toLocalDate(s.completedAt ?: s.startedAt)
            !d.isBefore(prevStart) && !d.isAfter(prevEnd)
        }

        val workoutsCount = inPeriodSessions.size
        val prevWorkoutsCount = prevPeriodSessions.size
        val totalVolumeKg = GymCalculators.round2(inPeriodSessions.sumOf { it.totalVolumeKg })
        val prevTotalVolumeKg = GymCalculators.round2(prevPeriodSessions.sumOf { it.totalVolumeKg })
        val volumeDeltaPct: Double? = if (prevTotalVolumeKg > 0.0) {
            GymCalculators.roundDecimals(((totalVolumeKg - prevTotalVolumeKg) / prevTotalVolumeKg) * 100.0, 1)
        } else null

        var totalWorkingSets = 0
        var totalWorkingReps = 0
        for (s in inPeriodSessions) {
            for (we in s.exercises) {
                for (st in we.sets) {
                    if (st.status == SetStatus.COMPLETED && st.setType == SetType.WORKING && st.reps > 0) {
                        totalWorkingSets++
                        totalWorkingReps += st.reps
                    }
                }
            }
        }
        val totalDurationSec = inPeriodSessions.sumOf { it.durationSec }

        val prsAchievedCount = personalRecords.count { pr ->
            val d = toLocalDate(pr.achievedAt)
            !d.isBefore(startDate) && !d.isAfter(endDate)
        }

        val weeklyTarget = (profile?.weeklyTargetDays ?: 3).coerceIn(1, 7)
        val daysInPeriod = (ChronoUnit.DAYS.between(startDate, endDate) + 1).toInt()
        val targetWorkoutsInPeriod = when (period) {
            ReportPeriod.DAILY -> 1
            ReportPeriod.WEEKLY -> weeklyTarget
            ReportPeriod.MONTHLY, ReportPeriod.QUARTERLY ->
                ((weeklyTarget * daysInPeriod) / 7.0).roundToInt().coerceAtLeast(1)
            ReportPeriod.YEARLY -> (weeklyTarget * 52).coerceAtLeast(1)
        }
        val consistencyPct = ((workoutsCount * 100.0) / targetWorkoutsInPeriod).roundToInt().coerceIn(0, 100)

        val volumeBuckets = buildVolumeBuckets(period, startDate, endDate, inPeriodSessions, zoneId)

        // Body measurements inside period (chronological)
        val sortedAllMeasurements = bodyMeasurements.sortedBy { it.recordedAt }
        val inPeriodMeasurements = sortedAllMeasurements.filter { m ->
            val d = toLocalDate(m.recordedAt)
            !d.isBefore(startDate) && !d.isAfter(endDate)
        }

        val inPeriodWithWeight = inPeriodMeasurements.filter { it.weightKg != null }
        val fallbackLatest = sortedAllMeasurements.lastOrNull { m ->
            val d = toLocalDate(m.recordedAt)
            !d.isAfter(endDate)
        }
        val fallbackLatestWeight = sortedAllMeasurements.lastOrNull { m ->
            val d = toLocalDate(m.recordedAt)
            !d.isAfter(endDate) && m.weightKg != null
        }

        val startWeightKg = inPeriodWithWeight.firstOrNull()?.weightKg
        val latestWeightKg = inPeriodWithWeight.lastOrNull()?.weightKg ?: fallbackLatestWeight?.weightKg
        val avgWeightKg = if (inPeriodWithWeight.isNotEmpty()) {
            GymCalculators.round2(inPeriodWithWeight.mapNotNull { it.weightKg }.average())
        } else null
        val weightDeltaKg = if (inPeriodWithWeight.size >= 2 && startWeightKg != null && inPeriodWithWeight.last().weightKg != null) {
            GymCalculators.round2(inPeriodWithWeight.last().weightKg!! - startWeightKg)
        } else null

        val effectiveHeightCm = inPeriodMeasurements.lastOrNull { it.heightCm != null }?.heightCm
            ?: fallbackLatest?.heightCm
            ?: profile?.heightCm

        val bmi = GymCalculators.calculateBmi(latestWeightKg, effectiveHeightCm)

        val weightPoints = inPeriodWithWeight.map { m ->
            val d = toLocalDate(m.recordedAt)
            val label = when (period) {
                ReportPeriod.DAILY -> d.format(shortDateFmt)
                ReportPeriod.WEEKLY -> d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
                ReportPeriod.MONTHLY -> d.dayOfMonth.toString()
                ReportPeriod.QUARTERLY, ReportPeriod.YEARLY -> d.format(shortDateFmt)
            }
            BodyWeightPoint(
                recordedAt = m.recordedAt,
                label = label,
                weightKg = m.weightKg!!
            )
        }

        val measurementDeltas = buildMeasurementDeltas(inPeriodMeasurements, displayUnit)

        val recapText = buildRecapText(
            period = period,
            rangeLabel = rangeLabel,
            workoutsCount = workoutsCount,
            targetWorkoutsInPeriod = targetWorkoutsInPeriod,
            consistencyPct = consistencyPct,
            totalVolumeKg = totalVolumeKg,
            volumeDeltaPct = volumeDeltaPct,
            prsAchievedCount = prsAchievedCount,
            checkInsCount = inPeriodMeasurements.size,
            weightDeltaKg = weightDeltaKg,
            displayUnit = displayUnit
        )

        return PeriodReport(
            period = period,
            periodOffset = periodOffset,
            rangeLabel = rangeLabel,
            startDateIso = startDate.toString(),
            endDateIso = endDate.toString(),
            workoutsCount = workoutsCount,
            prevWorkoutsCount = prevWorkoutsCount,
            totalVolumeKg = totalVolumeKg,
            prevTotalVolumeKg = prevTotalVolumeKg,
            volumeDeltaPct = volumeDeltaPct,
            totalWorkingSets = totalWorkingSets,
            totalWorkingReps = totalWorkingReps,
            totalDurationSec = totalDurationSec,
            prsAchievedCount = prsAchievedCount,
            consistencyPct = consistencyPct,
            targetWorkoutsInPeriod = targetWorkoutsInPeriod,
            checkInsCount = inPeriodMeasurements.size,
            latestWeightKg = latestWeightKg,
            startWeightKg = startWeightKg,
            avgWeightKg = avgWeightKg,
            weightDeltaKg = weightDeltaKg,
            targetWeightKg = profile?.targetWeightKg,
            effectiveHeightCm = effectiveHeightCm,
            age = profile?.age,
            bmi = bmi,
            volumeBuckets = volumeBuckets,
            weightPoints = weightPoints,
            measurementDeltas = measurementDeltas,
            recapText = recapText
        )
    }

    private fun buildVolumeBuckets(
        period: ReportPeriod,
        startDate: LocalDate,
        endDate: LocalDate,
        sessions: List<WorkoutSession>,
        zoneId: ZoneId
    ): List<ReportVolumeBucket> {
        fun sessionDate(s: WorkoutSession): LocalDate =
            Instant.ofEpochMilli(s.completedAt ?: s.startedAt).atZone(zoneId).toLocalDate()

        return when (period) {
            ReportPeriod.DAILY -> {
                if (sessions.isEmpty()) {
                    listOf(ReportVolumeBucket(startDate.format(shortDateFmt), 0.0, 0))
                } else {
                    sessions.mapIndexed { idx, s ->
                        val shortName = if (sessions.size == 1) s.name.take(10) else "S${idx + 1}"
                        ReportVolumeBucket(shortName, GymCalculators.round2(s.totalVolumeKg), 1)
                    }
                }
            }
            ReportPeriod.WEEKLY -> {
                (0..6).map { offset ->
                    val d = startDate.plusDays(offset.toLong())
                    val daySessions = sessions.filter { sessionDate(it) == d }
                    ReportVolumeBucket(
                        label = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).take(3),
                        volumeKg = GymCalculators.round2(daySessions.sumOf { it.totalVolumeKg }),
                        workoutsCount = daySessions.size
                    )
                }
            }
            ReportPeriod.MONTHLY -> {
                val buckets = mutableListOf<ReportVolumeBucket>()
                var cursor = startDate
                var weekIdx = 1
                while (!cursor.isAfter(endDate)) {
                    val bucketEnd = cursor.plusDays(6).let { if (it.isAfter(endDate)) endDate else it }
                    val weekSessions = sessions.filter {
                        val d = sessionDate(it)
                        !d.isBefore(cursor) && !d.isAfter(bucketEnd)
                    }
                    buckets.add(
                        ReportVolumeBucket(
                            label = "W$weekIdx",
                            volumeKg = GymCalculators.round2(weekSessions.sumOf { it.totalVolumeKg }),
                            workoutsCount = weekSessions.size
                        )
                    )
                    cursor = bucketEnd.plusDays(1)
                    weekIdx++
                }
                buckets
            }
            ReportPeriod.QUARTERLY -> {
                (0..2).map { mOffset ->
                    val ym = YearMonth.from(startDate.plusMonths(mOffset.toLong()))
                    val monthSessions = sessions.filter { YearMonth.from(sessionDate(it)) == ym }
                    ReportVolumeBucket(
                        label = ym.month.getDisplayName(TextStyle.SHORT, Locale.US),
                        volumeKg = GymCalculators.round2(monthSessions.sumOf { it.totalVolumeKg }),
                        workoutsCount = monthSessions.size
                    )
                }
            }
            ReportPeriod.YEARLY -> {
                (1..12).map { monthVal ->
                    val ym = YearMonth.of(startDate.year, monthVal)
                    val monthSessions = sessions.filter { YearMonth.from(sessionDate(it)) == ym }
                    ReportVolumeBucket(
                        label = ym.month.getDisplayName(TextStyle.SHORT, Locale.US).take(1),
                        volumeKg = GymCalculators.round2(monthSessions.sumOf { it.totalVolumeKg }),
                        workoutsCount = monthSessions.size
                    )
                }
            }
        }
    }

    private fun buildMeasurementDeltas(
        chronological: List<BodyMeasurement>,
        unit: WeightUnit
    ): List<BodyDeltaRow> {
        if (chronological.isEmpty()) return emptyList()
        val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"
        val lenLabel = if (unit == WeightUnit.KG) "cm" else "in"
        val rows = mutableListOf<BodyDeltaRow>()

        fun addRow(
            name: String,
            selector: (BodyMeasurement) -> Double?,
            formatVal: (Double) -> String,
            formatDelta: (Double) -> String
        ) {
            val values = chronological.mapNotNull(selector)
            if (values.isEmpty()) return
            val first = values.first()
            val last = values.last()
            val delta = GymCalculators.round2(last - first)
            rows.add(
                BodyDeltaRow(
                    metricName = name,
                    startDisplay = formatVal(first),
                    latestDisplay = formatVal(last),
                    deltaDisplay = if (values.size < 2) "—" else formatDelta(delta),
                    rawDelta = delta
                )
            )
        }

        fun signPrefix(v: Double): String = when {
            v > 0.0 -> "+"
            else -> ""
        }

        addRow(
            name = "Weight",
            selector = { it.weightKg },
            formatVal = { "${GymCalculators.formatWeight(GymCalculators.kgToUnit(it, unit))} $unitLabel" },
            formatDelta = { d ->
                val disp = GymCalculators.kgToUnit(abs(d), unit)
                val sign = if (d > 0) "+" else if (d < 0) "-" else ""
                "$sign${GymCalculators.formatWeight(disp)} $unitLabel"
            }
        )
        addRow(
            name = "Body Fat %",
            selector = { it.bodyFatPct },
            formatVal = { "${GymCalculators.formatWeight(it)}%" },
            formatDelta = { d -> "${signPrefix(d)}${GymCalculators.formatWeight(d)}%" }
        )
        addRow(
            name = "Chest",
            selector = { it.chestCm },
            formatVal = { GymCalculators.formatLength(it, unit) },
            formatDelta = { d ->
                val v = if (unit == WeightUnit.KG) d else GymCalculators.cmToInches(d)
                "${signPrefix(v)}${GymCalculators.formatWeight(v)} $lenLabel"
            }
        )
        addRow(
            name = "Waist",
            selector = { it.waistCm },
            formatVal = { GymCalculators.formatLength(it, unit) },
            formatDelta = { d ->
                val v = if (unit == WeightUnit.KG) d else GymCalculators.cmToInches(d)
                "${signPrefix(v)}${GymCalculators.formatWeight(v)} $lenLabel"
            }
        )
        addRow(
            name = "Hips",
            selector = { it.hipsCm },
            formatVal = { GymCalculators.formatLength(it, unit) },
            formatDelta = { d ->
                val v = if (unit == WeightUnit.KG) d else GymCalculators.cmToInches(d)
                "${signPrefix(v)}${GymCalculators.formatWeight(v)} $lenLabel"
            }
        )
        addRow(
            name = "Arms",
            selector = { it.armsCm },
            formatVal = { GymCalculators.formatLength(it, unit) },
            formatDelta = { d ->
                val v = if (unit == WeightUnit.KG) d else GymCalculators.cmToInches(d)
                "${signPrefix(v)}${GymCalculators.formatWeight(v)} $lenLabel"
            }
        )
        addRow(
            name = "Thighs",
            selector = { it.thighsCm },
            formatVal = { GymCalculators.formatLength(it, unit) },
            formatDelta = { d ->
                val v = if (unit == WeightUnit.KG) d else GymCalculators.cmToInches(d)
                "${signPrefix(v)}${GymCalculators.formatWeight(v)} $lenLabel"
            }
        )

        return rows
    }

    private fun buildRecapText(
        period: ReportPeriod,
        rangeLabel: String,
        workoutsCount: Int,
        targetWorkoutsInPeriod: Int,
        consistencyPct: Int,
        totalVolumeKg: Double,
        volumeDeltaPct: Double?,
        prsAchievedCount: Int,
        checkInsCount: Int,
        weightDeltaKg: Double?,
        displayUnit: WeightUnit
    ): String {
        val parts = mutableListOf<String>()
        if (workoutsCount == 0) {
            parts.add("No completed workouts logged in $rangeLabel yet.")
        } else {
            val volStr = GymCalculators.formatVolume(totalVolumeKg, displayUnit)
            val deltaClause = when {
                volumeDeltaPct == null -> ""
                volumeDeltaPct > 0.0 -> " (+${GymCalculators.formatWeight(volumeDeltaPct)}% vs previous ${period.displayName.lowercase()})"
                volumeDeltaPct < 0.0 -> " (${GymCalculators.formatWeight(volumeDeltaPct)}% vs previous ${period.displayName.lowercase()})"
                else -> " (matching previous ${period.displayName.lowercase()})"
            }
            parts.add("Completed $workoutsCount/$targetWorkoutsInPeriod target workout${if (targetWorkoutsInPeriod == 1) "" else "s"} ($consistencyPct% consistency) with $volStr total volume$deltaClause.")
        }
        if (prsAchievedCount > 0) {
            parts.add("Hit $prsAchievedCount new PR${if (prsAchievedCount == 1) "" else "s"}.")
        }
        if (checkInsCount > 0) {
            if (weightDeltaKg != null && abs(weightDeltaKg) >= 0.01) {
                val unitLabel = if (displayUnit == WeightUnit.KG) "kg" else "lb"
                val sign = if (weightDeltaKg > 0) "+" else "-"
                val deltaDisp = GymCalculators.formatWeight(GymCalculators.kgToUnit(abs(weightDeltaKg), displayUnit))
                parts.add("Body weight changed by $sign$deltaDisp $unitLabel across $checkInsCount check-in${if (checkInsCount == 1) "" else "s"}.")
            } else {
                parts.add("Logged $checkInsCount body check-in${if (checkInsCount == 1) "" else "s"}.")
            }
        } else {
            parts.add("No body check-ins recorded in this period.")
        }
        return parts.joinToString(" ")
    }

    fun computeWeeklyCheckInStatus(
        measurements: List<BodyMeasurement>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WeeklyCheckInStatus {
        val sortedDesc = measurements.sortedByDescending { it.recordedAt }
        val latest = sortedDesc.firstOrNull()
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = weekStart.plusDays(6)

        val loggedDates = sortedDesc.map { m ->
            Instant.ofEpochMilli(m.recordedAt).atZone(zoneId).toLocalDate()
        }
        val loggedThisWeek = loggedDates.any { !it.isBefore(weekStart) && !it.isAfter(weekEnd) }

        val daysSinceLastLog = latest?.let {
            val d = Instant.ofEpochMilli(it.recordedAt).atZone(zoneId).toLocalDate()
            ChronoUnit.DAYS.between(d, today).toInt().coerceAtLeast(0)
        }

        val loggedWeekStarts = loggedDates.map { d ->
            d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        }.toSet()

        var streak = 0
        var cursorWeek = if (loggedWeekStarts.contains(weekStart)) weekStart else weekStart.minusWeeks(1)
        while (loggedWeekStarts.contains(cursorWeek)) {
            streak++
            cursorWeek = cursorWeek.minusWeeks(1)
        }

        return WeeklyCheckInStatus(
            loggedThisWeek = loggedThisWeek,
            latestMeasurement = latest,
            weeklyStreak = streak,
            daysSinceLastLog = daysSinceLastLog
        )
    }

    fun formatReportAsPlainText(report: PeriodReport, unit: WeightUnit): String {
        val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"
        val sb = StringBuilder()
        sb.appendLine("GymLedger ${report.period.displayName} Report — ${report.rangeLabel}")
        sb.appendLine("Date range: ${report.startDateIso} to ${report.endDateIso}")
        sb.appendLine()
        sb.appendLine("SUMMARY")
        sb.appendLine(report.recapText)
        sb.appendLine()
        sb.appendLine("TRAINING METRICS")
        sb.appendLine("- Workouts: ${report.workoutsCount} / ${report.targetWorkoutsInPeriod} (${report.consistencyPct}% consistency)")
        sb.appendLine("- Total Volume: ${GymCalculators.formatVolume(report.totalVolumeKg, unit)}" +
            (report.volumeDeltaPct?.let { " (${if (it >= 0) "+" else ""}${GymCalculators.formatWeight(it)}% vs prior)" } ?: ""))
        sb.appendLine("- Working Sets / Reps: ${report.totalWorkingSets} sets / ${report.totalWorkingReps} reps")
        sb.appendLine("- Total Duration: ${report.totalDurationSec / 60} min")
        sb.appendLine("- New PRs: ${report.prsAchievedCount}")
        sb.appendLine()
        sb.appendLine("BODY METRICS")
        report.age?.let { sb.appendLine("- Age: $it yrs") }
        report.effectiveHeightCm?.let { sb.appendLine("- Height: ${GymCalculators.formatHeight(it, unit)}") }
        report.latestWeightKg?.let { sb.appendLine("- Latest Weight: ${GymCalculators.formatWeight(GymCalculators.kgToUnit(it, unit))} $unitLabel") }
        report.avgWeightKg?.let { sb.appendLine("- Avg Weight: ${GymCalculators.formatWeight(GymCalculators.kgToUnit(it, unit))} $unitLabel") }
        report.targetWeightKg?.let { sb.appendLine("- Goal Weight: ${GymCalculators.formatWeight(GymCalculators.kgToUnit(it, unit))} $unitLabel") }
        report.bmi?.let { sb.appendLine("- BMI: ${it.bmi} (${it.category})") }
        sb.appendLine("- Check-ins in period: ${report.checkInsCount}")
        if (report.measurementDeltas.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("MEASUREMENT CHANGES")
            for (row in report.measurementDeltas) {
                sb.appendLine("- ${row.metricName}: ${row.startDisplay} -> ${row.latestDisplay} (${row.deltaDisplay})")
            }
        }
        sb.appendLine()
        sb.appendLine("Disclaimer: BMI and estimated metrics are mathematical approximations and do not constitute medical advice.")
        return sb.toString()
    }
}
