package com.example.quanlychitieucanhan.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.quanlychitieucanhan.data.dao.*
import com.example.quanlychitieucanhan.data.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        User::class,
        Category::class,
        Transaction::class,
        Budget::class,
        Notification::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "PersonalExpenseDB"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(PrepopulateCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        // Migration v1 → v2: thêm cột avatarPath vào bảng User
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE User ADD COLUMN avatarPath TEXT")
            }
        }
    }

    // Tạo dữ liệu mặc định khi database được tạo lần đầu
    private class PrepopulateCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                INSTANCE?.let { database ->
                    // Tạo tài khoản admin mặc định (password: "admin123" đã hash MD5)
                    database.userDao().insert(
                        User(
                            username = "admin",
                            passwordHash = "0192023a7bbd73250516f069df18b500", // MD5("admin123")
                            displayName = "Quản trị viên",
                            role = "ADMIN"
                        )
                    )
                    // Danh mục chi tiêu mặc định (userId = null = dùng chung)
                    val defaultCategories = listOf(
                        Category(name = "Ăn uống",       type = "EXPENSE"),
                        Category(name = "Di chuyển",     type = "EXPENSE"),
                        Category(name = "Mua sắm",       type = "EXPENSE"),
                        Category(name = "Giải trí",      type = "EXPENSE"),
                        Category(name = "Y tế",          type = "EXPENSE"),
                        Category(name = "Giáo dục",      type = "EXPENSE"),
                        Category(name = "Hóa đơn",       type = "EXPENSE"),
                        Category(name = "Khác (Chi)",    type = "EXPENSE"),
                        Category(name = "Lương",         type = "INCOME"),
                        Category(name = "Thưởng",        type = "INCOME"),
                        Category(name = "Đầu tư",        type = "INCOME"),
                        Category(name = "Quà tặng",      type = "INCOME"),
                        Category(name = "Khác (Thu)",    type = "INCOME")
                    )
                    defaultCategories.forEach { database.categoryDao().insert(it) }
                }
            }
        }
    }
}
