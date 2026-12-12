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
import com.crunchy.cero.data.local.dao.GroupMemberDao
import com.crunchy.cero.data.local.dao.GroupsDao
import com.crunchy.cero.data.local.dao.ExchangeRateDao
import com.crunchy.cero.data.local.dao.ExpenseDao
import com.crunchy.cero.data.local.dao.UserDao

@Database(entities = [Group::class, Expense::class, User::class, ExpenseShare::class, GroupMember::class, ExchangeRate::class], version = AppDatabase.VERSION, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun groupsDao(): GroupsDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun exchangeRateDao(): ExchangeRateDao

    abstract fun groupMemberDao(): GroupMemberDao

    companion object {
        const val VERSION = 10

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Expenses ADD COLUMN category TEXT")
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
                    .addMigrations(MIGRATION_9_10)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { Instance = it }
            }
        }
    }
}