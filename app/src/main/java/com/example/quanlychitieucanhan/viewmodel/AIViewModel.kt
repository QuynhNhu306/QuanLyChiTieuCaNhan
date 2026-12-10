package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

data class ChatMessage(
    val text: String,
    val isUser: Boolean // true = người dùng, false = AI
)

class AIViewModel(application: Application) : AndroidViewModel(application) {

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage("Xin chào! Tôi là Trợ lý & Cố vấn tài chính chuyên sâu. Tôi có thể phân tích chi tiết dòng tiền, lập kế hoạch ngân sách dài hạn hoặc tư vấn chiến lược quản lý tài chính theo các tiêu chuẩn chuyên nghiệp. Bạn muốn chúng ta bắt đầu phân tích vấn đề nào hôm nay?", false)
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var totalIncome = 0.0
    private var totalExpense = 0.0
    private var currentBalance = 0.0
    private var walletsSummary = ""

    fun updateFinancialContext(income: Double, expense: Double, balance: Double, walletsInfo: String) {
        totalIncome = income
        totalExpense = expense
        currentBalance = balance
        walletsSummary = walletsInfo
    }

    fun sendMessage(userQuery: String) {
        if (userQuery.isBlank()) return

        val currentList = _messages.value.toMutableList()
        currentList.add(ChatMessage(userQuery, true))
        _messages.value = currentList.toList()

        viewModelScope.launch {
            _isLoading.value = true
            kotlinx.coroutines.delay(800) // Hiệu ứng đang phân tích sâu

            val queryLower = userQuery.lowercase()
            val aiReply = generateDeepAnalysisResponse(queryLower)

            currentList.add(ChatMessage(aiReply, false))
            _messages.value = currentList.toList()
            _isLoading.value = false
        }
    }

    private fun generateDeepAnalysisResponse(query: String): String {
        val savingsRate = if (totalIncome > 0) ((totalIncome - totalExpense) / totalIncome * 100).toInt() else 0

        return when {
            query.contains("lập kế hoạch") || query.contains("lap ke hoach") || query.contains("kế hoạch") || query.contains("tháng sau") || query.contains("thu") -> {
                val incomePlan = if (query.contains("6 triệu") || query.contains("6tr") || query.contains("6 triệu đồng")) 6_000_000.0
                                 else if (query.contains("10 triệu") || query.contains("10tr")) 10_000_000.0
                                 else if (totalIncome > 0) totalIncome else 6_000_000.0

                val needs = incomePlan * 0.5
                val wants = incomePlan * 0.3
                val savings = incomePlan * 0.2

                """
🎯 **BẢN PHÂN TÍCH & KẾ HOẠCH TÀI CHÍNH CHI TIẾT**

Dựa trên mức thu nhập dự kiến là **${formatMoney(incomePlan)}/tháng**, dưới đây là chiến lược phân bổ tài chính toàn diện giúp bạn tối ưu hóa dòng tiền và xây dựng sự thịnh vượng bền vững:

---

### 1. Phân bổ ngân sách theo Quy tắc 50/30/20
* 🟢 **50% cho Nhu cầu thiết yếu (${formatMoney(needs)})**:
  * Đây là nền tảng sinh hoạt tối thiểu bao gồm: Tiền nhà trọ/điện nước, chi phí đi lại (xăng xe), tiền chợ/ăn uống cơ bản và bảo hiểm y tế. Bạn cần kiểm soát chặt chẽ nhóm này để không vượt ngưỡng.
* 🟡 **30% cho Mong muốn cá nhân (${formatMoney(wants)})**:
  * Khoản dành cho chất lượng cuộc sống: Cà phê gặp gỡ bạn bè, mua sắm quần áo, giải trí, xem phim hoặc du lịch ngắn ngày. Đây là phần có thể linh hoạt cắt giảm nếu tháng đó có phát sinh cấp bách.
* 🔵 **20% cho Tích lũy & Tự do tài chính (${formatMoney(savings)})**:
  * Đây là "chìa khóa vàng" giúp bạn giàu lên. Hãy trích ngay vào tài khoản tiết kiệm hoặc đầu tư an toàn ngay khi nhận lương (tiết kiệm trước, chi tiêu sau).

---

### 2. Chiến lược hành động thực tế cho bạn:
1. **Ghi chép giao dịch mỗi ngày**: Sử dụng tính năng quản lý chi tiêu trong ứng dụng này để phân loại rõ ràng từng khoản chi vào đúng danh mục.
2. **Xây dựng quỹ khẩn cấp**: Trích một phần từ khoản 20% tích lũy để tạo quỹ dự phòng tương đương 3-6 tháng sinh hoạt phí. Khoản này sẽ bảo vệ bạn trước mọi biến cố bất ngờ (ốm đau, mất việc).
3. **Kiểm soát hành vi mua sắm**: Áp dụng quy tắc 24 giờ trước khi quyết định mua các món đồ không thực sự cần thiết thuộc nhóm 30%.

Bạn có cần tôi phân tích sâu hơn về cách tối ưu hóa nhóm chi phí thiết yếu hay cách đầu tư khoản tích lũy 20% này không?
"""
            }
            query.contains("50") || query.contains("30") || query.contains("20") || query.contains("ngân") || query.contains("ngan") || query.contains("sách") || query.contains("sach") -> {
                """
📊 **PHÂN TÍCH CHUYÊN SÂU VỀ QUY TẮC NGÂN SÁCH 50/30/20**

Quy tắc 50/30/20 không đơn thuần là một công thức chia tiền, mà là một triết lý quản lý hành vi tài chính giúp bạn cân bằng hoàn hảo giữa hiện tại và tương lai:

1. **Ý nghĩa cốt lõi**:
   * Việc giới hạn nhu cầu thiết yếu ở mức 50% giúp bạn không rơi vào bẫy "làm bao nhiêu tiêu hết bấy nhiêu" khi thu nhập tăng lên (lạm phát lối sống).
   * Dành 30% cho mong muốn giúp bạn tận hưởng cuộc sống mà không cảm thấy bị bó buộc hay kiệt quệ tinh thần.
   * 20% tích lũy chính là bệ phóng tạo ra tài sản thụ động và sự an tâm tuyệt đối trước các biến cố.

2. **Đánh giá tình hình thực tế của bạn**:
   * Tổng thu: ${formatMoney(totalIncome)} | Tổng chi: ${formatMoney(totalExpense)}
   * Tỷ lệ tích lũy hiện tại: **$savingsRate%**.
   * ${if (savingsRate >= 20) "🏆 Rất xuất sắc! Bạn đang duy trì tỷ lệ tích lũy vượt mức chuẩn 20%. Hãy tiếp tục phát huy kỷ luật này để nhanh chóng đạt được các mục tiêu tài chính lớn." else "⚠️ Tỷ lệ tích lũy của bạn đang ở mức $savingsRate% (dưới mức khuyến nghị 20%). Nguyên nhân có thể do các khoản chi tiêu thiết yếu hoặc mong muốn đang chiếm tỷ trọng quá lớn. Bạn cần rà soát lại lịch sử giao dịch để tối ưu hóa ngay."}
"""
            }
            query.contains("chi tiêu") || query.contains("chi tieu") || query.contains("tháng") || query.contains("thang") || query.contains("ổn") || query.contains("đánh giá") -> {
                """
📈 **BẢN ĐÁNH GIÁ TOÀN DIỆN DÒNG TIỀN THÁNG NÀY**

* **Tổng thu nhập**: ${formatMoney(totalIncome)}
* **Tổng chi tiêu**: ${formatMoney(totalExpense)}
* **Số dư ròng thực tế**: ${formatMoney(currentBalance)}

### Phân tích chuyên gia:
* **Về mặt thanh khoản**: ${if (currentBalance >= 0) "Dòng tiền của bạn đang thặng dư dương. Điều này cho thấy bạn kiểm soát đầu ra tốt hơn đầu vào, đảm bảo không phải rơi vào cảnh vay mượn ngắn hạn." else "Dòng tiền đang âm! Chi tiêu đã vượt quá khả năng tạo ra thu nhập trong tháng. Tình trạng này kéo dài sẽ buộc bạn phải rút tiền tiết kiệm hoặc gánh các khoản nợ xấu."}
* **Khuyến nghị hành động**:
  1. Hãy mở mục **Thống kê** trong ứng dụng để xem biểu đồ phân bổ chi tiêu theo từng danh mục cụ thể (ăn uống, mua sắm, hóa đơn...).
  2. Xác định ngay 2 danh mục chiếm tỷ trọng tiền lớn nhất và đặt hạn mức ngân sách (`Budget`) cho tháng tới.
  3. Cắt giảm tối thiểu 10% các khoản chi tiêu không mang lại giá trị thiết thực.
"""
            }
            query.contains("tiết kiệm") || query.contains("tiet kiem") || query.contains("quỹ") || query.contains("dự phòng") -> {
                """
🛡️ **CHIẾN LƯỢC XÂY DỰNG TÀI SẢN & QUỸ KHẨN CẤP**

Tiết kiệm không chỉ là cất tiền thừa sau khi chi tiêu, mà là một khoản "chi phí bắt buộc cho bản thân trong tương lai". 

### 1. Công thức tích lũy thông minh:
* **Tiết kiệm trước - Chi tiêu sau**: Ngay khi nhận lương, hãy tự động trích 20% chuyển sang tài khoản tiết kiệm riêng biệt. Số tiền còn lại mới được phép dùng cho sinh hoạt.
* **Tự động hóa**: Cài đặt lệnh chuyển tiền tiết kiệm tự động qua app ngân hàng để loại bỏ yếu tố cảm xúc (lưỡng lự không muốn cất tiền).

### 2. Thiết lập Quỹ dự phòng khẩn cấp:
* **Mức an toàn tối thiểu**: 3 đến 6 tháng chi phí sinh hoạt cố định (ví dụ: chi phí thiết yếu hàng tháng của bạn là 4 triệu, quỹ khẩn cấp cần có từ 12 đến 24 triệu).
* **Mục đích**: Bảo vệ bạn trước các rủi ro lớn như mất việc, tai nạn hoặc bệnh tật mà không phải bán tài sản gấp hay đi vay nặng lãi.
"""
            }
            query.contains("nợ") || query.contains("no") || query.contains("vay") -> {
                """
⚡ **PHƯƠNG PHÁP GỠ RỐI VÀ QUẢN LÝ NỢ VAY**

Nợ vay giống như con dao hai lưỡi. Nếu dùng đúng cách (nợ tốt để đầu tư tài sản sinh lời), nó giúp bạn giàu lên nhanh chóng. Ngược lại, nợ tiêu dùng (nợ xấu) sẽ hút máu tài chính của bạn mỗi ngày.

### Chiến lược thanh toán nợ khoa học:
1. **Phương pháp Tuyết lăn (Debt Snowball)**: Liệt kê các khoản nợ từ nhỏ nhất đến lớn nhất. Tập trung trả dứt điểm khoản nhỏ nhất trước để tạo động lực tâm lý, sau đó dồn lực cho khoản lớn hơn.
2. **Phương pháp Bão tuyết (Debt Avalanche)**: Ưu tiên trả dứt điểm khoản nợ có **lãi suất cao nhất trước**. Đây là cách tối ưu hóa toán học giúp bạn tiết kiệm được nhiều tiền lãi nhất về lâu dài.
3. **Nguyên tắc vàng**: Tuyệt đối không dùng thẻ tín dụng hay vay mượn để chi trả cho các nhu cầu mua sắm xa xỉ vượt quá khả năng thanh toán thực tế.
"""
            }
            query.contains("mục tiêu") || query.contains("smart") -> {
                """
🎯 **KHUNG LẬP KẾ HOẠCH MỤC TIÊU TÀI CHÍNH (SMART FRAMEWORK)**

Một mong ước chỉ mãi là giấc mơ nếu không được quy chuẩn hóa thành mục tiêu rõ ràng. Hãy áp dụng mô hình SMART cho mọi kế hoạch tương lai của bạn:

* **S - Specific (Cụ thể)**: Xác định rõ bạn muốn gì? (Ví dụ: *"Mua một chiếc laptop phục vụ công việc đồ họa"* thay vì nói chung chung *"Mua máy tính"*).
* **M - Measurable (Đo lường được)**: Cần chính xác bao nhiêu tiền? (Ví dụ: *25.000.000 VNĐ*).
* **A - Achievable (Tính khả thi)**: Mục tiêu có phù hợp với thu nhập hiện tại và năng lực của bạn không?
* **R - Relevant (Tính thực tế)**: Mục tiêu đó có thực sự cần thiết và tạo ra giá trị thiết thực cho cuộc sống của bạn lúc này không?
* **T - Time-bound (Có thời hạn cụ thể)**: Hoàn thành trong bao lâu? (Ví dụ: *Trong vòng 10 tháng, tức trích 2,5 triệu/tháng*).
"""
            }
            query.contains("bốc đồng") || query.contains("mua sắm") -> {
                """
🛍️ **NGHỆ THUẬT KIỂM SOÁT HÀNH VI & CHỐNG MUA SẮM BỐC ĐỒNG**

Mua sắm bốc đồng (Impulse Buying) thường xuất phát từ cảm xúc tức thời (stress, buồn chán, FOMO khi thấy giảm giá) chứ không đến từ nhu cầu thực tế.

### Các chiến thuật khắc phục hiệu quả:
1. **Quy tắc 24 Giờ**: Khi muốn mua một món đồ không thiết yếu, hãy đưa nó vào giỏ hàng và đợi đúng 24 giờ. Đa phần cảm giác thèm thuồng sẽ biến mất sau khi lý trí tỉnh táo trở lại.
2. **Quy tắc tính theo giờ công làm việc**: Trước khi mua món đồ trị giá 2 triệu, hãy tự hỏi: *"Mình phải làm việc mấy ngày mới kiếm được số tiền này? Nó có xứng đáng không?"*.
3. **Tránh xa các kích thích mua sắm**: Hủy đăng ký nhận email quảng cáo từ các sàn thương mại điện tử, không lướt shopee/lazada lúc nửa đêm hoặc khi đang căng thẳng.
"""
            }
            else -> {
                """
💡 **GÓC TƯ VẤN TÀI CHÍNH TOÀN DIỆN**

Cảm ơn bạn đã đặt câu hỏi. Dựa trên bức tranh tài chính tổng quan hiện tại của bạn:
- **Tổng thu nhập**: ${formatMoney(totalIncome)}
- **Tổng chi tiêu**: ${formatMoney(totalExpense)}
- **Số dư hiện tại**: ${formatMoney(currentBalance)}

Để tôi có thể hỗ trợ bạn phân tích sâu hơn, bạn có thể đặt các câu hỏi cụ thể hơn như:
1. *"Lập kế hoạch chi tiêu tháng sau cho tôi với mức thu nhập 8 triệu đồng"*
2. *"Cách áp dụng quy tắc 50/30/20 với số dư hiện tại"*
3. *"Làm sao để xây dựng quỹ khẩn cấp nhanh nhất?"*
4. *"Chiến lược chống mua sắm bốc đồng hiệu quả"*

Bạn muốn chúng ta cùng mổ xẻ chủ đề nào trước?
"""
            }
        }
    }

    private fun formatMoney(amount: Double): String {
        return NumberFormat.getCurrencyInstance(Locale("vi", "VN")).format(amount)
    }
}
