package com.ute.cinenow.network

import android.content.Context
import com.ute.cinenow.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Khởi tạo Retrofit dùng chung cho toàn app Android, tự động gắn JWT Bearer token nếu đã đăng nhập.
 */
object ApiClient {

    @Volatile
    private var retrofitInstance: Retrofit? = null

    fun getRetrofit(context: Context): Retrofit {
        return retrofitInstance ?: synchronized(this) {
            retrofitInstance ?: buildRetrofit(context.applicationContext).also {
                retrofitInstance = it
            }
        }
    }

    fun <T> createService(context: Context, serviceClass: Class<T>): T {
        return getRetrofit(context).create(serviceClass)
    }

    inline fun <reified T> service(context: Context): T {
        return createService(context, T::class.java)
    }

    private fun buildRetrofit(appContext: Context): Retrofit {
        val tokenManager = TokenManager(appContext)

        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val token = tokenManager.getAccessToken()
            val request = if (!token.isNullOrBlank()) {
                original.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                original
            }
            chain.proceed(request)
        }

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
