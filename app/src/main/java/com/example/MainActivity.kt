package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.firebase.AuthManager.authStateFlow
import com.example.data.firebase.MonetizationRepository
import com.example.data.firebase.VideoRepository
import com.example.ui.navigation.AdminRoute
import com.example.ui.navigation.AnalyticsRoute
import com.example.ui.navigation.CreatorDetailRoute
import com.example.ui.navigation.FeedRoute
import com.example.ui.navigation.MonetizationRoute
import com.example.ui.navigation.NotificationsRoute
import com.example.ui.navigation.PoliciesRoute
import com.example.ui.navigation.ProfileRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.TrendingRoute
import com.example.ui.navigation.UploadRoute
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.MonetizationHubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PoliciesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.TrendingScreen
import com.example.ui.screens.UploadScreen
import com.example.ui.theme.IndiaShortVideoTheme
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SaffronFlame
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MonetizationViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            IndiaShortVideoTheme {
                AppRoot()
            }
        }
    }
}

private data class TopLevelNavItem(
    val label: String,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun AppRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedMainShell(user = user)
        }
    }
}

@Composable
private fun AuthenticatedMainShell(user: FirebaseUser) {
    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = VideoRepository(db),
                    currentUserId = user.uid,
                    firebaseUser = user
                )
            }
        }
    )

    val monetizationViewModel: MonetizationViewModel = viewModel(
        key = "monetization_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MonetizationViewModel(
                    repository = MonetizationRepository(db),
                    currentUserId = user.uid,
                    firebaseUser = user
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val monetizationConfig by monetizationViewModel.configState.collectAsStateWithLifecycle()

    LaunchedEffect(isAdmin) {
        monetizationViewModel.setAdminStatus(isAdmin)
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(monetizationViewModel) {
        monetizationViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navItems = remember {
        listOf(
            TopLevelNavItem("Feed", FeedRoute, Icons.Filled.Home, Icons.Outlined.Home, "nav_feed"),
            TopLevelNavItem("Trending", TrendingRoute, Icons.Filled.Whatshot, Icons.Outlined.Whatshot, "nav_trending"),
            TopLevelNavItem("Create", UploadRoute, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_upload"),
            TopLevelNavItem("Analytics", AnalyticsRoute, Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_analytics"),
            TopLevelNavItem("Profile", ProfileRoute, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
        )
    }

    val showPrimaryNav = remember(currentDestination) {
        currentDestination?.let { dest ->
            dest.hasRoute<FeedRoute>() ||
                dest.hasRoute<TrendingRoute>() ||
                dest.hasRoute<UploadRoute>() ||
                dest.hasRoute<AnalyticsRoute>() ||
                dest.hasRoute<ProfileRoute>()
        } ?: true
    }

    fun navigateToTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun playVideoInFeed(videoId: String) {
        viewModel.setFocusedVideo(videoId)
        navigateToTopLevel(FeedRoute)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showPrimaryNav && !useNavRail) {
                    NavigationBar(containerColor = MidnightSurface) {
                        navItems.forEach { item ->
                            val selected = when (item.route) {
                                is FeedRoute -> currentDestination?.hasRoute<FeedRoute>() == true
                                is TrendingRoute -> currentDestination?.hasRoute<TrendingRoute>() == true
                                is UploadRoute -> currentDestination?.hasRoute<UploadRoute>() == true
                                is AnalyticsRoute -> currentDestination?.hasRoute<AnalyticsRoute>() == true
                                is ProfileRoute -> currentDestination?.hasRoute<ProfileRoute>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SaffronFlame,
                                    selectedTextColor = SaffronFlame,
                                    indicatorColor = SaffronFlame.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (showPrimaryNav && !useNavRail) innerPadding.calculateBottomPadding() else 0.dp)
            ) {
                if (showPrimaryNav && useNavRail) {
                    NavigationRail(containerColor = MidnightSurface) {
                        navItems.forEach { item ->
                            val selected = when (item.route) {
                                is FeedRoute -> currentDestination?.hasRoute<FeedRoute>() == true
                                is TrendingRoute -> currentDestination?.hasRoute<TrendingRoute>() == true
                                is UploadRoute -> currentDestination?.hasRoute<UploadRoute>() == true
                                is AnalyticsRoute -> currentDestination?.hasRoute<AnalyticsRoute>() == true
                                is ProfileRoute -> currentDestination?.hasRoute<ProfileRoute>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SaffronFlame,
                                    selectedTextColor = SaffronFlame,
                                    indicatorColor = SaffronFlame.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = FeedRoute,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<FeedRoute> {
                        FeedScreen(
                            viewModel = viewModel,
                            onOpenSearch = { navController.navigate(SearchRoute) },
                            onOpenNotifications = { navController.navigate(NotificationsRoute) },
                            onOpenUpload = { navigateToTopLevel(UploadRoute) },
                            onOpenCreator = { creatorId ->
                                navController.navigate(CreatorDetailRoute(creatorId))
                            }
                        )
                    }
                    composable<TrendingRoute> {
                        TrendingScreen(
                            viewModel = viewModel,
                            monetizationViewModel = monetizationViewModel,
                            onOpenSearch = { navController.navigate(SearchRoute) },
                            onPlayVideoInFeed = ::playVideoInFeed,
                            onOpenCreator = { creatorId ->
                                navController.navigate(CreatorDetailRoute(creatorId))
                            }
                        )
                    }
                    composable<UploadRoute> {
                        UploadScreen(
                            viewModel = viewModel,
                            onPublished = { videoId -> playVideoInFeed(videoId) }
                        )
                    }
                    composable<AnalyticsRoute> {
                        AnalyticsScreen(
                            viewModel = viewModel,
                            monetizationViewModel = monetizationViewModel,
                            onPlayVideoInFeed = ::playVideoInFeed
                        )
                    }
                    composable<ProfileRoute> {
                        ProfileScreen(
                            viewModel = viewModel,
                            targetCreatorId = null,
                            onBack = null,
                            onOpenNotifications = { navController.navigate(NotificationsRoute) },
                            onOpenAdminPanel = { navController.navigate(AdminRoute) },
                            onOpenMonetization = { navController.navigate(MonetizationRoute) },
                            onOpenPolicies = { navController.navigate(PoliciesRoute) },
                            onPlayVideoInFeed = ::playVideoInFeed
                        )
                    }
                    composable<CreatorDetailRoute> { entry ->
                        val route = entry.toRoute<CreatorDetailRoute>()
                        ProfileScreen(
                            viewModel = viewModel,
                            targetCreatorId = route.creatorId,
                            onBack = { navController.popBackStack() },
                            onOpenNotifications = { navController.navigate(NotificationsRoute) },
                            onOpenAdminPanel = { navController.navigate(AdminRoute) },
                            onOpenMonetization = { navController.navigate(MonetizationRoute) },
                            onOpenPolicies = { navController.navigate(PoliciesRoute) },
                            onPlayVideoInFeed = ::playVideoInFeed
                        )
                    }
                    composable<SearchRoute> {
                        SearchScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onPlayVideoInFeed = ::playVideoInFeed,
                            onOpenCreator = { creatorId ->
                                navController.navigate(CreatorDetailRoute(creatorId))
                            }
                        )
                    }
                    composable<NotificationsRoute> {
                        NotificationsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenVideo = ::playVideoInFeed,
                            onOpenCreator = { creatorId ->
                                navController.navigate(CreatorDetailRoute(creatorId))
                            }
                        )
                    }
                    composable<AdminRoute> {
                        AdminPanelScreen(
                            viewModel = viewModel,
                            monetizationViewModel = monetizationViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<MonetizationRoute> {
                        MonetizationHubScreen(
                            mainViewModel = viewModel,
                            monetizationViewModel = monetizationViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenPolicies = { navController.navigate(PoliciesRoute) },
                            onOpenAdminPanel = { navController.navigate(AdminRoute) }
                        )
                    }
                    composable<PoliciesRoute> {
                        PoliciesScreen(
                            config = monetizationConfig,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
