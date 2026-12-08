package com.scet.garagex_application.data.remote.dto

import com.google.gson.annotations.SerializedName

data class MechanicStats(
    @SerializedName("pending")
    val pending: Int = 0,

    @SerializedName("assigned")
    val assigned: Int = 0,

    @SerializedName("accepted")
    val accepted: Int = 0,

    @SerializedName("inProgress")
    val inProgress: Int = 0,

    @SerializedName("completed")
    val completed: Int = 0,

    @SerializedName("handedOver")
    val handedOver: Int = 0,

    @SerializedName("rejected")
    val rejected: Int = 0,

    @SerializedName("averageRating")
    val averageRating: Double = 0.0,

    @SerializedName("reviewCount")
    val reviewCount: Int = 0
)

data class MechanicDashboardResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("stats")
    val stats: MechanicStats?
)

data class MechanicJobsResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("count")
    val count: Int,

    @SerializedName("jobs")
    val jobs: List<AppointmentDto>
)
