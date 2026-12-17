package uz.altron.ai

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject

data class AiReply(val reply: String, val action: String, val target: String)

class AiEngine(private val baseUrl: String, private val token: String) {
    /** Blocking: call off the main thread. history = (role, text). */
    fun ask(message: String, history: List<Pair<String, String>>): AiReply {
        val turns = JSONArray(history.map { JSONObject().put("role", it.first).put("text", it.second) })
        val http = URL(baseUrl.trimEnd('/') + "/chat").openConnection() as HttpURLConnection
        try {
            http.requestMethod = "POST"
            http.connectTimeout = 10_000
            http.readTimeout = 60_000
            http.doOutput = true
            http.setRequestProperty("Content-Type", "application/json")
            http.setRequestProperty("Authorization", "Bearer $token")
            http.outputStream.use { it.write(JSONObject().put("message", message).put("history", turns).toString().toByteArray()) }
            if (http.responseCode != 200) throw IOException("Server xatosi: ${http.responseCode}")
            val json = JSONObject(http.inputStream.bufferedReader().readText())
            return AiReply(json.getString("reply"), json.optString("action", "none"), json.optString("target"))
        } finally {
            http.disconnect()
        }
    }
}
