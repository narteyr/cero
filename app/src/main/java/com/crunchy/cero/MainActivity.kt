package com.crunchy.cero

import androidx.compose.foundation.background
import com.crunchy.cero.navigation.predictivePopTransition
import com.crunchy.cero.navigation.popTransition
import com.crunchy.cero.navigation.pushTransition
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.crunchy.cero.ui.session.SessionState
import com.crunchy.cero.ui.session.SessionViewModel
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.crunchy.cero.navigation.AuthenticationScreenRoute
import com.crunchy.cero.navigation.WelcomeScreenRoute
import com.crunchy.cero.ui.screens.welcome.WelcomeScreen
import com.crunchy.cero.navigation.UsernameScreenRoute
import com.crunchy.cero.ui.screens.username.UsernameScreen
import com.crunchy.cero.navigation.HomeScreenRoute
import com.crunchy.cero.navigation.SettingsScreenRoute
import com.crunchy.cero.navigation.PaymentMethodsScreenRoute
import com.crunchy.cero.navigation.EditAvatarScreenRoute
import com.crunchy.cero.ui.screens.editavatar.EditAvatarScreen
import com.crunchy.cero.ui.screens.paymentmethods.PaymentMethodsScreen
import com.crunchy.cero.ui.screens.settings.SettingsScreen
import com.crunchy.cero.ui.screens.home.HomeScreen
import com.crunchy.cero.navigation.AddCostScreenRoute
import com.crunchy.cero.ui.screens.addcost.AddCostScreen
import com.crunchy.cero.navigation.ReceiptScreenRoute
import com.crunchy.cero.ui.screens.receipt.ReceiptScreen
import com.crunchy.cero.navigation.PayScreenRoute
import com.crunchy.cero.ui.screens.pay.PayScreen
import com.crunchy.cero.navigation.PayConfirmScreenRoute
import com.crunchy.cero.ui.screens.payconfirm.PayConfirmScreen
import com.crunchy.cero.navigation.AddFriendScreenRoute
import com.crunchy.cero.ui.screens.addfriend.AddFriendScreen
import com.crunchy.cero.navigation.CreateGroupScreenRoute
import com.crunchy.cero.ui.screens.creategroup.CreateGroupScreen
import com.crunchy.cero.navigation.GroupScreenRoute
import com.crunchy.cero.ui.screens.group.GroupScreen
import com.crunchy.cero.ui.screens.auth.AuthenticationScreen
import com.crunchy.cero.ui.theme.CeroTheme
import dagger.hilt.android.AndroidEntryPoint


@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CeroTheme {
               NavGraph(modifier = Modifier.fillMaxSize())
            }
        }
    }
}



@Composable
fun NavGraph(modifier: Modifier, sessionViewModel: SessionViewModel = hiltViewModel()) {
    val session by sessionViewModel.state.collectAsStateWithLifecycle()

    if (session == SessionState.Loading) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val signedIn = session is SessionState.SignedIn
    key(signedIn) {
        val backStack = rememberNavBackStack(if (signedIn) HomeScreenRoute else AuthenticationScreenRoute)
        AppNavDisplay(modifier = modifier, backStack = backStack)
    }
}

@Composable
private fun AppNavDisplay(modifier: Modifier, backStack: NavBackStack<NavKey>) {
    NavDisplay(
        modifier = modifier.background(CeroTheme.colors.background),
        transitionSpec = pushTransition(),
        popTransitionSpec = popTransition(),
        predictivePopTransitionSpec = predictivePopTransition(),
        backStack = backStack,
        onBack = { backStack.removeLastOrNull()},
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {

            entry <AuthenticationScreenRoute> {
                AuthenticationScreen(modifier = Modifier.fillMaxSize())
            }

            entry <WelcomeScreenRoute> {
                WelcomeScreen(modifier = Modifier.fillMaxSize())
            }

            entry <UsernameScreenRoute> {
                UsernameScreen(
                    modifier = Modifier.fillMaxSize(),
                    onBack = { backStack.removeLastOrNull() },
                    onCreateAccount = { backStack.add(HomeScreenRoute) },
                )
            }

            entry <HomeScreenRoute> {
                HomeScreen(
                    modifier = Modifier.fillMaxSize(),
                    onAddCost = { backStack.add(AddCostScreenRoute()) },
                    onAddFriend = { backStack.add(AddFriendScreenRoute) },
                    onNewGroup = { backStack.add(CreateGroupScreenRoute) },
                    onOpenSettings = { backStack.add(SettingsScreenRoute) },
                    onOpenBalance = { balance ->
                        if (balance.groupId.isNotEmpty()) backStack.add(GroupScreenRoute(balance.groupId))
                    },
                )
            }

            entry <SettingsScreenRoute> {
                SettingsScreen(
                    modifier = Modifier.fillMaxSize(),
                    onBack = { backStack.removeLastOrNull() },
                    onEditProfile = { backStack.add(EditAvatarScreenRoute) },
                    onPaymentMethods = { backStack.add(PaymentMethodsScreenRoute) },
                    onHome = { backStack.popUpTo(HomeScreenRoute) },
                    onFriends = { backStack.add(AddFriendScreenRoute) },
                    onAddCost = { backStack.add(AddCostScreenRoute()) },
                )
            }

            entry <EditAvatarScreenRoute> {
                EditAvatarScreen(
                    modifier = Modifier.fillMaxSize(),
                    onClose = { backStack.removeLastOrNull() },
                    onSave = { backStack.removeLastOrNull() },
                )
            }

            entry <PaymentMethodsScreenRoute> {
                PaymentMethodsScreen(
                    modifier = Modifier.fillMaxSize(),
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry <AddCostScreenRoute> { route ->
                AddCostScreen(
                    groupId = route.groupId,
                    expenseId = route.expenseId,
                    modifier = Modifier.fillMaxSize(),
                    onClose = { backStack.removeLastOrNull() },
                    onScanReceipt = { backStack.add(ReceiptScreenRoute) },
                    onAddCost = { backStack.popWhileTop { it is AddCostScreenRoute } },
                )
            }

            entry <ReceiptScreenRoute> {
                ReceiptScreen(
                    modifier = Modifier.fillMaxSize(),
                    onBack = { backStack.removeLastOrNull() },
                    onSendSplit = { backStack.popWhileTop { it is AddCostScreenRoute || it is ReceiptScreenRoute } },
                )
            }

            entry <PayScreenRoute> { route ->
                PayScreen(
                    groupId = route.groupId,
                    payeeId = route.payeeId,
                    amountCents = route.amountCents,
                    modifier = Modifier.fillMaxSize(),
                    onBack = { backStack.removeLastOrNull() },
                    onContinue = { method ->
                        backStack.add(PayConfirmScreenRoute(route.groupId, route.payeeId, route.amountCents, method.name))
                    },
                )
            }

            entry <PayConfirmScreenRoute> { route ->
                PayConfirmScreen(
                    route = route,
                    modifier = Modifier.fillMaxSize(),
                    onClose = { backStack.removeLastOrNull() },
                    onDone = { backStack.popUpTo(HomeScreenRoute) },
                    onTryAnotherWay = { backStack.removeLastOrNull() },
                )
            }

            entry <AddFriendScreenRoute> {
                AddFriendScreen(
                    modifier = Modifier.fillMaxSize(),
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry <CreateGroupScreenRoute> {
                CreateGroupScreen(
                    modifier = Modifier.fillMaxSize(),
                    onClose = { backStack.removeLastOrNull() },
                    onAddByUsername = { backStack.add(AddFriendScreenRoute) },
                    onCreate = { backStack.removeLastOrNull() },
                )
            }

            entry <GroupScreenRoute> { route ->
                GroupScreen(
                    groupId = route.groupId,
                    modifier = Modifier.fillMaxSize(),
                    onBack = { backStack.removeLastOrNull() },
                    onSettle = { settlement ->
                        if (settlement.from.isYou) {
                            backStack.add(PayScreenRoute(route.groupId, settlement.to.id, settlement.amountCents))
                        }
                    },
                    onAddCost = { backStack.add(AddCostScreenRoute(route.groupId)) },
                    onEditExpense = { expenseId -> backStack.add(AddCostScreenRoute(route.groupId, expenseId)) },
                    onScanReceipt = { backStack.add(ReceiptScreenRoute) },
                    onHome = { backStack.popUpTo(HomeScreenRoute) },
                    onFriends = { backStack.add(AddFriendScreenRoute) },
                )
            }
        }
    )
}

private fun NavBackStack<NavKey>.popWhileTop(predicate: (NavKey) -> Boolean) {
    while (size > 1 && predicate(last())) removeAt(lastIndex)
}

private fun NavBackStack<NavKey>.popUpTo(destination: NavKey) {
    while (size > 1 && last() != destination) removeAt(lastIndex)
}
