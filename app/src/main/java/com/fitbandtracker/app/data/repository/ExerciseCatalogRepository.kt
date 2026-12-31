package com.fitbandtracker.app.data.repository

import com.fitbandtracker.app.data.remote.WgerExerciseApi
import com.fitbandtracker.app.data.remote.dto.WgerExerciseInfoDto
import com.fitbandtracker.app.domain.model.ExerciseCatalogItem
import com.fitbandtracker.app.domain.model.MuscleGroup
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseCatalogRepository @Inject constructor(
    private val wgerApi: WgerExerciseApi
) {
    private val apiCache = mutableMapOf<MuscleGroup?, List<ExerciseCatalogItem>>()

    val builtInFrenchExercises: List<ExerciseCatalogItem> = listOf(
        ExerciseCatalogItem(
            id = "fr_bench",
            name = "Développé couché barre",
            category = "Pectoraux",
            equipment = "Barre & Banc",
            primaryMuscles = setOf(MuscleGroup.CHEST),
            secondaryMuscles = setOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
            description = "Allongé sur le banc, descendez la barre contrôlée jusqu'au sternum puis poussez en contractant les pectoraux."
        ),
        ExerciseCatalogItem(
            id = "fr_incline_db",
            name = "Développé incliné haltères",
            category = "Pectoraux",
            equipment = "Haltères",
            primaryMuscles = setOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS),
            secondaryMuscles = setOf(MuscleGroup.TRICEPS),
            description = "Banc incliné à 30°, travail ciblé du haut des pectoraux et des deltoïdes antérieurs."
        ),
        ExerciseCatalogItem(
            id = "fr_pushups",
            name = "Pompes classiques",
            category = "Pectoraux",
            equipment = "Poids du corps",
            primaryMuscles = setOf(MuscleGroup.CHEST),
            secondaryMuscles = setOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS, MuscleGroup.ABS),
            description = "Gainage actif, descendez la poitrine près du sol puis repoussez dynamiquement."
        ),
        ExerciseCatalogItem(
            id = "fr_dips",
            name = "Dips aux barres parallèles",
            category = "Pectoraux / Triceps",
            equipment = "Barres parallèles",
            primaryMuscles = setOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
            secondaryMuscles = setOf(MuscleGroup.SHOULDERS),
            description = "Penchez légèrement le buste en avant pour solliciter les pectoraux, ou restez droit pour cibler les triceps."
        ),
        ExerciseCatalogItem(
            id = "fr_pullups",
            name = "Tractions pronation",
            category = "Dos",
            equipment = "Barre fixe",
            primaryMuscles = setOf(MuscleGroup.BACK),
            secondaryMuscles = setOf(MuscleGroup.BICEPS, MuscleGroup.TRAPS),
            description = "Tirez la poitrine vers la barre en serrant les omoplates vers le bas."
        ),
        ExerciseCatalogItem(
            id = "fr_rowing",
            name = "Rowing barre buste penché",
            category = "Dos",
            equipment = "Barre",
            primaryMuscles = setOf(MuscleGroup.BACK, MuscleGroup.TRAPS),
            secondaryMuscles = setOf(MuscleGroup.BICEPS, MuscleGroup.HAMSTRINGS),
            description = "Dos plat gainé, tirez la barre vers le nombril en contrôlant la phase descendante."
        ),
        ExerciseCatalogItem(
            id = "fr_lat_pulldown",
            name = "Tirage vertical poulie haute",
            category = "Dos",
            equipment = "Poulie",
            primaryMuscles = setOf(MuscleGroup.BACK),
            secondaryMuscles = setOf(MuscleGroup.BICEPS, MuscleGroup.TRAPS),
            description = "Amenez la barre au niveau des clavicules en gardant la poitrine haute."
        ),
        ExerciseCatalogItem(
            id = "fr_deadlift",
            name = "Soulevé de terre (Deadlift)",
            category = "Chaîne postérieure",
            equipment = "Barre",
            primaryMuscles = setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.BACK),
            secondaryMuscles = setOf(MuscleGroup.TRAPS, MuscleGroup.QUADS, MuscleGroup.ABS),
            description = "Exercice polyarticulaire complet sollicitant toute la chaîne postérieure."
        ),
        ExerciseCatalogItem(
            id = "fr_ohp",
            name = "Développé militaire",
            category = "Épaules",
            equipment = "Barre / Haltères",
            primaryMuscles = setOf(MuscleGroup.SHOULDERS),
            secondaryMuscles = setOf(MuscleGroup.TRICEPS, MuscleGroup.TRAPS, MuscleGroup.ABS),
            description = "Poussez la charge verticalement au-dessus de la tête en gardant les abdos gainés."
        ),
        ExerciseCatalogItem(
            id = "fr_lat_raise",
            name = "Élévations latérales haltères",
            category = "Épaules",
            equipment = "Haltères",
            primaryMuscles = setOf(MuscleGroup.SHOULDERS),
            secondaryMuscles = setOf(MuscleGroup.TRAPS),
            description = "Levez les haltères sur les côtés jusqu'à hauteur d'épaules, coudes légèrement fléchis."
        ),
        ExerciseCatalogItem(
            id = "fr_bicep_curl",
            name = "Curl biceps haltères",
            category = "Bras",
            equipment = "Haltères",
            primaryMuscles = setOf(MuscleGroup.BICEPS),
            secondaryMuscles = emptySet(),
            description = "Coudes fixes le long du corps, fléchissez les avant-bras sans balancer le buste."
        ),
        ExerciseCatalogItem(
            id = "fr_tricep_pushdown",
            name = "Extensions triceps à la poulie",
            category = "Bras",
            equipment = "Poulie corde",
            primaryMuscles = setOf(MuscleGroup.TRICEPS),
            secondaryMuscles = emptySet(),
            description = "Verrouillez les coudes contre les côtes et tendez les bras vers le bas en écartant la corde."
        ),
        ExerciseCatalogItem(
            id = "fr_squat",
            name = "Squat barre nuque",
            category = "Jambes",
            equipment = "Barre",
            primaryMuscles = setOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscles = setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.ABS, MuscleGroup.CALVES),
            description = "Descendez les hanches sous la parallèle en gardant les genoux alignés et le buste solide."
        ),
        ExerciseCatalogItem(
            id = "fr_lunges",
            name = "Fentes marchées haltères",
            category = "Jambes",
            equipment = "Haltères",
            primaryMuscles = setOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscles = setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES),
            description = "Faites un grand pas en avant et fléchissez les deux genoux à 90°."
        ),
        ExerciseCatalogItem(
            id = "fr_rdl",
            name = "Soulevé de terre roumain",
            category = "Jambes",
            equipment = "Barre / Haltères",
            primaryMuscles = setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
            secondaryMuscles = setOf(MuscleGroup.BACK),
            description = "Genoux légèrement déverrouillés, poussez les hanches en arrière pour étirer les ischios."
        ),
        ExerciseCatalogItem(
            id = "fr_hip_thrust",
            name = "Hip Thrust barre",
            category = "Fessiers",
            equipment = "Barre & Banc",
            primaryMuscles = setOf(MuscleGroup.GLUTES),
            secondaryMuscles = setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.QUADS),
            description = "Haut du dos sur un banc, poussez le bassin vers le plafond en contractant fort les fessiers."
        ),
        ExerciseCatalogItem(
            id = "fr_calf_raise",
            name = "Extensions mollets debout",
            category = "Jambes",
            equipment = "Machine / Poids du corps",
            primaryMuscles = setOf(MuscleGroup.CALVES),
            secondaryMuscles = emptySet(),
            description = "Montez sur la pointe des pieds en marquant 1 seconde de pause en haut."
        ),
        ExerciseCatalogItem(
            id = "fr_plank",
            name = "Gainage planche",
            category = "Abdos",
            equipment = "Poids du corps",
            primaryMuscles = setOf(MuscleGroup.ABS),
            secondaryMuscles = setOf(MuscleGroup.SHOULDERS, MuscleGroup.GLUTES),
            description = "Maintenez l'alignement tête-bassin-chevilles en rentrant le nombril."
        ),
        ExerciseCatalogItem(
            id = "fr_leg_raise",
            name = "Relevé de jambes suspendu",
            category = "Abdos",
            equipment = "Barre fixe",
            primaryMuscles = setOf(MuscleGroup.ABS),
            secondaryMuscles = setOf(MuscleGroup.QUADS),
            description = "Montez les genoux ou les jambes tendues en enroulant le bassin vers le haut."
        ),
        ExerciseCatalogItem(
            id = "fr_shrugs",
            name = "Shrugs haltères (Trapèzes)",
            category = "Dos / Épaules",
            equipment = "Haltères",
            primaryMuscles = setOf(MuscleGroup.TRAPS),
            secondaryMuscles = setOf(MuscleGroup.SHOULDERS),
            description = "Haussez les épaules verticalement vers les oreilles sans rouler les épaules."
        )
    )

    suspend fun getExercises(muscleFilter: MuscleGroup? = null): List<ExerciseCatalogItem> {
        val local = if (muscleFilter == null) {
            builtInFrenchExercises
        } else {
            builtInFrenchExercises.filter {
                muscleFilter in it.primaryMuscles || muscleFilter in it.secondaryMuscles
            }
        }

        val cachedApi = apiCache[muscleFilter]
        if (cachedApi != null) {
            return (local + cachedApi).distinctBy { it.name.lowercase() }
        }

        val remote = runCatching {
            val wgerId = muscleFilter?.wgerMuscleIds?.firstOrNull()
            val response = wgerApi.getExercises(limit = 60, muscleId = wgerId)
            response.results.mapNotNull { it.toCatalogItem() }
        }.getOrDefault(emptyList())

        if (remote.isNotEmpty()) {
            apiCache[muscleFilter] = remote
        }

        return (local + remote).distinctBy { it.name.lowercase() }
    }

    fun inferMusclesForExerciseName(exerciseName: String): Pair<Set<MuscleGroup>, Set<MuscleGroup>> {
        val lower = exerciseName.trim().lowercase()
        // First check built-in + cached API exercises
        val allKnown = builtInFrenchExercises + apiCache.values.flatten()
        allKnown.firstOrNull { it.name.lowercase() == lower || it.name.lowercase().contains(lower) }?.let {
            return it.primaryMuscles to it.secondaryMuscles
        }

        // Heuristic fallback for custom French/English names
        return when {
            lower.contains("couché") || lower.contains("bench") || lower.contains("pec") || lower.contains("pompe") ->
                setOf(MuscleGroup.CHEST) to setOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS)

            lower.contains("squat") || lower.contains("presse") || lower.contains("quad") || lower.contains("fente") ->
                setOf(MuscleGroup.QUADS, MuscleGroup.GLUTES) to setOf(MuscleGroup.HAMSTRINGS)

            lower.contains("traction") || lower.contains("rowing") || lower.contains("tirage") || lower.contains("dos") || lower.contains("pull") ->
                setOf(MuscleGroup.BACK) to setOf(MuscleGroup.BICEPS, MuscleGroup.TRAPS)

            lower.contains("soulevé") || lower.contains("deadlift") || lower.contains("ischio") ->
                setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES) to setOf(MuscleGroup.BACK)

            lower.contains("épaule") || lower.contains("militaire") || lower.contains("élévation") || lower.contains("shoulder") ->
                setOf(MuscleGroup.SHOULDERS) to setOf(MuscleGroup.TRICEPS)

            lower.contains("curl") || lower.contains("biceps") ->
                setOf(MuscleGroup.BICEPS) to emptySet()

            lower.contains("triceps") || lower.contains("dips") ->
                setOf(MuscleGroup.TRICEPS) to setOf(MuscleGroup.CHEST)

            lower.contains("abdo") || lower.contains("crunch") || lower.contains("planche") || lower.contains("gainage") ->
                setOf(MuscleGroup.ABS) to emptySet()

            lower.contains("fessier") || lower.contains("hip thrust") ->
                setOf(MuscleGroup.GLUTES) to setOf(MuscleGroup.HAMSTRINGS)

            lower.contains("mollet") || lower.contains("calf") ->
                setOf(MuscleGroup.CALVES) to emptySet()

            else -> emptySet<MuscleGroup>() to emptySet()
        }
    }

    private fun WgerExerciseInfoDto.toCatalogItem(): ExerciseCatalogItem? {
        val frTranslation = translations.firstOrNull { it.language == 12 && it.name.isNotBlank() }
        val enTranslation = translations.firstOrNull { it.language == 2 && it.name.isNotBlank() }
        val picked = frTranslation ?: enTranslation ?: return null

        val primary = muscles.mapNotNull { MuscleGroup.fromWgerId(it.id) }.toSet()
        val secondary = musclesSecondary.mapNotNull { MuscleGroup.fromWgerId(it.id) }.toSet() - primary
        if (primary.isEmpty() && secondary.isEmpty()) return null

        val cleanDesc = picked.description
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(220)

        val equip = equipment.joinToString(", ") { it.name }.ifBlank { "Poids du corps / Libre" }
        return ExerciseCatalogItem(
            id = "wger_$id",
            name = picked.name.trim(),
            category = category?.name?.ifBlank { "Musculation" } ?: "Musculation",
            equipment = equip,
            primaryMuscles = primary.ifEmpty { secondary },
            secondaryMuscles = if (primary.isEmpty()) emptySet() else secondary,
            description = cleanDesc,
            fromApi = true
        )
    }
}
