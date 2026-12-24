package com.gymledger.app.domain.engine

import com.gymledger.app.domain.model.SplitType

data class TemplateExerciseSpec(
    val exerciseId: String,
    val targetSets: Int,
    val targetRepMin: Int,
    val targetRepMax: Int,
    val restSecOverride: Int? = null
)

data class StarterPlanSpec(
    val name: String,
    val splitType: SplitType,
    val dayOfWeek: Int?, // 1=Mon..7=Sun
    val notes: String,
    val exercises: List<TemplateExerciseSpec>
)

data class StarterSplitBundle(
    val id: String,
    val title: String,
    val subtitle: String,
    val splitType: SplitType,
    val plans: List<StarterPlanSpec>
)

object StarterTemplates {
    val allSplits: List<StarterSplitBundle> = listOf(
        StarterSplitBundle(
            id = "split_ppl",
            title = "Push / Pull / Legs",
            subtitle = "3 or 6 days/week • Balanced hypertrophy & strength",
            splitType = SplitType.PPL,
            plans = listOf(
                StarterPlanSpec(
                    name = "Push Day",
                    splitType = SplitType.PPL,
                    dayOfWeek = 1,
                    notes = "Chest, shoulders, and triceps focus.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_bb_bench", 3, 6, 10, 120),
                        TemplateExerciseSpec("ex_incline_db_press", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_db_shoulder_press", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_db_lateral_raise", 3, 12, 15, 60),
                        TemplateExerciseSpec("ex_tricep_rope_pushdown", 3, 10, 15, 60)
                    )
                ),
                StarterPlanSpec(
                    name = "Pull Day",
                    splitType = SplitType.PPL,
                    dayOfWeek = 3,
                    notes = "Back, rear delts, and biceps focus.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_lat_pulldown", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_seated_cable_row", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_one_arm_db_row", 3, 10, 12, 90),
                        TemplateExerciseSpec("ex_face_pull", 3, 12, 15, 60),
                        TemplateExerciseSpec("ex_db_curl", 3, 10, 12, 60)
                    )
                ),
                StarterPlanSpec(
                    name = "Leg Day",
                    splitType = SplitType.PPL,
                    dayOfWeek = 5,
                    notes = "Quads, hamstrings, glutes, and calves.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_bb_squat", 3, 6, 10, 180),
                        TemplateExerciseSpec("ex_rdl", 3, 8, 12, 120),
                        TemplateExerciseSpec("ex_leg_press", 3, 10, 12, 90),
                        TemplateExerciseSpec("ex_lying_leg_curl", 3, 10, 15, 60),
                        TemplateExerciseSpec("ex_standing_calf_raise", 3, 12, 20, 60)
                    )
                )
            )
        ),
        StarterSplitBundle(
            id = "split_upper_lower",
            title = "Upper / Lower",
            subtitle = "4 days/week • High frequency balanced split",
            splitType = SplitType.UPPER_LOWER,
            plans = listOf(
                StarterPlanSpec(
                    name = "Upper Body A",
                    splitType = SplitType.UPPER_LOWER,
                    dayOfWeek = 1,
                    notes = "Horizontal push/pull strength emphasis.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_bb_bench", 3, 6, 10, 120),
                        TemplateExerciseSpec("ex_seated_cable_row", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_db_shoulder_press", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_lat_pulldown", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_db_lateral_raise", 3, 12, 15, 60)
                    )
                ),
                StarterPlanSpec(
                    name = "Lower Body A",
                    splitType = SplitType.UPPER_LOWER,
                    dayOfWeek = 2,
                    notes = "Squat-focused lower session.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_bb_squat", 3, 5, 8, 180),
                        TemplateExerciseSpec("ex_rdl", 3, 8, 12, 120),
                        TemplateExerciseSpec("ex_leg_extension", 3, 10, 15, 60),
                        TemplateExerciseSpec("ex_lying_leg_curl", 3, 10, 15, 60),
                        TemplateExerciseSpec("ex_standing_calf_raise", 3, 12, 20, 60)
                    )
                ),
                StarterPlanSpec(
                    name = "Upper Body B",
                    splitType = SplitType.UPPER_LOWER,
                    dayOfWeek = 4,
                    notes = "Incline push and vertical pull focus.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_incline_db_press", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_one_arm_db_row", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_ohp", 3, 6, 10, 120),
                        TemplateExerciseSpec("ex_ez_curl", 3, 10, 12, 60),
                        TemplateExerciseSpec("ex_tricep_rope_pushdown", 3, 10, 15, 60)
                    )
                )
            )
        ),
        StarterSplitBundle(
            id = "split_full_body",
            title = "Full Body",
            subtitle = "3 days/week • Ideal for beginners & busy schedules",
            splitType = SplitType.FULL_BODY,
            plans = listOf(
                StarterPlanSpec(
                    name = "Full Body A",
                    splitType = SplitType.FULL_BODY,
                    dayOfWeek = 1,
                    notes = "Foundational compound movements.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_bb_squat", 3, 6, 10, 180),
                        TemplateExerciseSpec("ex_bb_bench", 3, 8, 12, 120),
                        TemplateExerciseSpec("ex_lat_pulldown", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_db_lateral_raise", 3, 12, 15, 60),
                        TemplateExerciseSpec("ex_plank", 3, 30, 60, 60)
                    )
                ),
                StarterPlanSpec(
                    name = "Full Body B",
                    splitType = SplitType.FULL_BODY,
                    dayOfWeek = 3,
                    notes = "Hinge and overhead press focus.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_bb_deadlift", 3, 5, 8, 180),
                        TemplateExerciseSpec("ex_ohp", 3, 6, 10, 120),
                        TemplateExerciseSpec("ex_seated_cable_row", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_goblet_squat", 3, 10, 12, 90),
                        TemplateExerciseSpec("ex_db_curl", 2, 10, 12, 60)
                    )
                ),
                StarterPlanSpec(
                    name = "Full Body C",
                    splitType = SplitType.FULL_BODY,
                    dayOfWeek = 5,
                    notes = "Dumbbell unilateral & hypertrophy balance.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_leg_press", 3, 10, 12, 90),
                        TemplateExerciseSpec("ex_incline_db_press", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_one_arm_db_row", 3, 10, 12, 90),
                        TemplateExerciseSpec("ex_db_rdl", 3, 10, 12, 90),
                        TemplateExerciseSpec("ex_tricep_rope_pushdown", 2, 12, 15, 60)
                    )
                )
            )
        ),
        StarterSplitBundle(
            id = "split_bro",
            title = "Bro Split (5-Day)",
            subtitle = "1 major muscle group per day",
            splitType = SplitType.BRO_SPLIT,
            plans = listOf(
                StarterPlanSpec(
                    name = "Chest Day",
                    splitType = SplitType.BRO_SPLIT,
                    dayOfWeek = 1,
                    notes = "Focused chest hypertrophy session.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_bb_bench", 4, 6, 10, 120),
                        TemplateExerciseSpec("ex_incline_db_press", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_cable_fly", 3, 12, 15, 60),
                        TemplateExerciseSpec("ex_chest_dip", 3, 8, 12, 90)
                    )
                ),
                StarterPlanSpec(
                    name = "Back Day",
                    splitType = SplitType.BRO_SPLIT,
                    dayOfWeek = 2,
                    notes = "Vertical and horizontal back thickness.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_lat_pulldown", 4, 8, 12, 90),
                        TemplateExerciseSpec("ex_bb_row", 3, 6, 10, 120),
                        TemplateExerciseSpec("ex_seated_cable_row", 3, 10, 12, 90),
                        TemplateExerciseSpec("ex_face_pull", 3, 12, 15, 60)
                    )
                ),
                StarterPlanSpec(
                    name = "Shoulders & Arms",
                    splitType = SplitType.BRO_SPLIT,
                    dayOfWeek = 4,
                    notes = "Delts, biceps, and triceps isolation.",
                    exercises = listOf(
                        TemplateExerciseSpec("ex_db_shoulder_press", 3, 8, 12, 90),
                        TemplateExerciseSpec("ex_db_lateral_raise", 4, 12, 15, 60),
                        TemplateExerciseSpec("ex_bb_curl", 3, 8, 12, 60),
                        TemplateExerciseSpec("ex_tricep_rope_pushdown", 3, 10, 15, 60)
                    )
                )
            )
        )
    )
}
