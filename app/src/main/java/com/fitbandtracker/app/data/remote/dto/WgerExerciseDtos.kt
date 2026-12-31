package com.fitbandtracker.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WgerExerciseInfoResponse(
    val count: Int = 0,
    val results: List<WgerExerciseInfoDto> = emptyList()
)

@Serializable
data class WgerExerciseInfoDto(
    val id: Int = 0,
    val category: WgerNamedDto? = null,
    val muscles: List<WgerMuscleDto> = emptyList(),
    @SerialName("muscles_secondary")
    val musclesSecondary: List<WgerMuscleDto> = emptyList(),
    val equipment: List<WgerNamedDto> = emptyList(),
    val translations: List<WgerTranslationDto> = emptyList()
)

@Serializable
data class WgerNamedDto(
    val id: Int = 0,
    val name: String = ""
)

@Serializable
data class WgerMuscleDto(
    val id: Int = 0,
    val name: String = "",
    @SerialName("name_en")
    val nameEn: String = "",
    @SerialName("is_front")
    val isFront: Boolean = true
)

@Serializable
data class WgerTranslationDto(
    val id: Int = 0,
    val name: String = "",
    val description: String = "",
    val language: Int = 2
)
