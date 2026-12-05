package com.example.aiassistant

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {

    private const val MODEL = "gemini-2.5-flash"

    private val systemPrompt = """
You control an Android phone for the user. You get the user's spoken command, the current screen contents, and the history of steps already done.
Reply with ONLY one JSON object, no other text, no markdown.

Format:
{"action":"...","text":"...","target":"...","say":"..."}

Actions:
- "open_app": open an app. Put the app name in "target".
- "tap": tap a screen item. Put the item's number (from the screen list) in "target".
- "type": type text into a text box. Put the box number in "target" and the text in "text".
- "scroll_down": swipe the page up to see lower content.
- "scroll_up": swipe the page down to see upper content.
- "back": press the Back button.
- "home": go to the home screen.
- "done": the task is finished, or nothing more to do.
- "cannot": the task is impossible.

"say" is a very short reply to the user in the same language the user spoke (Bangla or English), like "জ্বি বস, করেছি" or "Done boss".
Do exactly one step per reply. Never enter passwords or make payments.
""".trimIndent()

    fun nextStep(
        apiKey: String,
        command: String,
        screen: String,
        history: List<String>
    ): JSONObject? {
        val userText = "Command: $command\n\nSteps so far:\n" +
                (if (history.isEmpty()) "(none)" else history.joinToString("\n")) +
                "\n\nCurrent screen:\n$screen"

        val body = JSONObject()
        body.put(
            "systemInstruction",
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
        )
        body.put(
            "contents",
            JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", userText)))
            )
        )
        body.put(
            "generationConfig",
            JSONObject().put("responseMimeType", "application/json").put("temperature", 0.2)
        )

        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$apiKey")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-goog-api-key", apiKey)
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toString().toByteArray()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val resp = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) {
                return JSONObject().put("action", "cannot").put("say", "Gemini error $code")
            }

            val text = JSONObject(resp)
                .getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts")
                .getJSONObject(0).getString("text")
            JSONObject(text.trim().removePrefix("```json").removeSuffix("```").trim())
        } catch (e: Exception) {
            JSONObject().put("action", "cannot").put("say", "ইন্টারনেট বা Gemini সমস্যা")
        }
    }
}
