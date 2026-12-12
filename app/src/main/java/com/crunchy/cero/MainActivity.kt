package com.crunchy.cero

import com.crunchy.cero.ui.screens.pay.isCash
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import com.crunchy.cero.ui.components.LocalSharedTransitionScope
import androidx.compose.foundation.background
import com.crunchy.cero.navigation.predictivePopTransition
import com.crunchy.cero.navigation.popTransition
import com.crunchy.cero.navigation.pushTransition
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.crunchy.cero.navigation.ActivityScreenRoute
import com.crunchy.cero.services.activity.ActivityBadge
import com.crunchy.cero.ui.components.LocalHasNewActivity
import androidx.compose.runtime.CompositionLocalProvider
import com.crunchy.cero.ui.screens.activity.ActivityChange
import com.crunchy.cero.ui.screens.activity.ActivityEntry
import com.crunchy.cero.ui.screens.activity.ActivityScreen
import com.crunchy.cero.ui.screens.group.GroupScreen
import com.crunchy.cero.ui.screens.auth.AuthenticationScreen
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.screens.splash.SplashScreen
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.crunchy.cero.services.sync.AutoSync
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.crunchy.cero.services.AvatarPhotoStore
import com.crunchy.cero.ui.components.LocalAvatarPhotos
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.isSystemInDarkTheme
import com.crunchy.cero.data.local.Appearance
import com.crunchy.cero.data.local.AppearancePreferences


@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var appearancePreferences: AppearancePreferences
    @Inject lateinit var avatarPhotoStore: AvatarPhotoStore
    @Inject lateinit var activityBadge: ActivityBadge
    @Inject lateinit var autoSync: AutoSync

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { autoSync.runWhileVisible() }
        }
        setContent {
            val appearance by appearancePreferences.appearance.collectAsStateWithLifecycle(Appearance.System)
            val darkTheme = when (appearance) {
                Appearance.System -> isSystemInDarkTheme()
                Appearance.Dark -> true
                Appearance.Light -> false
            }
            DisposableEffect(darkTheme) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            val hasNewActivity by activityBadge.hasNew.collectAsStateWithLifecycle(false)
            CeroTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalHasNewActivity provides hasNewActivity, LocalAvatarPhotos provides avatarPhotoStore) {
                    NavGraph(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}



@Composable
fun NavGraph(modifier: Modifier, sessionViewModel: SessionViewModel = hiltViewModel()) {
    val session by sessionViewModel.state.collectAsStateWithLifecycle()

    var introDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SPLASH_MIN_MILLIS)
        introDone = true
    }
    val showSplash = session == SessionState.Loading || !introDone

    AnimatedContent(
        targetState = showSplash,
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
        label = "splash",
    ) { splash ->
        if (splash) {
            SplashScreen(modifier = modifier)
        } else {
            val signedIn = session is SessionState.SignedIn
            key(signedIn) {
                val backStack = rememberNavBackStack(if (signedIn) HomeScreenRoute else AuthenticationScreenRoute)
                AppNavDisplay(modifier = modifier, backStack = backStack)
            }
        }
    }
}

private const val SPLASH_MIN_MILLIS = 1100L

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppNavDisplay(modifier: Modifier, backStack: NavBackStack<NavKey>) {
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavDisplay(
                modifier = modifier.background(CeroTheme.colors.background),
                sharedTransitionScope = this@SharedTransitionLayout,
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
                            onActivity = { backStack.showActivity() },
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
                            onActivity = { backStack.showActivity() },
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
                            onScanReceipt = { groupId -> backStack.add(ReceiptScreenRoute(groupId)) },
                            onAddCost = { backStack.popWhileTop { it is AddCostScreenRoute } },
                        )
                    }

                    entry <ReceiptScreenRoute> { route ->
                        ReceiptScreen(
                            groupId = route.groupId,
                            modifier = Modifier.fillMaxSize(),
                            onBack = { backStack.removeLastOrNull() },
                            onSendSplit = {
                                backStack.removeLastOrNull()
                                if (backStack.lastOrNull() !is AddCostScreenRoute) backStack.add(AddCostScreenRoute(route.groupId))
                            },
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
                                backStack.add(PayConfirmScreenRoute(route.groupId, route.payeeId, route.amountCents, method.name, recordNow = method.isCash))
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
                            openExpenseId = route.expenseId,
                            modifier = Modifier.fillMaxSize(),
                            onBack = { backStack.removeLastOrNull() },
                            onSettle = { settlement ->
                                if (settlement.from.isYou) {
                                    backStack.add(PayScreenRoute(route.groupId, settlement.to.id, settlement.amountCents))
                                }
                            },
                            onAddCost = { backStack.add(AddCostScreenRoute(route.groupId)) },
                            onEditExpense = { expenseId -> backStack.add(AddCostScreenRoute(route.groupId, expenseId)) },
                            onScanReceipt = { backStack.add(ReceiptScreenRoute(route.groupId)) },
                            onHome = { backStack.popUpTo(HomeScreenRoute) },
                            onFriends = { backStack.add(AddFriendScreenRoute) },
                            onActivity = { backStack.showActivity() },
                        )
                    }

                    entry <ActivityScreenRoute> {
                        ActivityScreen(
                            modifier = Modifier.fillMaxSize(),
                            onOpenEntry = { entry ->
                                val expenseId = (entry as? ActivityEntry.Expense)
                                    ?.takeIf { it.change != ActivityChange.Deleted }
                                    ?.id
                                backStack.add(GroupScreenRoute(entry.groupId, expenseId))
                            },
                            onHome = { backStack.popUpTo(HomeScreenRoute) },
                            onFriends = { backStack.add(AddFriendScreenRoute) },
                            onAddCost = { backStack.add(AddCostScreenRoute()) },
                        )
                    }
                }
            )
        }
    }
}

private fun NavBackStack<NavKey>.showActivity() {
    popUpTo(HomeScreenRoute)
    add(ActivityScreenRoute)
}

private fun NavBackStack<NavKey>.popWhileTop(predicate: (NavKey) -> Boolean) {
    while (size > 1 && predicate(last())) removeAt(lastIndex)
}

private fun NavBackStack<NavKey>.popUpTo(destination: NavKey) {
    while (size > 1 && last() != destination) removeAt(lastIndex)
}
