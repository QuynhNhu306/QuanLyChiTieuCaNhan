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
        Notification::class,
        Wallet::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun notificationDao(): NotificationDao
    abstract fun walletDao(): WalletDao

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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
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

        // Migration v2 → v3: thêm cột isRead vào bảng Notification
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Notification ADD COLUMN isRead INTEGER NOT NULL DEFAULT 0")
            }
        }

        // Migration v3 → v4: thêm bảng Wallet
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `Wallet` (
                        `walletId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `initialBalance` REAL NOT NULL,
                        `type` TEXT NOT NULL,
                        FOREIGN KEY(`userId`) REFERENCES `User`(`userId`) ON DELETE CASCADE
                    )
                """)
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_Wallet_userId` ON `Wallet` (`userId`)")
            }
        }

        // Migration v4 → v5: thêm cột walletId vào bảng Transaction
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Transaction ADD COLUMN walletId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_Transaction_walletId` ON `Transaction` (`walletId`)")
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
                    val adminId = database.userDao().insert(
                        User(
                            username = "admin",
                            passwordHash = "0192023a7bbd73250516f069df18b500", // MD5("admin123")
                            displayName = "Quản trị viên",
                            role = "ADMIN"
                        )
                    )
                    // Tạo ví mặc định cho admin
                    database.walletDao().insert(Wallet(userId = adminId.toInt(), name = "Tiền mặt", initialBalance = 0.0, type = "CASH"))
                    database.walletDao().insert(Wallet(userId = adminId.toInt(), name = "Tài khoản ngân hàng", initialBalance = 0.0, type = "BANK"))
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
