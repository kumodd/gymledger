package com.gymledger.app.data.repo

import com.gymledger.app.data.db.BodyMeasurementEntity
import com.gymledger.app.data.db.GymLedgerDatabase
import com.gymledger.app.data.db.UserProfileEntity
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.engine.BackupSerializer
import com.gymledger.app.domain.model.BodyMeasurement
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.ExperienceLevel
import com.gymledger.app.domain.model.TrainingGoal
import com.gymledger.app.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BodyTrackingRepository(private val db: GymLedgerDatabase) {

    val allMeasurementsFlow: Flow<List<BodyMeasurement>> =
        db.bodyMeasurementDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllMeasurements(): List<BodyMeasurement> =
        db.bodyMeasurementDao().getAll().map { it.toDomain() }

    suspend fun saveMeasurement(measurement: BodyMeasurement): DomainResult<BodyMeasurement> {
        GymCalculators.validateBodyMeasurement(measurement)?.let { err ->
            return DomainResult.Failure(err)
        }
        val clean = measurement.copy(
            notes = measurement.notes?.let { BackupSerializer.sanitizeText(it, 500) }?.takeIf { it.isNotEmpty() }
        )
        val entity = clean.toEntity()
        val existing = db.bodyMeasurementDao().getById(clean.id)
        if (existing == null) {
            db.bodyMeasurementDao().insert(entity)
        } else {
            db.bodyMeasurementDao().update(entity)
        }
        return DomainResult.Success(clean)
    }

    suspend fun deleteMeasurement(id: String) {
        db.bodyMeasurementDao().deleteById(id)
    }

    suspend fun saveBodySpecs(
        age: Int?,
        heightCm: Double?,
        targetWeightKg: Double?,
        displayName: String? = null
    ): DomainResult<Unit> {
        GymCalculators.validateBodySpecs(age, heightCm, targetWeightKg)?.let { err ->
            return DomainResult.Failure(err)
        }
        val existing = db.userProfileDao().getProfile()
        val cleanName = displayName?.let { BackupSerializer.sanitizeText(it, 50) }?.takeIf { it.isNotEmpty() }
        if (existing == null) {
            db.userProfileDao().upsert(
                UserProfileEntity(
                    id = "local_user",
                    displayName = cleanName,
                    experienceLevel = ExperienceLevel.BEGINNER.name,
                    primaryGoal = TrainingGoal.GENERAL.name,
                    weeklyTargetDays = 3,
                    onboardingCompleted = true,
                    createdAt = System.currentTimeMillis(),
                    age = age,
                    heightCm = heightCm,
                    targetWeightKg = targetWeightKg
                )
            )
        } else {
            db.userProfileDao().update(
                existing.copy(
                    displayName = if (displayName != null) cleanName else existing.displayName,
                    age = age,
                    heightCm = heightCm,
                    targetWeightKg = targetWeightKg
                )
            )
        }
        return DomainResult.Success(Unit)
    }

    companion object {
        fun BodyMeasurementEntity.toDomain(): BodyMeasurement = BodyMeasurement(
            id = id,
            recordedAt = recordedAt,
            weightKg = weightKg,
            enteredWeight = enteredWeight,
            enteredUnit = runCatching { WeightUnit.valueOf(enteredUnit) }.getOrDefault(WeightUnit.KG),
            heightCm = heightCm,
            bodyFatPct = bodyFatPct,
            chestCm = chestCm,
            waistCm = waistCm,
            hipsCm = hipsCm,
            armsCm = armsCm,
            thighsCm = thighsCm,
            notes = notes
        )

        fun BodyMeasurement.toEntity(): BodyMeasurementEntity = BodyMeasurementEntity(
            id = id,
            recordedAt = recordedAt,
            weightKg = weightKg,
            enteredWeight = enteredWeight,
            enteredUnit = enteredUnit.name,
            heightCm = heightCm,
            bodyFatPct = bodyFatPct,
            chestCm = chestCm,
            waistCm = waistCm,
            hipsCm = hipsCm,
            armsCm = armsCm,
            thighsCm = thighsCm,
            notes = notes
        )
    }
}
