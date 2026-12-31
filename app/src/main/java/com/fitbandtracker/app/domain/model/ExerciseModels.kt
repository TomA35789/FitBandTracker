package com.fitbandtracker.app.domain.model

enum class MuscleGroup(
    val displayName: String,
    val wgerMuscleIds: List<Int>,
    val isFront: Boolean
) {
    CHEST("Pectoraux", listOf(4), true),
    SHOULDERS("Épaules", listOf(2), true),
    BICEPS("Biceps", listOf(1, 13), true),
    ABS("Abdos", listOf(6, 14, 3), true),
    QUADS("Quadriceps", listOf(10), true),
    TRAPS("Trapèzes", listOf(9), false),
    BACK("Dos", listOf(12), false),
    TRICEPS("Triceps", listOf(5), false),
    GLUTES("Fessiers", listOf(8), false),
    HAMSTRINGS("Ischios", listOf(11), false),
    CALVES("Mollets", listOf(7, 15), false);

    companion object {
        fun fromWgerId(id: Int): MuscleGroup? =
            entries.firstOrNull { id in it.wgerMuscleIds }
    }
}

data class ExerciseCatalogItem(
    val id: String,
    val name: String,
    val category: String,
    val equipment: String,
    val primaryMuscles: Set<MuscleGroup>,
    val secondaryMuscles: Set<MuscleGroup> = emptySet(),
    val description: String = "",
    val fromApi: Boolean = false
)
