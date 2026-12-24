package com.gymledger.app.domain.engine

import com.gymledger.app.domain.model.DayStripItem
import com.gymledger.app.domain.model.MissedSessionInfo
import com.gymledger.app.domain.model.ScheduleMode
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.WeeklyScheduleSnapshot
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutSchedule
import com.gymledger.app.domain.model.WorkoutSession
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object ScheduleEngine {

    private val shortDayLabels = mapOf(
        1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S"
    )

    fun computeWeeklySnapshot(
        today: LocalDate,
        plans: List<WorkoutPlan>,
        schedules: List<WorkoutSchedule>,
        completedSessions: List<WorkoutSession>,
        weeklyTargetDays: Int,
        dismissedMissedEpochDay: Long?,
        shiftDays: Int,
        shiftExpiresEpochDay: Long?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WeeklyScheduleSnapshot {
        val activePlans = plans.filter { !it.isArchived }.associateBy { it.id }
        val activeSchedules = schedules.filter { it.isActive && activePlans.containsKey(it.planId) }
        val effectiveShift = if (shiftExpiresEpochDay != null && today.toEpochDay() <= shiftExpiresEpochDay) shiftDays else 0

        val completedOnly = completedSessions.filter { it.status == SessionStatus.COMPLETED }
        val completedDates = completedOnly.map { s ->
            Instant.ofEpochMilli(s.completedAt ?: s.startedAt).atZone(zoneId).toLocalDate()
        }.toSet()

        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val rotationSchedules = activeSchedules
            .filter { it.scheduleMode == ScheduleMode.ROTATION && it.rotationOrder != null }
            .sortedBy { it.rotationOrder }

        val weekdayMap = activeSchedules
            .filter { it.scheduleMode == ScheduleMode.WEEKDAY && it.dayOfWeek != null }
            .associateBy { it.dayOfWeek!! }

        fun effectiveWeekdayPlanFor(date: LocalDate): WorkoutSchedule? {
            val rawDay = date.dayOfWeek.value // 1..7
            val shiftedDay = ((rawDay - 1 - effectiveShift).mod(7)) + 1
            return weekdayMap[shiftedDay]
        }

        // Determine today's planned workout
        val todayPlanId: String? = if (rotationSchedules.isNotEmpty() && weekdayMap.isEmpty()) {
            val rotationPlanIds = rotationSchedules.map { it.planId }
            val lastRotSession = completedOnly
                .filter { it.planId != null && rotationPlanIds.contains(it.planId) }
                .maxByOrNull { it.completedAt ?: it.startedAt }
            if (lastRotSession == null) {
                rotationSchedules.first().planId
            } else {
                val lastIdx = rotationSchedules.indexOfFirst { it.planId == lastRotSession.planId }
                rotationSchedules[(lastIdx + 1) % rotationSchedules.size].planId
            }
        } else {
            effectiveWeekdayPlanFor(today)?.planId
        }

        // Detect missed yesterday session (Weekday mode only, FR-018)
        val yesterday = today.minusDays(1)
        val yesterdaySched = if (weekdayMap.isNotEmpty()) effectiveWeekdayPlanFor(yesterday) else null
        val missedYesterday = if (
            yesterdaySched != null &&
            !completedDates.contains(yesterday) &&
            dismissedMissedEpochDay != yesterday.toEpochDay()
        ) {
            activePlans[yesterdaySched.planId]?.let { plan ->
                MissedSessionInfo(
                    planId = plan.id,
                    planName = plan.name,
                    missedEpochDay = yesterday.toEpochDay()
                )
            }
        } else null

        // Build 7-day strip
        val weekDays = (0L..6L).map { offset ->
            val d = weekStart.plusDays(offset)
            val sched = effectiveWeekdayPlanFor(d)
            val pName = sched?.let { activePlans[it.planId]?.name }
            DayStripItem(
                dayOfWeek = d.dayOfWeek.value,
                label = shortDayLabels[d.dayOfWeek.value] ?: "",
                epochDay = d.toEpochDay(),
                isToday = d == today,
                isCompleted = completedDates.contains(d),
                plannedPlanId = sched?.planId,
                plannedPlanName = pName
            )
        }

        val completedThisWeek = completedDates.count { !it.isBefore(weekStart) && !it.isAfter(weekStart.plusDays(6)) }
        val streak = computeActiveWeeklyStreak(today, completedDates, weeklyTargetDays)

        return WeeklyScheduleSnapshot(
            todayPlanId = todayPlanId,
            todayPlanName = todayPlanId?.let { activePlans[it]?.name },
            missedYesterday = missedYesterday,
            weekDays = weekDays,
            completedThisWeek = completedThisWeek,
            weeklyTarget = weeklyTargetDays.coerceIn(1, 7),
            activeWeeklyStreak = streak
        )
    }

    private fun computeActiveWeeklyStreak(
        today: LocalDate,
        completedDates: Set<LocalDate>,
        weeklyTargetDays: Int
    ): Int {
        if (completedDates.isEmpty()) return 0
        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        var streak = 0
        // Check current week: counts if at least weeklyTargetDays met
        val currentWeekCount = completedDates.count {
            !it.isBefore(currentWeekStart) && !it.isAfter(currentWeekStart.plusDays(6))
        }
        if (currentWeekCount >= weeklyTargetDays.coerceAtLeast(1)) {
            streak++
        }
        var cursor = currentWeekStart.minusWeeks(1)
        while (true) {
            val end = cursor.plusDays(6)
            val count = completedDates.count { !it.isBefore(cursor) && !it.isAfter(end) }
            if (count >= 1) {
                streak++
                cursor = cursor.minusWeeks(1)
            } else {
                break
            }
            if (streak > 520) break
        }
        return streak
    }
}
