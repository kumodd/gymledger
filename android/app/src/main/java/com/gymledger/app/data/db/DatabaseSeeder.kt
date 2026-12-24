package com.gymledger.app.data.db

import android.content.Context
import androidx.room.withTransaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class SeedFile(
    val seedVersion: Int,
    val muscleGroups: List<SeedMuscleGroup>,
    val equipment: List<SeedEquipment>,
    val exercises: List<SeedExercise>
)

@Serializable
private data class SeedMuscleGroup(val id: String, val name: String, val category: String)

@Serializable
private data class SeedEquipment(val id: String, val name: String)

@Serializable
private data class SeedExercise(
    val id: String,
    val name: String,
    val category: String,
    val primaryMuscleId: String,
    val secondaryMuscleIds: List<String> = emptyList(),
    val equipmentId: String,
    val exerciseType: String,
    val startingPosition: String? = null,
    val executionSteps: List<String> = emptyList(),
    val commonMistakes: List<String> = emptyList(),
    val suggestedRepMin: Int? = 8,
    val suggestedRepMax: Int? = 12,
    val alternativeIds: List<String> = emptyList()
)

object DatabaseSeeder {
    const val CURRENT_SEED_VERSION = 1
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Idempotently seeds the bundled 110+ exercise library in strict FK order.
     */
    suspend fun seedIfNeeded(context: Context, db: GymLedgerDatabase) {
        val raw = context.assets.open("seed_exercises_v1.json").bufferedReader().use { it.readText() }
        val seed = json.decodeFromString<SeedFile>(raw)
        val dao = db.exerciseDao()

        db.withTransaction {
            dao.insertMuscleGroups(
                seed.muscleGroups.map { MuscleGroupEntity(it.id, it.name, it.category) }
            )
            dao.insertEquipment(
                seed.equipment.map { EquipmentEntity(it.id, it.name) }
            )
            dao.insertExercisesIgnore(
                seed.exercises.map { ex ->
                    ExerciseEntity(
                        id = ex.id,
                        name = ex.name,
                        category = ex.category,
                        primaryMuscleId = ex.primaryMuscleId,
                        equipmentId = ex.equipmentId,
                        exerciseType = ex.exerciseType,
                        startingPosition = ex.startingPosition,
                        executionStepsJson = json.encodeToString(ex.executionSteps),
                        commonMistakesJson = json.encodeToString(ex.commonMistakes),
                        suggestedRepMin = ex.suggestedRepMin,
                        suggestedRepMax = ex.suggestedRepMax,
                        isCustom = false,
                        isArchived = false,
                        customRestSec = null
                    )
                }
            )
            val secondaryRows = seed.exercises.flatMap { ex ->
                ex.secondaryMuscleIds.map { mgId -> ExerciseSecondaryMuscleEntity(ex.id, mgId) }
            }
            dao.insertSecondaryMusclesIgnore(secondaryRows)

            val altRows = seed.exercises.flatMap { ex ->
                ex.alternativeIds.map { altId -> ExerciseAlternativeEntity(ex.id, altId) }
            }
            dao.insertAlternativesIgnore(altRows)
        }
    }
}
