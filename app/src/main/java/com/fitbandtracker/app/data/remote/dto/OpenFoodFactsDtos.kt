package com.fitbandtracker.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OffBarcodeResponse(
    val status: Int = 0,
    val code: String? = null,
    val product: OffProductDto? = null
)

@Serializable
data class OffSearchResponse(
    val count: Int = 0,
    val products: List<OffProductDto> = emptyList()
)

@Serializable
data class OffProductDto(
    val code: String? = null,
    @SerialName("product_name")
    val productName: String? = null,
    @SerialName("product_name_fr")
    val productNameFr: String? = null,
    val brands: String? = null,
    val nutriments: OffNutrimentsDto? = null
)

@Serializable
data class OffNutrimentsDto(
    @SerialName("energy-kcal_100g")
    val energyKcal100g: Double? = null,
    @SerialName("energy-kcal")
    val energyKcalFallback: Double? = null,
    @SerialName("proteins_100g")
    val proteins100g: Double? = null,
    @SerialName("carbohydrates_100g")
    val carbohydrates100g: Double? = null,
    @SerialName("fat_100g")
    val fat100g: Double? = null
)
