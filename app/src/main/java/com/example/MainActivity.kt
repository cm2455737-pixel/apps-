package com.example

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.data.BarbershopCatalog
import com.example.data.BookingRepository
import com.example.data.BookingStatus
import com.example.data.ClientProfileStore
import com.example.data.local.CatrinLocalDatabase
import com.example.data.local.CatrinLocalRepository
import com.example.data.local.ReferralRepository
import com.example.data.signOutUser
import com.example.ui.AppLanguage
import com.example.ui.AppStrings.t
import com.example.ui.BarbershopViewModel
import com.example.ui.UiState
import com.example.ui.components.BookingConfirmationDialog
import com.example.ui.components.CatrinTopBar
import com.example.ui.components.DanielChatSheet
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookingScreen
import com.example.ui.screens.ContactScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.CatrinBarberTheme
import com.example.ui.theme.CatrinCharcoal
import com.example.ui.theme.CatrinCream
import com.example.ui.theme.CatrinGoldBright
import com.example.ui.theme.CatrinGoldLight
import com.example.ui.theme.CatrinInk
import com.example.ui.theme.CatrinMuted
import com.example.ui.theme.CatrinPanel
import com.example.ui.theme.CatrinPanelElevated
import com.example.widget.CatrinWidgetUpdater
import kotlinx.coroutines.launch

const val ROUTE_HOME = "route_home"
const val ROUTE_BOOKING = "route_booking"
const val ROUTE_APPOINTMENTS = "route_appointments"
const val ROUTE_STUDIO = "route_studio"
const val ROUTE_CONTACT = "route_contact"
const val ROUTE_TEAM = "route_team"
const val ROUTE_GALLERY = "route_gallery"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val initialRoute = extractRouteFromIntent(intent)
        setContent {
            CatrinBarberTheme {
                CatrinRootApp(initialRoute = initialRoute)
            }
        }
    }

    private fun extractRouteFromIntent(intent: Intent?): String {
        return when (val raw = intent?.getStringExtra("catrin_target_route")) {
            ROUTE_BOOKING, ROUTE_APPOINTMENTS, ROUTE_STUDIO, ROUTE_CONTACT -> raw
            ROUTE_TEAM, ROUTE_GALLERY -> ROUTE_STUDIO
            else -> ROUTE_HOME
        }
    }
}

private data class CatrinNavItem(
    val route: String,
    val labelEs: String,
    val labelEn: String,
    val icon: ImageVector,
    val testTag: String
)

private val catrinNavItems = listOf(
    CatrinNavItem(ROUTE_HOME, "Inicio", "Home", Icons.Default.Home, "nav_home"),
    CatrinNavItem(ROUTE_BOOKING, "Reservar", "Book", Icons.Default.CalendarMonth, "nav_booking"),
    CatrinNavItem(ROUTE_APPOINTMENTS, "Citas", "Citas", Icons.Default.EventNote, "nav_appointments"),
    CatrinNavItem(ROUTE_STUDIO, "Estudio", "Studio", Icons.Default.Groups, "nav_studio"),
    CatrinNavItem(ROUTE_CONTACT, "Contacto", "Contact", Icons.Default.LocationOn, "nav_contact")
)

@Composable
private fun CatrinRootApp(initialRoute: String) {
    val context = LocalContext.current
    var isPhoneLoggedIn by remember { mutableStateOf(ClientProfileStore.isPhoneSessionActive(context)) }
    var sessionVersion by remember { mutableStateOf(0) }

    if (!isPhoneLoggedIn) {
        AuthScreen(
            onAuthSuccess = {
                isPhoneLoggedIn = true
                sessionVersion++
            }
        )
    } else {
        val profile = remember(sessionVersion) { ClientProfileStore.load(context) }
        val phoneDigits = profile.phone.filter { it.isDigit() }
        val phoneUserId = "phone_${phoneDigits.ifBlank { "local" }}"
        val topBarLabel = profile.name.ifBlank {
            if (phoneDigits.length >= 4) "Tel · ${phoneDigits.takeLast(4)}" else profile.phone
        }

        key(phoneUserId, sessionVersion) {
            CatrinMainShell(
                userId = phoneUserId,
                clientLabel = topBarLabel,
                displayName = profile.name,
                initialRoute = initialRoute,
                onSignOutCompleted = {
                    isPhoneLoggedIn = false
                    sessionVersion++
                }
            )
        }
    }
}

@Composable
private fun CatrinMainShell(
    userId: String,
    clientLabel: String?,
    displayName: String,
    initialRoute: String,
    onSignOutCompleted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BarbershopViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                val savedProfile = ClientProfileStore.load(app)
                val phoneSuffix = savedProfile.phone.filter { it.isDigit() }.takeLast(4)
                val effectiveName = savedProfile.name.ifBlank {
                    displayName.ifBlank {
                        if (phoneSuffix.isNotEmpty()) "Cliente $phoneSuffix" else ""
                    }
                }
                val dao = CatrinLocalDatabase.getInstance(app).catrinDao()
                val localRepo = CatrinLocalRepository(dao)
                val referralRepo = ReferralRepository(dao)
                BarbershopViewModel(
                    repository = BookingRepository(app),
                    currentUserId = userId,
                    defaultDisplayName = effectiveName,
                    defaultPhone = savedProfile.phone,
                    localRepository = localRepo,
                    referralRepository = referralRepo
                )
            }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val bookedSlots by viewModel.bookedSlotsForDate.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val companionUrl by viewModel.companionUrl.collectAsStateWithLifecycle()
    val companionStatus by viewModel.companionStatus.collectAsStateWithLifecycle()
    val cachedBookingsCount by viewModel.cachedBookingsCount.collectAsStateWithLifecycle()
    val aiHistoryRecords by viewModel.aiHistoryRecords.collectAsStateWithLifecycle()
    val referralProfile by viewModel.referralProfile.collectAsStateWithLifecycle()
    val referralEvents by viewModel.referralEvents.collectAsStateWithLifecycle()
    val selectedShopLocation by viewModel.selectedShopLocation.collectAsStateWithLifecycle()
    val userCoordinates by viewModel.userCoordinates.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val selectedAiModel by viewModel.selectedAiModel.collectAsStateWithLifecycle()
    val mapsGroundingEnabled by viewModel.mapsGroundingEnabled.collectAsStateWithLifecycle()
    val aiChatUiState by viewModel.aiChatUiState.collectAsStateWithLifecycle()
    val isRecordingAudio by viewModel.isRecordingAudio.collectAsStateWithLifecycle()
    val recordingAmplitude by viewModel.recordingAmplitude.collectAsStateWithLifecycle()
    val transcriptionState by viewModel.transcriptionState.collectAsStateWithLifecycle()
    val liveVoiceState by viewModel.liveVoiceState.collectAsStateWithLifecycle()
    val selectedLiveVoice by viewModel.selectedLiveVoice.collectAsStateWithLifecycle()

    var showDanielSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: initialRoute

    LaunchedEffect(bookingsState, language) {
        val nextPending = (bookingsState as? UiState.Success)
            ?.data
            ?.firstOrNull { it.bookingStatus() == BookingStatus.PENDING }
        CatrinWidgetUpdater.syncWidgetState(context, nextPending, language)
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Catrin Barber", text))
        scope.launch {
            snackbarHostState.showSnackbar(
                t(language, "Copiado al portapapeles.", "Copied to clipboard.")
            )
        }
    }

    fun shareInviteCode(code: String) {
        val shareText = t(
            language,
            "¡Te regalo -$${BarbershopCatalog.REFERRAL_DISCOUNT_USD} en tu próxima cita en Catrin Men's Barbershop! Usa mi código $code al reservar en la app.",
            "Here's -$${BarbershopCatalog.REFERRAL_DISCOUNT_USD} off your visit at Catrin Men's Barbershop! Use my invite code $code when booking in the app."
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        val chooser = Intent.createChooser(
            sendIntent,
            t(language, "Compartir invitación Catrin", "Share Catrin Invite")
        )
        context.startActivity(chooser)
    }

    fun openInstagram() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BarbershopCatalog.INSTAGRAM_URL))
        context.startActivity(intent)
    }

    if (showDanielSheet) {
        DanielChatSheet(
            language = language,
            messages = chatMessages,
            selectedModel = selectedAiModel,
            mapsGroundingEnabled = mapsGroundingEnabled,
            chatUiState = aiChatUiState,
            isRecordingAudio = isRecordingAudio,
            recordingAmplitude = recordingAmplitude,
            transcriptionState = transcriptionState,
            liveVoiceState = liveVoiceState,
            selectedLiveVoice = selectedLiveVoice,
            onSelectModel = viewModel::selectAiModel,
            onToggleMapsGrounding = viewModel::setMapsGroundingEnabled,
            onResetThread = viewModel::resetDanielThread,
            onSendMessage = { prompt -> viewModel.sendDanielMessage(prompt) },
            onStartMicRecording = viewModel::startMicRecording,
            onStopMicAndTranscribe = viewModel::stopMicAndTranscribe,
            onTranscribeAudioFile = viewModel::transcribeAudioFile,
            onClearTranscription = viewModel::clearTranscription,
            onSelectLiveVoice = viewModel::selectLiveVoice,
            onStartLiveVoice = { viewModel.startLiveVoice(context) },
            onStopLiveVoice = viewModel::stopLiveVoice,
            onCopyText = ::copyToClipboard,
            onSelectServiceFromChat = { serviceName ->
                viewModel.selectService(serviceName)
                navigateTo(ROUTE_BOOKING)
            },
            onGoToBooking = { navigateTo(ROUTE_BOOKING) },
            onDismiss = { showDanielSheet = false }
        )
    }

    formState.confirmedBooking?.let { confirmed ->
        BookingConfirmationDialog(
            language = language,
            booking = confirmed,
            onCopyDetails = ::copyToClipboard,
            onOpenInstagram = ::openInstagram,
            onViewAppointments = {
                viewModel.dismissBookingConfirmation()
                navigateTo(ROUTE_APPOINTMENTS)
            },
            onDismiss = viewModel::dismissBookingConfirmation
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = CatrinPanel.copy(alpha = 0.96f),
                    contentColor = CatrinGoldLight,
                    modifier = Modifier.statusBarsPadding()
                ) {
                    catrinNavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(item.route) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = {
                                Text(
                                    text = if (language == AppLanguage.ES) item.labelEs else item.labelEn,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = CatrinInk,
                                selectedTextColor = CatrinGoldBright,
                                indicatorColor = CatrinGoldBright,
                                unselectedIconColor = CatrinMuted,
                                unselectedTextColor = CatrinMuted
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = CatrinInk,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    Box(modifier = Modifier.statusBarsPadding()) {
                        CatrinTopBar(
                            clientLabel = clientLabel,
                            language = language,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onSignOutClick = {
                                ClientProfileStore.setPhoneSessionActive(context, false)
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = {
                                        onSignOutCompleted()
                                    }
                                )
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = CatrinPanel.copy(alpha = 0.96f),
                            contentColor = CatrinGoldLight,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            catrinNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = { Icon(item.icon, contentDescription = null) },
                                    label = {
                                        Text(
                                            text = if (language == AppLanguage.ES) item.labelEs else item.labelEn,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CatrinInk,
                                        selectedTextColor = CatrinGoldBright,
                                        indicatorColor = CatrinGoldBright,
                                        unselectedIconColor = CatrinMuted,
                                        unselectedTextColor = CatrinMuted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { showDanielSheet = true },
                        containerColor = CatrinPanelElevated,
                        contentColor = CatrinInk,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .border(
                                1.2.dp,
                                CatrinGoldBright.copy(alpha = 0.72f),
                                RoundedCornerShape(18.dp)
                            )
                            .testTag("daniel_fab")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(CatrinGoldBright.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_catrin_clipper),
                                contentDescription = t(language, "Abrir asistente Daniel", "Open assistant Daniel"),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                },
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = CatrinPanelElevated,
                            contentColor = CatrinCream,
                            actionColor = CatrinGoldBright
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CatrinInk,
                                    CatrinCharcoal,
                                    CatrinInk
                                )
                            )
                        )
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = initialRoute,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                language = language,
                                selectedShop = selectedShopLocation,
                                userCoordinates = userCoordinates,
                                referralProfile = referralProfile,
                                onBookNowClick = { navigateTo(ROUTE_BOOKING) },
                                onSelectServiceToBook = { serviceName ->
                                    viewModel.selectService(serviceName)
                                    navigateTo(ROUTE_BOOKING)
                                },
                                onNavigateToStudio = { navigateTo(ROUTE_STUDIO) },
                                onNavigateToContact = { navigateTo(ROUTE_CONTACT) },
                                onOpenInstagram = ::openInstagram,
                                onCopyReferralCode = ::copyToClipboard,
                                onShareReferralCode = ::shareInviteCode
                            )
                        }
                        composable(ROUTE_BOOKING) {
                            BookingScreen(
                                language = language,
                                formState = formState,
                                bookedSlots = bookedSlots,
                                referralProfile = referralProfile,
                                onUpdateName = { name ->
                                    viewModel.updateClientName(name)
                                    ClientProfileStore.save(context, name, formState.clientPhone)
                                },
                                onUpdatePhone = { phone ->
                                    viewModel.updateClientPhone(phone)
                                    ClientProfileStore.save(context, formState.clientName, phone)
                                },
                                onSelectService = viewModel::selectService,
                                onSelectBarber = viewModel::selectBarber,
                                onSelectDate = viewModel::selectDate,
                                onSelectTime = viewModel::selectTime,
                                onUpdateNotes = viewModel::updateNotes,
                                onUpdateReferralCode = viewModel::updateReferralCodeInput,
                                onApplyReferralCode = viewModel::applyReferralCode,
                                onClearReferralDiscount = viewModel::clearReferralDiscount,
                                onTogglePointsRedemption = viewModel::togglePointsRedemption,
                                onSubmit = viewModel::submitBooking
                            )
                        }
                        composable(ROUTE_APPOINTMENTS) {
                            AppointmentsScreen(
                                language = language,
                                bookingsState = bookingsState,
                                companionUrl = companionUrl,
                                companionStatus = companionStatus,
                                cachedBookingsCount = cachedBookingsCount,
                                aiHistoryRecords = aiHistoryRecords,
                                onClearAiHistory = viewModel::clearLocalAiHistory,
                                onUpdateCompanionUrl = viewModel::updateCompanionUrl,
                                onTestCompanion = viewModel::testCompanionServer,
                                onSyncBookingToCompanion = viewModel::syncLatestBookingToCompanion,
                                onExportJson = viewModel::exportBookingsJson,
                                onCancelBooking = viewModel::cancelBooking,
                                onCopySummary = ::copyToClipboard,
                                onOpenInstagram = ::openInstagram,
                                onGoToBooking = { navigateTo(ROUTE_BOOKING) }
                            )
                        }
                        composable(ROUTE_STUDIO) {
                            StudioScreen(
                                language = language,
                                onReserveWithBarber = { barberName ->
                                    viewModel.selectBarber(barberName)
                                    navigateTo(ROUTE_BOOKING)
                                },
                                onBookNow = { navigateTo(ROUTE_BOOKING) }
                            )
                        }
                        composable(ROUTE_CONTACT) {
                            ContactScreen(
                                language = language,
                                selectedShop = selectedShopLocation,
                                userCoordinates = userCoordinates,
                                referralProfile = referralProfile,
                                referralEvents = referralEvents,
                                onSelectShop = viewModel::selectShopLocation,
                                onLocationResolved = viewModel::updateUserCoordinates,
                                onAskMapsAi = {
                                    viewModel.setMapsGroundingEnabled(true)
                                    showDanielSheet = true
                                },
                                onOpenInstagram = ::openInstagram,
                                onCopyCode = ::copyToClipboard,
                                onShareCode = ::shareInviteCode,
                                onGoToBooking = { navigateTo(ROUTE_BOOKING) }
                            )
                        }
                    }
                }
            }
        }
    }
}
