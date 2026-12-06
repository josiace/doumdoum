package com.doumdoum.edt.network

import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object DecelApi {

    private const val BASE_URL = "https://decel-sn4v.onrender.com"

    data class DecelExam(
        val id: Long,
        val title: String,
        val subjectName: String,
        val durationMinutes: Int,
        val questionCount: Int
    )

    data class LoginResult(
        val token: String,
        val firstName: String,
        val email: String
    )

    fun login(email: String, password: String): LoginResult {
        val body = JSONObject().put("email", email).put("password", password)
        val root = request("/api/auth/login/", "POST", null, body)
        val token = root.optString("token")
        if (token.isBlank()) throw IOException("Réponse de connexion invalide")
        val user = root.optJSONObject("user")
        return LoginResult(
            token = token,
            firstName = user?.optString("first_name") ?: "",
            email = user?.optString("email") ?: email
        )
    }

    fun getExams(token: String): List<DecelExam> {
        val root = request("/api/exams/", "GET", token, null)
        val results = root.optJSONArray("results") ?: JSONArray()
        return (0 until results.length()).mapNotNull { i ->
            val item = results.optJSONObject(i) ?: return@mapNotNull null
            DecelExam(
                id = item.optLong("id"),
                title = item.optString("title"),
                subjectName = item.optString("subject_name"),
                durationMinutes = item.optInt("duration_minutes"),
                questionCount = item.optInt("question_count")
            )
        }
    }

    private fun request(path: String, method: String, token: String?, body: JSONObject?): JSONObject {
        val connection = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "DoumEDT/${Build.VERSION.SDK_INT}")
            if (token != null) {
                setRequestProperty("Authorization", "Token $token")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        connection.disconnect()
        if (code !in 200..299) {
            throw IOException("HTTP $code")
        }
        return JSONObject(text)
    }
}
