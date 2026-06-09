package com.example.util

import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

data class GeminiPart(
    val text: String? = null,
    val inlineData: GeminiInlineData? = null
)

data class GeminiInlineData(
    val mimeType: String,
    val data: String
)

data class GeminiContent(
    val parts: List<GeminiPart>
)

data class GeminiRequest(
    val contents: List<GeminiContent>
)

data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null
)

data class GeminiCandidate(
    val content: GeminiContent? = null
)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") key: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val api: GeminiApi = retrofit.create(GeminiApi::class.java)
}

object GeminiService {
    private inline fun getApiKey(): String {
        return BuildConfig.GEMINI_API_KEY
    }

    suspend fun calculateText(expressionText: String): String {
        if (getApiKey().isEmpty() || getApiKey() == "MY_GEMINI_API_KEY") {
            return "خطا: کلید Gemini API تنظیم نشده است. لطفاً آن را در بخش کلیدهای هوش مصنوعی سیستم تنظیم کنید."
        }

        val prompt = """
            شما یک دستیار هوش ریاضی هستید. عبارت روبه‌رو را محاسبه کنید و پاسخ دقیق ریاضی آن را استخراج کنید. پاسخی صمیمی و زیبا به زبان فارسی بدهید که همراه با مراحل ساده باشد.
            عبارت: "$expressionText"
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = prompt))
                )
            )
        )

        return try {
            val response = RetrofitClient.api.generateContent(getApiKey(), request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "پاسخی از سرور دریافت نشد."
        } catch (e: Exception) {
            "خطا در ارتباط با هوش مصنوعی: ${e.localizedMessage ?: e.message}"
        }
    }

    suspend fun scanFormula(bitmap: Bitmap): String {
        if (getApiKey().isEmpty() || getApiKey() == "MY_GEMINI_API_KEY") {
            return "خطا: کلید Gemini API تنظیم نشده است. لطفاً آن را در بخش کلیدهای هوش مصنوعی سیستم تنظیم کنید."
        }

        val base64Data = convertBitmapToBase64(bitmap)
        val prompt = """
            این تصویر حاوی یک فرمول، معادله یا مسئله ریاضی/فیزیک است. 
            لطفاً عبارت ریاضی داخل عکس را تشخیص دهید، سپس آن را تحلیل و حل کنید و پاسخ نهایی را به صورت کامل با فرمول‌های خوانا در اختیار کاربر قرار دهید. متن کاملاً به زبان فارسی باشد.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = prompt),
                        GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64Data))
                    )
                )
            )
        )

        return try {
            val response = RetrofitClient.api.generateContent(getApiKey(), request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "تشخیص فرمول ناموفق بود."
        } catch (e: Exception) {
            "خطا در اسکن تصویر: ${e.localizedMessage ?: e.message}"
        }
    }

    private fun convertBitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }
}
