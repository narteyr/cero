package com.crunchy.cero.di

import android.content.Context
import com.crunchy.cero.data.local.AppDatabase
import com.crunchy.cero.data.local.dao.GroupMemberDao
import com.crunchy.cero.data.local.dao.GroupsDao
import com.crunchy.cero.data.local.dao.ExchangeRateDao
import com.crunchy.cero.data.local.dao.ExpenseDao
import com.crunchy.cero.data.local.dao.PaymentHandleDao
import com.crunchy.cero.data.local.dao.UserDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton


@InstallIn(SingletonComponent::class)
@Module
class DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext appContext: Context
    ) : AppDatabase {
        return AppDatabase.getDatabase(appContext)
    }

    @Provides
    fun provideUserDao(appDatabase: AppDatabase) : UserDao {
        return appDatabase.userDao()
    }

    @Provides
    fun provideGroupsDao(appDatabase: AppDatabase) : GroupsDao {
        return appDatabase.groupsDao()
    }

    @Provides
    fun provideExchangeRateDao(appDatabase: AppDatabase): ExchangeRateDao {
        return appDatabase.exchangeRateDao()
    }

    @Provides
    fun provideExpenseDao(appDatabase: AppDatabase) : ExpenseDao {
        return appDatabase.expenseDao()
    }

    @Provides
    fun providePaymentHandleDao(appDatabase: AppDatabase): PaymentHandleDao {
        return appDatabase.paymentHandleDao()
    }

    @Provides
    fun providesGroupMemberDao(appDatabase: AppDatabase): GroupMemberDao {
        return appDatabase.groupMemberDao()
    }

}
