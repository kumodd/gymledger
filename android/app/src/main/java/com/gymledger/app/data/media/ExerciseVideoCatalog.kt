package com.gymledger.app.data.media

/**
 * Verified 1-to-1 video mapping against CC0 MP4 library:
 * https://github.com/namnq/workout-free-videos/tree/main/media/video
 *
 * 69 / 110 seeded exercises mapped to 67 unique H.264 MP4 files.
 * 41 / 110 exercises have no matching video in the repo and use the offline animated placeholder.
 */
object ExerciseVideoCatalog {
    const val BASE_RAW_URL =
        "https://raw.githubusercontent.com/namnq/workout-free-videos/main/media/video/"

    val videoFileByExerciseId: Map<String, String> = mapOf(
        // CHEST (11 / 14)
        "ex_bb_bench" to "barbell-bench-press.mp4",
        "ex_incline_bb_bench" to "incline-bench-press.mp4",
        "ex_db_bench" to "dumbbell-bench-press.mp4",
        "ex_db_chest_press" to "dumbbell-bench-press.mp4",
        "ex_incline_db_press" to "incline-dumbbell-bench-press.mp4",
        "ex_cable_fly" to "cable-crossovers-bent-over.mp4",
        "ex_cable_fly_high" to "cable-crossovers-bent-over.mp4",
        "ex_pec_deck" to "pec-dec.mp4",
        "ex_db_fly" to "dumbbell-flys.mp4",
        "ex_push_up" to "push-up.mp4",
        "ex_chest_dip" to "chest-dip.mp4",

        // BACK (11 / 13)
        "ex_bb_row" to "bent-over-row.mp4",
        "ex_seated_cable_row" to "seated-cable-row.mp4",
        "ex_one_arm_db_row" to "tripod-dumbbell-row.mp4",
        "ex_lat_pulldown" to "lat-pull-down.mp4",
        "ex_close_grip_pulldown" to "v-bar-pull-down.mp4",
        "ex_pull_up" to "wide-grip-pull-up.mp4",
        "ex_chin_up" to "chin-up.mp4",
        "ex_chest_supported_row" to "machine-row.mp4",
        "ex_tbar_row" to "machine-t-bar-row.mp4",
        "ex_straight_arm_pulldown" to "straight-arm-lat-pull-down.mp4",
        "ex_face_pull" to "cable-face-pull.mp4",

        // SHOULDERS (10 / 12)
        "ex_ohp" to "military-press.mp4",
        "ex_db_shoulder_press" to "seated-dumbbell-press.mp4",
        "ex_arnold_press" to "seated-arnold-press.mp4",
        "ex_db_lateral_raise" to "dumbbell-lateral-raise.mp4",
        "ex_cable_lateral_raise" to "two-arm-cable-lateral-raise.mp4",
        "ex_front_raise" to "dumbbell-front-raise.mp4",
        "ex_rear_delt_fly" to "bent-over-dumbbell-reverse-fly.mp4",
        "ex_reverse_pec_deck" to "machine-reverse-fly.mp4",
        "ex_bb_shrug" to "barbell-shrug.mp4",
        "ex_db_shrug" to "dumbbell-shrug.mp4",

        // BICEPS (8 / 10)
        "ex_bb_curl" to "standing-barbell-curl.mp4",
        "ex_db_curl" to "alternating-standing-dumbbell-curl.mp4",
        "ex_hammer_curl" to "standing-hammer-curl.mp4",
        "ex_incline_db_curl" to "incline-dumbbell-curl.mp4",
        "ex_preacher_curl" to "ez-bar-preacher-curl.mp4",
        "ex_concentration_curl" to "concentration-curl.mp4",
        "ex_cable_curl" to "cable-curl.mp4",
        "ex_wrist_curl" to "seated-barbell-wrist-curl.mp4",

        // TRICEPS (6 / 9)
        "ex_tricep_bar_pushdown" to "cable-tricep-extension-with-v-bar.mp4",
        "ex_overhead_db_tricep" to "two-arm-dumbbell-extension.mp4",
        "ex_skull_crusher" to "ez-bar-skullcrusher.mp4",
        "ex_close_grip_bench" to "close-grip-bench-press.mp4",
        "ex_tricep_dip" to "weighted-tricep-dips.mp4",
        "ex_db_kickback" to "tricep-kickback.mp4",

        // LEGS (14 / 17)
        "ex_bb_squat" to "barbell-back-squat.mp4",
        "ex_front_squat" to "front-squat.mp4",
        "ex_goblet_squat" to "dumbbell-goblet-squat.mp4",
        "ex_leg_press" to "leg-press.mp4",
        "ex_hack_squat" to "machine-hack-squat.mp4",
        "ex_bulgarian_split_squat" to "bulgarian-split-squat.mp4",
        "ex_db_lunge" to "dumbbell-walking-lunge.mp4",
        "ex_leg_extension" to "leg-extension.mp4",
        "ex_bb_deadlift" to "deadlifts.mp4",
        "ex_db_rdl" to "dumbbell-romanian-deadlift.mp4",
        "ex_lying_leg_curl" to "leg-curl.mp4",
        "ex_seated_leg_curl" to "seated-leg-curl.mp4",
        "ex_standing_calf_raise" to "standing-machine-calf-raise.mp4",
        "ex_seated_calf_raise" to "seated-calf-raise.mp4",

        // GLUTES (4 / 8)
        "ex_bb_hip_thrust" to "barbell-hip-thrust.mp4",
        "ex_glute_bridge" to "bodyweight-glute-bridge.mp4",
        "ex_cable_kickback" to "cable-glute-kickback.mp4",
        "ex_hip_abduction" to "hip-abduction-machine.mp4",

        // CORE (3 / 10)
        "ex_side_plank" to "side-plank-with-hip-dip.mp4",
        "ex_cable_crunch" to "cable-crunch.mp4",
        "ex_dead_bug" to "dead-bug.mp4",

        // FULL BODY (1 / 9)
        "ex_farmers_walk" to "farmers-walk.mp4",

        // CARDIO (1 / 8)
        "ex_rowing_machine" to "concept-2-rowing-machine.mp4"
    )

    fun videoFileFor(exerciseId: String): String? = videoFileByExerciseId[exerciseId]

    fun hasVideo(exerciseId: String): Boolean = videoFileByExerciseId.containsKey(exerciseId)

    fun remoteUrlFor(fileName: String): String = BASE_RAW_URL + fileName
}
