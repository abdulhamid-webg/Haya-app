package com.example.integration.islamic

import com.example.data.local.QuranAyahCacheEntity
import com.example.data.local.QuranSurahCacheEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fetches verified Uthmani Arabic Qur'an metadata and verses from AlQuran Cloud API
 * (https://api.alquran.cloud, sourced from Tanzil Uthmani text).
 * Preserves the exact Arabic text without alteration, generation, or paraphrasing.
 */
object QuranApiClient {

    private const val BASE_URL = "https://api.alquran.cloud/v1"
    const val SOURCE_ATTRIBUTION = "AlQuran Cloud API · Tanzil Uthmani Script"

    // Standard starting Juz for each Surah (1..114) for immediate Juz navigation
    private val surahJuzMap = intArrayOf(
        1, 1, 3, 4, 6, 7, 8, 9, 10, 11, 11, 12, 13, 13, 14, 14, 15, 15, 16, 16,
        17, 17, 18, 18, 18, 19, 19, 20, 20, 21, 21, 21, 21, 22, 22, 22, 23, 23, 23, 24,
        24, 25, 25, 25, 25, 26, 26, 26, 26, 26, 26, 27, 27, 27, 27, 27, 27, 28, 28, 28,
        28, 28, 28, 28, 28, 28, 29, 29, 29, 29, 29, 29, 29, 29, 29, 29, 29, 30, 30, 30,
        30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30,
        30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30
    )

    suspend fun fetchSurahList(): Result<List<QuranSurahCacheEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = httpGet("$BASE_URL/surah")
            val json = JSONObject(body)
            val data = json.getJSONArray("data")
            buildList(data.length()) {
                for (i in 0 until data.length()) {
                    val obj = data.getJSONObject(i)
                    val number = obj.getInt("number")
                    add(
                        QuranSurahCacheEntity(
                            number = number,
                            arabicName = obj.getString("name"),
                            englishName = obj.getString("englishName"),
                            englishTranslation = obj.optString("englishNameTranslation", ""),
                            revelationType = obj.optString("revelationType", ""),
                            numberOfAyahs = obj.getInt("numberOfAyahs"),
                            juzStart = surahJuzMap.getOrElse(number - 1) { 1 },
                            isDownloaded = false,
                            sourceAttribution = SOURCE_ATTRIBUTION
                        )
                    )
                }
            }
        }
    }

    suspend fun fetchSurahUthmaniAyahs(surahNumber: Int): Result<List<QuranAyahCacheEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(surahNumber in 1..114) { "Invalid Surah number: $surahNumber" }
                val body = httpGet("$BASE_URL/surah/$surahNumber/quran-uthmani")
                val json = JSONObject(body)
                val data = json.getJSONObject("data")
                val ayahs = data.getJSONArray("ayahs")
                buildList(ayahs.length()) {
                    for (i in 0 until ayahs.length()) {
                        val a = ayahs.getJSONObject(i)
                        add(
                            QuranAyahCacheEntity(
                                surahNumber = surahNumber,
                                numberInSurah = a.getInt("numberInSurah"),
                                numberGlobal = a.getInt("number"),
                                juz = a.optInt("juz", surahJuzMap.getOrElse(surahNumber - 1) { 1 }),
                                page = a.optInt("page", 1),
                                arabicText = a.getString("text")
                            )
                        )
                    }
                }
            }
        }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Server returned HTTP $code for Qur'an request.")
            }
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
