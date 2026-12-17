package com.gymsettracker.app.data.local

object SeedData {

    fun defaultProfile(): UserProfileEntity = UserProfileEntity(
        id = 1,
        bodyWeightKg = 73.0,
        keepScreenAwake = false,
        activeDayId = 3L, // Wednesday – Back + Biceps ready-to-use template
        weightStepKg = 2.5
    )

    fun defaultDays(): List<WorkoutDayEntity> = listOf(
        WorkoutDayEntity(id = 1L, name = "Monday – Chest + Triceps", sortOrder = 0),
        WorkoutDayEntity(id = 2L, name = "Tuesday – Legs", sortOrder = 1),
        WorkoutDayEntity(id = 3L, name = "Wednesday – Back + Biceps", sortOrder = 2),
        WorkoutDayEntity(id = 4L, name = "Thursday – Shoulders + Abs", sortOrder = 3),
        WorkoutDayEntity(id = 5L, name = "Friday – Upper Push / Pull", sortOrder = 4),
        WorkoutDayEntity(id = 6L, name = "Saturday – Lower + Core", sortOrder = 5)
    )

    fun defaultExercises(): List<ExerciseTemplateEntity> = listOf(
        // Monday – Chest + Triceps
        ExerciseTemplateEntity(1L, 1L, "Barbell bench press", ExerciseCategory.COMPOUND, 3, "8–10", 105, 0),
        ExerciseTemplateEntity(2L, 1L, "Incline DB press", ExerciseCategory.COMPOUND, 3, "10–12", 105, 1),
        ExerciseTemplateEntity(3L, 1L, "Cable chest fly", ExerciseCategory.ISOLATION, 2, "12–15", 75, 2),
        ExerciseTemplateEntity(4L, 1L, "Tricep rope pushdown", ExerciseCategory.ISOLATION, 2, "10–12", 75, 3),

        // Tuesday – Legs
        ExerciseTemplateEntity(5L, 2L, "Barbell squat", ExerciseCategory.COMPOUND, 3, "8–10", 115, 0),
        ExerciseTemplateEntity(6L, 2L, "Romanian deadlift", ExerciseCategory.COMPOUND, 3, "10–12", 105, 1),
        ExerciseTemplateEntity(7L, 2L, "Leg press", ExerciseCategory.COMPOUND, 3, "10–12", 105, 2),
        ExerciseTemplateEntity(8L, 2L, "Standing calf raise", ExerciseCategory.ISOLATION, 3, "12–15", 75, 3),

        // Wednesday – Back + Biceps (pre-populated ready-to-use template)
        ExerciseTemplateEntity(9L, 3L, "Lat pulldown", ExerciseCategory.COMPOUND, 3, "10–12", 105, 0),
        ExerciseTemplateEntity(10L, 3L, "Seated cable row", ExerciseCategory.COMPOUND, 3, "10–12", 105, 1),
        ExerciseTemplateEntity(11L, 3L, "DB biceps curl", ExerciseCategory.ISOLATION, 2, "10–12", 75, 2),
        ExerciseTemplateEntity(12L, 3L, "Hammer curl", ExerciseCategory.ISOLATION, 2, "10", 75, 3),

        // Thursday – Shoulders + Abs
        ExerciseTemplateEntity(13L, 4L, "Overhead press", ExerciseCategory.COMPOUND, 3, "8–10", 105, 0),
        ExerciseTemplateEntity(14L, 4L, "DB lateral raise", ExerciseCategory.ISOLATION, 3, "12–15", 75, 1),
        ExerciseTemplateEntity(15L, 4L, "Face pull", ExerciseCategory.ISOLATION, 2, "12–15", 75, 2),
        ExerciseTemplateEntity(16L, 4L, "Hanging leg raise", ExerciseCategory.ABS, 3, "12–15", 50, 3),

        // Friday – Upper Push / Pull
        ExerciseTemplateEntity(17L, 5L, "Incline barbell press", ExerciseCategory.COMPOUND, 3, "8–10", 105, 0),
        ExerciseTemplateEntity(18L, 5L, "Pull-up / Assisted pull-up", ExerciseCategory.COMPOUND, 3, "8–10", 105, 1),
        ExerciseTemplateEntity(19L, 5L, "Cable lateral raise", ExerciseCategory.ISOLATION, 2, "12–15", 75, 2),
        ExerciseTemplateEntity(20L, 5L, "Cable crunch", ExerciseCategory.ABS, 3, "12–15", 50, 3),

        // Saturday – Lower + Core
        ExerciseTemplateEntity(21L, 6L, "Seated leg curl", ExerciseCategory.ISOLATION, 3, "10–12", 75, 0),
        ExerciseTemplateEntity(22L, 6L, "Bulgarian split squat", ExerciseCategory.COMPOUND, 3, "10", 105, 1),
        ExerciseTemplateEntity(23L, 6L, "Seated calf raise", ExerciseCategory.ISOLATION, 3, "12–15", 75, 2),
        ExerciseTemplateEntity(24L, 6L, "Ab wheel rollout", ExerciseCategory.ABS, 3, "10–12", 50, 3)
    )
}
