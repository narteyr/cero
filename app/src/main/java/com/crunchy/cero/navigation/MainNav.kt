package com.crunchy.cero.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable



@Serializable
data object AuthenticationScreenRoute: NavKey


@Serializable
data object WelcomeScreenRoute: NavKey


@Serializable
data object UsernameScreenRoute: NavKey


@Serializable
data object HomeScreenRoute: NavKey


@Serializable
data class AddCostScreenRoute(val groupId: String? = null, val expenseId: String? = null): NavKey


@Serializable
data class ReceiptScreenRoute(val groupId: String): NavKey


@Serializable
data class PayScreenRoute(val groupId: String, val payeeId: String, val amountCents: Long): NavKey


@Serializable
data class PayConfirmScreenRoute(
    val groupId: String,
    val payeeId: String,
    val amountCents: Long,
    val methodName: String,
    val recordNow: Boolean = false,
): NavKey


@Serializable
data object AddFriendScreenRoute: NavKey


@Serializable
data object CreateGroupScreenRoute: NavKey


@Serializable
data class GroupScreenRoute(val groupId: String, val expenseId: String? = null): NavKey


@Serializable
data object ActivityScreenRoute: NavKey


@Serializable
data object SettingsScreenRoute: NavKey


@Serializable
data object PaymentMethodsScreenRoute: NavKey


@Serializable
data object EditAvatarScreenRoute: NavKey
