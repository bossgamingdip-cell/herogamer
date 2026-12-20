package com.example.data.network

import com.example.data.model.DrawColor
import com.example.data.model.DrawEntry
import com.example.data.model.GameMode
import com.example.data.model.SizePrediction
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface WingoApiEndpoints {
    @GET("WINGO/{mode}/GetHistoryIssuePage.json")
    suspend fun getHistoryIssuePage(
        @Path("mode") mode: String,
        @Query("pageNo") pageNo: Int = 1,
        @Query("pageSize") pageSize: Int = 100,
        @Query("ts") ts: Long = System.currentTimeMillis()
    ): ResponseBody
}

class WingoApiClient {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val mapAdapter by lazy {
        val type = Types.newParameterizedType(
            Map::class.java,
            String::class.java,
            Any::class.java
        )
        moshi.adapter<Map<String, Any?>>(type)
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "DragonSignalVIP/1.0")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()
    }

    private val api: WingoApiEndpoints by lazy {
        Retrofit.Builder()
            .baseUrl("https://draw.arlottery01.com/")
            .client(okHttpClient)
            .build()
            .create(WingoApiEndpoints::class.java)
    }

    suspend fun fetchHistory(mode: GameMode, pageSize: Int = 100): Result<List<DrawEntry>> =
        withContext(Dispatchers.IO) {
            try {
                val rawBody = api.getHistoryIssuePage(
                    mode = mode.apiSegment,
                    pageNo = 1,
                    pageSize = pageSize,
                    ts = System.currentTimeMillis()
                ).string()

                val parsed = parseHistoryResponse(rawBody, mode)
                if (parsed.isEmpty()) {
                    Result.failure(IllegalStateException("Live server returned an empty draw list."))
                } else {
                    Result.success(parsed)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    @Suppress("UNCHECKED_CAST")
    internal fun parseHistoryResponse(rawJson: String, mode: GameMode): List<DrawEntry> {
        val root = mapAdapter.fromJson(rawJson) ?: return emptyList()
        val dataVal = root["data"]
        val listRaw: List<*>? = when {
            dataVal is Map<*, *> -> dataVal["list"] as? List<*>
            root["list"] is List<*> -> root["list"] as? List<*>
            dataVal is List<*> -> dataVal
            else -> null
        }
        if (listRaw.isNullOrEmpty()) return emptyList()

        val entries = ArrayList<DrawEntry>(listRaw.size)
        for (rawItem in listRaw) {
            val item = rawItem as? Map<*, *> ?: continue
            val issue = (item["issueNumber"] ?: item["issue"] ?: item["period"])?.toString().orEmpty().trim()
            val rawNum = (item["number"] ?: item["openNum"] ?: item["digit"])?.toString().orEmpty().trim()
            val digit = rawNum.toDoubleOrNull()?.toInt()?.coerceIn(0, 9) ?: continue
            if (issue.isBlank()) continue

            val rawColor = (item["colour"] ?: item["color"])?.toString()
            val color = DrawColor.fromRaw(rawColor, digit)
            val size = SizePrediction.fromDigit(digit)

            entries.add(
                DrawEntry(
                    issueNumber = issue,
                    digit = digit,
                    colorLabel = color,
                    sizeLabel = size,
                    gameMode = mode,
                    source = "API_LIVE"
                )
            )
        }
        return entries
    }
}
