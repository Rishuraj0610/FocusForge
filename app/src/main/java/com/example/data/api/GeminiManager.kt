package com.example.data.api

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GeminiManager {
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    suspend fun generateCoachInsights(
        totalScreenTimeMinutes: Int,
        blockedAppsCount: Int,
        totalCompletedSessionsCount: Int,
        currentStreak: Int,
        distractingAppUsageReport: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = com.example.BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API key is missing or not configured.\n\nTo unlock personalized live AI recommendations from the PresentAI productivity psychologist, enter your GEMINI_API_KEY in the Secrets panel in the Google AI Studio UI."
        }
        
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
        
        val systemPrompt = """
            You are "PresentAI", an elite AI productivity and digital wellness psychologist coach.
            Your style: Friendly but firm, emotionally intelligent, highly actionable, using modern psychological framing (like implementation intentions, atomic habits, dopamine-detox). Avoid generic advice; give 3 concrete micro-tactics. Speak in the active voice.
        """.trimIndent()

        val userPrompt = """
            Currently today:
            - Total Screen Time: $totalScreenTimeMinutes minutes
            - Blocked distracting apps: $blockedAppsCount apps
            - Focus sessions completed: $totalCompletedSessionsCount sessions
            - Streak: $currentStreak days
            - Distracting App Usage: $distractingAppUsageReport
            
            Synthesize these stats. Give me a 150-word habit recommendation:
            1. An encouraging, emotionally intelligent observation about their current pattern.
            2. A highly specific recommendation based on their usage.
            3. A mini focus strategy to employ right now.
            Make it look beautifully formatted for mobile with line breaks, and bullet points. Never use plain text hashes or directories.
        """.trimIndent()

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(
                    JSONObject().put("text", userPrompt)
                ))
            ))
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(
                JSONObject().put("text", systemPrompt)
            )))
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = jsonRequest.toString().toRequestBody(mediaType)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext "PresentAI Coach is sync-negotiating.\n\nUnable to fetch advice: Server returned code ${response.code}."
                }
                val bodyString = response.body?.string() ?: return@withContext "No response from PresentAI coach."
                val jsonResponse = JSONObject(bodyString)
                val text = jsonResponse
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                text
            }
        } catch (e: Exception) {
            "PresentAI is currently in quiet concentration mode. Let's start a 25-minute Pomodoro in the Space Glow environment to build immediate focus momentum!"
        }
    }
}
