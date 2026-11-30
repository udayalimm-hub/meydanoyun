package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.remote.FirestoreRepository
import com.example.data.repository.PlatformRepository
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.PendingRegistration
import com.example.ui.auth.signOutWithCleanup
import com.example.ui.components.ServerAuthSheet
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GameArenaScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LiveNotificationAlertBanner
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MatchHistoryScreen
import com.example.ui.screens.NotificationsModalSheet
import com.example.ui.screens.ProfileFriendsScreen
import com.example.ui.theme.MeydanOyunTheme
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.MeydanViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_MATCH_HISTORY = "match_history"

private data class NavDestinationItem(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navDestinations = listOf(
    NavDestinationItem(
        tab = MainTab.LOBBY,
        labelRes = R.string.nav_lobby,
        selectedIcon = Icons.Rounded.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports,
    ),
    NavDestinationItem(
        tab = MainTab.CHAT,
        labelRes = R.string.nav_chat,
        selectedIcon = Icons.Rounded.Forum,
        unselectedIcon = Icons.Outlined.Forum,
    ),
    NavDestinationItem(
        tab = MainTab.LEADERBOARD,
        labelRes = R.string.nav_leaderboard,
        selectedIcon = Icons.Rounded.Leaderboard,
        unselectedIcon = Icons.Outlined.Leaderboard,
    ),
    NavDestinationItem(
        tab = MainTab.FRIENDS,
        labelRes = R.string.nav_friends,
        selectedIcon = Icons.Rounded.Group,
        unselectedIcon = Icons.Outlined.Group,
    ),
    NavDestinationItem(
        tab = MainTab.PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
    ),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MeydanOyunTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingRegistration by remember { mutableStateOf<PendingRegistration?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                pendingRegistration = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        LoginScreen(
            onAuthSuccess = { registration ->
                pendingRegistration = registration
                currentUser = Firebase.auth.currentUser
            },
        )
    } else {
        val uid = user.uid
        val reg = pendingRegistration
        val displayName = reg?.displayName
            ?: user.displayName
            ?: user.email?.substringBefore("@")
            ?: "Oyuncu"
        val username = reg?.username
            ?: user.email?.substringBefore("@")
            ?: "oyuncu_${uid.take(6)}"
        key(uid) {
            val viewModel: MeydanViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val db = FirebaseFirestore.getInstance(
                            app.getString(R.string.firestore_database_id)
                        )
                        MeydanViewModel(
                            firestoreRepo = FirestoreRepository(db),
                            platformRepo = PlatformRepository(app),
                            currentUserId = uid,
                            initialDisplayName = displayName,
                            initialUsername = username,
                            initialEmail = user.email.orEmpty(),
                            overwriteProfile = reg != null,
                        )
                    }
                }
            )
            MeydanOyunApp(viewModel = viewModel)
        }
    }
}

@Composable
fun MeydanOyunApp(
    viewModel: MeydanViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MainTab.LOBBY.route
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && uiState.activeGameType == null && currentRoute != ROUTE_MATCH_HISTORY) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = currentRoute == dest.tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && uiState.activeGameType == null && currentRoute != ROUTE_MATCH_HISTORY) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = currentRoute == dest.tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.tab.route}"),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = MainTab.LOBBY.route,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(MainTab.LOBBY.route) {
                        LobbyScreen(
                            uiState = uiState,
                            onOpenServerAuth = { viewModel.setShowServerAuthSheet(true) },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onOpenMatchHistory = {
                                navController.navigate(ROUTE_MATCH_HISTORY) {
                                    launchSingleTop = true
                                }
                            },
                            onSelectCategory = viewModel::selectGameCategory,
                            onStartSoloGame = viewModel::startGame,
                            onStartOnlineMatch = viewModel::requestOnlineMatchmaking,
                            onCreateGameRoom = viewModel::createGameRoom,
                            onJoinGameRoom = viewModel::joinGameRoom,
                            onLeaveGameRoom = viewModel::leaveGameRoom,
                            onSignOut = {
                                viewModel.markOfflineBeforeSignOut()
                                signOutWithCleanup(credentialManager, scope)
                            },
                        )
                    }
                    composable(MainTab.CHAT.route) {
                        ChatScreen(
                            uiState = uiState,
                            onSelectChannel = viewModel::selectChatChannel,
                            onRefreshChat = viewModel::refreshChat,
                            onSendMessage = viewModel::sendChat,
                            onOpenServerAuth = { viewModel.setShowServerAuthSheet(true) },
                        )
                    }
                    composable(MainTab.LEADERBOARD.route) {
                        LeaderboardScreen(
                            uiState = uiState,
                            onSelectTab = viewModel::selectLeaderboardTab,
                            onRefresh = { viewModel.selectLeaderboardTab(uiState.leaderboardTab) },
                            onOpenServerAuth = { viewModel.setShowServerAuthSheet(true) },
                        )
                    }
                    composable(MainTab.FRIENDS.route) {
                        FriendsScreen(
                            uiState = uiState,
                            onSearchByEmail = viewModel::searchPlayerByEmail,
                            onClearSearch = viewModel::clearFriendSearch,
                            onSendFriendRequest = viewModel::sendFriendRequestToDirectoryUser,
                            onAcceptFriendRequest = viewModel::acceptIncomingFriendRequest,
                            onRemoveOrDeclineFriend = viewModel::removeOrDeclineFriendship,
                            onOpenNotifications = { showNotificationsSheet = true },
                        )
                    }
                    composable(MainTab.PROFILE.route) {
                        ProfileFriendsScreen(
                            uiState = uiState,
                            onOpenServerAuth = { viewModel.setShowServerAuthSheet(true) },
                            onOpenMatchHistory = {
                                navController.navigate(ROUTE_MATCH_HISTORY) {
                                    launchSingleTop = true
                                }
                            },
                            onRedeemCode = viewModel::redeemCode,
                            onSendFriendRequest = viewModel::sendFriendRequest,
                            onAcceptFriend = viewModel::acceptFriend,
                            onRemoveFriend = viewModel::removeFriend,
                            onGoogleSignOut = {
                                viewModel.markOfflineBeforeSignOut()
                                signOutWithCleanup(credentialManager, scope)
                            },
                        )
                    }
                    composable(ROUTE_MATCH_HISTORY) {
                        MatchHistoryScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }

        val activeGame = uiState.activeGameType
        if (activeGame != null) {
            GameArenaScreen(
                gameType = activeGame,
                wordState = uiState.wordGame,
                numberState = uiState.numberGame,
                speedMathState = uiState.speedMathGame,
                memoryState = uiState.memoryGame,
                colorReflexState = uiState.colorReflexGame,
                triviaState = uiState.triviaGame,
                wordGuessState = uiState.wordGuessGame,
                xoxState = uiState.xoxGame,
                onExit = viewModel::exitGame,
                onRestart = viewModel::restartGame,
                onToggleLetter = viewModel::toggleLetterIndex,
                onClearWord = viewModel::clearWordSelection,
                onShuffleRack = viewModel::shuffleRack,
                onSubmitWord = viewModel::submitCurrentWord,
                onFinishWord = viewModel::finishWordGame,
                onPickNumber = viewModel::pickNumberTile,
                onSelectOp = viewModel::selectMathOp,
                onResetNumbers = viewModel::resetNumberPuzzle,
                onFinishNumber = viewModel::finishNumberGame,
                onAnswerSpeedMath = viewModel::answerSpeedMath,
                onFinishSpeedMath = viewModel::finishSpeedMath,
                onFlipMemoryCard = viewModel::flipMemoryCard,
                onFinishMemory = viewModel::finishMemoryGame,
                onPickReflexColor = viewModel::pickReflexColor,
                onFinishReflex = viewModel::finishColorReflex,
                onAnswerTrivia = viewModel::answerTrivia,
                onFinishTrivia = viewModel::finishTriviaGame,
                onGuessWordLetter = viewModel::guessWordLetter,
                onFinishWordGuess = viewModel::finishWordGuess,
                onPlayXoxCell = viewModel::playXoxCell,
                onNextXoxRound = viewModel::nextXoxRound,
                onFinishXox = viewModel::finishXoxGame,
            )
        }

        LiveNotificationAlertBanner(
            notification = uiState.liveAlertNotification,
            onActionClick = { notif ->
                viewModel.dismissLiveAlert()
                if (!notif.read) {
                    viewModel.markNotificationRead(notif.id)
                }
                if (notif.type == "friend_request") {
                    viewModel.exitGame()
                    navController.navigate(MainTab.FRIENDS.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                } else {
                    viewModel.joinRoomFromNotification(notif)
                }
            },
            onDismiss = viewModel::dismissLiveAlert,
        )

        if (showNotificationsSheet) {
            NotificationsModalSheet(
                uiState = uiState,
                onDismiss = { showNotificationsSheet = false },
                onNotificationAction = { notif ->
                    showNotificationsSheet = false
                    if (notif.type == "friend_request") {
                        navController.navigate(MainTab.FRIENDS.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    } else {
                        viewModel.joinRoomFromNotification(notif)
                    }
                },
                onMarkRead = viewModel::markNotificationRead,
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onDeleteNotification = viewModel::deleteNotification,
            )
        }

        if (uiState.showServerAuthSheet) {
            ServerAuthSheet(
                session = uiState.session,
                serverOnline = uiState.serverOnline,
                metrics = uiState.systemMetrics,
                authLoading = uiState.authLoading,
                authError = uiState.authError,
                onDismiss = { viewModel.setShowServerAuthSheet(false) },
                onSaveServerUrl = viewModel::saveServerUrl,
                onRefreshMetrics = viewModel::checkSystemHealth,
                onLogin = viewModel::login,
                onRegister = viewModel::register,
                onLogout = viewModel::logoutServerSession,
            )
        }
    }
}
