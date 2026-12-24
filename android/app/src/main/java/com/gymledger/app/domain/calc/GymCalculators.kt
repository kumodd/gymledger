package com.gymledger.app.domain.calc

import com.gymledger.app.domain.model.BmiResult
import com.gymledger.app.domain.model.BodyMeasurement
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.E1rmResult
import com.gymledger.app.domain.model.PlateCalculationResult
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.VolumeCalculationResult
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutSet
import kotlin.math.abs
import kotlin.math.roundToLong

object GymCalculators {
    const val KG_TO_LB: Double = 2.20462
    const val LB_TO_KG: Double = 0.453592
    const val CM_TO_IN: Double = 0.393701
    const val IN_TO_CM: Double = 2.54
    const val MAX_WEIGHT_KG: Double = 2000.0
    const val MAX_REPS: Int = 500

    fun roundDecimals(value: Double, decimals: Int): Double {
        if (!value.isFinite()) return 0.0
        var factor = 1.0
        repeat(decimals) { factor *= 10.0 }
        return (value * factor).roundToLong() / factor
    }

    fun round2(value: Double): Double = roundDecimals(value, 2)
    fun round4(value: Double): Double = roundDecimals(value, 4)

    fun toCanonicalKg(enteredWeight: Double, unit: WeightUnit): Double {
        if (!enteredWeight.isFinite() || enteredWeight < 0.0) return 0.0
        return when (unit) {
            WeightUnit.KG -> round4(enteredWeight)
            WeightUnit.LB -> round4(enteredWeight * LB_TO_KG)
        }
    }

    /**
     * ADR-001 / GTV-09: Returns exact enteredWeight when displayUnit matches enteredUnit
     * to prevent floating-point rounding drift.
     */
    fun displayWeight(
        weightKg: Double,
        enteredWeight: Double,
        enteredUnit: WeightUnit,
        displayUnit: WeightUnit
    ): Double {
        if (displayUnit == enteredUnit) return round2(enteredWeight)
        return when (displayUnit) {
            WeightUnit.KG -> round2(weightKg)
            WeightUnit.LB -> round2(weightKg * KG_TO_LB)
        }
    }

    fun kgToUnit(weightKg: Double, targetUnit: WeightUnit): Double {
        return when (targetUnit) {
            WeightUnit.KG -> round2(weightKg)
            WeightUnit.LB -> round2(weightKg * KG_TO_LB)
        }
    }

    fun formatWeight(value: Double): String {
        val r = round2(value)
        return if (abs(r - r.toLong()) < 1e-6) {
            r.toLong().toString()
        } else {
            val s = "%.2f".format(java.util.Locale.US, r).trimEnd('0').trimEnd('.')
            s
        }
    }

    fun formatVolume(volumeKg: Double, displayUnit: WeightUnit): String {
        val v = if (displayUnit == WeightUnit.KG) round2(volumeKg) else round2(volumeKg * KG_TO_LB)
        val unitLabel = if (displayUnit == WeightUnit.KG) "kg" else "lb"
        val nf = java.text.NumberFormat.getNumberInstance(java.util.Locale.US)
        nf.maximumFractionDigits = if (abs(v - v.toLong()) < 1e-6) 0 else 1
        return "${nf.format(v)} $unitLabel"
    }

    fun convertWeight(value: Double, from: WeightUnit, to: WeightUnit): DomainResult<Double> {
        if (!value.isFinite() || value < 0.0) {
            return DomainResult.Failure(
                DomainError.ValidationError("weight", "Weight must be a non-negative number")
            )
        }
        val result = when {
            from == to -> round2(value)
            from == WeightUnit.KG && to == WeightUnit.LB -> round2(value * KG_TO_LB)
            else -> round2(value * LB_TO_KG)
        }
        return DomainResult.Success(result)
    }

    /**
     * Epley 1RM formula (LLD §5.3):
     * reps == 1 -> exact weight
     * reps in 2..30 -> round2(weight * (1 + reps / 30.0))
     * high-rep warning when reps > 10; PR eligible when reps in 1..12.
     */
    fun calculateEpley1RM(weight: Double, reps: Int): DomainResult<E1rmResult> {
        if (!weight.isFinite() || weight <= 0.0) {
            return DomainResult.Failure(
                DomainError.ValidationError("weight", "Weight must be greater than 0")
            )
        }
        if (reps !in 1..30) {
            return DomainResult.Failure(
                DomainError.ValidationError("reps", "Reps must be between 1 and 30")
            )
        }
        val e1rm = if (reps == 1) round2(weight) else round2(weight * (1.0 + reps / 30.0))
        return DomainResult.Success(
            E1rmResult(
                e1rm = e1rm,
                isHighRepWarning = reps > 10,
                isPrEligible = reps in 1..12
            )
        )
    }

    /**
     * Greedy barbell plate calculator (LLD §5.4).
     */
    fun calculateBarbellPlates(
        targetWeight: Double,
        barWeight: Double,
        availablePlates: List<Double>,
        platePairCounts: Map<Double, Int>? = null
    ): DomainResult<PlateCalculationResult> {
        if (!barWeight.isFinite() || barWeight <= 0.0) {
            return DomainResult.Failure(
                DomainError.ValidationError("barWeight", "Bar weight must be greater than 0")
            )
        }
        if (!targetWeight.isFinite() || targetWeight <= 0.0) {
            return DomainResult.Failure(
                DomainError.ValidationError("targetWeight", "Target weight must be greater than 0")
            )
        }
        if (targetWeight < barWeight) {
            return DomainResult.Failure(
                DomainError.ValidationError("targetWeight", "Target weight cannot be less than barbell weight")
            )
        }
        val sortedPlates = availablePlates.filter { it.isFinite() && it > 0.0 }.distinct().sortedDescending()
        val perSideTarget = (targetWeight - barWeight) / 2.0
        var remaining = perSideTarget
        val platesPerSide = mutableListOf<Double>()

        for (plate in sortedPlates) {
            val maxPairs = platePairCounts?.get(plate) ?: Int.MAX_VALUE
            var used = 0
            while (remaining + 1e-6 >= plate && used < maxPairs) {
                platesPerSide.add(plate)
                remaining -= plate
                used++
            }
        }
        val achieved = round2(barWeight + 2.0 * platesPerSide.sum())
        val remainderTotal = round2(targetWeight - achieved)
        val isExact = abs(targetWeight - achieved) < 0.01

        return DomainResult.Success(
            PlateCalculationResult(
                platesPerSide = platesPerSide,
                achievedWeight = achieved,
                remainderTotal = remainderTotal,
                isExact = isExact
            )
        )
    }

    fun calculateAdHocVolume(sets: Int, reps: Int, weight: Double): DomainResult<Double> {
        if (sets <= 0) {
            return DomainResult.Failure(DomainError.ValidationError("sets", "Sets must be greater than 0"))
        }
        if (reps <= 0) {
            return DomainResult.Failure(DomainError.ValidationError("reps", "Reps must be greater than 0"))
        }
        if (!weight.isFinite() || weight <= 0.0) {
            return DomainResult.Failure(DomainError.ValidationError("weight", "Weight must be greater than 0"))
        }
        return DomainResult.Success(round2(sets * reps * weight))
    }

    /**
     * Workout volume & working set summary calculation (LLD §5.2, GTV-01).
     */
    fun computeSessionVolume(sets: List<WorkoutSet>): VolumeCalculationResult {
        var totalVolumeKg = 0.0
        var completedWorkingSets = 0
        var totalWorkingReps = 0
        var warmupSetsCount = 0
        var skippedSetsCount = 0
        var bodyweightWorkingSetsCount = 0

        for (s in sets) {
            when {
                s.status == SetStatus.SKIPPED -> skippedSetsCount++
                s.setType == SetType.WARMUP -> {
                    if (s.status == SetStatus.COMPLETED) warmupSetsCount++
                }
                s.status == SetStatus.COMPLETED && s.setType == SetType.WORKING -> {
                    if (s.reps > 0) {
                        completedWorkingSets++
                        totalWorkingReps += s.reps
                        if (s.weightKg > 0.0) {
                            totalVolumeKg += s.weightKg * s.reps
                        } else {
                            bodyweightWorkingSetsCount++
                        }
                    }
                }
            }
        }

        return VolumeCalculationResult(
            totalVolumeKg = round2(totalVolumeKg),
            completedWorkingSets = completedWorkingSets,
            totalWorkingReps = totalWorkingReps,
            warmupSetsCount = warmupSetsCount,
            skippedSetsCount = skippedSetsCount,
            bodyweightWorkingSetsCount = bodyweightWorkingSetsCount
        )
    }

    fun validateSetInput(weight: Double, reps: Int, rpe: Double?, rir: Int?): DomainError.ValidationError? {
        if (!weight.isFinite() || weight < 0.0 || weight > MAX_WEIGHT_KG) {
            return DomainError.ValidationError("weight", "Weight must be between 0 and $MAX_WEIGHT_KG kg")
        }
        if (reps < 0 || reps > MAX_REPS) {
            return DomainError.ValidationError("reps", "Reps must be between 0 and $MAX_REPS")
        }
        if (rpe != null && (rpe < 6.0 || rpe > 10.0 || abs((rpe * 2.0) - (rpe * 2.0).roundToLong()) > 1e-4)) {
            return DomainError.ValidationError("rpe", "RPE must be between 6.0 and 10.0 in 0.5 increments")
        }
        if (rir != null && rir !in 0..5) {
            return DomainError.ValidationError("rir", "RIR must be between 0 and 5")
        }
        return null
    }

    // ---- Body Metrics / Height / Length / BMI Helpers ----

    fun cmToInches(cm: Double): Double = round2(cm * CM_TO_IN)

    fun inchesToCm(inches: Double): Double = round2(inches * IN_TO_CM)

    fun cmToFeetInches(cm: Double): Pair<Int, Double> {
        val totalInches = cm * CM_TO_IN
        val feet = (totalInches / 12.0).toInt()
        val inches = roundDecimals(totalInches - feet * 12.0, 1)
        return if (inches >= 12.0) (feet + 1) to 0.0 else feet to inches
    }

    fun feetInchesToCm(feet: Int, inches: Double): Double {
        return round2((feet * 12.0 + inches) * IN_TO_CM)
    }

    fun formatHeight(heightCm: Double, unit: WeightUnit): String {
        return when (unit) {
            WeightUnit.KG -> "${formatWeight(heightCm)} cm"
            WeightUnit.LB -> {
                val (ft, inch) = cmToFeetInches(heightCm)
                val inStr = if (abs(inch - inch.toLong()) < 1e-6) inch.toLong().toString() else "%.1f".format(java.util.Locale.US, inch)
                "$ft' $inStr\""
            }
        }
    }

    fun formatLength(cm: Double, unit: WeightUnit): String {
        return when (unit) {
            WeightUnit.KG -> "${formatWeight(cm)} cm"
            WeightUnit.LB -> "${formatWeight(cmToInches(cm))} in"
        }
    }

    /**
     * Standard BMI formula: weightKg / (heightM * heightM).
     * Non-medical mathematical ratio — does not distinguish muscle mass from body fat.
     */
    fun calculateBmi(weightKg: Double?, heightCm: Double?): BmiResult? {
        if (weightKg == null || heightCm == null) return null
        if (!weightKg.isFinite() || !heightCm.isFinite()) return null
        if (weightKg <= 0.0 || heightCm !in 50.0..280.0) return null
        val heightM = heightCm / 100.0
        val bmi = roundDecimals(weightKg / (heightM * heightM), 1)
        val category = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        return BmiResult(bmi = bmi, category = category)
    }

    fun validateBodySpecs(
        age: Int?,
        heightCm: Double?,
        targetWeightKg: Double?
    ): DomainError.ValidationError? {
        if (age != null && age !in 10..120) {
            return DomainError.ValidationError("age", "Age must be between 10 and 120 years.")
        }
        if (heightCm != null && (!heightCm.isFinite() || heightCm !in 50.0..280.0)) {
            return DomainError.ValidationError("heightCm", "Height must be between 50 and 280 cm.")
        }
        if (targetWeightKg != null && (!targetWeightKg.isFinite() || targetWeightKg !in 20.0..500.0)) {
            return DomainError.ValidationError("targetWeightKg", "Target weight must be between 20 and 500 kg.")
        }
        return null
    }

    fun validateBodyMeasurement(m: BodyMeasurement): DomainError.ValidationError? {
        val hasAnyMetric = m.weightKg != null || m.heightCm != null || m.bodyFatPct != null ||
            m.chestCm != null || m.waistCm != null || m.hipsCm != null || m.armsCm != null || m.thighsCm != null
        if (!hasAnyMetric) {
            return DomainError.ValidationError("measurement", "Enter at least one body measurement.")
        }
        if (m.weightKg != null && (!m.weightKg.isFinite() || m.weightKg !in 20.0..500.0)) {
            return DomainError.ValidationError("weightKg", "Body weight must be between 20 and 500 kg.")
        }
        if (m.enteredWeight != null && (!m.enteredWeight.isFinite() || m.enteredWeight < 0.0)) {
            return DomainError.ValidationError("enteredWeight", "Entered weight must be a valid non-negative number.")
        }
        if (m.heightCm != null && (!m.heightCm.isFinite() || m.heightCm !in 50.0..280.0)) {
            return DomainError.ValidationError("heightCm", "Height must be between 50 and 280 cm.")
        }
        if (m.bodyFatPct != null && (!m.bodyFatPct.isFinite() || m.bodyFatPct !in 2.0..70.0)) {
            return DomainError.ValidationError("bodyFatPct", "Body fat % must be between 2% and 70%.")
        }
        val circs = listOf(
            "chestCm" to m.chestCm,
            "waistCm" to m.waistCm,
            "hipsCm" to m.hipsCm,
            "armsCm" to m.armsCm,
            "thighsCm" to m.thighsCm
        )
        for ((field, value) in circs) {
            if (value != null && (!value.isFinite() || value !in 10.0..300.0)) {
                return DomainError.ValidationError(field, "Circumference must be between 10 and 300 cm.")
            }
        }
        return null
    }
}
