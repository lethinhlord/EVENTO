package com.eventconcierge.app

import android.Manifest
import android.widget.Toast
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.EventStatus
import com.eventconcierge.app.ui.AppViewModel
import com.eventconcierge.app.ui.components.PrimaryButton
import com.eventconcierge.app.ui.screens.BudgetManagementScreen
import com.eventconcierge.app.ui.screens.CreateOrEditEventScreen
import com.eventconcierge.app.ui.screens.EventDetailScreen
import com.eventconcierge.app.ui.screens.EventListScreen
import com.eventconcierge.app.ui.screens.EventMessageManagementScreen
import com.eventconcierge.app.ui.screens.EventOverviewScreen
import com.eventconcierge.app.ui.screens.FeedbackResultsScreen
import com.eventconcierge.app.ui.screens.ForgotPasswordScreen
import com.eventconcierge.app.ui.screens.GuestManagementScreen
import com.eventconcierge.app.ui.screens.HomeScreen
import com.eventconcierge.app.ui.screens.InvitePreviewScreen
import com.eventconcierge.app.ui.screens.LoginScreen
import com.eventconcierge.app.ui.screens.MessageHubScreen
import com.eventconcierge.app.ui.screens.MessagePreviewScreen
import com.eventconcierge.app.ui.screens.NotificationCenterScreen
import com.eventconcierge.app.ui.screens.ProfileSettingsScreen
import com.eventconcierge.app.ui.screens.RegisterScreen
import com.eventconcierge.app.ui.screens.SettingsScreen
import com.eventconcierge.app.ui.screens.SplashScreen
import com.eventconcierge.app.ui.screens.TaskManagementScreen
import com.eventconcierge.app.ui.screens.VendorDetailScreen
import com.eventconcierge.app.ui.screens.VendorListScreen
import com.eventconcierge.app.ui.screens.VenuePickerScreen
import com.eventconcierge.app.ui.localization.AppLocaleContext
import com.eventconcierge.app.ui.localization.CurrencyUnit
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.WarmSurface
import com.eventconcierge.app.util.copyAssetToUri
import com.eventconcierge.app.util.parseEventWorkbook
import com.eventconcierge.app.util.readWorkbookSheetsFromUri
import com.eventconcierge.app.util.workbookTemplateMimeType

sealed class AppRoute(val route: String) {
    data object Splash : AppRoute("splash")
    data object Login : AppRoute("login")
    data object Register : AppRoute("register")
    data object ForgotPassword : AppRoute("forgot_password")
    data object Home : AppRoute("home")
    data object Events : AppRoute("events")
    data object EventsAction : AppRoute("events_action/{action}") {
        fun create(action: String) = "events_action/$action"
    }
    data object Vendors : AppRoute("vendors")
    data object Messages : AppRoute("messages")
    data object Notifications : AppRoute("notifications")
    data object Profile : AppRoute("profile")
    data object Settings : AppRoute("settings")
    data object CreateEvent : AppRoute("create_event") {
        fun create() = route
    }
    data object EditEvent : AppRoute("edit_event/{eventId}?returnTo={returnTo}") {
        fun create(eventId: String, returnTo: String? = null): String =
            if (returnTo.isNullOrBlank()) "edit_event/$eventId"
            else "edit_event/$eventId?returnTo=$returnTo"
    }
    data object EventDetail : AppRoute("event_detail/{eventId}") {
        fun create(eventId: String) = "event_detail/$eventId"
    }
    data object EventOverview : AppRoute("event_overview/{eventId}") {
        fun create(eventId: String) = "event_overview/$eventId"
    }
    data object Guests : AppRoute("guests/{eventId}") {
        fun create(eventId: String) = "guests/$eventId"
    }
    data object Invite : AppRoute("invite/{eventId}") {
        fun create(eventId: String) = "invite/$eventId"
    }
    data object VenuePicker : AppRoute("venue_picker/{eventId}") {
        fun create(eventId: String) = "venue_picker/$eventId"
    }
    data object Budget : AppRoute("budget/{eventId}") {
        fun create(eventId: String) = "budget/$eventId"
    }
    data object Schedule : AppRoute("schedule/{eventId}") {
        fun create(eventId: String) = "schedule/$eventId"
    }
    data object Feedback : AppRoute("feedback/{eventId}") {
        fun create(eventId: String) = "feedback/$eventId"
    }
    data object VendorDetail : AppRoute("vendor_detail/{vendorId}") {
        fun create(vendorId: String) = "vendor_detail/$vendorId"
    }
    data object EventMessageDetail : AppRoute("event_message_detail/{eventId}") {
        fun create(eventId: String) = "event_message_detail/$eventId"
    }
    data object MessagePreview : AppRoute("message_preview/{eventId}/{channel}") {
        fun create(eventId: String, channel: String) = "message_preview/$eventId/$channel"
    }
}

private data class BottomDestination(val route: String, val label: String, val icon: ImageVector)

@Composable
fun EventConciergeApp(viewModel: AppViewModel = viewModel()) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val language by viewModel.language.collectAsState()
    val currencyUnit by viewModel.currencyUnit.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val authRoutes = setOf(
        AppRoute.Splash.route,
        AppRoute.Login.route,
        AppRoute.Register.route,
        AppRoute.ForgotPassword.route,
    )
    var requestedNotificationPermission by remember { mutableStateOf(false) }
    val notificationsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        requestedNotificationPermission = true
    }

    LaunchedEffect(isLoggedIn) {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        if (isLoggedIn && needsPermission && !requestedNotificationPermission) {
            notificationsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    CompositionLocalProvider(LocalAppLocale provides AppLocaleContext(language, currencyUnit)) {
        Scaffold(
            containerColor = WarmSurface,
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (isLoggedIn && currentRoute !in authRoutes) {
                    BottomNavigationBar(navController = navController, currentRoute = currentRoute.orEmpty())
                }
            },
        ) { innerPadding ->
            AppNavHost(
                navController = navController,
                innerPadding = innerPadding,
                viewModel = viewModel,
                isLoggedIn = isLoggedIn,
            )
        }
    }
}

private fun Event?.isLocked(): Boolean =
    this?.status == EventStatus.Completed || this?.status == EventStatus.Cancelled

@Composable
private fun LockedEventScreen(
    event: Event,
    onBack: () -> Unit,
    onOpenOverview: () -> Unit,
) {
    val ui = LocalAppLocale.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSurface)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = event.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.Black,
        )
        Text(
            text = ui.t(
                "This event is completed. Planning details are now read-only.",
                "Sự kiện này đã hoàn tất. Mọi thông tin lập kế hoạch hiện chỉ còn ở chế độ xem."
            ),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
            color = Color.Black,
        )
        PrimaryButton(
            text = ui.t("Open event overview", "Mở tổng quan sự kiện"),
            onClick = onOpenOverview,
            modifier = Modifier.fillMaxWidth(),
        )
        Surface(
            modifier = Modifier
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(20.dp)),
            color = Color.White,
            onClick = onBack,
        ) {
            Text(
                text = ui.t("Go back", "Quay lại"),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                fontWeight = FontWeight.Bold,
                color = Color.Black,
            )
        }
    }
}

@Composable
private fun BottomNavigationBar(navController: NavHostController, currentRoute: String) {
    val ui = LocalAppLocale.current
    val items = listOf(
        BottomDestination(AppRoute.Home.route, ui.t("Home", "Trang chủ"), Icons.Rounded.Home),
        BottomDestination(AppRoute.Events.route, ui.t("Manage", "Quản lý"), Icons.Rounded.CalendarToday),
        BottomDestination(AppRoute.Messages.route, ui.t("Messages", "Tin nhắn"), Icons.Rounded.Sms),
        BottomDestination(AppRoute.Profile.route, ui.t("Profile", "Hồ sơ"), Icons.Rounded.Person),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.clip(RoundedCornerShape(34.dp)),
            color = Color.White.copy(alpha = 0.97f),
            shadowElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items.forEach { item ->
                    val selected = when (item.route) {
                        AppRoute.Home.route -> currentRoute == AppRoute.Home.route
                        AppRoute.Events.route -> currentRoute == AppRoute.Events.route ||
                            currentRoute.startsWith("events_action") ||
                            currentRoute.startsWith("event_detail") ||
                            currentRoute.startsWith("guests") ||
                            currentRoute.startsWith("budget") ||
                            currentRoute.startsWith("schedule") ||
                            currentRoute.startsWith("event_overview") ||
                            currentRoute.startsWith("invite")
                        AppRoute.Messages.route -> currentRoute == AppRoute.Messages.route ||
                            currentRoute.startsWith("event_message_detail") ||
                            currentRoute.startsWith("message_preview")
                        AppRoute.Profile.route -> currentRoute == AppRoute.Profile.route ||
                            currentRoute == AppRoute.Settings.route
                        else -> currentRoute == item.route
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(28.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        },
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF7C6370),
                                modifier = Modifier.size(if (selected) 21.dp else 18.dp),
                            )
                            Text(
                                text = item.label,
                                style = if (selected) {
                                    MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                } else {
                                    MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                },
                                color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF7C6370),
                            )
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun AppNavHost(
    navController: NavHostController,
    innerPadding: PaddingValues,
    viewModel: AppViewModel,
    isLoggedIn: Boolean,
) {
    val uiState by viewModel.uiState.collectAsState()
    val language by viewModel.language.collectAsState()
    val currencyUnit by viewModel.currencyUnit.collectAsState()

    NavHost(
        navController = navController,
        startDestination = AppRoute.Splash.route,
        modifier = Modifier
            .padding(innerPadding)
            .background(MaterialTheme.colorScheme.background),
    ) {
        composable(AppRoute.Splash.route) {
            SplashScreen(
                onGetStarted = {
                    if (isLoggedIn) {
                        navController.navigate(AppRoute.Home.route) {
                            popUpTo(AppRoute.Splash.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(AppRoute.Register.route)
                    }
                },
                onLogin = {
                    if (isLoggedIn) {
                        navController.navigate(AppRoute.Home.route) {
                            popUpTo(AppRoute.Splash.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(AppRoute.Login.route)
                    }
                },
            )
        }
        composable(AppRoute.Login.route) {
            val authError by viewModel.authError.collectAsState()
            
            LaunchedEffect(isLoggedIn) {
                if (isLoggedIn) {
                    navController.navigate(AppRoute.Home.route) {
                        popUpTo(AppRoute.Splash.route) { inclusive = true }
                    }
                }
            }

            LoginScreen(
                onLogin = viewModel::login,
                onGoogleLogin = viewModel::loginWithGoogle,
                onFacebookLogin = viewModel::loginWithFacebook,
                onAuthError = viewModel::setAuthError,
                onRegister = {
                    viewModel.clearAuthError()
                    navController.navigate(AppRoute.Register.route) 
                },
                onForgotPassword = { navController.navigate(AppRoute.ForgotPassword.route) },
                authError = authError,
                onClearError = viewModel::clearAuthError
            )
        }
        composable(AppRoute.Register.route) {
            val authError by viewModel.authError.collectAsState()

            LaunchedEffect(isLoggedIn) {
                if (isLoggedIn) {
                    navController.navigate(AppRoute.Home.route) {
                        popUpTo(AppRoute.Splash.route) { inclusive = true }
                    }
                }
            }

            RegisterScreen(
                onRegister = viewModel::register,
                onGoogleLogin = viewModel::loginWithGoogle,
                onFacebookLogin = viewModel::loginWithFacebook,
                onAuthError = viewModel::setAuthError,
                onBackToLogin = {
                    viewModel.clearAuthError()
                    navController.popBackStack() 
                },
                onSkip = {
                    viewModel.skipToGuestMode()
                    navController.navigate(AppRoute.Home.route) {
                        popUpTo(AppRoute.Splash.route) { inclusive = true }
                    }
                },
                authError = authError,
                onClearError = viewModel::clearAuthError
            )
        }
        composable(AppRoute.ForgotPassword.route) {
            ForgotPasswordScreen(onBack = { navController.popBackStack() })
        }
        composable(AppRoute.Home.route) {
            val context = LocalContext.current
            val importEventLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                readWorkbookSheetsFromUri(context, uri)
                    .mapCatching(::parseEventWorkbook)
                    .mapCatching { it.getOrThrow() }
                    .onSuccess { imported ->
                        val eventId = viewModel.importEventWorkbook(imported)
                        Toast.makeText(context, "Event imported successfully.", Toast.LENGTH_LONG).show()
                        navController.navigate(AppRoute.EventDetail.create(eventId))
                    }
                    .onFailure { error ->
                        Toast.makeText(
                            context,
                            error.localizedMessage ?: "Unable to import event template.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
            }
            val downloadTemplateLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(workbookTemplateMimeType())) { uri ->
                    if (uri == null) return@rememberLauncherForActivityResult
                    val saved = copyAssetToUri(context, "templates/event-import-template.xlsx", uri)
                    Toast.makeText(
                        context,
                        if (saved) "Template downloaded." else "Unable to save template.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            HomeScreen(
                state = uiState,
                onOpenEvents = { navController.navigate(AppRoute.Events.route) },
                onOpenEvent = { navController.navigate(AppRoute.EventDetail.create(it)) },
                onCreateEvent = { navController.navigate(AppRoute.CreateEvent.create()) },
                onImportEvent = { importEventLauncher.launch(arrayOf(workbookTemplateMimeType(), "application/octet-stream")) },
                onDownloadTemplate = { downloadTemplateLauncher.launch("event-import-template.xlsx") },
                onOpenNotifications = { navController.navigate(AppRoute.Notifications.route) },
                onOpenManageAction = { action ->
                    navController.navigate(AppRoute.EventsAction.create(action))
                },
            )
        }
        composable(AppRoute.Events.route) {
            EventListScreen(
                state = uiState,
                onOpenEvent = { navController.navigate(AppRoute.EventDetail.create(it)) },
                onOpenGuests = { navController.navigate(AppRoute.Guests.create(it)) },
                onOpenVendors = { navController.navigate(AppRoute.Vendors.route) },
                onOpenBudget = { navController.navigate(AppRoute.Budget.create(it)) },
                onOpenInvitation = { navController.navigate(AppRoute.Invite.create(it)) },
                onOpenSchedule = { navController.navigate(AppRoute.Schedule.create(it)) },
                onCreateEvent = { navController.navigate(AppRoute.CreateEvent.create()) },
            )
        }
        composable(
            route = AppRoute.EventsAction.route,
            arguments = listOf(navArgument("action") { type = NavType.StringType }),
        ) { backStackEntry ->
            EventListScreen(
                state = uiState,
                onOpenEvent = { navController.navigate(AppRoute.EventDetail.create(it)) },
                onOpenGuests = { navController.navigate(AppRoute.Guests.create(it)) },
                onOpenVendors = { navController.navigate(AppRoute.Vendors.route) },
                onOpenBudget = { navController.navigate(AppRoute.Budget.create(it)) },
                onOpenInvitation = { navController.navigate(AppRoute.Invite.create(it)) },
                onOpenSchedule = { navController.navigate(AppRoute.Schedule.create(it)) },
                onCreateEvent = { navController.navigate(AppRoute.CreateEvent.create()) },
                pendingAction = backStackEntry.arguments?.getString("action"),
            )
        }
        composable(AppRoute.Vendors.route) {
            VendorListScreen(
                state = uiState,
                onBack = { navController.popBackStack() },
                onOpenVendor = { navController.navigate(AppRoute.VendorDetail.create(it)) },
                onCreateVendor = { viewModel.createVendor(it) },
            )
        }
        composable(AppRoute.Notifications.route) {
            NotificationCenterScreen(
                state = uiState,
                onBack = null,
                onMarkRead = viewModel::markNotificationRead,
            )
        }
        composable(AppRoute.Profile.route) {
            ProfileSettingsScreen(
                state = uiState,
                language = language,
                currencyUnit = currencyUnit,
                onBack = { navController.popBackStack() },
                onRunSync = viewModel::runSync,
                onOpenSettings = { navController.navigate(AppRoute.Settings.route) },
                onOpenVendors = { navController.navigate(AppRoute.Vendors.route) },
                onLogout = {
                    viewModel.logout()
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(AppRoute.Splash.route) { inclusive = true }
                    }
                },
                onChangeLanguage = viewModel::updateLanguage,
                onChangeCurrency = viewModel::updateCurrency,
                onUpdateProfile = viewModel::updateProfile,
                onChangePassword = viewModel::changePassword,
            )
        }
        composable(AppRoute.Settings.route) {
            SettingsScreen(
                state = uiState,
                language = language,
                currencyUnit = currencyUnit,
                onBack = { navController.popBackStack() },
                onRunSync = viewModel::runSync,
                onChangeLanguage = viewModel::updateLanguage,
                onChangeCurrency = viewModel::updateCurrency,
            )
        }
        composable(AppRoute.Messages.route) {
            MessageHubScreen(
                state = uiState,
                onOpenEventMessages = { navController.navigate(AppRoute.EventMessageDetail.create(it)) },
            )
        }
        composable(route = AppRoute.CreateEvent.route) {
            CreateOrEditEventScreen(
                state = uiState,
                existingEvent = null,
                onBack = { navController.popBackStack() },
                onSearchVenue = viewModel::searchVenues,
                onRefreshDeviceLocation = viewModel::refreshDeviceLocation,
                onSave = { draft ->
                    val newId = viewModel.createEvent(draft)
                    navController.navigate(AppRoute.Guests.create(newId))
                },
            )
        }
        composable(
            route = AppRoute.EditEvent.route,
            arguments = listOf(
                navArgument("eventId") { type = NavType.StringType },
                navArgument("returnTo") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            val returnTo = backStackEntry.arguments?.getString("returnTo")
            val event = viewModel.eventById(eventId)
            CreateOrEditEventScreen(
                state = uiState,
                existingEvent = event,
                onBack = { navController.popBackStack() },
                onSearchVenue = viewModel::searchVenues,
                onRefreshDeviceLocation = viewModel::refreshDeviceLocation,
                onSave = { draft ->
                    if (eventId != null) viewModel.updateEvent(eventId, draft)
                    if (eventId != null && returnTo == "guests") {
                        navController.navigate(AppRoute.Guests.create(eventId)) {
                            popUpTo(AppRoute.EditEvent.create(eventId, returnTo)) { inclusive = true }
                            launchSingleTop = true
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
            )
        }
        composable(
            route = AppRoute.EventDetail.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            EventDetailScreen(
                state = uiState,
                event = viewModel.eventById(eventId),
                onBack = { navController.popBackStack() },
                onEdit = { if (eventId != null) navController.navigate(AppRoute.EditEvent.create(eventId)) },
                onGuests = { if (eventId != null) navController.navigate(AppRoute.Guests.create(eventId)) },
                onInvite = { if (eventId != null) navController.navigate(AppRoute.Invite.create(eventId)) },
                onVenue = { if (eventId != null) navController.navigate(AppRoute.VenuePicker.create(eventId)) },
                onBudget = { if (eventId != null) navController.navigate(AppRoute.Budget.create(eventId)) },
                onSchedule = { if (eventId != null) navController.navigate(AppRoute.Schedule.create(eventId)) },
                onFeedback = { if (eventId != null) navController.navigate(AppRoute.Feedback.create(eventId)) },
                onCompleteEvent = { if (eventId != null) viewModel.completeEvent(eventId) },
                onDeleteEvent = {
                    if (eventId != null) {
                        viewModel.deleteEvent(eventId)
                        navController.navigate(AppRoute.Events.route) {
                            popUpTo(AppRoute.Events.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                },
                onVendorClick = { navController.navigate(AppRoute.VendorDetail.create(it)) },
                onToggleVendor = { vendorId ->
                    if (eventId != null) viewModel.toggleVendor(eventId, vendorId)
                },
            )
        }
        composable(
            route = AppRoute.Guests.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            val event = viewModel.eventById(eventId)
            if (event != null && event.isLocked()) {
                LockedEventScreen(
                    event = event,
                    onBack = { navController.popBackStack() },
                    onOpenOverview = { navController.navigate(AppRoute.EventDetail.create(event.id)) },
                )
            } else if (event != null) {
                GuestManagementScreen(
                    state = uiState,
                    event = event,
                    onBack = { navController.popBackStack() },
                    onEditEvent = {
                        navController.navigate(AppRoute.EditEvent.create(event.id, "guests"))
                    },
                    onAddGuest = { guest ->
                        viewModel.createGuest(event.id, guest)
                    },
                    onEditGuest = { guest ->
                        viewModel.updateGuest(event.id, guest)
                    },
                    onDeleteGuest = { guestId ->
                        viewModel.deleteGuest(event.id, guestId)
                    },
                    onSendReminder = { guest ->
                        viewModel.sendInvites(event.id, setOf(guest.id), listOf("Gmail", "Reminder"))
                    },
                    onContinueToInvitations = {
                        navController.navigate(AppRoute.Invite.create(event.id))
                    },
                )
            }
        }
        composable(
            route = AppRoute.EventOverview.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            val event = viewModel.eventById(eventId)
            EventOverviewScreen(
                event = event,
                onBack = { navController.popBackStack() },
                onEditEvent = { 
                    if (eventId != null && !event.isLocked()) navController.navigate(AppRoute.EditEvent.create(eventId)) 
                },
                onEditGuests = { 
                    if (eventId != null && !event.isLocked()) navController.navigate(AppRoute.Guests.create(eventId)) 
                },
                onEditInvitations = { 
                    if (eventId != null && !event.isLocked()) navController.navigate(AppRoute.Invite.create(eventId)) 
                },
                onSendZalo = {
                    if (eventId != null && !event.isLocked()) {
                        val guests = viewModel.eventById(eventId)?.guests ?: emptyList()
                        viewModel.sendInvites(eventId, guests.map { it.id }.toSet(), listOf("Zalo"))
                    }
                },
                onSendEmail = {
                    if (eventId != null && !event.isLocked()) {
                        val guests = viewModel.eventById(eventId)?.guests ?: emptyList()
                        viewModel.sendInvites(eventId, guests.map { it.id }.toSet(), listOf("Gmail"))
                    }
                }
            )
        }
        composable(
            route = AppRoute.Invite.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            val event = viewModel.eventById(eventId)
            if (event != null && event.isLocked()) {
                LockedEventScreen(
                    event = event,
                    onBack = { navController.popBackStack() },
                    onOpenOverview = { navController.navigate(AppRoute.EventDetail.create(event.id)) },
                )
            } else {
                InvitePreviewScreen(
                    event = event,
                    onBack = { navController.popBackStack() },
                    onUpdateMessage = { message ->
                        if (eventId != null) {
                            viewModel.updateInvitationMessage(eventId, message)
                        }
                    },
                    onSend = { guestIds, channels ->
                        if (eventId != null) {
                            viewModel.sendInvites(eventId, guestIds, channels)
                        }
                    },
                )
            }
        }
        composable(
            route = AppRoute.VenuePicker.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            val event = viewModel.eventById(eventId)
            if (event != null && event.isLocked()) {
                LockedEventScreen(
                    event = event,
                    onBack = { navController.popBackStack() },
                    onOpenOverview = { navController.navigate(AppRoute.EventDetail.create(event.id)) },
                )
            } else {
                VenuePickerScreen(
                    suggestions = uiState.venueSuggestions,
                    event = event,
                    onBack = { navController.popBackStack() },
                    onSearchVenue = viewModel::searchVenues,
                    onRefreshDeviceLocation = viewModel::refreshDeviceLocation,
                    onSelectVenue = { venue ->
                        if (eventId != null) viewModel.attachVenue(eventId, venue)
                        navController.popBackStack()
                    },
                )
            }
        }
        composable(
            route = AppRoute.Budget.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            val event = viewModel.eventById(eventId)
            if (event != null && event.isLocked()) {
                LockedEventScreen(
                    event = event,
                    onBack = { navController.popBackStack() },
                    onOpenOverview = { navController.navigate(AppRoute.EventDetail.create(event.id)) },
                )
            } else if (event != null) {
                BudgetManagementScreen(
                    state = uiState,
                    event = event,
                    onBack = { navController.popBackStack() },
                    onAddExpense = { item ->
                        viewModel.addBudgetItem(event.id, item)
                    },
                    onDeleteExpense = { itemId ->
                        viewModel.deleteBudgetItem(event.id, itemId)
                    }
                )
            }
        }
        composable(
            route = AppRoute.EventMessageDetail.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            EventMessageManagementScreen(
                event = viewModel.eventById(eventId),
                onBack = { navController.popBackStack() },
                onPreviewContent = { channel ->
                    if (eventId != null) navController.navigate(AppRoute.MessagePreview.create(eventId, channel))
                }
            )
        }
        composable(
            route = AppRoute.MessagePreview.route,
            arguments = listOf(
                navArgument("eventId") { type = NavType.StringType },
                navArgument("channel") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            MessagePreviewScreen(
                event = viewModel.eventById(backStackEntry.arguments?.getString("eventId")),
                channel = backStackEntry.arguments?.getString("channel") ?: "Email",
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = AppRoute.Schedule.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            val event = viewModel.eventById(eventId)
            if (event != null && event.isLocked()) {
                LockedEventScreen(
                    event = event,
                    onBack = { navController.popBackStack() },
                    onOpenOverview = { navController.navigate(AppRoute.EventDetail.create(event.id)) },
                )
            } else if (event != null) {
                TaskManagementScreen(
                    state = uiState,
                    event = event,
                    onBack = { navController.popBackStack() },
                    onAddTask = { item -> viewModel.addScheduleItem(event.id, item) },
                    onUpdateTask = { item -> viewModel.updateScheduleItem(event.id, item) },
                    onDeleteTask = { itemId -> viewModel.deleteScheduleItem(event.id, itemId) }
                )
            }
        }
        composable(
            route = AppRoute.Feedback.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) { backStackEntry ->
            FeedbackResultsScreen(
                event = viewModel.eventById(backStackEntry.arguments?.getString("eventId")),
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = AppRoute.VendorDetail.route,
            arguments = listOf(navArgument("vendorId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val vendorId = backStackEntry.arguments?.getString("vendorId")
            val vendor = viewModel.vendorById(vendorId)
            
            VendorDetailScreen(
                vendor = vendor,
                existingVendors = uiState.vendors,
                onBack = { navController.popBackStack() },
                onUpdateVendor = { updated ->
                    viewModel.commitVendorChanges(updated)
                    navController.popBackStack()
                },
                onSaveDraft = { draft ->
                    viewModel.saveVendorDraft(draft)
                },
                onDiscardDraft = { id ->
                    viewModel.discardVendorDraft(id)
                }
            )
        }
    }
}
