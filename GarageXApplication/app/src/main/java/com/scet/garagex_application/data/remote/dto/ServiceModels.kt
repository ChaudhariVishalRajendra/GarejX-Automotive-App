package com.scet.garagex_application.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ServiceDto(
    @SerializedName("_id")
    val id: String?,

    @SerializedName("name")
    val name: String,

    @SerializedName("description")
    val description: String?,

    @SerializedName("price")
    val price: Double,

    @SerializedName("duration")
    val duration: String?,

    @SerializedName("category")
    val category: String?,

    @SerializedName("isActive")
    val isActive: Boolean? = true
) {
    fun getEffectiveId(): String = id ?: ""
}

data class ServicesResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("count")
    val count: Int,

    @SerializedName("services")
    val services: List<ServiceDto>
)

data class ServiceResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("service")
    val service: ServiceDto?
)
