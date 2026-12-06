package com.doumdoum.edt.network

import android.content.Context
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
        val dcBalance: Int,
        val isStaff: Boolean = false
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

    data class ExamChoice(val id: Long, val label: String?, val text: String)

    data class ExamQuestion(
        val id: Long,
        val text: String,
        val order: Int,
        val choices: List<ExamChoice>
    )

    data class ExamStart(
        val sessionId: Long,
        val timeRemainingSeconds: Int?,
        val questions: List<ExamQuestion>
    )

    data class QuestionResult(
        val questionId: Long,
        val questionText: String,
        val isCorrect: Boolean,
        val correctChoiceIds: List<Long>
    )

    data class ExamSubmitResult(
        val score: Int,
        val passed: Boolean,
        val correctCount: Int,
        val wrongCount: Int,
        val totalQuestions: Int,
        val netXp: Int,
        val dcEarned: Int,
        val isBestAttempt: Boolean,
        val questionResults: List<QuestionResult>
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

    data class AdminStats(
        val totalUsers: Int,
        val totalCourses: Int,
        val publishedCourses: Int,
        val totalTds: Int,
        val publishedTds: Int,
        val totalExams: Int,
        val activeExams: Int,
        val pendingOrders: Int,
        val completedOrders: Int
    )

    data class AdminItem(
        val id: Long,
        val title: String,
        val description: String,
        val subjectName: String,
        val authorName: String,
        val dcPrice: Int,
        val isPublished: Boolean
    )

    data class AdminOrder(
        val id: Long,
        val userName: String,
        val packName: String,
        val dcAmount: Int,
        val priceCfa: Int,
        val method: String,
        val reference: String,
        val status: String,
        val createdAt: String
    )

    data class ProfileStats(
        val totalXp: Int,
        val level: Int,
        val dcBalance: Int,
        val streakDays: Int,
        val badgesCount: Int,
        val examsTaken: Int,
        val avgScore: Int
    )

    data class LeaderboardEntry(
        val position: Int,
        val name: String,
        val level: Int,
        val totalXp: Int,
        val isMe: Boolean
    )

    data class Leaderboard(
        val entries: List<LeaderboardEntry>,
        val myRank: Int,
        val myXp: Int
    )

    data class FlashcardChoice(
        val id: Long,
        val label: String,
        val text: String,
        val isCorrect: Boolean
    )

    data class Flashcard(
        val id: Long,
        val text: String,
        val choices: List<FlashcardChoice>
    )

    data class Flashcards(
        val examId: Long,
        val examTitle: String,
        val subjectName: String,
        val questions: List<Flashcard>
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

    fun getExams(context: Context, token: String): List<Exam> =
        cachedList(context, token, "exams", "/api/exams/") { root ->
            results(root).mapNotNull { item ->
                Exam(
                    id = item.optLong("id"),
                    title = item.optString("title"),
                    subjectName = item.optString("subject_name"),
                    durationMinutes = item.optInt("duration_minutes"),
                    questionCount = item.optInt("question_count")
                )
            }
        }

    fun startExam(token: String, examId: Long): ExamStart {
        val root = request("/api/exams/$examId/start/", "POST", token, JSONObject())
        val questions = mutableListOf<ExamQuestion>()
        val questionArray = root.optJSONArray("questions") ?: JSONArray()
        for (i in 0 until questionArray.length()) {
            val question = questionArray.optJSONObject(i) ?: continue
            val choices = mutableListOf<ExamChoice>()
            val choiceArray = question.optJSONArray("choices") ?: JSONArray()
            for (j in 0 until choiceArray.length()) {
                val choice = choiceArray.optJSONObject(j) ?: continue
                choices += ExamChoice(
                    id = choice.optLong("id"),
                    label = if (choice.isNull("label")) null else choice.optString("label"),
                    text = choice.optString("text")
                )
            }
            questions += ExamQuestion(
                id = question.optLong("id"),
                text = question.optString("text"),
                order = question.optInt("order"),
                choices = choices
            )
        }
        return ExamStart(
            sessionId = root.optLong("session_id"),
            timeRemainingSeconds = if (root.isNull("time_remaining_seconds")) null else root.optInt("time_remaining_seconds"),
            questions = questions
        )
    }

    fun submitExam(token: String, examId: Long, answers: Map<Long, List<Long>>): ExamSubmitResult {
        val payload = JSONObject()
        answers.forEach { (questionId, choiceIds) ->
            val array = JSONArray()
            choiceIds.forEach { array.put(it) }
            payload.put(questionId.toString(), array)
        }
        val root = request("/api/exams/$examId/submit/", "POST", token, JSONObject().put("answers", payload))
        val questionResults = mutableListOf<QuestionResult>()
        val resultArray = root.optJSONArray("question_results") ?: JSONArray()
        for (i in 0 until resultArray.length()) {
            val item = resultArray.optJSONObject(i) ?: continue
            val correctIds = mutableListOf<Long>()
            val correctArray = item.optJSONArray("correct_choice_ids") ?: JSONArray()
            for (j in 0 until correctArray.length()) {
                correctIds += correctArray.optLong(j)
            }
            questionResults += QuestionResult(
                questionId = item.optLong("question_id"),
                questionText = item.optString("question_text"),
                isCorrect = item.optBoolean("is_correct"),
                correctChoiceIds = correctIds
            )
        }
        return ExamSubmitResult(
            score = root.optInt("score"),
            passed = root.optBoolean("passed"),
            correctCount = root.optInt("correct_count"),
            wrongCount = root.optInt("wrong_count"),
            totalQuestions = root.optInt("total_questions"),
            netXp = root.optInt("net_xp"),
            dcEarned = root.optInt("dc_earned"),
            isBestAttempt = root.optBoolean("is_best_attempt"),
            questionResults = questionResults
        )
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

    fun getCourses(context: Context, token: String): List<ContentItem> =
        cachedList(context, token, "courses", "/api/courses/", ::getContent)

    fun getTDs(context: Context, token: String): List<ContentItem> =
        cachedList(context, token, "tds", "/api/tds/", ::getContent)

    fun myReferralCode(token: String): String {
        val root = request("/api/referrals/my_code/", "GET", token, null)
        return root.optString("referral_code")
    }

    fun getProfileStats(token: String): ProfileStats {
        val root = request("/api/auth/stats/", "GET", token, null)
        return ProfileStats(
            totalXp = root.optInt("total_xp"),
            level = root.optInt("level"),
            dcBalance = root.optInt("dc_balance"),
            streakDays = root.optInt("streak_days"),
            badgesCount = root.optInt("badges_count"),
            examsTaken = root.optInt("exams_taken"),
            avgScore = root.optInt("avg_score")
        )
    }

    fun getLeaderboard(token: String): Leaderboard {
        val root = request("/api/leaderboard/", "GET", token, null)
        val entries = root.optJSONArray("entries")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                LeaderboardEntry(
                    position = item.optInt("position"),
                    name = item.optString("name"),
                    level = item.optInt("level"),
                    totalXp = item.optInt("total_xp"),
                    isMe = item.optBoolean("is_me")
                )
            }
        } ?: emptyList()
        return Leaderboard(
            entries = entries,
            myRank = root.optInt("my_rank"),
            myXp = root.optInt("my_xp")
        )
    }

    fun getFlashcards(token: String, examId: Long): Flashcards {
        val root = request("/api/exams/$examId/flashcards/", "GET", token, null)
        val questions = root.optJSONArray("questions")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val choices = item.optJSONArray("choices")?.let { choiceArray ->
                    (0 until choiceArray.length()).mapNotNull { choiceIndex ->
                        val choice = choiceArray.optJSONObject(choiceIndex)
                            ?: return@mapNotNull null
                        FlashcardChoice(
                            id = choice.optLong("id"),
                            label = choice.optString("label"),
                            text = choice.optString("text"),
                            isCorrect = choice.optBoolean("is_correct")
                        )
                    }
                } ?: emptyList()
                Flashcard(
                    id = item.optLong("id"),
                    text = item.optString("text"),
                    choices = choices
                )
            }
        } ?: emptyList()
        return Flashcards(
            examId = root.optLong("exam_id"),
            examTitle = root.optString("exam_title"),
            subjectName = root.optString("subject_name"),
            questions = questions
        )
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

    fun getAdminStats(token: String): AdminStats {
        val root = request("/api/admin/overview/", "GET", token, null)
        return AdminStats(
            totalUsers = root.optInt("total_users"),
            totalCourses = root.optInt("total_courses"),
            publishedCourses = root.optInt("published_courses"),
            totalTds = root.optInt("total_tds"),
            publishedTds = root.optInt("published_tds"),
            totalExams = root.optInt("total_exams"),
            activeExams = root.optInt("active_exams"),
            pendingOrders = root.optInt("pending_orders"),
            completedOrders = root.optInt("completed_orders")
        )
    }

    fun getAdminContent(token: String, type: String, published: Boolean?): List<AdminItem> {
        val suffix = published?.let { "?published=$it" } ?: ""
        val root = request("/api/admin/$type/$suffix", "GET", token, null)
        return results(root).mapNotNull { item ->
            AdminItem(
                id = item.optLong("id"),
                title = item.optString("title"),
                description = item.optString("description"),
                subjectName = item.optString("subject_name"),
                authorName = item.optString("author_name"),
                dcPrice = item.optInt("dc_price"),
                isPublished = item.optBoolean("is_published")
            )
        }
    }

    fun setAdminPublished(token: String, type: String, id: Long, published: Boolean): String {
        val action = if (published) "publish" else "unpublish"
        val root = request("/api/admin/$type/$id/$action/", "POST", token, JSONObject())
        return root.optString("message")
    }

    fun getAdminOrders(token: String, status: String): List<AdminOrder> {
        val root = request("/api/admin/orders/?status=$status", "GET", token, null)
        return results(root).mapNotNull { item ->
            AdminOrder(
                id = item.optLong("id"),
                userName = item.optJSONObject("user")?.optString("email") ?: "",
                packName = item.optJSONObject("pack")?.optString("name") ?: "",
                dcAmount = item.optInt("dc_amount"),
                priceCfa = item.optInt("price_paid_cfa"),
                method = item.optString("payment_method"),
                reference = item.optString("transaction_reference"),
                status = item.optString("status"),
                createdAt = item.optString("created_at")
            )
        }
    }

    fun validateAdminOrder(token: String, id: Long): String {
        val root = request("/api/admin/orders/$id/validate/", "POST", token, JSONObject())
        return root.optString("message")
    }

    fun rejectAdminOrder(token: String, id: Long): String {
        val root = request("/api/admin/orders/$id/reject/", "POST", token, JSONObject())
        return root.optString("message")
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
        dcBalance = item.optInt("dc_balance"),
        isStaff = item.optBoolean("is_staff")
    )

    private inline fun <T> cachedList(
        context: Context,
        token: String,
        key: String,
        path: String,
        parse: (JSONObject) -> List<T>
    ): List<T> {
        return try {
            val root = request(path, "GET", token, null)
            Session.cachePut(context, key, root.toString())
            parse(root)
        } catch (e: IOException) {
            if (e.message?.contains("401") == true) throw e
            val raw = Session.cacheGet(context, key) ?: throw e
            parse(JSONObject(raw))
        }
    }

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
