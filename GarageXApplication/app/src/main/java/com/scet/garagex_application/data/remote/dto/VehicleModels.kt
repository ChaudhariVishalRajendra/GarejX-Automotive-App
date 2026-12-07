package com.scet.garagex_application.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CreateVehicleRequest(
    @SerializedName("vehicleNumber")
    val vehicleNumber: String,

    @SerializedName("brand")
    val brand: String,

    @SerializedName("model")
    val model: String,

    @SerializedName("fuelType")
    val fuelType: String,

    @SerializedName("manufacturingYear")
    val manufacturingYear: Int?,

    @SerializedName("kilometers")
    val kilometers: Int?,

    @SerializedName("transmission")
    val transmission: String? = "MANUAL",

    @SerializedName("carImageUrl")
    val carImageUrl: String? = null
)

data class VehicleDto(
    @SerializedName("_id")
    val id: String?,

    @SerializedName("vehicleNumber")
    val vehicleNumber: String,

    @SerializedName("brand")
    val brand: String,

    @SerializedName("model")
    val model: String,

    @SerializedName("fuelType")
    val fuelType: String,

    @SerializedName("transmission")
    val transmission: String? = "MANUAL",

    @SerializedName("carImageUrl")
    val carImageUrl: String? = null,

    @SerializedName("manufacturingYear")
    val manufacturingYear: Int?,

    @SerializedName("kilometers")
    val kilometers: Int?,

    @SerializedName("createdAt")
    val createdAt: String?
) {
    fun getEffectiveId(): String = id ?: ""
}

data class VehiclesResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("count")
    val count: Int,

    @SerializedName("vehicles")
    val vehicles: List<VehicleDto>
)

data class VehicleResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("vehicle")
    val vehicle: VehicleDto?
)
