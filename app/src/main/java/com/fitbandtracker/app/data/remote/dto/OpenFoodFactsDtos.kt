package com.fitbandtracker.app.data.remote.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Open Food Facts frequently returns numeric nutriment fields as numbers, strings ("12.5"),
 * empty strings (""), or null. This serializer safely parses all of them without crashing.
 */
object FlexibleDoubleSerializer : KSerializer<Double?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleDouble", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Double? {
        return if (decoder is JsonDecoder) {
            val element = decoder.decodeJsonElement()
            val primitive = element as? JsonPrimitive ?: return null
            primitive.contentOrNull
                ?.trim()
                ?.replace(',', '.')
                ?.takeIf { it.isNotEmpty() }
                ?.toDoubleOrNull()
        } else {
            runCatching { decoder.decodeDouble() }.getOrNull()
        }
    }

    override fun serialize(encoder: Encoder, value: Double?) {
        if (value == null) encoder.encodeString("") else encoder.encodeDouble(value)
    }
}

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
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("energy-kcal_100g")
    val energyKcal100g: Double? = null,

    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("energy-kcal")
    val energyKcalFallback: Double? = null,

    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("energy-kj_100g")
    val energyKj100g: Double? = null,

    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("proteins_100g")
    val proteins100g: Double? = null,

    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("carbohydrates_100g")
    val carbohydrates100g: Double? = null,

    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("fat_100g")
    val fat100g: Double? = null
)
