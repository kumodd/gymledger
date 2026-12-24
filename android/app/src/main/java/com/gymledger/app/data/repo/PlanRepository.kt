package com.gymledger.app.data.repo

import androidx.room.withTransaction
import com.gymledger.app.data.billing.EntitlementProvider
import com.gymledger.app.data.billing.LocalPlayBillingEntitlementProvider
import com.gymledger.app.data.db.GymLedgerDatabase
import com.gymledger.app.data.db.WorkoutPlanEntity
import com.gymledger.app.data.db.WorkoutPlanExerciseEntity
import com.gymledger.app.data.db.WorkoutScheduleEntity
import com.gymledger.app.domain.engine.StarterPlanSpec
import com.gymledger.app.domain.engine.StarterSplitBundle
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.EntitlementTier
import com.gymledger.app.domain.model.ScheduleMode
import com.gymledger.app.domain.model.SplitType
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutPlanExercise
import com.gymledger.app.domain.model.WorkoutSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

class PlanRepository(
    private val db: GymLedgerDatabase,
    private val entitlementProvider: EntitlementProvider
) {
    private val dao = db.planDao()

    val activePlansFlow: Flow<List<WorkoutPlan>> = combine(
        dao.observeActivePlans(),
        dao.observeAllPlanExercises()
    ) { plans, planExercises ->
        val byPlan = planExercises.groupBy { it.planId }
        plans.map { it.toDomain(byPlan[it.id].orEmpty()) }
    }

    val schedulesFlow: Flow<List<WorkoutSchedule>> = dao.observeActiveSchedules().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getAllActivePlans(): List<WorkoutPlan> {
        return dao.getActivePlans().map { p ->
            p.toDomain(dao.getExercisesForPlan(p.id))
        }
    }

    suspend fun getPlanById(planId: String): WorkoutPlan? {
        val entity = dao.getPlanById(planId) ?: return null
        return entity.toDomain(dao.getExercisesForPlan(planId))
    }

    suspend fun getAllSchedules(): List<WorkoutSchedule> =
        dao.getAllSchedules().map { it.toDomain() }

    suspend fun savePlan(
        plan: WorkoutPlan,
        assignedWeekdays: List<Int>? = null,
        bypassFreeLimit: Boolean = false
    ): DomainResult<WorkoutPlan> {
        val cleanName = plan.name.trim()
        if (cleanName.isEmpty()) {
            return DomainResult.Failure(DomainError.ValidationError("name", "Routine name is required"))
        }
        if (plan.exercises.isEmpty()) {
            return DomainResult.Failure(DomainError.ValidationError("exercises", "Add at least one exercise to save"))
        }
        val isNew = dao.getPlanById(plan.id) == null
        if (isNew && !bypassFreeLimit) {
            val tier = entitlementProvider.getCurrentTier()
            val activeCount = dao.countActivePlans()
            if (tier == EntitlementTier.FREE && activeCount >= LocalPlayBillingEntitlementProvider.FREE_MAX_ACTIVE_ROUTINES) {
                return DomainResult.Failure(
                    DomainError.LimitExceeded(
                        LocalPlayBillingEntitlementProvider.FREE_MAX_ACTIVE_ROUTINES,
                        "Free plan includes up to ${LocalPlayBillingEntitlementProvider.FREE_MAX_ACTIVE_ROUTINES} active custom routines. Upgrade to GymLedger Pro for unlimited routines."
                    )
                )
            }
        }

        val now = System.currentTimeMillis()
        val planId = plan.id.ifBlank { UUID.randomUUID().toString() }
        val normalizedExercises = plan.exercises.mapIndexed { idx, ex ->
            ex.copy(
                id = ex.id.ifBlank { UUID.randomUUID().toString() },
                planId = planId,
                orderIndex = idx,
                targetSets = ex.targetSets.coerceAtLeast(1),
                targetRepMin = ex.targetRepMin.coerceAtLeast(1),
                targetRepMax = ex.targetRepMax.coerceAtLeast(ex.targetRepMin.coerceAtLeast(1))
            )
        }
        val entity = WorkoutPlanEntity(
            id = planId,
            name = cleanName.take(80),
            splitType = plan.splitType.name,
            notes = plan.notes?.trim()?.take(1000),
            isArchived = false,
            createdAt = if (isNew) now else plan.createdAt,
            updatedAt = now
        )

        db.withTransaction {
            if (isNew) dao.upsertPlan(entity) else dao.updatePlan(entity)
            dao.deleteExercisesForPlan(planId)
            dao.upsertPlanExercises(normalizedExercises.map { it.toEntity() })
            if (assignedWeekdays != null) {
                dao.deleteSchedulesForPlan(planId)
                val scheds = assignedWeekdays.distinct().filter { it in 1..7 }.map { dow ->
                    WorkoutScheduleEntity(
                        id = UUID.randomUUID().toString(),
                        planId = planId,
                        scheduleMode = ScheduleMode.WEEKDAY.name,
                        dayOfWeek = dow,
                        rotationOrder = null,
                        isActive = true
                    )
                }
                if (scheds.isNotEmpty()) {
                    dao.upsertSchedules(scheds)
                }
            }
        }

        return DomainResult.Success(entity.toDomain(normalizedExercises.map { it.toEntity() }))
    }

    suspend fun duplicatePlan(planId: String, newName: String? = null): DomainResult<WorkoutPlan> {
        val original = getPlanById(planId)
            ?: return DomainResult.Failure(DomainError.NotFound("WorkoutPlan", planId))
        val newId = UUID.randomUUID().toString()
        val copy = original.copy(
            id = newId,
            name = newName?.trim()?.takeIf { it.isNotEmpty() } ?: "${original.name} (Copy)",
            exercises = original.exercises.mapIndexed { idx, ex ->
                ex.copy(id = UUID.randomUUID().toString(), planId = newId, orderIndex = idx)
            }
        )
        return savePlan(copy)
    }

    suspend fun deletePlan(planId: String) {
        dao.deletePlan(planId)
    }

    suspend fun saveWeekdaySchedules(dayToPlanId: Map<Int, String?>) {
        db.withTransaction {
            dao.deleteSchedulesByMode(ScheduleMode.WEEKDAY.name)
            val entries = dayToPlanId.entries.mapNotNull { (day, planId) ->
                if (planId == null || day !in 1..7) null
                else WorkoutScheduleEntity(
                    id = UUID.randomUUID().toString(),
                    planId = planId,
                    scheduleMode = ScheduleMode.WEEKDAY.name,
                    dayOfWeek = day,
                    rotationOrder = null,
                    isActive = true
                )
            }
            if (entries.isNotEmpty()) dao.upsertSchedules(entries)
        }
    }

    suspend fun saveRotationSchedules(orderedPlanIds: List<String>) {
        db.withTransaction {
            dao.deleteSchedulesByMode(ScheduleMode.ROTATION.name)
            val entries = orderedPlanIds.mapIndexed { idx, planId ->
                WorkoutScheduleEntity(
                    id = UUID.randomUUID().toString(),
                    planId = planId,
                    scheduleMode = ScheduleMode.ROTATION.name,
                    dayOfWeek = null,
                    rotationOrder = idx + 1,
                    isActive = true
                )
            }
            if (entries.isNotEmpty()) dao.upsertSchedules(entries)
        }
    }

    suspend fun cloneStarterSplit(bundle: StarterSplitBundle): List<WorkoutPlan> {
        val created = mutableListOf<WorkoutPlan>()
        for (spec in bundle.plans) {
            val plan = buildPlanFromSpec(spec)
            val res = savePlan(
                plan = plan,
                assignedWeekdays = spec.dayOfWeek?.let { listOf(it) },
                bypassFreeLimit = true
            )
            if (res is DomainResult.Success) created.add(res.data)
        }
        return created
    }

    suspend fun cloneSingleStarterPlan(spec: StarterPlanSpec): DomainResult<WorkoutPlan> {
        return savePlan(
            plan = buildPlanFromSpec(spec),
            assignedWeekdays = spec.dayOfWeek?.let { listOf(it) },
            bypassFreeLimit = false
        )
    }

    private fun buildPlanFromSpec(spec: StarterPlanSpec): WorkoutPlan {
        val planId = UUID.randomUUID().toString()
        return WorkoutPlan(
            id = planId,
            name = spec.name,
            splitType = spec.splitType,
            notes = spec.notes,
            exercises = spec.exercises.mapIndexed { idx, e ->
                WorkoutPlanExercise(
                    id = UUID.randomUUID().toString(),
                    planId = planId,
                    exerciseId = e.exerciseId,
                    orderIndex = idx,
                    targetSets = e.targetSets,
                    targetRepMin = e.targetRepMin,
                    targetRepMax = e.targetRepMax,
                    targetWeightKg = null,
                    restSecOverride = e.restSecOverride,
                    notes = null
                )
            }
        )
    }

    private fun WorkoutPlanEntity.toDomain(exercises: List<WorkoutPlanExerciseEntity>): WorkoutPlan {
        val split = runCatching { SplitType.valueOf(splitType) }.getOrDefault(SplitType.CUSTOM)
        return WorkoutPlan(
            id = id,
            name = name,
            splitType = split,
            notes = notes,
            isArchived = isArchived,
            createdAt = createdAt,
            updatedAt = updatedAt,
            exercises = exercises.sortedBy { it.orderIndex }.map { pe ->
                WorkoutPlanExercise(
                    id = pe.id,
                    planId = pe.planId,
                    exerciseId = pe.exerciseId,
                    orderIndex = pe.orderIndex,
                    targetSets = pe.targetSets,
                    targetRepMin = pe.targetRepMin,
                    targetRepMax = pe.targetRepMax,
                    targetWeightKg = pe.targetWeightKg,
                    restSecOverride = pe.restSecOverride,
                    notes = pe.notes
                )
            }
        )
    }

    private fun WorkoutPlanExercise.toEntity(): WorkoutPlanExerciseEntity = WorkoutPlanExerciseEntity(
        id = id,
        planId = planId,
        exerciseId = exerciseId,
        orderIndex = orderIndex,
        targetSets = targetSets,
        targetRepMin = targetRepMin,
        targetRepMax = targetRepMax,
        targetWeightKg = targetWeightKg,
        restSecOverride = restSecOverride,
        notes = notes
    )

    private fun WorkoutScheduleEntity.toDomain(): WorkoutSchedule {
        val mode = runCatching { ScheduleMode.valueOf(scheduleMode) }.getOrDefault(ScheduleMode.WEEKDAY)
        return WorkoutSchedule(id, planId, mode, dayOfWeek, rotationOrder, isActive)
    }
}
