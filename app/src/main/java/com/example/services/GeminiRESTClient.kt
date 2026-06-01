package com.example.services

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

interface GeminiApiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiRESTClient {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val apiService: GeminiApiService = retrofit.create(GeminiApiService::class.java)

    suspend fun generateApp(prompt: String): String {
        val apiKey = try { BuildConfig.GEMINI_API_KEY } catch (e: Exception) { "" }
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return getFallbackResponse(prompt)
        }

        val systemPrompt = """
            You are AppForge AI, an expert no-code AI App Generator. Your job is to generate a custom mobile application configuration based on the user's prompt.
            You must output a highly tailored, structured JSON response with exactly this format:
            {
              "appName": "Value",
              "category": "Value",
              "themeColor": "#Hex",
              "isDarkTheme": true,
              "screens": [
                {
                  "name": "ScreenName",
                  "widgets": [
                    {
                      "type": "header" | "text" | "button" | "input" | "image" | "card" | "form",
                      "title": "Label content",
                      "description": "Sublabel or secondary text"
                    }
                  ]
                }
              ]
            }
            Do not include any other markdown formatting outside the JSON block. Your return MUST be pure, valid JSON.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.5f),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        return try {
            val response = apiService.generateContent("gemini-3.5-flash", apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "{}"
        } catch (e: Exception) {
            e.printStackTrace()
            getFallbackResponse(prompt)
        }
    }

    suspend fun chatWithAI(prompt: String, currentAppConfig: String): String {
        val apiKey = try { BuildConfig.GEMINI_API_KEY } catch (e: Exception) { "" }
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return getFallbackChatResponse(prompt, currentAppConfig)
        }

        val systemPrompt = """
            You are AppForge AI, an expert no-code AI Chat Assistant. The user is currently editing an app configured as:
            ${currentAppConfig}
            
            The user wants to modify their app (e.g., "Add a button", "change theme", "add home screen").
            Analyze their prompt and update the JSON of the app config accordingly.
            Important: You MUST return a valid JSON object ONLY containing the full updated configuration, matching the same schema structure. Do not wrap it in markdown.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.5f),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        return try {
            val response = apiService.generateContent("gemini-3.5-flash", apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: currentAppConfig
        } catch (e: Exception) {
            e.printStackTrace()
            getFallbackChatResponse(prompt, currentAppConfig)
        }
    }

    private fun getFallbackChatResponse(prompt: String, currentAppConfig: String): String {
        var json = currentAppConfig
        val lower = prompt.lowercase()

        // Match custom hex color
        val hexMatch = "#([A-Fa-f0-9]{6})".toRegex().find(prompt)
        if (hexMatch != null) {
            val hex = hexMatch.value
            json = json.replace(
                "\"themeColor\"\\s*:\\s*\"#[^\"]+\"".toRegex(),
                "\"themeColor\": \"$hex\""
            )
        } else if (lower.contains("pink")) {
            json = json.replace("\"themeColor\"\\s*:\\s*\"#[^\"]+\"".toRegex(), "\"themeColor\": \"#EC4899\"")
        } else if (lower.contains("blue")) {
            json = json.replace("\"themeColor\"\\s*:\\s*\"#[^\"]+\"".toRegex(), "\"themeColor\": \"#3B82F6\"")
        } else if (lower.contains("green")) {
            json = json.replace("\"themeColor\"\\s*:\\s*\"#[^\"]+\"".toRegex(), "\"themeColor\": \"#10B981\"")
        } else if (lower.contains("purple")) {
            json = json.replace("\"themeColor\"\\s*:\\s*\"#[^\"]+\"".toRegex(), "\"themeColor\": \"#8B5CF6\"")
        }

        // Dark theme toggle
        if (lower.contains("light")) {
            json = json.replace("\"isDarkTheme\"\\s*:\\s*true".toRegex(), "\"isDarkTheme\": false")
        } else if (lower.contains("dark")) {
            json = json.replace("\"isDarkTheme\"\\s*:\\s*false".toRegex(), "\"isDarkTheme\": true")
        }

        // Handle adding a widget
        if (lower.contains("add") || lower.contains("insert") || lower.contains("crate") || lower.contains("create") || lower.contains("append") || lower.contains("new") || lower.contains("button") || lower.contains("input") || lower.contains("text") || lower.contains("header") || lower.contains("card")) {
            val type = when {
                lower.contains("button") -> "button"
                lower.contains("input") || lower.contains("form") -> "input"
                lower.contains("image") -> "image"
                lower.contains("header") || lower.contains("title") -> "header"
                else -> "card"
            }
            val title = when (type) {
                "button" -> "Simulated Promo Button"
                "input" -> "Newsletter Subscription Form"
                "image" -> "Interactive Hero Display"
                "header" -> "Simulated Showcase Headline"
                else -> "Simulated Info Card"
            }
            val description = when (type) {
                "button" -> "Click to trigger simulated checkout reward flow."
                "input" -> "Enter user credentials for processing."
                "image" -> "Showcasing high quality custom vector elements."
                "header" -> "Workspace section structured and organized."
                else -> "Live preview detail item generated in real-time."
            }

            val target = "\"name\"\\s*:\\s*\"Home\""
            val regex = "($target.*?\"widgets\"\\s*:\\s*\\[)".toRegex(RegexOption.DOT_MATCHES_ALL)
            val match = regex.find(json)
            if (match != null) {
                val insertPoint = match.range.last + 1
                val newWidget = """
                    {
                      "type": "$type",
                      "title": "$title",
                      "description": "$description"
                    },
                """.trimIndent()
                json = StringBuilder(json).insert(insertPoint, "\n$newWidget").toString()
            }
        }

        return json
    }

    private fun getFallbackResponse(prompt: String): String {
        val lower = prompt.lowercase()
        val appName = when {
            lower.contains("shop") || lower.contains("e-commerce") || lower.contains("store") -> "ShopElite"
            lower.contains("chat") || lower.contains("social") || lower.contains("messenger") -> "UnionChat"
            lower.contains("recipe") || lower.contains("food") || lower.contains("cooking") -> "ChefMaster"
            lower.contains("sport") || lower.contains("tournament") || lower.contains("game") -> "ArenaPlay"
            lower.contains("fitness") || lower.contains("workout") || lower.contains("gym") -> "PulseFit"
            lower.contains("finance") || lower.contains("money") || lower.contains("budget") -> "WealthFlow"
            else -> "AppCraft"
        }
        val category = when {
            lower.contains("shop") || lower.contains("e-commerce") || lower.contains("store") -> "E-commerce"
            lower.contains("chat") || lower.contains("social") || lower.contains("messenger") -> "Social Media"
            lower.contains("recipe") || lower.contains("food") || lower.contains("cooking") -> "Booking App"
            lower.contains("sport") || lower.contains("tournament") || lower.contains("game") -> "Tournament App"
            lower.contains("fitness") || lower.contains("workout") || lower.contains("gym") -> "Education App"
            lower.contains("finance") || lower.contains("money") || lower.contains("budget") -> "Finance App"
            else -> "Business App"
        }
        val themeColor = when (category) {
            "E-commerce" -> "#EC4899"
            "Social Media" -> "#3B82F6"
            "Tournament App" -> "#F59E0B"
            "Finance App" -> "#10B981"
            else -> "#6366F1"
        }

        return """
        {
          "appName": "$appName",
          "category": "$category",
          "themeColor": "$themeColor",
          "isDarkTheme": true,
          "screens": [
            {
              "name": "Home",
              "widgets": [
                {
                  "type": "header",
                  "title": "Welcome to $appName",
                  "description": "Explore and manage your dashboard features directly."
                },
                {
                  "type": "card",
                  "title": "Featured Activity",
                  "description": "Track custom analytics, items, and settings with real-time updates."
                },
                {
                  "type": "input",
                  "title": "Enter your username",
                  "description": "Setup personal profile identification."
                },
                {
                  "type": "button",
                  "title": "Proceed Action",
                  "description": "Trigger primary app event workflow."
                }
              ]
            },
            {
              "name": "Dashboard",
              "widgets": [
                {
                  "type": "header",
                  "title": "User Workspace",
                  "description": "Monitor charts, active feeds, and user databases."
                },
                {
                  "type": "card",
                  "title": "Active Operations Status",
                  "description": "Sync frequency: Standard (Every 10 seconds). Offline mode enabled."
                }
              ]
            },
            {
              "name": "Profile",
              "widgets": [
                {
                  "type": "header",
                  "title": "My Account Configuration",
                  "description": "Basic details, subscription status, and credentials."
                },
                {
                  "type": "card",
                  "title": "Free Plan Tier",
                  "description": "You can upgrade to AppForge AI Pro anytime for unlimited projects."
                }
              ]
            }
          ]
        }
        """.trimIndent()
    }
}
