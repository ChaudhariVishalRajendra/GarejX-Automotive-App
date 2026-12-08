package com.scet.garagex_application.data.remote

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.TypeAdapter
import com.google.gson.TypeAdapterFactory
import com.google.gson.reflect.TypeToken
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonWriter
import com.scet.garagex_application.data.local.TokenManager
import com.scet.garagex_application.data.remote.dto.AppointmentDto
import com.scet.garagex_application.data.remote.dto.ServiceDto
import com.scet.garagex_application.data.remote.dto.UserDto
import com.scet.garagex_application.data.remote.dto.VehicleDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    @Volatile
    private var apiServiceInstance: GarejXApiService? = null

    @Volatile
    private var globalTokenManager: TokenManager? = null

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        globalTokenManager = TokenManager(appCtx)
        getApiService(appCtx)
    }

    private fun <T> stringOrObjectFactory(
        targetClass: Class<T>,
        fallbackFromId: (String) -> T
    ): TypeAdapterFactory {
        return object : TypeAdapterFactory {
            @Suppress("UNCHECKED_CAST")
            override fun <R> create(gson: Gson, type: TypeToken<R>): TypeAdapter<R>? {
                if (type.rawType != targetClass) return null
                val delegate = gson.getDelegateAdapter(this, type) as TypeAdapter<T>
                val elementAdapter = gson.getAdapter(JsonElement::class.java)
                return object : TypeAdapter<T>() {
                    override fun write(out: JsonWriter, value: T?) {
                        delegate.write(out, value)
                    }

                    override fun read(reader: JsonReader): T? {
                        val el = elementAdapter.read(reader)
                        return when {
                            el.isJsonNull -> null
                            el.isJsonObject -> delegate.fromJsonTree(el)
                            el.isJsonPrimitive && el.asJsonPrimitive.isString -> fallbackFromId(el.asString)
                            else -> null
                        }
                    }
                } as TypeAdapter<R>
            }
        }
    }

    private val resilientGson: Gson by lazy {
        GsonBuilder()
            .registerTypeAdapterFactory(stringOrObjectFactory(UserDto::class.java) { id ->
                UserDto(id = id, mongoId = id, name = "", email = "", phone = "", role = "USER", address = null, profileImage = null)
            })
            .registerTypeAdapterFactory(stringOrObjectFactory(VehicleDto::class.java) { id ->
                VehicleDto(id = id, vehicleNumber = "", brand = "", model = "", fuelType = "", manufacturingYear = null, kilometers = null, createdAt = null)
            })
            .registerTypeAdapterFactory(stringOrObjectFactory(ServiceDto::class.java) { id ->
                ServiceDto(id = id, name = "", description = null, price = 0.0, duration = null, category = null)
            })
            .registerTypeAdapterFactory(stringOrObjectFactory(AppointmentDto::class.java) { id ->
                AppointmentDto(
                    id = id, appointmentDate = null, status = null,
                    problemDescription = null, estimatedCost = null, finalCost = null,
                    mechanicNotes = null, customer = null, vehicle = null,
                    service = null, mechanic = null, inspectionChecklist = null,
                    rating = null, reviewComment = null, discountAmount = 0.0,
                    couponCode = null, handedOverAt = null, createdAt = null
                )
            })
            .create()
    }

    val apiService: GarejXApiService
        get() {
            return apiServiceInstance ?: synchronized(this) {
                val client = buildOkHttpClient(globalTokenManager)
                val retrofit = Retrofit.Builder()
                    .baseUrl(TokenManager.DEFAULT_BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create(resilientGson))
                    .build()
                val instance = retrofit.create(GarejXApiService::class.java)
                apiServiceInstance = instance
                instance
            }
        }

    fun getApiService(context: Context): GarejXApiService {
        return apiServiceInstance ?: synchronized(this) {
            val tokenManager = TokenManager(context.applicationContext)
            globalTokenManager = tokenManager
            val client = buildOkHttpClient(tokenManager)
            val retrofit = Retrofit.Builder()

                .baseUrl(TokenManager.DEFAULT_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(resilientGson))
                .build()

            val instance = retrofit.create(GarejXApiService::class.java)
            apiServiceInstance = instance
            instance
        }
    }

    private fun buildOkHttpClient(tokenManager: TokenManager?): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val dynamicAndAuthInterceptor = Interceptor { chain ->
            var request = chain.request()

            if (tokenManager != null) {

                val activeBaseUrl = runBlocking {
                    tokenManager.getServerUrl().first()
                }
                val customHttpUrl = activeBaseUrl.toHttpUrlOrNull()
                if (customHttpUrl != null) {
                    val newUrl = request.url.newBuilder()
                        .scheme(customHttpUrl.scheme)
                        .host(customHttpUrl.host)
                        .port(customHttpUrl.port)
                        .build()
                    request = request.newBuilder().url(newUrl).build()
                }

                val token = runBlocking {
                    tokenManager.getToken().first()
                }
                if (!token.isNullOrBlank()) {
                    request = request.newBuilder()
                        .addHeader("Authorization", "Bearer $token")
                        .build()
                }
            }

            chain.proceed(request)
        }

        return OkHttpClient.Builder()
            .addInterceptor(dynamicAndAuthInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(45, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()
    }
}
