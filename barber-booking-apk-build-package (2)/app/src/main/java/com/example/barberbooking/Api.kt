package com.example.barberbooking

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

data class ApiEnvelope<T>(val success: Boolean, val data: T? = null, val error: String? = null)
data class OtpRequest(val phone: String)
data class OtpVerify(val phone: String, val code: String)
data class AuthResult(val success: Boolean, val token: String?, val user: ApiUser?)
data class ApiUser(val id: String, val phone: String, val role: String, val fullName: String?)
data class ServiceDto(
    val id: String, val salonId: String, val name: String,
    val description: String?, val priceToman: Int, val durationMin: Int
)
data class StaffDto(val id: String, val salonId: String, val displayName: String)
data class AppointmentCreate(
    val salonId: String, val barberId: String, val serviceId: String,
    val startAt: String, val customerNote: String? = null
)
data class AppointmentDto(
    val id: String, val startAt: String, val endAt: String,
    val status: String, val priceToman: Int,
    val service: AppointmentService? = null,
    val barber: AppointmentBarber? = null
)
data class AppointmentService(val name: String)
data class AppointmentBarber(val displayName: String)
data class BarberAppointmentDto(
    val id: String, val startAt: String, val endAt: String,
    val status: String, val priceToman: Int,
    val service: AppointmentService? = null,
    val customer: AppointmentCustomer? = null
)
data class AppointmentCustomer(val fullName: String?, val phone: String?)

interface BarberApi {
    @POST("v1/auth/otp/request") suspend fun requestOtp(@Body body: OtpRequest): Map<String, Any>
    @POST("v1/auth/otp/verify") suspend fun verifyOtp(@Body body: OtpVerify): AuthResult
    @GET("v1/services") suspend fun services(): ApiEnvelope<List<ServiceDto>>
    @GET("v1/staff") suspend fun staff(): ApiEnvelope<List<StaffDto>>
    @POST("v1/appointments") suspend fun createAppointment(
        @Header("Authorization") bearer: String, @Body body: AppointmentCreate
    ): ApiEnvelope<AppointmentDto>
    @GET("v1/me/appointments") suspend fun myAppointments(
        @Header("Authorization") bearer: String
    ): ApiEnvelope<List<AppointmentDto>>
    @GET("v1/barber/appointments") suspend fun barberAppointments(
        @Header("Authorization") bearer: String
    ): ApiEnvelope<List<BarberAppointmentDto>>
    @POST("v1/appointments/{id}/cancel") suspend fun cancelAppointment(
        @Header("Authorization") bearer: String, @Path("id") id: String
    ): Map<String, Any>
}

object ApiClient {
    private val http = OkHttpClient.Builder().build()
    val api: BarberApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(BarberApi::class.java)
}
