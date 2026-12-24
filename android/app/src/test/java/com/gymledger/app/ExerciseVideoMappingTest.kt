package com.gymledger.app

import com.gymledger.app.data.media.ExerciseVideoCatalog
import com.gymledger.app.domain.model.ExerciseCategory
import com.gymledger.app.domain.model.ExerciseLibraryState
import com.gymledger.app.domain.model.ExerciseSortOrder
import com.gymledger.app.domain.model.ExerciseType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

@Serializable
private data class SeedCheckRoot(val exercises: List<SeedCheckExercise>)

@Serializable
private data class SeedCheckExercise(val id: String, val videoFile: String? = null)

class ExerciseVideoMappingTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun seedJsonAndCatalogMatch1To1_69Mapped_41Placeholder() {
        val seedFile = File("src/main/assets/seed_exercises_v1.json")
        assertTrue("Expected seed_exercises_v1.json at ${seedFile.absolutePath}", seedFile.exists())
        val parsed = json.decodeFromString<SeedCheckRoot>(seedFile.readText())
        assertEquals(110, parsed.exercises.size)

        val mappedInJson = parsed.exercises.filter { it.videoFile != null }
        val missingInJson = parsed.exercises.filter { it.videoFile == null }
        assertEquals(69, mappedInJson.size)
        assertEquals(41, missingInJson.size)
        assertEquals(67, mappedInJson.mapNotNull { it.videoFile }.distinct().size)

        assertEquals(mappedInJson.associate { it.id to it.videoFile!! }, ExerciseVideoCatalog.videoFileByExerciseId)
        mappedInJson.forEach { ex ->
            assertTrue("Expected .mp4 for ${ex.id}", ex.videoFile!!.endsWith(".mp4"))
        }
    }

    @Test
    fun exerciseLibraryState_roundTripsJson_andCountsActiveFilters() {
        val defaults = ExerciseLibraryState()
        assertEquals(0, defaults.activeFilterCount)
        assertFalse(defaults.hasActiveFilter)

        val state = ExerciseLibraryState(
            query = "bench",
            selectedCategory = ExerciseCategory.CHEST,
            selectedEquipmentId = "eq_dumbbell",
            selectedType = ExerciseType.COMPOUND,
            onlyWithVideo = true,
            onlyCustom = false,
            showArchived = false,
            viewMode = 1,
            sortOrder = ExerciseSortOrder.VIDEO_FIRST,
            filtersExpanded = false,
            collapsedCategories = setOf(ExerciseCategory.CHEST, ExerciseCategory.CORE)
        )
        assertEquals(5, state.activeFilterCount)
        assertTrue(state.hasActiveFilter)

        val encoded = json.encodeToString(state)
        val decoded = json.decodeFromString<ExerciseLibraryState>(encoded)
        assertEquals(state, decoded)
    }
}
