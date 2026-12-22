package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.fixlag.data.ConnectionState
import com.example.fixlag.data.SubscriptionPlanType
import com.example.fixlag.ui.FixLagViewModel
import com.example.fixlag.ui.components.BottomNavTab
import com.example.fixlag.ui.components.FixLagBottomBar
import com.example.fixlag.ui.screens.GamesScreen
import com.example.fixlag.ui.screens.HistoryScreen
import com.example.fixlag.ui.screens.HomeScreen
import com.example.fixlag.ui.screens.OnboardingScreen
import com.example.fixlag.ui.screens.ProfileScreen
import com.example.fixlag.ui.screens.RedeemCodeScreen
import com.example.fixlag.ui.screens.ServersScreen
import com.example.fixlag.ui.screens.SettingsScreen
import com.example.fixlag.ui.screens.SplashScreen
import com.example.fixlag.ui.screens.SubscriptionScreen
import com.example.fixlag.ui.screens.WelcomeScreen
import com.example.fixlag.ui.stringsFor
import com.example.fixlag.ui.theme.FixLagTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FixLagApp()
        }
    }
}

@Composable
fun FixLagApp(vm: FixLagViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val boostState by vm.boostState.collectAsStateWithLifecycle()
    val redeemState by vm.redeemState.collectAsStateWithLifecycle()
    val isProbingRegions by vm.isProbingRegions.collectAsStateWithLifecycle()
    val authUser by vm.authUser.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val credentialManager = remember(context) { androidx.credentials.CredentialManager.create(context) }
    val authScope = androidx.compose.runtime.rememberCoroutineScope()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "splash"

    LaunchedEffect(Unit) {
        com.example.fixlag.auth.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = authScope,
            onAuthSuccess = { user -> vm.onGoogleSignInSuccess(user) }
        )
    }

    val strings = remember(uiState.prefs.language) { stringsFor(uiState.prefs.language) }
    val layoutDir = if (uiState.prefs.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }
    var gameToInstallPrompt by remember { mutableStateOf<com.example.fixlag.data.GameEntry?>(null) }

    // Notification permission launcher (Android 13+) for showing active VPN status cleanly
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Graceful regardless of allow/deny */ }

    fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    // Real Android VpnService permission launcher (used on initial entry — grants permission only)
    var promptedInitialVpn by rememberSaveable { mutableStateOf(false) }
    val vpnInitialPromptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        vm.refreshVpnPermission()
        if (result.resultCode == Activity.RESULT_OK) {
            vm.showBanner(strings.vpnPermissionGrantedMsg)
        }
        requestNotificationsIfNeeded()
    }

    // Prompt for VPN permission automatically when user enters the main screen after install
    LaunchedEffect(currentRoute) {
        if (currentRoute == "home" && !promptedInitialVpn) {
            promptedInitialVpn = true
            // Let the Home screen settle (and avoid colliding with Credential Manager auto sign-in)
            delay(450L)
            val prepareIntent = runCatching { VpnService.prepare(context) }.getOrNull()
            if (prepareIntent != null) {
                val launched = runCatching { vpnInitialPromptLauncher.launch(prepareIntent) }.isSuccess
                if (!launched) {
                    requestNotificationsIfNeeded()
                }
            } else {
                vm.refreshVpnPermission()
                requestNotificationsIfNeeded()
            }
        }
    }

    // Real Android VpnService permission launcher (used when tapping Connect if permission was previously denied)
    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        vm.refreshVpnPermission()
        if (result.resultCode == Activity.RESULT_OK) {
            vm.startVpnConnection()
        } else {
            vm.showBanner(strings.vpnPermissionDeniedMsg)
        }
    }

    fun toggleConnection() {
        if (boostState.active || uiState.connectionState in setOf(
                ConnectionState.CONNECTED,
                ConnectionState.GAME_LAUNCHED,
                ConnectionState.CONNECTING,
                ConnectionState.TESTING_SERVERS,
                ConnectionState.SELECTING_BEST_ROUTE,
                ConnectionState.ESTABLISHING_VPN,
                ConnectionState.VERIFYING_VPN,
                ConnectionState.VERIFYING_ROUTING,
                ConnectionState.PREPARING_GAME,
                ConnectionState.LAUNCHING_GAME
            )
        ) {
            vm.stopVpnConnection()
        } else {
            val selectedGame = uiState.selectedGame
            val isGameInstalledNow = runCatching {
                context.packageManager.getLaunchIntentForPackage(selectedGame.packageName) != null
            }.getOrDefault(false)
            if (!isGameInstalledNow) {
                gameToInstallPrompt = selectedGame
                return
            }
            if (!uiState.prefs.hasActiveAccess && !com.example.BuildConfig.DEBUG) {
                val msg = if (uiState.prefs.isTrialExpired) {
                    "Your 3-day free trial has ended. Subscribe to continue."
                } else {
                    "Start your 3-day free trial or subscribe to boost."
                }
                vm.showBanner(msg)
                navController.navigate("subscription")
                return
            }
            val hasConfiguredEndpoint = uiState.regions.any {
                !it.endpointHost.isNullOrBlank() && (it.endpointPort ?: 0) > 0
            }
            if (hasConfiguredEndpoint) {
                val prepareIntent = runCatching { VpnService.prepare(context) }.getOrNull()
                if (prepareIntent != null) {
                    val launched = runCatching { vpnPermissionLauncher.launch(prepareIntent) }.isSuccess
                    if (launched) return
                }
            }
            vm.refreshVpnPermission()
            vm.startVpnConnection()
        }
    }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearBanner()
    }

    val showBottomBar = currentRoute in setOf(
        BottomNavTab.HOME.route,
        BottomNavTab.GAMES.route,
        BottomNavTab.SERVERS.route,
        BottomNavTab.HISTORY.route,
        BottomNavTab.PROFILE.route
    )

    fun navigateToTab(route: String) {
        val activeRoute = navController.currentDestination?.route
        if (route == BottomNavTab.HOME.route) {
            if (activeRoute != BottomNavTab.HOME.route) {
                val popped = navController.popBackStack(BottomNavTab.HOME.route, inclusive = false)
                if (!popped) {
                    navController.navigate(BottomNavTab.HOME.route) {
                        popUpTo(0) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }
            return
        }
        if (route == activeRoute) return
        navController.navigate(route) {
            popUpTo(BottomNavTab.HOME.route) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    val isDark = uiState.prefs.darkMode
    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val window = (context as? Activity)?.window ?: return@SideEffect
            val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        FixLagTheme(darkTheme = isDark) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                        ) { data ->
                            val snackColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
                            androidx.compose.material3.Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                                color = if (snackColors.isDark) {
                                    androidx.compose.ui.graphics.Color(0xF01C1036)
                                } else {
                                    androidx.compose.ui.graphics.Color(0xF5241447)
                                },
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    androidx.compose.ui.graphics.Color(0xFF8B3DFF).copy(alpha = 0.55f)
                                ),
                                shadowElevation = 6.dp
                            ) {
                                androidx.compose.material3.Text(
                                    text = data.visuals.message,
                                    color = androidx.compose.ui.graphics.Color.White,
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (showBottomBar) {
                            FixLagBottomBar(
                                currentRoute = currentRoute,
                                strings = strings,
                                onNavigate = { route -> navigateToTab(route) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                    NavHost(
                        navController = navController,
                        startDestination = "splash",
                        enterTransition = { androidx.compose.animation.EnterTransition.None },
                        exitTransition = { androidx.compose.animation.ExitTransition.None },
                        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                        popExitTransition = { androidx.compose.animation.ExitTransition.None }
                    ) {
                        composable("splash") {
                            SplashScreen(
                                strings = strings,
                                onFinished = {
                                    val next = when {
                                        !uiState.prefs.onboardingCompleted -> "onboarding"
                                        !uiState.prefs.welcomeCompleted -> "welcome"
                                        else -> "home"
                                    }
                                    navController.navigate(next) {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("onboarding") {
                            OnboardingScreen(
                                strings = strings,
                                onContinueToWelcome = {
                                    vm.completeOnboarding()
                                    navController.navigate("welcome") {
                                        popUpTo("onboarding") { inclusive = true }
                                    }
                                },
                                onSkip = {
                                    vm.completeOnboarding()
                                    vm.completeWelcome()
                                    navController.navigate("home") {
                                        popUpTo("onboarding") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("welcome") {
                            WelcomeScreen(
                                strings = strings,
                                onGetStarted = {
                                    vm.completeWelcome()
                                    navController.navigate("home") {
                                        popUpTo("welcome") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("home") {
                            HomeScreen(
                                uiState = uiState,
                                strings = strings,
                                boostState = boostState,
                                getAppIcon = { pkg -> vm.getAppIcon(pkg) },
                                onToggleConnection = ::toggleConnection,
                                onOpenGames = { navigateToTab(BottomNavTab.GAMES.route) },
                                onOpenServers = { navigateToTab(BottomNavTab.SERVERS.route) },
                                onOpenSubscription = { navController.navigate("subscription") },
                                onOpenProfile = { navigateToTab(BottomNavTab.PROFILE.route) },
                                onOpenSettings = { navController.navigate("settings") },
                                onOpenGame = { vm.launchSelectedGame(isAutoLaunch = false) }
                            )
                        }

                        composable("games") {
                            GamesScreen(
                                uiState = uiState,
                                strings = strings,
                                getAppIcon = { pkg -> vm.getAppIcon(pkg) },
                                onSelectCategory = vm::setGameCategory,
                                onSearchChange = vm::setGameSearch,
                                onSelectGame = { game ->
                                    vm.selectGame(game)
                                    vm.showBanner(strings.selectedGameBanner(game.title))
                                    navigateToTab(BottomNavTab.HOME.route)
                                },
                                onToggleMyGame = vm::toggleMyGame,
                                onRefreshInstalled = {
                                    vm.refreshInstalledGames()
                                    vm.showBanner(strings.refreshedGamesBanner)
                                }
                            )
                        }

                        composable("servers") {
                            ServersScreen(
                                uiState = uiState,
                                strings = strings,
                                isProbing = isProbingRegions,
                                onRefreshRegions = { vm.measureAllRegionsNow() },
                                onSelectTab = vm::setRegionTab,
                                onSearchChange = vm::setRegionSearch,
                                onSelectRegion = { regionId ->
                                    vm.selectRegion(regionId)
                                    val label = if (regionId == "auto") strings.autoServer
                                    else uiState.regions.firstOrNull { it.id == regionId }
                                        ?.localizedName(uiState.prefs.language) ?: regionId
                                    vm.showBanner(strings.regionSetBanner(label))
                                    navigateToTab(BottomNavTab.HOME.route)
                                },
                                onToggleFavorite = vm::toggleFavoriteRegion
                            )
                        }

                        composable("history") {
                            HistoryScreen(
                                uiState = uiState,
                                strings = strings,
                                onDeleteSession = vm::deleteSession,
                                onClearAll = vm::clearHistory
                            )
                        }

                        composable("profile") {
                            ProfileScreen(
                                uiState = uiState,
                                strings = strings,
                                googlePhotoUrl = authUser?.photoUrl?.toString(),
                                isGoogleSignedIn = authUser != null,
                                sharedCredentialManager = credentialManager,
                                onOpenSettings = { navController.navigate("settings") },
                                onOpenHistory = { navigateToTab(BottomNavTab.HISTORY.route) },
                                onOpenSubscription = { navController.navigate("subscription") },
                                onOpenRedeemCode = { navController.navigate("redeem") },
                                onGoogleSignInSuccess = vm::onGoogleSignInSuccess,
                                onGoogleSignOutComplete = vm::onGoogleSignOutComplete,
                                onSetNotifications = vm::setNotifications,
                                onInfoMessage = vm::showBanner
                            )
                        }

                        composable("subscription") {
                            SubscriptionScreen(
                                uiState = uiState,
                                strings = strings,
                                onBack = { navController.popBackStack() },
                                onSelectPlan = vm::selectPlan,
                                onOpenRedeemCode = { navController.navigate("redeem") },
                                onConfirmPlan = {
                                    if (uiState.selectedPlanType == SubscriptionPlanType.FREE_TRIAL) {
                                        vm.activateFreeTrial()
                                    } else {
                                        vm.showBanner("Configure Google Play Billing & FastAPI verification to process paid plans.")
                                    }
                                }
                            )
                        }

                        composable("redeem") {
                            RedeemCodeScreen(
                                uiState = uiState,
                                redeemState = redeemState,
                                strings = strings,
                                isGoogleSignedIn = authUser != null,
                                sharedCredentialManager = credentialManager,
                                onBack = { navController.popBackStack() },
                                onRedeem = vm::redeemPromoCode,
                                onClearFeedback = vm::clearRedeemFeedback,
                                onGoogleSignInSuccess = vm::onGoogleSignInSuccess,
                                onInfoMessage = vm::showBanner
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                uiState = uiState,
                                strings = strings,
                                onBack = { navController.popBackStack() },
                                onSelectLanguage = vm::setLanguage,
                                onSetDarkMode = vm::setDarkMode,
                                onSetAutoConnect = vm::setAutoConnect,
                                onSetNotifications = vm::setNotifications,
                                onSetStartOnBoot = vm::setStartOnBoot,
                                onSetUniversalRouting = vm::setUniversalRouting,
                                onSetAutoLaunchGame = vm::setAutoLaunchGame,
                                onSetGameFocusDnd = vm::setGameFocusDnd,
                                onInfoMessage = vm::showBanner
                            )
                        }
                    }
                }
                val promptGame = gameToInstallPrompt
                if (promptGame != null) {
                    val dialogColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { gameToInstallPrompt = null },
                        containerColor = dialogColors.card,
                        titleContentColor = dialogColors.textPrimary,
                        textContentColor = dialogColors.textSecondary,
                        title = {
                            androidx.compose.material3.Text(
                                text = strings.gameNotInstalledTitle,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                        },
                        text = {
                            androidx.compose.material3.Text(
                                text = strings.gameNotInstalledMsg(promptGame.title)
                            )
                        },
                        confirmButton = {
                            androidx.compose.material3.Button(
                                onClick = {
                                    openPlayStoreForGame(context, promptGame.packageName)
                                    gameToInstallPrompt = null
                                },
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = com.example.fixlag.ui.theme.NeonCyan,
                                    contentColor = com.example.fixlag.ui.theme.ObsidianBg
                                ),
                                modifier = Modifier.testTag("install_game_dialog_confirm")
                            ) {
                                androidx.compose.material3.Text(
                                    text = strings.installGameBtn,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                )
                            }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(
                                onClick = { gameToInstallPrompt = null }
                            ) {
                                androidx.compose.material3.Text(
                                    text = strings.cancelBtn,
                                    color = dialogColors.textSecondary
                                )
                            }
                        }
                    )
                }
            }
            }
        }
    }
}

private fun openPlayStoreForGame(context: android.content.Context, packageName: String) {
    val marketIntent = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.net.Uri.parse("market://details?id=$packageName")
    ).apply {
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching { context.startActivity(marketIntent) }.isSuccess
    if (!opened) {
        val webIntent = android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        ).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(webIntent) }
    }
}
