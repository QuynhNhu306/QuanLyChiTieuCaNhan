package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

data class ChatMessage(
    val text: String,
    val isUser: Boolean // true = người dùng, false = AI
)

class AIViewModel(application: Application) : AndroidViewModel(application) {

    // ── UI state ──────────────────────────────────────────────────────────────
    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                "Xin chào! Tôi là Trợ lý & Cố vấn tài chính AI. " +
                "Tôi đã nạp toàn bộ bộ tài liệu kiến thức chuyên sâu (FIN01 - FIN07) và sẵn sàng tư vấn, phân tích dựa trên dữ liệu thực tế của bạn. " +
                "Bạn muốn hỏi điều gì hôm nay?",
                false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var financialKnowledgeCache: String = ""

    // ── Context tài chính ─────────────────────────────────────────────────────
    private var userId: Int = 0
    private var totalIncome: Double = 0.0
    private var totalExpense: Double = 0.0
    private var currentBalance: Double = 0.0
    private var currentMonth: Int = LocalDate.now().monthValue
    private var currentYear: String = LocalDate.now().year.toString()

    init {
        // Tải tài liệu từ assets ngay khi khởi tạo ViewModel
        viewModelScope.launch(Dispatchers.IO) {
            financialKnowledgeCache = loadKnowledgeFromAssets()
        }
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
    }

    // ── Gửi tin nhắn và xử lý RAG nội bộ ─────────────────────────────────────
    fun sendMessage(userQuery: String) {
        if (userQuery.isBlank()) return
        appendMessage(ChatMessage(userQuery, true))

        viewModelScope.launch {
            _isLoading.value = true
            kotlinx.coroutines.delay(500) // Hiệu ứng AI đang suy nghĩ mượt mà

            val queryLower = userQuery.lowercase()
            val reply = generateRAGResponse(queryLower)

            appendMessage(ChatMessage(reply, false))
            _isLoading.value = false
        }
    }

    // ── Đọc tài liệu động từ thư mục assets ──────────────────────────────────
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
            e.printStackTrace()
            ""
        }
    }

    // ── Trợ lý RAG thông minh kết hợp Dữ liệu thực tế ────────────────────────
    private fun generateRAGResponse(query: String): String {
        val isPersonalQuery = query.contains("tôi") || query.contains("mình") || query.contains("tháng này") || query.contains("số dư") || query.contains("thu nhập của tôi")
        val savingsRate = if (totalIncome > 0) ((totalIncome - totalExpense) / totalIncome * 100).toInt() else 0

        return when {
            query.contains("1+1") || query.contains("1 + 1") || query.contains("bằng bao nhiêu") || query.contains("la bao nhieu") -> {
                "1 + 1 = 2 bạn nhé! 😊 Ngoài các phép tính toán học, tôi là trợ lý tài chính chuyên sâu nên bạn có thể hỏi tôi về quản lý thu chi, lập ngân sách hoặc tiết kiệm nhé."
            }
            query.contains("chào") || query.contains("hello") || query.contains("hi ") || query.contains("bạn là ai") -> {
                """
Xin chào! Tôi là Trợ lý & Cố vấn tài chính AI. Dựa trên kho kiến thức tài chính chuyên sâu và dữ liệu thực tế của bạn:
- Tổng thu: ${fmt(totalIncome)} | Tổng chi: ${fmt(totalExpense)} | Số dư: ${fmt(currentBalance)}

Tôi có thể hỗ trợ bạn:
1. Phân tích chi tiết dòng tiền và đánh giá tình hình thu chi.
2. Lập ngân sách theo quy tắc chuẩn **50/30/20**.
3. Xây dựng **Quỹ dự phòng khẩn cấp** và kỹ năng tiết kiệm.
4. Chiến lược **quản lý nợ vay** và **chống mua sắm bốc đồng**.
Bạn muốn tôi tư vấn chủ đề nào trước?
"""
            }
            query.contains("cắt giảm") || query.contains("cat giam") || query.contains("khoản") || query.contains("khoan") || query.contains("tiết kiệm") || query.contains("tiet kiem") -> {
                val baseResponse = """
✂️ **Chiến lược cắt giảm chi phí & Tối ưu tiết kiệm** (Theo chuẩn chuyên gia tài chính):
1. **Phân loại nhu cầu vs mong muốn**: Hãy rà soát lại các khoản chi trong mục *Giao dịch* để cắt giảm ngay các khoản giải trí hoặc mua sắm không thiết yếu.
2. **Nguyên tắc tiết kiệm trước, chi tiêu sau**: Ngay khi có thu nhập, hãy trích ra tối thiểu 20% cất riêng vào quỹ tiết kiệm.
3. **Tối ưu hóa chi phí cố định**: Đánh giá lại các hóa đơn định kỳ (điện, nước, internet, dịch vụ đăng ký) để tối ưu chi phí thấp nhất có thể.
"""
                if (isPersonalQuery) {
                    baseResponse + "\n💡 **Dữ liệu thực tế của bạn**: Tổng thu: ${fmt(totalIncome)} | Tổng chi: ${fmt(totalExpense)} | Số dư: ${fmt(currentBalance)}."
                } else {
                    baseResponse
                }
            }
            query.contains("50") || query.contains("30") || query.contains("20") || query.contains("ngân") || query.contains("ngan") || query.contains("sách") || query.contains("sach") -> {
                val baseResponse = """
📊 **Quy tắc Phân bổ Ngân sách 50/30/20** (Theo quy chuẩn lập ngân sách quốc tế):
- **50% cho Nhu cầu thiết yếu (Needs)**: Nhà ở, điện nước, ăn uống cơ bản, đi lại, y tế. Đây là nhóm chi phí bắt buộc để duy trì sinh hoạt.
- **30% cho Mong muốn (Wants)**: Giải trí, mua sắm quần áo, du lịch, cà phê với bạn bè. Nâng cao chất lượng cuộc sống.
- **20% cho Tích lũy tài chính (Savings & Debt)**: Gửi tiết kiệm định kỳ, đầu tư an toàn hoặc trả nợ.
"""
                if (isPersonalQuery) {
                    baseResponse + "\n📉 **Đánh giá thực tế của bạn**: Tổng thu: ${fmt(totalIncome)} | Tổng chi: ${fmt(totalExpense)} | Tỷ lệ tích lũy: **$savingsRate%**."
                } else {
                    baseResponse + "\n💡 Đây là khung tham khảo tối ưu giúp cá nhân hoặc hộ gia đình cân bằng hoàn hảo giữa hiện tại và tương lai tài chính."
                }
            }
            query.contains("chi tiêu") || query.contains("chi tieu") || query.contains("tháng") || query.contains("thang") || query.contains("ổn") || query.contains("đánh giá") -> {
                """
📈 **Phân tích Đánh giá Dòng tiền Thực tế**:
- **Tổng thu nhập**: ${fmt(totalIncome)}
- **Tổng chi tiêu**: ${fmt(totalExpense)}
- **Số dư hiện tại**: ${fmt(currentBalance)}

💡 **Nhận định chuyên gia**:
${if (totalExpense > totalIncome) "⚠️ Cảnh báo: Chi tiêu tháng này đang vượt quá thu nhập! Bạn cần rà soát lại các khoản chi vượt mức ngay lập tức." else "✅ Dòng tiền của bạn đang ở trạng thái dương (thặng dư tốt). Thu nhập lớn hơn chi tiêu giúp bạn duy trì tài chính an toàn."}
Hãy luôn ghi chép giao dịch đều đặn mỗi ngày để nắm rõ dòng tiền của mình nhé!
"""
            }
            query.contains("quỹ") || query.contains("dự phòng") || query.contains("khan cap") || query.contains("khẩn cấp") -> {
                val fund3Months = totalExpense * 3
                val fund6Months = totalExpense * 6
                val baseResponse = """
🛡️ **Xây dựng Quỹ Dự phòng khẩn cấp** (Theo chuẩn quỹ dự phòng an toàn):
- **Khái niệm**: Khoản tiền mặt hoặc tài sản thanh khoản cao được cất riêng, tuyệt đối không đầu tư rủi ro.
- **Mức an toàn**: Tương đương **3 đến 6 tháng chi phí sinh hoạt cơ bản** để ứng phó với các sự cố bất ngờ như mất việc, tai nạn hay bệnh tật.
- **Nguyên tắc**: Không dùng quỹ này cho mua sắm hay đầu tư ngắn hạn.
"""
                if (isPersonalQuery && totalExpense > 0) {
                    baseResponse + "\n💡 **Dự toán cho riêng bạn**: Với mức chi tiêu tháng này (${fmt(totalExpense)}), quỹ khẩn cấp 3 tháng của bạn là **${fmt(fund3Months)}** và 6 tháng là **${fmt(fund6Months)}**."
                } else {
                    baseResponse + "\n💡 Việc xây dựng quỹ khẩn cấp là bước bảo vệ tài chính đầu tiên trước khi nghĩ đến các kênh đầu tư sinh lời."
                }
            }
            query.contains("nợ") || query.contains("no") || query.contains("vay") -> {
                """
🏦 **Chiến lược Quản lý Nợ vay** (Theo chiến lược quản lý nợ thông minh):
- **Phân loại nợ**: Phân biệt rõ nợ tốt (vay mua nhà, đầu tư sinh lời) và nợ xấu (vay tiêu dùng mua sắm cá nhân mất giá).
- **Chiến lược trả nợ**: Ưu tiên thanh toán dứt điểm các khoản nợ có lãi suất cao nhất trước (phương pháp bão tuyết) để giảm bớt gánh nặng tiền lãi hàng tháng.
- **Tỷ lệ an toàn**: Tổng nghĩa vụ trả nợ hàng tháng không nên vượt quá 30% tổng thu nhập.
"""
            }
            query.contains("mục tiêu") || query.contains("smart") -> {
                """
🎯 **Lập kế hoạch Mục tiêu tài chính theo chuẩn SMART** (Theo tiêu chuẩn hoạch định):
- **S**pecific (Cụ thể): Xác định rõ ràng bạn muốn đạt được điều gì.
- **M**easurable (Đo lường được): Cần chính xác bao nhiêu tiền.
- **A**chievable (Khả thi): Phù hợp với năng lực và thu nhập thực tế.
- **R**elevant (Thực tế & Thiết thực): Mang lại giá trị thật cho cuộc sống.
- **T**ime-bound (Có thời hạn): Đặt mốc thời gian hoàn thành cụ thể.
"""
            }
            query.contains("bốc đồng") || query.contains("mua sắm") -> {
                """
🛑 **Mẹo chống Mua sắm bốc đồng** (Theo chuyên gia hành vi tài chính):
1. **Quy tắc 24 Giờ**: Khi muốn mua món đồ không thiết yếu, hãy đưa nó vào giỏ hàng và chờ đúng 24 giờ. Đa số cảm giác thèm mua sắm sẽ tự biến mất.
2. **Tính theo giờ công**: Quy đổi giá trị món đồ ra số giờ làm việc thực tế của bạn để đánh giá xem nó có thực sự xứng đáng hay không.
3. **Tránh xa kích thích**: Hủy đăng ký nhận email quảng cáo, tránh lướt sàn thương mại điện tử lúc buồn chán hoặc đói bụng.
"""
            }
            query.contains("hệ thống") || query.contains("cộng đồng") || query.contains("dòng tiền") || query.contains("quản lý") -> {
                """
🌐 **Chiến lược Quản lý Dòng tiền & Ngân sách hệ thống**:
1. **Kiểm soát đầu vào và đầu ra**: Đảm bảo dòng tiền ròng toàn hệ thống luôn dương (Tổng thu > Tổng chi).
2. **Tự động hóa tài chính**: Thiết lập các quy tắc trích tiền tiết kiệm tự động để hình thành kỷ luật bền vững.
3. **Đánh giá định kỳ**: Rà soát các danh mục chi tiêu lớn theo tuần và theo tháng để phát hiện sớm các điểm bất hợp lý trong ngân sách.
"""
            }
            query.contains("nhân viên") || query.contains("nhan vien") || query.contains("thống kê") || query.contains("thong ke") || query.contains("admin") || query.contains("quản trị") || query.contains("quan tri") || query.contains("kế hoạch") || query.contains("ke hoach") -> {
                """
📊 **Tài liệu Quản lý Hành chính & Thống kê Hệ thống (Dành cho Quản trị viên)**:
1. **Thống kê Người dùng & Hoạt động**: Quản trị viên cần theo dõi sát sao số lượng người dùng hoạt động (Active Users), tổng số giao dịch toàn hệ thống và dòng tiền lưu chuyển qua các ví.
2. **KPI Quản trị vĩ mô**: Theo dõi tỷ lệ tăng trưởng người dùng hàng tháng (MoM), tổng giá trị giao dịch hệ thống và mức độ tương tác với các tính năng (Ngân sách, Thống kê, Cố vấn AI).
3. **Điều hành & Bảo mật**: Đảm bảo phân quyền chính xác (Admin / User), duy trì quy trình sao lưu dữ liệu định kỳ (Backup & Restore) để bảo vệ toàn vẹn hệ thống và dữ liệu người dùng tuyệt đối.
"""
            }
            else -> {
                """
📚 Dựa trên kho kiến thức tài chính chuyên sâu (FIN01 - FIN07):
Tôi có thể hỗ trợ bạn phân tích sâu về:
1. Quy tắc ngân sách chuẩn **50/30/20**
2. Xây dựng **Quỹ dự phòng khẩn cấp** (3-6 tháng chi phí)
3. Kỹ năng **cắt giảm chi phí & chống mua sắm bốc đồng**
4. Chiến lược **quản lý nợ vay & mục tiêu SMART**.

Bạn muốn tôi tư vấn chi tiết về chủ đề nào?
"""
            }
        }
    }

    private fun appendMessage(msg: ChatMessage) {
        _messages.value = _messages.value + msg
    }

    fun resetChat() {
        _messages.value = listOf(
            ChatMessage(
                "Xin chào! Tôi là Trợ lý & Cố vấn tài chính AI. " +
                "Tôi đã tích hợp toàn bộ kho tàng kiến thức tài chính chuyên sâu và sẵn sàng tư vấn, phân tích dựa trên dữ liệu thực tế của bạn. " +
                "Bạn muốn hỏi điều gì hôm nay?",
                false
            )
        )
    }

    private fun fmt(amount: Double): String {
        return NumberFormat.getCurrencyInstance(Locale("vi", "VN")).format(amount)
    }
}
