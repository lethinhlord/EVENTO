package com.eventconcierge.app.data.remote

import com.eventconcierge.app.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Module API client: cấu hình Retrofit/OkHttp dùng chung cho toàn bộ API gọi ngoài backend.
// API_BASE_URL lấy từ local.properties/app-secrets.properties nên không hard-code endpoint môi trường thật.
object ApiClientFactory {
    // Ghi log mức BASIC để debug endpoint/status mà không in body chứa dữ liệu cá nhân.
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    // OkHttpClient dùng interceptor chung cho các request sync, invitation, feedback, venue.
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    // Retrofit service được lazy init để chỉ tạo khi app thật sự cần gọi backend.
    val api: EventConciergeApi by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EventConciergeApi::class.java)
    }
}
