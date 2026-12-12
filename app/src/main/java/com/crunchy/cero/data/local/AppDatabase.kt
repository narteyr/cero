package com.crunchy.cero.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.crunchy.cero.data.local.entity.Group
import com.crunchy.cero.data.local.entity.GroupMember
import com.crunchy.cero.data.local.entity.ExchangeRate
import com.crunchy.cero.data.local.entity.Expense
import com.crunchy.cero.data.local.entity.ExpenseShare
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.data.local.entity.PaymentHandle
import com.crunchy.cero.data.local.dao.PaymentHandleDao
import com.crunchy.cero.data.local.dao.GroupMemberDao
import com.crunchy.cero.data.local.dao.GroupsDao
import com.crunchy.cero.data.local.dao.ExchangeRateDao
import com.crunchy.cero.data.local.dao.ExpenseDao
import com.crunchy.cero.data.local.dao.UserDao

@Database(entities = [Group::class, Expense::class, User::class, ExpenseShare::class, GroupMember::class, ExchangeRate::class, PaymentHandle::class], version = AppDatabase.VERSION, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun groupsDao(): GroupsDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun exchangeRateDao(): ExchangeRateDao

    abstract fun groupMemberDao(): GroupMemberDao

    abstract fun paymentHandleDao(): PaymentHandleDao

    companion object {
        const val VERSION = 11

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Expenses ADD COLUMN category TEXT")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `PaymentHandles` (`userId` TEXT NOT NULL, `methodId` TEXT NOT NULL, " +
                        "`handle` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, " +
                        "`isSynced` INTEGER NOT NULL, PRIMARY KEY(`userId`, `methodId`), " +
                        "FOREIGN KEY(`userId`) REFERENCES `Users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_PaymentHandles_userId` ON `PaymentHandles` (`userId`)")
            }
        }

        @Volatile
        private var Instance: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            // if the Instance is not null, return it, otherwise create a new database instance.
            return Instance ?: synchronized(this) {

                // double-checking locking
                Instance ?: Room.databaseBuilder(
                    context, AppDatabase::class.java,
                    "cero_database.db"
                )
                    // Setting this option in your app's database builder means that Room
                    // permanently deletes all data from the tables in your database when it
                    // attempts to perform a migration with no defined migration path.
                    .addMigrations(MIGRATION_9_10, MIGRATION_10_11)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { Instance = it }
            }
        }
    }
}