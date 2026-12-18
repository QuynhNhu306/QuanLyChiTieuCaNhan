package com.example.quanlychitieucanhan

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class AuthUITest {

    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun setUp() {
        // Xóa session TRƯỚC khi mở Activity để app luôn bắt đầu ở màn hình Đăng nhập
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun tearDown() {
        scenario?.close()
    }

    // ---------- Helper ----------

    private fun waitForText(text: String, timeoutMs: Long = 8000) {
        composeTestRule.waitUntil(timeoutMs) {
            composeTestRule.onAllNodesWithText(text, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForAnyText(vararg texts: String, timeoutMs: Long = 8000) {
        composeTestRule.waitUntil(timeoutMs) {
            texts.any {
                composeTestRule.onAllNodesWithText(it, substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    private fun waitForTextFields(count: Int, timeoutMs: Long = 5000) {
        composeTestRule.waitUntil(timeoutMs) {
            composeTestRule.onAllNodes(hasSetTextAction())
                .fetchSemanticsNodes().size >= count
        }
    }

    private fun clickButton(text: String) {
        composeTestRule.onNode(hasText(text) and hasClickAction()).performClick()
    }

    // ---------- Tests ----------

    @Test
    fun test01_RegisterUser() {
        val timestamp = System.currentTimeMillis() / 1000
        val testUser = "user1_$timestamp"
        val testPass = "000000"
        val testName = "Nguyễn Văn A"

        waitForText("Đăng ký tài khoản mới")
        composeTestRule.onNodeWithText("Đăng ký tài khoản mới", substring = true).performClick()

        waitForTextFields(4)
        val fields = composeTestRule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput(testUser)
        fields[1].performTextInput(testName)
        fields[2].performTextInput(testPass)
        fields[3].performTextInput(testPass)

        clickButton("Đăng ký")

        // Đăng ký xong quay về màn hình Đăng nhập
        waitForText("Chào mừng quay lại")
    }

    // Đổi tên để chạy TRƯỚC test đăng nhập → admin luôn có mật khẩu admin123
    @Test
    fun test02_ResetPasswordUser() {
        val testUser = "admin"
        val newPass = "admin123"

        waitForText("Quên mật khẩu?")
        composeTestRule.onNodeWithText("Quên mật khẩu?", substring = true).performClick()

        waitForTextFields(3)
        val fields = composeTestRule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput(testUser)
        fields[1].performTextInput(newPass)
        fields[2].performTextInput(newPass)

        clickButton("Xác nhận đổi mật khẩu")

        // Thông báo có thể là Toast (không nằm trong cây Compose) nên
        // chấp nhận thêm trường hợp app tự quay về màn hình Đăng nhập
        waitForAnyText("thành công", "Chào mừng quay lại")
    }

    @Test
    fun test03_LoginUser() {
        waitForTextFields(2)
        val fields = composeTestRule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("admin")
        fields[1].performTextInput("admin123")

        clickButton("Đăng nhập")

        waitForText("Trang quản trị")
    }
}