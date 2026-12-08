package com.scet.garagex_application.data.remote.dto

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    @SerializedName("email")
    val email: String,

    @SerializedName("password")
    val password: String,

    @SerializedName("referralCode")
    val referralCode: String? = null
)

data class RegisterRequest(
    @SerializedName("name")
    val name: String,

    @SerializedName("email")
    val email: String,

    @SerializedName("phone")
    val phone: String,

    @SerializedName("password")
    val password: String,

    @SerializedName("referralCode")
    val referralCode: String? = null
)

data class UserDto(
    @SerializedName("id")
    val id: String?,

    @SerializedName("_id")
    val mongoId: String?,

    @SerializedName("name")
    val name: String,

    @SerializedName("email")
    val email: String,

    @SerializedName("phone")
    val phone: String,

    @SerializedName("role")
    val role: String,

    @SerializedName("address")
    val address: String?,

    @SerializedName("profileImage")
    val profileImage: String?,

    @SerializedName("activeVehicle")
    val activeVehicle: String? = null,

    @SerializedName("walletBalance")
    val walletBalance: Double? = 1500.0,

    @SerializedName("isClubMember")
    val isClubMember: Boolean? = false,

    @SerializedName("referralCode")
    val referralCode: String? = null
) {

    fun getEffectiveId(): String = id ?: mongoId ?: ""
}

data class UpdateActiveVehicleRequest(
    @SerializedName("vehicleId")
    val vehicleId: String?
)

data class AuthResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("user")
    val user: UserDto?,

    @SerializedName("token")
    val token: String?
)

data class ApiResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String
)
