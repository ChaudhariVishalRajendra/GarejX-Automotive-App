package com.scet.garagex_application.data.remote

import com.scet.garagex_application.data.remote.dto.ApiResponse
import com.scet.garagex_application.data.remote.dto.AppointmentResponse
import com.scet.garagex_application.data.remote.dto.AppointmentsResponse
import com.scet.garagex_application.data.remote.dto.AuthResponse
import com.scet.garagex_application.data.remote.dto.BillResponse
import com.scet.garagex_application.data.remote.dto.BillsResponse
import com.scet.garagex_application.data.remote.dto.CreateAppointmentRequest
import com.scet.garagex_application.data.remote.dto.CreateBillRequest
import com.scet.garagex_application.data.remote.dto.CreateVehicleRequest
import com.scet.garagex_application.data.remote.dto.GarageResponse
import com.scet.garagex_application.data.remote.dto.LoginRequest
import com.scet.garagex_application.data.remote.dto.MechanicDashboardResponse
import com.scet.garagex_application.data.remote.dto.MechanicJobsResponse
import com.scet.garagex_application.data.remote.dto.RegisterRequest
import com.scet.garagex_application.data.remote.dto.ServiceResponse
import com.scet.garagex_application.data.remote.dto.ServicesResponse
import com.scet.garagex_application.data.remote.dto.UpdateAppointmentRequest
import com.scet.garagex_application.data.remote.dto.UpdatePaymentRequest
import com.scet.garagex_application.data.remote.dto.VehicleResponse
import com.scet.garagex_application.data.remote.dto.VehiclesResponse
import com.scet.garagex_application.data.remote.dto.BrandDto
import com.scet.garagex_application.data.remote.dto.BrandsResponse
import com.scet.garagex_application.data.remote.dto.VehicleModelDto
import com.scet.garagex_application.data.remote.dto.VehicleModelsResponse
import com.scet.garagex_application.data.remote.dto.ServiceCategoriesResponse
import com.scet.garagex_application.data.remote.dto.BannersResponse
import com.scet.garagex_application.data.remote.dto.WalletResponse
import com.scet.garagex_application.data.remote.dto.WalletTopupRequest
import com.scet.garagex_application.data.remote.dto.CreateSosRequest
import com.scet.garagex_application.data.remote.dto.SosResponse
import com.scet.garagex_application.data.remote.dto.ApplyPartnerRequest
import com.scet.garagex_application.data.remote.dto.NotificationsResponse
import com.scet.garagex_application.data.remote.dto.PartnerResponse
import com.scet.garagex_application.data.remote.dto.SlotsResponse
import com.scet.garagex_application.data.remote.dto.StoreOrdersResponse
import com.scet.garagex_application.data.remote.dto.SubmitReviewRequest
import com.scet.garagex_application.data.remote.dto.UpdateActiveVehicleRequest
import com.scet.garagex_application.data.remote.dto.UpdateVehicleRemindersRequest
import com.scet.garagex_application.data.remote.dto.ValidateCouponResponse
import com.scet.garagex_application.data.remote.dto.MessagesResponse
import com.scet.garagex_application.data.remote.dto.SendMessageRequest
import com.scet.garagex_application.data.remote.dto.SendMessageResponse
import com.scet.garagex_application.data.remote.dto.PaymentConfigResponse
import com.scet.garagex_application.data.remote.dto.CreatePaymentOrderRequest
import com.scet.garagex_application.data.remote.dto.CreatePaymentOrderResponse
import com.scet.garagex_application.data.remote.dto.VerifyPaymentRequest
import com.scet.garagex_application.data.remote.dto.VerifyPaymentResponse
import com.scet.garagex_application.data.remote.dto.WalletPayRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface GarejXApiService {

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<AuthResponse>

    @GET("auth/me")
    suspend fun getProfile(): Response<AuthResponse>

    @GET("vehicles")
    suspend fun getVehicles(): Response<VehiclesResponse>

    @POST("vehicles")
    suspend fun createVehicle(
        @Body request: CreateVehicleRequest
    ): Response<VehicleResponse>

    @PUT("vehicles/{id}")
    suspend fun updateVehicleReminders(
        @Path("id") id: String,
        @Body request: UpdateVehicleRemindersRequest
    ): Response<VehicleResponse>

    @DELETE("vehicles/{id}")
    suspend fun deleteVehicle(
        @Path("id") id: String
    ): Response<ApiResponse>

    @GET("services")
    suspend fun getServices(): Response<ServicesResponse>

    @GET("services/{id}")
    suspend fun getService(
        @Path("id") id: String
    ): Response<ServiceResponse>

    @GET("appointments")
    suspend fun getAppointments(): Response<AppointmentsResponse>

    @GET("appointments/slots")
    suspend fun getAvailableSlots(
        @Query("date") date: String
    ): Response<SlotsResponse>

    @POST("appointments")
    suspend fun createAppointment(
        @Body request: CreateAppointmentRequest
    ): Response<AppointmentResponse>

    @GET("appointments/{id}")
    suspend fun getAppointment(
        @Path("id") id: String
    ): Response<AppointmentResponse>

    @PUT("appointments/{id}")
    suspend fun updateAppointment(
        @Path("id") id: String,
        @Body request: UpdateAppointmentRequest
    ): Response<AppointmentResponse>

    @PATCH("appointments/{id}/cancel")
    suspend fun cancelAppointment(
        @Path("id") id: String
    ): Response<AppointmentResponse>

    @POST("appointments/{id}/review")
    suspend fun submitAppointmentReview(
        @Path("id") id: String,
        @Body request: SubmitReviewRequest
    ): Response<AppointmentResponse>

    @GET("bills")
    suspend fun getBills(): Response<BillsResponse>

    @GET("bills/{id}")
    suspend fun getBill(
        @Path("id") id: String
    ): Response<BillResponse>

    @POST("bills")
    suspend fun createBill(
        @Body request: CreateBillRequest
    ): Response<BillResponse>

    @PATCH("bills/{id}/payment")
    suspend fun updatePayment(
        @Path("id") id: String,
        @Body request: UpdatePaymentRequest
    ): Response<BillResponse>

    @GET("mechanics/dashboard")
    suspend fun getMechanicDashboard(): Response<MechanicDashboardResponse>

    @GET("mechanics/my-jobs")
    suspend fun getMyJobs(): Response<MechanicJobsResponse>

    @GET("garages")
    suspend fun getGarage(): Response<GarageResponse>

    @GET("brands")
    suspend fun getBrands(): Response<BrandsResponse>

    @GET("brands/{brandId}/models")
    suspend fun getModelsByBrand(
        @Path("brandId") brandId: String
    ): Response<VehicleModelsResponse>

    @GET("categories")
    suspend fun getCategories(): Response<ServiceCategoriesResponse>

    @GET("banners")
    suspend fun getBanners(): Response<BannersResponse>

    @GET("wallet")
    suspend fun getWallet(): Response<WalletResponse>

    @POST("wallet/topup")
    suspend fun topupWallet(
        @Body request: WalletTopupRequest
    ): Response<WalletResponse>

    @POST("sos")
    suspend fun createSos(
        @Body request: CreateSosRequest
    ): Response<SosResponse>

    @POST("partners/apply")
    suspend fun applyPartner(
        @Body request: ApplyPartnerRequest
    ): Response<PartnerResponse>

    @PATCH("auth/active-vehicle")
    suspend fun updateActiveVehicle(
        @Body request: UpdateActiveVehicleRequest
    ): Response<ApiResponse>

    @GET("payments/config")
    suspend fun getPaymentConfig(): Response<PaymentConfigResponse>

    @POST("payments/create-order")
    suspend fun createPaymentOrder(
        @Body request: CreatePaymentOrderRequest
    ): Response<CreatePaymentOrderResponse>

    @POST("payments/verify")
    suspend fun verifyPayment(
        @Body request: VerifyPaymentRequest
    ): Response<VerifyPaymentResponse>

    @POST("payments/wallet-pay")
    suspend fun payWithWallet(
        @Body request: WalletPayRequest
    ): Response<VerifyPaymentResponse>

    @GET("notifications")
    suspend fun getNotifications(): Response<NotificationsResponse>

    @GET("notifications/pending")
    suspend fun getPendingNotifications(
        @Query("markDelivered") markDelivered: Boolean = true
    ): Response<NotificationsResponse>

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") id: String
    ): Response<NotificationsResponse>

    @PATCH("notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<NotificationsResponse>

    @GET("coupons/validate")
    suspend fun validateCoupon(
        @Query("code") code: String,
        @Query("amount") amount: Double
    ): Response<ValidateCouponResponse>

    @GET("payments/store-orders")
    suspend fun getStoreOrders(): Response<StoreOrdersResponse>

    @GET("messages/{appointmentId}")
    suspend fun getBookingMessages(
        @Path("appointmentId") appointmentId: String
    ): Response<MessagesResponse>

    @POST("messages/{appointmentId}")
    suspend fun sendBookingMessage(
        @Path("appointmentId") appointmentId: String,
        @Body request: SendMessageRequest
    ): Response<SendMessageResponse>
}
