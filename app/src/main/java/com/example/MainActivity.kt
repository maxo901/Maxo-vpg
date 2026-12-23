package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppDestination
import com.example.ui.MaxoVpnViewModel
import com.example.ui.UiEvent
import com.example.ui.components.BurgundyParticleBackground
import com.example.ui.components.ManualServerDialog
import com.example.ui.components.PasteConfigDialog
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MozillaPortalScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.MaxoVpnTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseGold
import com.example.ui.theme.VelvetWine
import com.example.ui.theme.WarmIvory

private data class NavItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    private val viewModel: MaxoVpnViewModel by viewModels {
        val app = application as MaxoVpnApplication
        MaxoVpnViewModel.Factory(app.repository, app.mozillaApiClient, app.tunnelController)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            MaxoVpnTheme {
                MaxoVpnRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MaxoVpnRoot(viewModel: MaxoVpnViewModel) {
    val context = LocalContext.current
    val app = context.applicationContext as MaxoVpnApplication

    val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val mozillaAccount by viewModel.mozillaAccount.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isTestingPings by viewModel.isTestingPings.collectAsStateWithLifecycle()
    val isMozillaBusy by viewModel.isMozillaBusy.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val pendingPortalUrl by viewModel.pendingPortalUrl.collectAsStateWithLifecycle()
    val activePkceSession by viewModel.activePkceSession.collectAsStateWithLifecycle()
    val accountAddedBanner by viewModel.accountAddedBanner.collectAsStateWithLifecycle()

    var showPasteDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Android VPN permission dialog launcher
    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onVpnPermissionResult(result.resultCode == android.app.Activity.RESULT_OK)
    }

    // Android 13+ notification permission launcher
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Live notification works silently when granted */ }

    // Zero-permission SAF document picker for importing WireGuard .conf files
    val confFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val fileName = uri.lastPathSegment?.substringAfterLast("/")?.substringBeforeLast(".").orEmpty()
                viewModel.importWireGuardConfig(text, displayName = fileName)
            }
        }
    }

    // Request POST_NOTIFICATIONS gracefully on Android 13+ once on startup
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Collect one-shot UI events
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
                UiEvent.RequestVpnPermission -> {
                    val intent = app.tunnelController.prepareVpnIntent()
                    if (intent != null) {
                        vpnPermissionLauncher.launch(intent)
                    } else {
                        viewModel.onVpnPermissionResult(true)
                    }
                }
            }
        }
    }

    // Handle back navigation on secondary tabs cleanly
    if (currentDestination != AppDestination.HOME && pendingPortalUrl == null) {
        BackHandler { viewModel.navigateTo(AppDestination.HOME) }
    }

    val navItems = remember {
        listOf(
            NavItem(AppDestination.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
            NavItem(AppDestination.SERVERS, R.string.nav_servers, Icons.Rounded.Dns, Icons.Outlined.Dns),
            NavItem(AppDestination.ACCOUNT, R.string.nav_account, Icons.Rounded.Person, Icons.Outlined.Person),
            NavItem(AppDestination.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // Persistent animated burgundy particle canvas behind all tabs
        BurgundyParticleBackground(
            connectionState = telemetry.state,
            particlesEnabled = preferences.particlesEnabled
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = GarnetSurface,
                            contentColor = WarmIvory,
                            actionColor = CrimsonGlow
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = VelvetWine.copy(alpha = 0.94f),
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentDestination == item.destination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(item.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = WarmIvory,
                                        selectedTextColor = RoseGold,
                                        indicatorColor = CrimsonGlow.copy(alpha = 0.35f),
                                        unselectedIconColor = RoseGold.copy(alpha = 0.6f),
                                        unselectedTextColor = RoseGold.copy(alpha = 0.6f)
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = VelvetWine.copy(alpha = 0.92f),
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            navItems.forEach { item ->
                                val selected = currentDestination == item.destination
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(item.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = WarmIvory,
                                        selectedTextColor = RoseGold,
                                        indicatorColor = CrimsonGlow.copy(alpha = 0.35f),
                                        unselectedIconColor = RoseGold.copy(alpha = 0.6f),
                                        unselectedTextColor = RoseGold.copy(alpha = 0.6f)
                                    )
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = currentDestination,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tab_switch",
                        modifier = Modifier.weight(1f)
                    ) { dest ->
                        when (dest) {
                            AppDestination.HOME -> HomeScreen(
                                telemetry = telemetry,
                                selectedServer = selectedServer,
                                serverCount = servers.size,
                                mozillaAccount = mozillaAccount,
                                preferences = preferences,
                                onToggleConnection = viewModel::onToggleConnection,
                                onOpenServers = { viewModel.navigateTo(AppDestination.SERVERS) },
                                onSelectBest = viewModel::selectBestServer,
                                onOpenAccount = { viewModel.navigateTo(AppDestination.ACCOUNT) }
                            )
                            AppDestination.SERVERS -> ServersScreen(
                                servers = servers,
                                searchQuery = searchQuery,
                                isTestingPings = isTestingPings,
                                onSearchChange = viewModel::updateSearchQuery,
                                onTestAllPings = viewModel::testAllPings,
                                onSelectBest = viewModel::selectBestServer,
                                onSelectServer = viewModel::selectServer,
                                onDeleteServer = viewModel::deleteServer,
                                onOpenAccount = { viewModel.navigateTo(AppDestination.ACCOUNT) },
                                onOpenImportFile = {
                                    confFilePickerLauncher.launch(arrayOf("*/*"))
                                }
                            )
                            AppDestination.ACCOUNT -> AccountScreen(
                                mozillaAccount = mozillaAccount,
                                isBusy = isMozillaBusy,
                                onAddMozillaAccount = viewModel::startMozillaLoginFlow,
                                onOpenFirefoxAccounts = viewModel::openFirefoxAccountsPortal,
                                onSyncFreeServers = viewModel::syncFreeMozillaServers,
                                onRefreshMozillaServers = viewModel::refreshMozillaServers,
                                onSignOutMozilla = viewModel::signOutMozilla,
                                onImportConfFile = {
                                    confFilePickerLauncher.launch(arrayOf("*/*"))
                                },
                                onOpenPasteDialog = { showPasteDialog = true },
                                onOpenManualDialog = { showManualDialog = true }
                            )
                            AppDestination.SETTINGS -> SettingsScreen(
                                preferences = preferences,
                                onSetMonthlyQuotaGb = viewModel::setMonthlyQuotaGb,
                                onResetUsage = viewModel::resetUsage,
                                onSetShowLiveNotification = viewModel::setShowLiveNotification,
                                onSetParticlesEnabled = viewModel::setParticlesEnabled,
                                onSetBypassLan = viewModel::setBypassLan,
                                onSetCustomDns = viewModel::setCustomDns
                            )
                        }
                    }
                }
            }
        }

        // In-app hardened Mozilla Account / VPN OAuth PKCE portal overlay
        pendingPortalUrl?.let { portalUrl ->
            MozillaPortalScreen(
                initialUrl = portalUrl,
                isPkceLogin = activePkceSession != null,
                expectedState = activePkceSession?.state,
                onAuthCodeReceived = viewModel::onMozillaAuthCodeReceived,
                onClose = viewModel::dismissMozillaPortal
            )
        }

        accountAddedBanner?.let { (email, serverCount) ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = viewModel::dismissAccountAddedBanner,
                containerColor = GarnetSurface,
                title = {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = com.example.ui.theme.ConnectedEmerald
                        )
                        androidx.compose.foundation.layout.Spacer(
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        Text(
                            text = "حساب موزیلا اضافه شد!",
                            color = WarmIvory
                        )
                    }
                },
                text = {
                    Text(
                        text = if (serverCount > 0) {
                            "حساب $email با موفقیت تأیید شد و $serverCount سرور از موزیلا (WireGuard / رایگان FPN) به‌صورت خودکار دریافت و به لیست اضافه گردید. اکنون تست پینگ واقعی اجرا می‌شود."
                        } else {
                            "حساب $email با موفقیت به MAXO VPN اضافه شد.\n\nاگر لیست سرورهای موزیلا خالی بود، روی دکمه «بروزرسانی سرورها» بزنید یا کانفیگ WireGuard دلخواه خود را وارد کنید."
                        },
                        color = RoseGold
                    )
                },
                confirmButton = {
                    androidx.compose.material3.Button(
                        onClick = viewModel::dismissAccountAddedBanner,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = CrimsonGlow,
                            contentColor = WarmIvory
                        )
                    ) {
                        Text(if (serverCount > 0) "مشاهده سرورها" else "متوجه شدم")
                    }
                }
            )
        }

        if (showPasteDialog) {
            PasteConfigDialog(
                onDismiss = { showPasteDialog = false },
                onImport = { raw, name, code ->
                    viewModel.importWireGuardConfig(raw, displayName = name, countryCode = code)
                }
            )
        }

        if (showManualDialog) {
            ManualServerDialog(
                onDismiss = { showManualDialog = false },
                onSave = viewModel::importManualServer
            )
        }
    }
}
