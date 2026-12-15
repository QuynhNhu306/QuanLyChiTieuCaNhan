package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quanlychitieucanhan.data.database.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.Inet6Address
import java.net.InetAddress
import java.text.Normalizer
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.TimeUnit

// ── Cấu hình Gemini AI bên thứ 3 ─────────────────────────────────────────────
object AiConfig {
    const val MODEL = "gemini-3.8-flash"
    // Model dự phòng: tự dùng khi model chính quá tải (503), hết lượt (429) hoặc không có quyền (404)
    const val FALLBACK_MODEL = "gemini-3.5-flash"
    const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/"

    // DÁN KEY MỚI (tạo trong Google AI Studio) VÀO ĐÂY.
    const val API_KEY = "AQ.Ab8RN6K2cGUy8YLE9CzURMZv0onL-Uc3GfgKfCVCU9KMiVDSkQ"

    const val MAX_OUTPUT_TOKENS = 4096      // Model 3.x cần dư chỗ cho phần suy luận
    const val THINKING_LEVEL = "low"
    const val MAX_KNOWLEDGE_CHARS = 15_000  // Giới hạn tài liệu gửi kèm khi không tìm được đoạn liên quan
    const val HISTORY_SIZE = 6              // Số tin nhắn gần nhất gửi kèm để AI nhớ ngữ cảnh

    // true: hiện lý do lỗi Gemini trong khung chat (để debug).
    const val SHOW_ERROR_IN_CHAT = false
}

data class ChatMessage(
    val text: String,
    val isUser: Boolean // true = người dùng, false = AI
)

// Một cuộc trò chuyện đã lưu (hiển thị trong mục "Lịch sử")
data class ChatSession(
    val id: Long,
    val title: String,
    val messages: List<ChatMessage>, // không gồm lời chào
    val updatedAt: Long
)

private const val OFFLINE_TAG = "(Chế độ offline)"

private const val GREETING =
    "Xin chào! Tôi là Trợ lý & Cố vấn tài chính AI. " +
            "Bạn muốn hỏi điều gì hôm nay?"

// Từ phổ biến (không dấu) bỏ qua khi tìm kiếm trong tài liệu
private val STOPWORDS = setOf(
    "cua", "the", "nao", "nhu", "thi", "cho", "toi", "ban", "hay", "khong", "duoc",
    "mot", "cac", "nhung", "nay", "trong", "voi", "khi", "can", "muon", "hoi",
    "giai", "thich", "biet", "sao", "nhieu", "bao", "gi"
)

class AIViewModel(application: Application) : AndroidViewModel(application) {

    // ── UI state ──────────────────────────────────────────────────────────────
    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(ChatMessage(GREETING, false))
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // ── OkHttp Client ─────────────────────────────────────────────────────────
    private val httpClient = OkHttpClient.Builder()
        // Ưu tiên IPv4: máy ảo Android hay bị kẹt khi kết nối bằng IPv6
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> =
                Dns.SYSTEM.lookup(hostname).sortedBy { it is Inet6Address }
        })
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(55, TimeUnit.SECONDS)
        .build()

    // ── Tri thức tài chính (đọc từ assets) ────────────────────────────────────
    @Volatile private var financialKnowledgeCache: String = ""
    @Volatile private var knowledgeChunks: List<Pair<String, String>> = emptyList()

    // ── Context tài chính ─────────────────────────────────────────────────────
    private var userId: Int = 0
    private var totalIncome: Double = 0.0
    private var totalExpense: Double = 0.0
    private var currentBalance: Double = 0.0
    private var currentMonth: Int = LocalDate.now().monthValue
    private var currentYear: String = LocalDate.now().year.toString()

    // Tải tài liệu ngay khi khởi tạo
    private val knowledgeJob: Job = viewModelScope.launch(Dispatchers.IO) {
        val text = loadKnowledgeFromAssets()
        financialKnowledgeCache = text
        knowledgeChunks = buildChunks(text)
    }

    // ── Lịch sử các cuộc trò chuyện ───────────────────────────────────────────
    private val chatPrefs by lazy {
        getApplication<Application>().getSharedPreferences("ai_chat_history", Context.MODE_PRIVATE)
    }
    private val _sessions = MutableStateFlow<List<ChatSession>>(emptyList())
    val sessions: StateFlow<List<ChatSession>> = _sessions.asStateFlow()

    private var currentSessionId: Long? = null
    private var loadedUserId: Int? = null
    private val maxSessions = 30
    private val maxMessagesPerSession = 100

    init {
        loadedUserId = userId
        _sessions.value = loadSessions(userId)
    }

    private fun sessionsKey(uid: Int) = "sessions_$uid"

    private fun parseMessages(arr: JSONArray): List<ChatMessage> =
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ChatMessage(o.getString("text"), o.getBoolean("isUser"))
        }

    private fun sessionsToJson(list: List<ChatSession>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("updatedAt", s.updatedAt)
                put("messages", JSONArray().apply {
                    s.messages.forEach { m ->
                        put(JSONObject().put("text", m.text).put("isUser", m.isUser))
                    }
                })
            })
        }
        return arr.toString()
    }

    private fun persistSessions() {
        chatPrefs.edit().putString(sessionsKey(userId), sessionsToJson(_sessions.value)).apply()
    }

    private fun loadSessions(uid: Int): List<ChatSession> {
        val raw = chatPrefs.getString(sessionsKey(uid), null)
        if (raw != null) {
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ChatSession(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        messages = parseMessages(o.getJSONArray("messages")),
                        updatedAt = o.getLong("updatedAt")
                    )
                }
            }.getOrDefault(emptyList())
        }
        val old = chatPrefs.getString("messages_$uid", null) ?: return emptyList()
        return runCatching {
            val msgs = parseMessages(JSONArray(old))
            if (msgs.isEmpty()) {
                emptyList()
            } else {
                val now = System.currentTimeMillis()
                val migrated = listOf(
                    ChatSession(
                        now,
                        msgs.firstOrNull { it.isUser }?.text?.take(50) ?: "Cuộc trò chuyện trước",
                        msgs,
                        now
                    )
                )
                chatPrefs.edit()
                    .putString(sessionsKey(uid), sessionsToJson(migrated))
                    .remove("messages_$uid")
                    .apply()
                migrated
            }
        }.getOrDefault(emptyList())
    }

    private fun syncCurrentSession() {
        val msgs = _messages.value.drop(1).takeLast(maxMessagesPerSession)
        if (msgs.isEmpty()) return
        val now = System.currentTimeMillis()
        val id = currentSessionId ?: now.also { currentSessionId = it }
        val title = msgs.firstOrNull { it.isUser }?.text?.take(50) ?: "Cuộc trò chuyện"
        val updated = ChatSession(id, title, msgs, now)
        _sessions.value = (listOf(updated) + _sessions.value.filter { it.id != id }).take(maxSessions)
        persistSessions()
    }

    fun openSession(id: Long) {
        val s = _sessions.value.firstOrNull { it.id == id } ?: return
        currentSessionId = s.id
        _messages.value = listOf(ChatMessage(GREETING, false)) + s.messages
    }

    fun deleteSession(id: Long) {
        _sessions.value = _sessions.value.filter { it.id != id }
        if (currentSessionId == id) {
            currentSessionId = null
            _messages.value = listOf(ChatMessage(GREETING, false))
        }
        persistSessions()
    }

    fun clearAllHistory() {
        _sessions.value = emptyList()
        currentSessionId = null
        _messages.value = listOf(ChatMessage(GREETING, false))
        persistSessions()
    }

    fun updateFinancialContext(
        userId: Int, income: Double, expense: Double,
        balance: Double, month: Int, year: String
    ) {
        this.userId = userId
        this.totalIncome = income
        this.totalExpense = expense
        this.currentBalance = balance
        this.currentMonth = month
        this.currentYear = year
        if (loadedUserId != userId) {
            loadedUserId = userId
            currentSessionId = null
            _messages.value = listOf(ChatMessage(GREETING, false))
            _sessions.value = loadSessions(userId)
        }
    }

    // ── Gửi tin nhắn: ưu tiên Gemini, lỗi thì fallback sang Local RAG ─────────
    fun sendMessage(userQuery: String) {
        if (userQuery.isBlank()) return
        appendMessage(ChatMessage(userQuery, true))

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val reply = callGeminiApi(userQuery)
                val cleanReply = cleanText(reply)
                appendMessage(ChatMessage(cleanReply, false))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AI_HYBRID", "Gemini lỗi: ${e.message}. Chuyển sang Local RAG.", e)
                val fallbackReply = withContext(Dispatchers.Default) {
                    knowledgeJob.join()
                    generateRAGResponse(userQuery.lowercase())
                }
                val cleanFallback = cleanText(fallbackReply)
                val errorLine = if (AiConfig.SHOW_ERROR_IN_CHAT) {
                    "\n⚠️ Lỗi Gemini: ${e.javaClass.simpleName}: ${e.message?.take(300)}\n"
                } else ""
                appendMessage(ChatMessage("$OFFLINE_TAG$errorLine\n$cleanFallback", false))
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Hàm làm sạch văn bản: xóa hoàn toàn dấu sao (*) và mã tài liệu (FIN01...)
    private fun cleanText(input: String): String {
        return input
            .replace("*", "")
            .replace(Regex("FIN\\d+[-_\\s]*", RegexOption.IGNORE_CASE), "")
            .replace("  ", " ")
            .trim()
    }

    // ── Gọi Gemini REST API ───────────────────────────────────────────────────
    private suspend fun callGeminiApi(userQuery: String): String = withContext(Dispatchers.IO) {
        val apiKey = AiConfig.API_KEY.trim()
        if (apiKey.isBlank() || apiKey.startsWith("DAN_KEY") || apiKey.startsWith("YOUR_")) {
            throw Exception("API Key chưa được cấu hình")
        }

        knowledgeJob.join()
        val systemContext = buildContextFromDb(userQuery)

        val body = JSONObject().apply {
            put("system_instruction", JSONObject().put(
                "parts", JSONArray().put(JSONObject().put("text", systemContext))
            ))
            put("contents", buildContents(userQuery))
            put("generationConfig", JSONObject().apply {
                put("maxOutputTokens", AiConfig.MAX_OUTPUT_TOKENS)
                if (AiConfig.THINKING_LEVEL.isNotBlank()) {
                    put("thinkingConfig", JSONObject().put("thinkingLevel", AiConfig.THINKING_LEVEL))
                }
            })
        }
        val bodyString = body.toString()

        var lastError: Exception? = null
        for (model in listOf(AiConfig.MODEL, AiConfig.FALLBACK_MODEL).distinct()) {
            val request = Request.Builder()
                .url("${AiConfig.BASE_URL}$model:generateContent")
                .addHeader("x-goog-api-key", apiKey)
                .addHeader("Content-Type", "application/json")
                .post(bodyString.toRequestBody("application/json".toMediaType()))
                .build()
            try {
                val startMs = System.currentTimeMillis()
                val responseBody = postWithRetry(request)
                Log.d("AI_HYBRID", "[$model] phản hồi sau ${System.currentTimeMillis() - startMs} ms")
                return@withContext extractText(responseBody)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.w("AI_HYBRID", "Model $model lỗi: ${e.message}")
                val msg = e.message.orEmpty()
                val switchModel = e is IOException || msg.startsWith("HTTP 503") || msg.startsWith("HTTP 429") ||
                        msg.startsWith("HTTP 404") || msg.startsWith("HTTP 500")
                if (!switchModel) throw e
            }
        }
        throw lastError ?: Exception("Không gọi được Gemini")
    }

    private suspend fun postWithRetry(request: Request): String {
        val maxAttempts = 3
        for (attempt in 1..maxAttempts) {
            httpClient.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (response.isSuccessful) return text
                val retryable = response.code == 429 || response.code == 503
                if (!(retryable && attempt < maxAttempts)) {
                    throw Exception("HTTP ${response.code}: ${extractError(text)}")
                }
            }
            delay(2000L * attempt)
        }
        throw Exception("Không nhận được phản hồi từ Gemini")
    }

    private fun extractError(body: String): String =
        runCatching { JSONObject(body).getJSONObject("error").getString("message") }
            .getOrDefault(body.take(300))

    private fun extractText(responseBody: String): String {
        val parts = JSONObject(responseBody)
            .optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")

        val sb = StringBuilder()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                sb.append(parts.optJSONObject(i)?.optString("text", "") ?: "")
            }
        }
        val result = sb.toString().trim()
        if (result.isEmpty()) {
            throw Exception("Gemini không trả về nội dung (có thể bị chặn an toàn hoặc bị cắt do giới hạn token)")
        }
        return result
    }

    private fun buildContents(userQuery: String): JSONArray {
        val history = _messages.value
            .drop(1)
            .filter { !it.text.startsWith(OFFLINE_TAG) }
            .takeLast(AiConfig.HISTORY_SIZE)
            .dropWhile { !it.isUser }

        val arr = JSONArray()
        for (m in history) {
            arr.put(JSONObject().apply {
                put("role", if (m.isUser) "user" else "model")
                put("parts", JSONArray().put(JSONObject().put("text", m.text)))
            })
        }
        val last = history.lastOrNull()
        if (last == null || !last.isUser || last.text != userQuery) {
            arr.put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userQuery)))
            })
        }
        return arr
    }

    private fun loadKnowledgeFromAssets(): String {
        return try {
            val assetManager = getApplication<Application>().assets
            val folders = assetManager.list("financial_knowledge") ?: emptyArray<String>()
            val sb = StringBuilder()
            for (folder in folders) {
                val files = assetManager.list("financial_knowledge/$folder") ?: emptyArray<String>()
                for (file in files) {
                    if (file.endsWith(".txt")) {
                        assetManager.open("financial_knowledge/$folder/$file").bufferedReader().use { reader ->
                            sb.append(reader.readText()).append("\n\n")
                        }
                    }
                }
            }
            sb.toString()
        } catch (e: Exception) {
            Log.e("AI_HYBRID", "Không đọc được tài liệu trong assets", e)
            ""
        }
    }

    private fun buildChunks(text: String): List<Pair<String, String>> {
        val chunks = mutableListOf<String>()
        text.split(Regex("\\n\\s*\\n"))
            .map { it.trim() }
            .filter { it.length >= 30 }
            .forEach { para ->
                if (para.length <= 900) {
                    chunks.add(para)
                } else {
                    val sb = StringBuilder()
                    for (line in para.lines()) {
                        if (sb.isNotEmpty() && sb.length + line.length > 900) {
                            chunks.add(sb.toString().trim())
                            sb.clear()
                        }
                        sb.append(line).append('\n')
                    }
                    if (sb.isNotBlank()) chunks.add(sb.toString().trim())
                }
            }
        return chunks.map { it to normalize(it) }
    }

    private fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')

    private fun searchKnowledge(query: String, topK: Int = 2): List<String> {
        val keywords = normalize(query)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in STOPWORDS }
            .distinct()
        if (keywords.isEmpty() || knowledgeChunks.isEmpty()) return emptyList()

        val minScore = if (keywords.size <= 2) keywords.size else maxOf(2, keywords.size / 2)
        return knowledgeChunks
            .map { (original, norm) -> original to keywords.count { norm.contains(it) } }
            .filter { it.second >= minScore }
            .sortedByDescending { it.second }
            .take(topK)
            .map { it.first }
    }

    // ── Build Context từ Room DB và tài liệu ──────────────────────────────────
    private suspend fun buildContextFromDb(userQuery: String): String = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(getApplication())

        val transactions = runCatching {
            db.transactionDao().getTransactionsByMonth(userId, currentMonth, currentYear).first()
        }.getOrDefault(emptyList())
        val categories = runCatching {
            db.categoryDao().getCategoriesForUser(userId).first()
        }.getOrDefault(emptyList())
        val wallets = runCatching {
            db.walletDao().getWalletsForUser(userId).first()
        }.getOrDefault(emptyList())
        val budgets = runCatching {
            db.budgetDao().getBudgetsByMonth(userId, currentMonth, currentYear.toInt()).first()
        }.getOrDefault(emptyList())

        val catMap = categories.associateBy { it.categoryId }

        val expenseSummary = transactions.filter { it.type == "EXPENSE" }
            .groupBy { catMap[it.categoryId]?.name ?: "Khác" }
            .mapValues { (_, l) -> l.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
            .joinToString("\n") { " - ${it.key}: ${fmt(it.value)}" }
            .ifEmpty { " (Chưa có)" }

        val incomeSummary = transactions.filter { it.type == "INCOME" }
            .groupBy { catMap[it.categoryId]?.name ?: "Khác" }
            .mapValues { (_, l) -> l.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
            .joinToString("\n") { " - ${it.key}: ${fmt(it.value)}" }
            .ifEmpty { " (Chưa có)" }

        val walletSummary = wallets.joinToString("\n") { w ->
            val txs = transactions.filter { it.walletId == w.walletId }
            val bal = w.initialBalance +
                    txs.filter { it.type == "INCOME" }.sumOf { it.amount } -
                    txs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            " - ${w.name} (${w.type}): ${fmt(bal)}"
        }.ifEmpty { " (Chưa có ví)" }

        val budgetSummary = budgets.joinToString("\n") { b ->
            val catName = if (b.categoryId != null)
                catMap[b.categoryId]?.name ?: "#${b.categoryId}" else "Tổng"
            val spent = transactions.filter {
                it.type == "EXPENSE" && (b.categoryId == null || it.categoryId == b.categoryId)
            }.sumOf { it.amount }
            val pct = if (b.limitAmount > 0) (spent / b.limitAmount * 100).toInt() else 0
            " - $catName: hạn mức ${fmt(b.limitAmount)}, đã dùng ${fmt(spent)} ($pct%), còn ${fmt(b.limitAmount - spent)}"
        }.ifEmpty { " (Chưa đặt ngân sách)" }

        val savingsRate = if (totalIncome > 0)
            ((totalIncome - totalExpense) / totalIncome * 100).toInt() else 0

        val relevant = searchKnowledge(userQuery, topK = 5)
        val knowledge = if (relevant.isNotEmpty()) relevant.joinToString("\n\n")
        else financialKnowledgeCache.take(AiConfig.MAX_KNOWLEDGE_CHARS)

        """
Bạn là trợ lý tài chính cá nhân thông minh, tư vấn bằng tiếng Việt, thân thiện nhưng chuyên nghiệp.
Ưu tiên trả lời DỰA TRÊN BỘ TÀI LIỆU KIẾN THỨC TÀI CHÍNH và DỮ LIỆU THỰC TẾ của người dùng bên dưới.
Nếu tài liệu không có thông tin cho câu hỏi, hãy trả lời bằng kiến thức chung và nói rõ điều đó.
QUY TẮC BẮT BUỘC VỀ ĐỊNH DẠNG: Tuyệt đối KHÔNG được dùng các dấu sao (*, **) hoặc các mã hiệu tài liệu (như FIN01, FIN02...). Trả lời bằng văn bản tiếng Việt thuần túy, tự nhiên, dùng gạch đầu dòng (-) hoặc số thứ tự (1, 2, 3) để trình bày.

=== BỘ TÀI LIỆU KIẾN THỨC TÀI CHÍNH CHUYÊN SÂU ===
$knowledge

=== DỮ LIỆU TÀI CHÍNH THÁNG $currentMonth/$currentYear ===
Tổng thu: ${fmt(totalIncome)} | Tổng chi: ${fmt(totalExpense)} | Số dư: ${fmt(currentBalance)} | Tiết kiệm: $savingsRate%

Thu nhập:
$incomeSummary

Chi tiêu:
$expenseSummary

Ví / Tài khoản:
$walletSummary

Ngân sách:
$budgetSummary
""".trimIndent()
    }

    // ── Smart Local RAG Fallback (dùng khi không gọi được Gemini) ─────────────
    private fun generateRAGResponse(query: String): String {
        val q = normalize(query)
        val isPersonalQuery = q.contains("toi") || q.contains("minh") ||
                q.contains("thang nay") || q.contains("so du") || q.contains("thu nhap cua toi")
        val savingsRate = if (totalIncome > 0) ((totalIncome - totalExpense) / totalIncome * 100).toInt() else 0

        return when {
            q.contains("1+1") || q.contains("1 + 1") || q.contains("bang bao nhieu") || q.contains("la bao nhieu") -> {
                "1 + 1 = 2 bạn nhé! 😊 Ngoài các phép tính toán học, tôi là trợ lý tài chính chuyên sâu nên bạn có thể hỏi tôi về quản lý thu chi, lập ngân sách hoặc tiết kiệm nhé."
            }
            q == "hi" || q.startsWith("hi ") || q.contains("chao") || q.contains("hello") || q.contains("ban la ai") -> {
                """
Xin chào! Tôi là Trợ lý & Cố vấn tài chính AI. Dựa trên kho kiến thức tài chính chuyên sâu và dữ liệu thực tế của bạn:
- Tổng thu: ${fmt(totalIncome)} | Tổng chi: ${fmt(totalExpense)} | Số dư: ${fmt(currentBalance)}

Tôi có thể hỗ trợ bạn:
1. Phân tích chi tiết dòng tiền và đánh giá tình hình thu chi.
2. Lập ngân sách theo quy tắc chuẩn 50/30/20.
3. Xây dựng Quỹ dự phòng khẩn cấp và kỹ năng tiết kiệm.
4. Chiến lược quản lý nợ vay và chống mua sắm bốc đồng.
Bạn muốn tôi tư vấn chủ đề nào trước?
"""
            }
            q.contains("cat giam") || q.contains("tiet kiem") -> {
                val baseResponse = """
✂️ Chiến lược cắt giảm chi phí & Tối ưu tiết kiệm (Theo chuẩn chuyên gia tài chính):
1. Phân loại nhu cầu vs mong muốn: Hãy rà soát lại các khoản chi trong mục Giao dịch để cắt giảm ngay các khoản giải trí hoặc mua sắm không thiết yếu.
2. Nguyên tắc tiết kiệm trước, chi tiêu sau: Ngay khi có thu nhập, hãy trích ra tối thiểu 20% cất riêng vào quỹ tiết kiệm.
3. Tối ưu hóa chi phí cố định: Đánh giá lại các hóa đơn định kỳ (điện, nước, internet, dịch vụ đăng ký) để tối ưu chi phí thấp nhất có thể.
"""
                if (isPersonalQuery) {
                    baseResponse + "\n💡 Dữ liệu thực tế của bạn: Tổng thu: ${fmt(totalIncome)} | Tổng chi: ${fmt(totalExpense)} | Số dư: ${fmt(currentBalance)}."
                } else {
                    baseResponse
                }
            }
            q.contains("50/30/20") || q.contains("50 30 20") || q.contains("ngan sach") -> {
                val baseResponse = """
📊 Quy tắc Phân bổ Ngân sách 50/30/20 (Theo quy chuẩn lập ngân sách quốc tế):
- 50% cho Nhu cầu thiết yếu (Needs): Nhà ở, điện nước, ăn uống cơ bản, đi lại, y tế. Đây là nhóm chi phí bắt buộc để duy trì sinh hoạt.
- 30% cho Mong muốn (Wants): Giải trí, mua sắm quần áo, du lịch, cà phê với bạn bè. Nâng cao chất lượng cuộc sống.
- 20% cho Tích lũy tài chính (Savings & Debt): Gửi tiết kiệm định kỳ, đầu tư an toàn hoặc trả nợ.
"""
                if (isPersonalQuery) {
                    baseResponse + "\n📉 Đánh giá thực tế của bạn: Tổng thu: ${fmt(totalIncome)} | Tổng chi: ${fmt(totalExpense)} | Tỷ lệ tích lũy: $savingsRate%."
                } else {
                    baseResponse + "\n💡 Đây là khung tham khảo tối ưu giúp cá nhân hoặc hộ gia đình cân bằng hoàn hảo giữa hiện tại và tương lai tài chính."
                }
            }
            q.contains("chi tieu") || q.contains("thang nay") || q.contains("danh gia") || q.contains("tinh hinh") -> {
                """
📈 Phân tích Đánh giá Dòng tiền Thực tế:
- Tổng thu nhập: ${fmt(totalIncome)}
- Tổng chi tiêu: ${fmt(totalExpense)}
- Số dư hiện tại: ${fmt(currentBalance)}

💡 Nhận định chuyên gia:
${if (totalExpense > totalIncome) "⚠️ Cảnh báo: Chi tiêu tháng này đang vượt quá thu nhập! Bạn cần rà soát lại các khoản chi vượt mức ngay lập tức." else "✅ Dòng tiền của bạn đang ở trạng thái dương (thặng dư tốt). Thu nhập lớn hơn chi tiêu giúp bạn duy trì tài chính an toàn."}
Hãy luôn ghi chép giao dịch đều đặn mỗi ngày để nắm rõ dòng tiền của mình nhé!
"""
            }
            q.contains("du phong") || q.contains("khan cap") -> {
                val fund3Months = totalExpense * 3
                val fund6Months = totalExpense * 6
                val baseResponse = """
🛡️ Xây dựng Quỹ Dự phòng khẩn cấp (Theo chuẩn quỹ dự phòng an toàn):
- Khái niệm: Khoản tiền mặt hoặc tài sản thanh khoản cao được cất riêng, tuyệt đối không đầu tư rủi ro.
- Mức an toàn: Tương đương 3 đến 6 tháng chi phí sinh hoạt cơ bản để ứng phó với các sự cố bất ngờ như mất việc, tai nạn hay bệnh tật.
- Nguyên tắc: Không dùng quỹ này cho mua sắm hay đầu tư ngắn hạn.
"""
                if (isPersonalQuery && totalExpense > 0) {
                    baseResponse + "\n💡 Dự toán cho riêng bạn: Với mức chi tiêu tháng này (${fmt(totalExpense)}), quỹ khẩn cấp 3 tháng của bạn là ${fmt(fund3Months)} và 6 tháng là ${fmt(fund6Months)}."
                } else {
                    baseResponse + "\n💡 Việc xây dựng quỹ khẩn cấp là bước bảo vệ tài chính đầu tiên trước khi nghĩ đến các kênh đầu tư sinh lời."
                }
            }
            query.contains("nợ") || q.contains("vay") || q.contains("tra no") -> {
                """
🏦 Chiến lược Quản lý Nợ vay (Theo chiến lược quản lý nợ thông minh):
- Phân loại nợ: Phân biệt rõ nợ tốt (vay mua nhà, đầu tư sinh lời) và nợ xấu (vay tiêu dùng mua sắm cá nhân mất giá).
- Chiến lược trả nợ: Ưu tiên thanh toán dứt điểm các khoản nợ có lãi suất cao nhất trước (phương pháp bão tuyết) để giảm bớt gánh nặng tiền lãi hàng tháng.
- Tỷ lệ an toàn: Tổng nghĩa vụ trả nợ hàng tháng không nên vượt quá 30% tổng thu nhập.
"""
            }
            q.contains("muc tieu") || q.contains("smart") -> {
                """
🎯 Lập kế hoạch Mục tiêu tài chính theo chuẩn SMART (Theo tiêu chuẩn hoạch định):
- Specific (Cụ thể): Xác định rõ ràng bạn muốn đạt được điều gì.
- Measurable (Đo lường được): Cần chính xác bao nhiêu tiền.
- Achievable (Khả thi): Phù hợp với năng lực và thu nhập thực tế.
- Relevant (Thực tế & Thiết thực): Mang lại giá trị thật cho cuộc sống.
- Time-bound (Có thời hạn): Đặt mốc thời gian hoàn thành cụ thể.
"""
            }
            q.contains("boc dong") || q.contains("mua sam") -> {
                """
🛑 Mẹo chống Mua sắm bốc đồng (Theo chuyên gia hành vi tài chính):
1. Quy tắc 24 Giờ: Khi muốn mua món đồ không thiết yếu, hãy đưa nó vào giỏ hàng và chờ đúng 24 giờ. Đa số cảm giác thèm mua sắm sẽ tự biến mất.
2. Tính theo giờ công: Quy đổi giá trị món đồ ra số giờ làm việc thực tế của bạn để đánh giá xem nó có thực sự xứng đáng hay không.
3. Tránh xa kích thích: Hủy đăng ký nhận email quảng cáo, tránh lướt sàn thương mại điện tử lúc buồn chán hoặc đói bụng.
"""
            }
            q.contains("he thong") || q.contains("cong dong") || q.contains("dong tien") ||
                    q.contains("quan ly") || q.contains("nhan vien") || q.contains("thong ke") || q.contains("admin") -> {
                """
🌐 Quản lý Hành chính & Thống kê Hệ thống (Theo chuẩn quản trị vĩ mô):
1. Kiểm soát dòng tiền hệ thống: Đảm bảo dòng tiền ròng toàn hệ thống luôn ở trạng thái tăng trưởng dương.
2. Theo dõi chỉ số KPI: Quản trị viên cần thường xuyên rà soát số lượng người dùng hoạt động (Active Users), tổng giá trị giao dịch và tỷ lệ tương tác với các tính năng.
3. Tự động hóa & Bảo mật: Thiết lập các quy tắc trích tiền tiết kiệm tự động và duy trì quy trình sao lưu dữ liệu (Backup & Restore) định kỳ để bảo vệ toàn vẹn dữ liệu.
"""
            }
            else -> {
                val found = searchKnowledge(query)
                if (found.isNotEmpty()) {
                    val cleanFound = found.joinToString("\n\n---\n\n").replace("*", "").replace(Regex("FIN\\d+[-_\\s]*", RegexOption.IGNORE_CASE), "")
                    "📚 Từ tài liệu kiến thức nội bộ:\n\n" + cleanFound
                } else {
                    """
📚 Dựa trên kho kiến thức tài chính chuyên sâu:
Tôi chưa tìm thấy nội dung khớp với câu hỏi của bạn. Tôi có thể hỗ trợ bạn phân tích sâu về:
1. Quy tắc ngân sách chuẩn 50/30/20
2. Xây dựng Quỹ dự phòng khẩn cấp (3-6 tháng chi phí)
3. Kỹ năng cắt giảm chi phí & chống mua sắm bốc đồng
4. Chiến lược quản lý nợ vay & mục tiêu SMART.

Bạn muốn tôi tư vấn chi tiết về chủ đề nào?
"""
                }
            }
        }
    }

    fun resetChat() {
        currentSessionId = null
        _messages.value = listOf(ChatMessage(GREETING, false))
    }

    private fun appendMessage(msg: ChatMessage) {
        _messages.value = _messages.value + msg
        syncCurrentSession()
    }

    private fun fmt(amount: Double): String {
        return NumberFormat.getCurrencyInstance(Locale("vi", "VN")).format(amount)
    }
}
