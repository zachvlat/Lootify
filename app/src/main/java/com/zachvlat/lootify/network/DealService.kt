package com.zachvlat.lootify.network

import com.zachvlat.lootify.data.FreeGame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class DealService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val parser = DealParser()

    suspend fun fetchFreeGames(): Result<List<FreeGame>> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://www.cheapshark.com/api/1.0/deals?upperPrice=0&pageSize=60&pageNumber=0")
                .header("User-Agent", "Lootify Android app")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val message = if (response.code == 429) {
                        "CheapShark is rate limiting requests, try again in a minute."
                    } else {
                        "HTTP error: ${response.code}"
                    }
                    Result.failure(Exception(message))
                } else {
                    val body = response.body?.string()
                    if (body == null) {
                        Result.failure(Exception("Empty response"))
                    } else {
                        Result.success(parser.parse(body))
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
