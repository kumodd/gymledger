package com.gymledger.app.data.repo

import androidx.room.withTransaction
import com.gymledger.app.data.db.EquipmentEntity
import com.gymledger.app.data.db.ExerciseAlternativeEntity
import com.gymledger.app.data.db.ExerciseEntity
import com.gymledger.app.data.db.ExerciseNoteEntity
import com.gymledger.app.data.db.ExerciseSecondaryMuscleEntity
import com.gymledger.app.data.db.GymLedgerDatabase
import com.gymledger.app.data.db.MuscleGroupEntity
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.Equipment
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.domain.model.ExerciseCategory
import com.gymledger.app.domain.model.ExerciseNote
import com.gymledger.app.domain.model.ExerciseType
import com.gymledger.app.domain.model.MuscleGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class ExerciseRepository(private val db: GymLedgerDatabase) {
    private val dao = db.exerciseDao()
    private val json = Json { ignoreUnknownKeys = true }

    val muscleGroupsFlow: Flow<List<MuscleGroup>> = dao.observeMuscleGroups().map { list ->
        list.map { MuscleGroup(it.id, it.name, it.category) }
    }

    val equipmentFlow: Flow<List<Equipment>> = dao.observeEquipment().map { list ->
        list.map { Equipment(it.id, it.name) }
    }

    val exerciseNotesFlow: Flow<Map<String, ExerciseNote>> = dao.observeAllExerciseNotes().map { list ->
        list.associate { it.exerciseId to ExerciseNote(it.id, it.exerciseId, it.content, it.updatedAt) }
    }

    val allExercisesFlow: Flow<List<Exercise>> = combine(
        dao.observeAllExercises(),
        dao.observeMuscleGroups(),
        dao.observeEquipment()
    ) { entities, _, _ ->
        val secMap = dao.getAllSecondaryMuscles().groupBy({ it.exerciseId }, { it.muscleGroupId })
        val altMap = dao.getAllAlternatives().groupBy({ it.exerciseId }, { it.alternativeId })
        entities.map { it.toDomain(secMap[it.id].orEmpty(), altMap[it.id].orEmpty()) }
    }

    suspend fun getAllExercises(): List<Exercise> {
        val secMap = dao.getAllSecondaryMuscles().groupBy({ it.exerciseId }, { it.muscleGroupId })
        val altMap = dao.getAllAlternatives().groupBy({ it.exerciseId }, { it.alternativeId })
        return dao.getAllExercises().map { it.toDomain(secMap[it.id].orEmpty(), altMap[it.id].orEmpty()) }
    }

    suspend fun getExerciseById(id: String): Exercise? {
        val entity = dao.getExerciseById(id) ?: return null
        val sec = dao.getSecondaryMusclesFor(id)
        val alts = dao.getAlternativesFor(id)
        return entity.toDomain(sec, alts)
    }

    suspend fun getMuscleGroups(): List<MuscleGroup> =
        dao.getAllMuscleGroups().map { MuscleGroup(it.id, it.name, it.category) }

    suspend fun getEquipment(): List<Equipment> =
        dao.getAllEquipment().map { Equipment(it.id, it.name) }

    suspend fun search(
        query: String,
        category: ExerciseCategory? = null,
        equipmentId: String? = null,
        type: ExerciseType? = null,
        includeArchived: Boolean = false
    ): List<Exercise> {
        val q = query.trim().lowercase()
        return getAllExercises().filter { ex ->
            (includeArchived || !ex.isArchived) &&
                (q.isEmpty() || ex.name.lowercase().contains(q)) &&
                (category == null || ex.category == category) &&
                (equipmentId == null || ex.equipmentId == equipmentId) &&
                (type == null || ex.exerciseType == type)
        }
    }

    suspend fun getAlternatives(exerciseId: String, equipmentFilterId: String? = null): List<Exercise> {
        val source = getExerciseById(exerciseId) ?: return emptyList()
        val all = getAllExercises().filter { !it.isArchived && it.id != exerciseId }
        val explicitAlts = all.filter { it.id in source.alternativeIds }
        val samePrimaryFallback = all.filter {
            it.id !in source.alternativeIds &&
                it.primaryMuscleId == source.primaryMuscleId &&
                it.category == source.category
        }
        val combined = explicitAlts + samePrimaryFallback
        return if (equipmentFilterId != null) {
            combined.filter { it.equipmentId == equipmentFilterId }
        } else {
            combined
        }
    }

    suspend fun upsertCustomExercise(exercise: Exercise): DomainResult<Exercise> {
        val cleanName = exercise.name.trim()
        if (cleanName.isEmpty()) {
            return DomainResult.Failure(DomainError.ValidationError("name", "Exercise name is required"))
        }
        val repMin = exercise.suggestedRepMin ?: 8
        val repMax = exercise.suggestedRepMax ?: 12
        if (repMin < 1 || repMax < repMin) {
            return DomainResult.Failure(DomainError.ValidationError("reps", "Rep min must be <= rep max"))
        }
        val normalized = exercise.copy(
            id = exercise.id.ifBlank { "custom_${UUID.randomUUID()}" },
            name = cleanName.take(100),
            suggestedRepMin = repMin,
            suggestedRepMax = repMax,
            isCustom = true
        )
        db.withTransaction {
            if (dao.getExerciseById(normalized.id) != null) dao.updateExercise(normalized.toEntity())
            else dao.upsertExercise(normalized.toEntity())
            dao.deleteSecondaryMusclesFor(normalized.id)
            if (normalized.secondaryMuscleIds.isNotEmpty()) {
                dao.insertSecondaryMusclesIgnore(
                    normalized.secondaryMuscleIds.map { ExerciseSecondaryMuscleEntity(normalized.id, it) }
                )
            }
            dao.deleteAlternativesFor(normalized.id)
            if (normalized.alternativeIds.isNotEmpty()) {
                dao.insertAlternativesIgnore(
                    normalized.alternativeIds.map { ExerciseAlternativeEntity(normalized.id, it) }
                )
            }
        }
        return DomainResult.Success(normalized)
    }

    suspend fun setArchived(exerciseId: String, archived: Boolean) {
        dao.setArchived(exerciseId, archived)
    }

    suspend fun updateCustomRestSec(exerciseId: String, restSec: Int?) {
        dao.updateCustomRestSec(exerciseId, restSec?.coerceIn(10, 600))
    }

    suspend fun saveExerciseNote(exerciseId: String, content: String) {
        val trimmed = content.trim().take(500)
        if (trimmed.isEmpty()) {
            dao.deleteNoteForExercise(exerciseId)
        } else {
            val existing = dao.getNoteForExercise(exerciseId)
            dao.upsertNote(
                ExerciseNoteEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    exerciseId = exerciseId,
                    content = trimmed,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun ExerciseEntity.toDomain(
        secondaryIds: List<String>,
        altIds: List<String>
    ): Exercise {
        val steps = runCatching { json.decodeFromString<List<String>>(executionStepsJson) }.getOrDefault(emptyList())
        val mistakes = runCatching { json.decodeFromString<List<String>>(commonMistakesJson) }.getOrDefault(emptyList())
        val cat = runCatching { ExerciseCategory.valueOf(category) }.getOrDefault(ExerciseCategory.FULL_BODY)
        val type = runCatching { ExerciseType.valueOf(exerciseType) }.getOrDefault(ExerciseType.COMPOUND)
        return Exercise(
            id = id,
            name = name,
            category = cat,
            primaryMuscleId = primaryMuscleId,
            secondaryMuscleIds = secondaryIds,
            equipmentId = equipmentId,
            exerciseType = type,
            startingPosition = startingPosition,
            executionSteps = steps,
            commonMistakes = mistakes,
            suggestedRepMin = suggestedRepMin,
            suggestedRepMax = suggestedRepMax,
            alternativeIds = altIds,
            isCustom = isCustom,
            isArchived = isArchived,
            customRestSec = customRestSec
        )
    }

    private fun Exercise.toEntity(): ExerciseEntity = ExerciseEntity(
        id = id,
        name = name,
        category = category.name,
        primaryMuscleId = primaryMuscleId,
        equipmentId = equipmentId,
        exerciseType = exerciseType.name,
        startingPosition = startingPosition,
        executionStepsJson = json.encodeToString(executionSteps),
        commonMistakesJson = json.encodeToString(commonMistakes),
        suggestedRepMin = suggestedRepMin,
        suggestedRepMax = suggestedRepMax,
        isCustom = isCustom,
        isArchived = isArchived,
        customRestSec = customRestSec
    )
}
