package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

object GeminiHtmlGenerator {
    private const val TAG = "GeminiHtmlGenerator"
    private const val MODEL = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // Data classes for request/response serialization
    data class TextPart(val text: String)
    data class Content(val parts: List<TextPart>)
    data class GenerateRequest(val contents: List<Content>, val systemInstruction: Content? = null)
    
    // Simple response parser because we want to extract candidates[0].content.parts[0].text
    @Suppress("UNCHECKED_CAST")
    suspend fun generateHtml(prompt: String, systemPrompt: String? = null): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "API Key is empty or placeholder!")
            return@withContext "<!-- Error: Gemini API key is not configured in the Secrets panel. -->\n" + getOfflineMockTemplate(prompt)
        }

        // Prepare request payload
        val contents = listOf(Content(listOf(TextPart(prompt))))
        val systemInstruction = systemPrompt?.let { Content(listOf(TextPart(it))) }
        val requestObj = GenerateRequest(contents, systemInstruction)
        
        val adapter = moshi.adapter(GenerateRequest::class.java)
        val jsonPayload = adapter.toJson(requestObj)

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = jsonPayload.toRequestBody(mediaType)

        val request = Request.Builder()
            .url("$BASE_URL?key=$apiKey")
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: "Unknown error"
                    Log.e(TAG, "Gemini API failed: Code ${response.code} - $errorBody")
                    return@withContext "<!-- API Error: ${response.message}. Falling back to mock. -->\n" + getOfflineMockTemplate(prompt)
                }

                val responseBody = response.body?.string() ?: return@withContext "<!-- Empty response from Gemini -->"
                
                // Parse manually via Moshi's map adapter to avoid complex nesting structures
                val mapAdapter = moshi.adapter(Map::class.java)
                val responseMap = mapAdapter.fromJson(responseBody)
                
                val candidates = responseMap?.get("candidates") as? List<*>
                val firstCandidate = candidates?.firstOrNull() as? Map<*, *>
                val contentMap = firstCandidate?.get("content") as? Map<*, *>
                val parts = contentMap?.get("parts") as? List<*>
                val firstPart = parts?.firstOrNull() as? Map<*, *>
                
                val text = firstPart?.get("text") as? String
                if (text != null) {
                    // Extract code blocks if Gemini returned markdown
                    cleanMarkdownCodeBlock(text)
                } else {
                    "<!-- No text in response. Raw: $responseBody -->\n" + getOfflineMockTemplate(prompt)
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "Network exception calling Gemini API", e)
            "<!-- Connection Error: ${e.localizedMessage}. Falling back to offline generator. -->\n" + getOfflineMockTemplate(prompt)
        }
    }

    private fun cleanMarkdownCodeBlock(markdown: String): String {
        var clean = markdown.trim()
        if (clean.startsWith("```html", ignoreCase = true)) {
            clean = clean.substring(7)
        } else if (clean.startsWith("```xml", ignoreCase = true)) {
            clean = clean.substring(6)
        } else if (clean.startsWith("```css", ignoreCase = true)) {
            clean = clean.substring(6)
        } else if (clean.startsWith("```javascript", ignoreCase = true)) {
            clean = clean.substring(13)
        } else if (clean.startsWith("```js", ignoreCase = true)) {
            clean = clean.substring(5)
        } else if (clean.startsWith("```", ignoreCase = true)) {
            clean = clean.substring(3)
        }

        if (clean.endsWith("```")) {
            clean = clean.substring(0, clean.length - 3)
        }
        return clean.trim()
    }

    private fun getOfflineMockTemplate(prompt: String): String {
        val title = if (prompt.length > 30) prompt.take(30) + "..." else prompt
        return """<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>$title</title>
    <style>
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
            background-color: #121212;
            color: #E0E0E0;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            min-height: 100vh;
            margin: 0;
            padding: 20px;
            text-align: center;
        }
        .container {
            max-width: 600px;
            background-color: #1E1E1E;
            padding: 30px;
            border-radius: 16px;
            box-shadow: 0 4px 20px rgba(0,0,0,0.5);
            border: 1px solid #333;
        }
        h1 {
            color: #BB86FC;
            margin-top: 0;
        }
        p {
            line-height: 1.6;
            color: #A0A0A0;
        }
        .btn {
            background-color: #03DAC6;
            color: #000;
            border: none;
            padding: 12px 24px;
            font-weight: bold;
            border-radius: 8px;
            cursor: pointer;
            margin-top: 15px;
            transition: opacity 0.2s;
        }
        .btn:hover {
            opacity: 0.9;
        }
    </style>
</head>
<body>
    <div class="container">
        <h1>Generated Website</h1>
        <p>This is a custom interactive template built for: <strong>$prompt</strong></p>
        <p>To access full generative capabilities, make sure to add your active <strong>Gemini API Key</strong> in the Secrets panel in AI Studio.</p>
        <button class="btn" onclick="alert('Welcome to your custom WebView Application!')">Launch Application</button>
    </div>
</body>
</html>"""
    }
}
