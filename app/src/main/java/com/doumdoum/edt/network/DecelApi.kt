package com.doumdoum.edt.network

import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object DecelApi {

    private const val BASE_URL = "https://decel-sn4v.onrender.com"

    data class User(
        val email: String,
        val firstName: String,
        val lastName: String,
        val level: Int,
        val xp: Int,
        val dcBalance: Int
    )

    data class AuthResult(val token: String, val user: User)

    data class Transaction(
        val id: Long,
        val type: String,
        val amount: Int,
        val balanceAfter: Int,
        val description: String,
        val createdAt: String
    )

    data class Wallet(val balance: Int, val transactions: List<Transaction>)

    data class Pack(
        val id: Long,
        val name: String,
        val dcAmount: Int,
        val priceCfa: Int,
        val isPopular: Boolean
    )

    data class Order(
        val id: Long,
        val packName: String,
        val dcAmount: Int,
        val priceCfa: Int,
        val method: String,
        val status: String,
        val createdAt: String
    )

    data class Exam(
        val id: Long,
        val title: String,
        val subjectName: String,
        val durationMinutes: Int,
        val questionCount: Int
    )

    data class SessionResult(
        val id: Long,
        val examTitle: String,
        val subjectName: String,
        val score: Int,
        val totalQuestions: Int,
        val passed: Boolean,
        val completedAt: String?
    )

    data class ContentItem(
        val id: Long,
        val title: String,
        val description: String,
        val authorName: String,
        val subjectName: String,
        val dcPrice: Int,
        val isPurchased: Boolean
    )

    fun login(email: String, password: String): AuthResult {
        val body = JSONObject().put("email", email).put("password", password)
        return toAuthResult(request("/api/auth/login/", "POST", null, body), email)
    }

    fun register(fields: Map<String, String>): AuthResult {
        val body = JSONObject()
        fields.forEach { (key, value) -> body.put(key, value) }
        return toAuthResult(request("/api/auth/register/", "POST", null, body), fields["email"] ?: "")
    }

    fun me(token: String): User = toUser(request("/api/auth/me/", "GET", token, null))

    fun wallet(token: String): Wallet {
        val root = request("/api/wallet/", "GET", token, null)
        val transactions = mutableListOf<Transaction>()
        val array = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            transactions += Transaction(
                id = item.optLong("id"),
                type = item.optString("transaction_type"),
                amount = item.optInt("amount"),
                balanceAfter = item.optInt("balance_after"),
                description = item.optString("description"),
                createdAt = item.optString("created_at")
            )
        }
        return Wallet(balance = root.optInt("dc_balance"), transactions = transactions)
    }

    fun applyRechargeCode(token: String, code: String): String {
        val body = JSONObject().put("code", code)
        val root = request("/api/wallet/apply_code/", "POST", token, body)
        return if (root.has("error")) root.getString("error") else root.optString("message")
    }

    fun getPacks(): List<Pack> {
        val root = request("/api/packs/", "GET", null, null)
        return results(root).mapNotNull { item ->
            Pack(
                id = item.optLong("id"),
                name = item.optString("name"),
                dcAmount = item.optInt("dc_amount"),
                priceCfa = item.optInt("price_cfa"),
                isPopular = item.optBoolean("is_popular")
            )
        }
    }

    fun getOrders(token: String): List<Order> {
        val root = request("/api/orders/", "GET", token, null)
        return results(root).mapNotNull { item ->
            Order(
                id = item.optLong("id"),
                packName = item.optJSONObject("pack")?.optString("name") ?: "",
                dcAmount = item.optInt("dc_amount"),
                priceCfa = item.optInt("price_paid_cfa"),
                method = item.optString("payment_method"),
                status = item.optString("status"),
                createdAt = item.optString("created_at")
            )
        }
    }

    fun createOrder(token: String, packId: Long, method: String, reference: String): Order {
        val body = JSONObject()
            .put("pack_id", packId)
            .put("payment_method", method)
            .put("transaction_reference", reference)
        val item = request("/api/orders/", "POST", token, body)
        return Order(
            id = item.optLong("id"),
            packName = item.optJSONObject("pack")?.optString("name") ?: "",
            dcAmount = item.optInt("dc_amount"),
            priceCfa = item.optInt("price_paid_cfa"),
            method = item.optString("payment_method"),
            status = item.optString("status"),
            createdAt = item.optString("created_at")
        )
    }

    fun getExams(token: String): List<Exam> {
        val root = request("/api/exams/", "GET", token, null)
        return results(root).mapNotNull { item ->
            Exam(
                id = item.optLong("id"),
                title = item.optString("title"),
                subjectName = item.optString("subject_name"),
                durationMinutes = item.optInt("duration_minutes"),
                questionCount = item.optInt("question_count")
            )
        }
    }

    fun getSessions(token: String): List<SessionResult> {
        val root = request("/api/exam-sessions/", "GET", token, null)
        return results(root).mapNotNull { item ->
            SessionResult(
                id = item.optLong("id"),
                examTitle = item.optJSONObject("exam")?.optString("title") ?: "",
                subjectName = item.optJSONObject("exam")?.optString("subject_name") ?: "",
                score = item.optInt("score"),
                totalQuestions = item.optInt("total_questions"),
                passed = item.optBoolean("passed"),
                completedAt = if (item.isNull("completed_at")) null else item.optString("completed_at")
            )
        }
    }

    fun getCourses(token: String): List<ContentItem> =
        getContent(request("/api/courses/", "GET", token, null))

    fun getTDs(token: String): List<ContentItem> =
        getContent(request("/api/tds/", "GET", token, null))

    fun myReferralCode(token: String): String {
        val root = request("/api/referrals/my_code/", "GET", token, null)
        return root.optString("referral_code")
    }

    private fun getContent(root: JSONObject): List<ContentItem> =
        results(root).mapNotNull { item ->
            ContentItem(
                id = item.optLong("id"),
                title = item.optString("title"),
                description = item.optString("description"),
                authorName = item.optString("author_name"),
                subjectName = item.optString("subject_name"),
                dcPrice = item.optInt("dc_price"),
                isPurchased = item.optBoolean("is_purchased")
            )
        }

    private fun toAuthResult(root: JSONObject, fallbackEmail: String): AuthResult =
        AuthResult(
            token = root.optString("token"),
            user = root.optJSONObject("user")?.let { toUser(it) }
                ?: User(fallbackEmail, "", "", 1, 0, 0)
        )

    private fun toUser(item: JSONObject): User = User(
        email = item.optString("email"),
        firstName = item.optString("first_name"),
        lastName = item.optString("last_name"),
        level = item.optInt("level"),
        xp = item.optInt("total_xp"),
        dcBalance = item.optInt("dc_balance")
    )

    private fun results(root: JSONObject): List<JSONObject> {
        val array = root.optJSONArray("results") ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    private fun request(path: String, method: String, token: String?, body: JSONObject?): JSONObject {
        val connection = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "DECEL-Mobile/${Build.VERSION.SDK_INT}")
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
            throw IOException(errorMessage(code, text))
        }
        return JSONObject(text)
    }

    private fun errorMessage(code: Int, body: String): String {
        return try {
            val json = JSONObject(body)
            json.optString("error").takeIf { it.isNotBlank() }
                ?: json.keys().asSequence().mapNotNull { key ->
                    val value = json.opt(key)
                    when (value) {
                        is String -> "$key : $value"
                        is JSONArray -> if (value.length() > 0) "$key : ${value.optString(0)}" else null
                        else -> null
                    }
                }.firstOrNull()
                ?: "HTTP $code"
        } catch (e: Exception) {
            "HTTP $code"
        }
    }
}
