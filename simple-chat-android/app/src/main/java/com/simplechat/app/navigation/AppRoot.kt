package com.simplechat.app.navigation

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.simplechat.app.AppContainer
import com.simplechat.app.AppViewModel
import com.simplechat.app.R
import com.simplechat.app.SessionState
import com.simplechat.app.feature.auth.LoginRoute
import com.simplechat.app.feature.auth.RegisterRoute
import com.simplechat.app.feature.call.CallRoute
import com.simplechat.app.feature.chats.ChatRoute
import com.simplechat.app.feature.chats.ConversationListRoute
import com.simplechat.app.feature.contacts.ContactsRoute
import com.simplechat.app.feature.friends.AddFriendRoute
import com.simplechat.app.feature.friends.MyQrCodeRoute
import com.simplechat.app.feature.friends.NewFriendsRoute
import com.simplechat.app.feature.friends.QrScanRoute
import com.simplechat.app.feature.friends.UserProfileRoute
import com.simplechat.app.feature.moments.MomentsRoute
import com.simplechat.app.feature.moments.MyMomentsRoute
import com.simplechat.app.feature.moments.PublishMomentRoute
import com.simplechat.app.feature.profile.SettingsRoute
import com.simplechat.app.ui.components.HomeBottomBar
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.HomeTab
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.Teal

@Composable
fun AppRoot(container: AppContainer) {
    val appViewModel: AppViewModel = viewModel(factory = AppViewModel.factory(container))
    val sessionState by appViewModel.sessionState.collectAsStateWithLifecycle()

    when (val state = sessionState) {
        SessionState.Loading -> SplashScreen()
        SessionState.LoggedOut -> AuthNav(container)
        is SessionState.LoggedIn -> MainNav(container)
    }
}

@Composable
private fun SplashScreen() {
    StatusBarAppearance(useLightIcons = true)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.brand_name),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator(
                color = Teal,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun AuthNav(container: AppContainer) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            LoginRoute(container = container, onSignUp = { navController.navigate("register") })
        }
        composable("register") {
            RegisterRoute(
                container = container,
                onBack = { navController.popBackStack() },
                onRegistered = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun MainNav(container: AppContainer) {
    val navController = rememberNavController()
    val pendingChat by container.pendingChat.collectAsStateWithLifecycle()
    val incomingCall by container.callCoordinator.incoming.collectAsStateWithLifecycle()

    LaunchedEffect(pendingChat) {
        val target = pendingChat ?: return@LaunchedEffect
        container.pendingChat.value = null
        navController.navigate(
            "chat/${target.conversationId}?title=${Uri.encode(target.title)}&group=${target.isGroup}"
        ) {
            launchSingleTop = true
        }
    }
    LaunchedEffect(incomingCall) {
        val invite = incomingCall ?: return@LaunchedEffect
        val inviteCallId = invite.callId ?: return@LaunchedEffect
        if (navController.currentDestination?.route?.startsWith("call/") == true) {
            return@LaunchedEffect
        }
        val callerName = invite.callerName.orEmpty()
        navController.navigate(
            "call/${Uri.encode(inviteCallId)}?role=callee" +
                "&conversationId=${Uri.encode(invite.conversationId.orEmpty())}" +
                "&title=${Uri.encode(callerName)}&callerName=${Uri.encode(callerName)}"
        ) {
            launchSingleTop = true
        }
    }
    NotificationPermissionGate()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeRoute(
                container = container,
                onOpenChat = { conversationId, title, isGroup ->
                    navController.navigate("chat/$conversationId?title=${Uri.encode(title)}&group=$isGroup")
                },
                onOpenMyMoments = { navController.navigate("moments/mine") },
                onOpenAddFriend = { navController.navigate("friends/add") },
                onOpenNewFriends = { navController.navigate("friends/new") },
                onOpenMyQr = { navController.navigate("friends/my-qr") },
            )
        }
        composable("moments/mine") {
            MyMomentsRoute(
                container = container,
                onBack = { navController.popBackStack() },
                onOpenPublish = {
                    navController.navigate("moments/publish") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable("moments/publish") {
            PublishMomentRoute(
                container = container,
                onBack = { navController.popBackStack() },
                onPublished = { navController.popBackStack() },
            )
        }
        composable("friends/add") {
            AddFriendRoute(
                container = container,
                onBack = { navController.popBackStack() },
                onOpenUser = { userId -> navController.navigate("user/$userId") },
                onOpenQrScan = { navController.navigate("friends/qr-scan") },
                onOpenMyQr = { navController.navigate("friends/my-qr") },
                onOpenNewFriends = { navController.navigate("friends/new") },
            )
        }
        composable("friends/qr-scan") {
            QrScanRoute(
                container = container,
                onBack = { navController.popBackStack() },
                onResolved = { profile ->
                    navController.navigate(
                        "user/${profile.userId.orEmpty()}?relation=${profile.relation.orEmpty()}" +
                            "&requestId=${profile.pendingRequestId.orEmpty()}"
                    ) {
                        popUpTo("friends/qr-scan") { inclusive = true }
                    }
                },
            )
        }
        composable("friends/my-qr") {
            MyQrCodeRoute(container = container, onBack = { navController.popBackStack() })
        }
        composable("friends/new") {
            NewFriendsRoute(container = container, onBack = { navController.popBackStack() })
        }
        composable(
            route = "user/{userId}?relation={relation}&requestId={requestId}",
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType },
                navArgument("relation") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("requestId") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            UserProfileRoute(
                container = container,
                userId = entry.arguments?.getString("userId").orEmpty(),
                initialRelation = entry.arguments?.getString("relation"),
                pendingRequestId = entry.arguments?.getString("requestId"),
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = "chat/{conversationId}?title={title}&group={group}",
            arguments = listOf(
                navArgument("conversationId") { type = NavType.StringType },
                navArgument("title") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("group") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { entry ->
            ChatRoute(
                container = container,
                conversationId = entry.arguments?.getString("conversationId").orEmpty(),
                title = entry.arguments?.getString("title").orEmpty(),
                isGroup = entry.arguments?.getBoolean("group") ?: false,
                onBack = { navController.popBackStack() },
                onVideoCall = {
                    val chatTitle = entry.arguments?.getString("title").orEmpty()
                    val chatConversationId = entry.arguments?.getString("conversationId").orEmpty()
                    navController.navigate(
                        "call/new?role=caller" +
                            "&conversationId=${Uri.encode(chatConversationId)}" +
                            "&title=${Uri.encode(chatTitle)}&callerName="
                    ) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(
            route = "call/{callId}?role={role}&conversationId={conversationId}" +
                "&title={title}&callerName={callerName}",
            arguments = listOf(
                navArgument("callId") { type = NavType.StringType },
                navArgument("role") { type = NavType.StringType },
                navArgument("conversationId") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("title") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("callerName") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val application = LocalContext.current.applicationContext as Application
            val callIdArg = entry.arguments?.getString("callId").orEmpty()
            CallRoute(
                container = container,
                application = application,
                role = entry.arguments?.getString("role").orEmpty(),
                callId = callIdArg.takeIf { it != "new" },
                conversationId = entry.arguments?.getString("conversationId")?.takeIf { it.isNotBlank() },
                title = entry.arguments?.getString("title").orEmpty(),
                callerName = entry.arguments?.getString("callerName").orEmpty(),
                onFinished = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun NotificationPermissionGate() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return
    }
    val context = LocalContext.current
    var requested by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}
    LaunchedEffect(Unit) {
        if (requested) {
            return@LaunchedEffect
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            requested = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun HomeRoute(
    container: AppContainer,
    onOpenChat: (String, String, Boolean) -> Unit,
    onOpenMyMoments: () -> Unit,
    onOpenAddFriend: () -> Unit,
    onOpenNewFriends: () -> Unit,
    onOpenMyQr: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.Messages) }
    Scaffold(
        containerColor = Ink,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            HomeBottomBar(selected = selectedTab, onSelect = { selectedTab = it })
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                HomeTab.Messages -> ConversationListRoute(container = container, onOpenChat = onOpenChat)
                HomeTab.Contacts -> ContactsRoute(
                    container = container,
                    onOpenAddFriend = onOpenAddFriend,
                    onOpenNewFriends = onOpenNewFriends,
                )
                HomeTab.Moments -> MomentsRoute(container = container)
                HomeTab.Settings -> SettingsRoute(
                    container = container,
                    onOpenMyMoments = onOpenMyMoments,
                    onOpenMyQr = onOpenMyQr,
                )
            }
        }
    }
}
