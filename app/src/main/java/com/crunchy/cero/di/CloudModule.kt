package com.crunchy.cero.di

import com.crunchy.cero.data.remote.ExpensesApi
import com.crunchy.cero.data.remote.ExpensesApiImpl
import com.crunchy.cero.data.remote.GroupsApi
import com.crunchy.cero.data.remote.PaymentHandlesApi
import com.crunchy.cero.data.remote.PaymentHandlesApiImpl
import com.crunchy.cero.data.remote.GroupsApiImpl
import com.crunchy.cero.data.remote.UsersApi
import com.crunchy.cero.data.remote.UsersApiImpl
import com.crunchy.cero.services.auth.AuthService
import com.crunchy.cero.services.auth.AuthServiceImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton


@InstallIn(SingletonComponent::class)
@Module
class CloudModule {

    @Provides
    @Singleton
    fun provideUsersApi(supabase: SupabaseClient): UsersApi {
        return UsersApiImpl(supabase)
    }

    @Provides
    @Singleton
    fun provideGroupsApi(supabase: SupabaseClient): GroupsApi {
        return GroupsApiImpl(supabase)
    }

    @Provides
    @Singleton
    fun provideExpensesApi(supabase: SupabaseClient): ExpensesApi {
        return ExpensesApiImpl(supabase)
    }

    @Provides
    @Singleton
    fun providePaymentHandlesApi(supabase: SupabaseClient): PaymentHandlesApi {
        return PaymentHandlesApiImpl(supabase)
    }

    @Provides
    @Singleton
    fun provideAuthService(supabase: SupabaseClient): AuthService {
        return AuthServiceImpl(supabase)
    }
}