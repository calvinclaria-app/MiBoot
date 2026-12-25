package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.model.ProtocolMode
import com.example.ui.MiGoatViewModel
import com.example.ui.apphealth.AppHealthScreen
import com.example.ui.bootloader.BootloaderScreen
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.fastbootconsole.FastbootConsoleScreen
import com.example.ui.history.HistoryScreen
import com.example.ui.miflash.FlashExecutionScreen
import com.example.ui.miflash.MiFlashScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.problems.ProblemsScreen
import com.example.ui.romhealth.RomHealthScreen
import com.example.ui.root.RootScreen
import com.example.ui.services.ServicesHubScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.GraphiteBg

sealed class MiGoatRoute(val route: String) {
    data object Dashboard : MiGoatRoute("dashboard")
    data object Root : MiGoatRoute("root")
    data object MiFlash : MiGoatRoute("miflash")
    data object FlashExecution : MiGoatRoute("flash_execution")
    data object AppHealth : MiGoatRoute("apphealth")
    data object RomHealth : MiGoatRoute("romhealth")
    data object Problems : MiGoatRoute("problems")
    data object Bootloader : MiGoatRoute("bootloader")
    data object Console : MiGoatRoute("console")
    data object Services : MiGoatRoute("services")
    data object History : MiGoatRoute("history")
    data object Settings : MiGoatRoute("settings")
}

@Composable
fun MiGoatApp(viewModel: MiGoatViewModel) {
    val onboardingDone by viewModel.onboardingCompleted.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val favoriteCommands by viewModel.favoriteCommands.collectAsState()
    val commandHistory by viewModel.commandHistory.collectAsState()
    val logs by viewModel.sessionLogs.collectAsState()
    val lastOperation by viewModel.lastOperation.collectAsState()

    val navController = rememberNavController()

    when (onboardingDone) {
        null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GraphiteBg)
            )
            return
        }
        false -> {
            OnboardingScreen(onFinish = { viewModel.completeOnboarding() })
            return
        }
        true -> Unit
    }

    NavHost(
        navController = navController,
        startDestination = MiGoatRoute.Dashboard.route
    ) {
        composable(MiGoatRoute.Dashboard.route) {
            DashboardScreen(
                uiState = uiState,
                lastOperation = lastOperation,
                onRefreshUsb = { viewModel.refreshAll() },
                onRequestPermission = { viewModel.requestUsbPermission(it) },
                onQueryDevice = { viewModel.queryConnectedFastbootDevice() },
                onNavigate = { dest ->
                    if (dest != MiGoatRoute.Dashboard) {
                        navController.navigate(dest.route)
                    } else {
                        viewModel.refreshAll()
                    }
                }
            )
        }
        composable(MiGoatRoute.MiFlash.route) {
            MiFlashScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onRefresh = { viewModel.refreshAll() },
                onRequestPermission = { viewModel.requestUsbPermission(it) },
                onQueryDevice = { viewModel.queryConnectedFastbootDevice() },
                onArchivePicked = { viewModel.inspectRomArchive(it) },
                onFolderPicked = { viewModel.inspectRomFolder(it) },
                onSelectOption = { viewModel.selectFlashOption(it) },
                onDataWipeConfirmed = { viewModel.setDataWipeConfirmed(it) },
                onFinalApproved = { viewModel.setFinalUserApproved(it) },
                onOpenSettingsAction = { viewModel.openSystemSettings(it) },
                onOpenFlashExecution = { navController.navigate(MiGoatRoute.FlashExecution.route) }
            )
        }
        composable(MiGoatRoute.FlashExecution.route) {
            val fastbootDev = uiState.attachedDevices.firstOrNull {
                it.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER || it.detectedMode == ProtocolMode.FASTBOOTD
            }
            FlashExecutionScreen(
                session = uiState.flashSession,
                hostBatteryPercent = uiState.batteryPercent,
                hostCharging = uiState.hostIsCharging,
                targetBatteryPercent = uiState.targetDevice.targetBatteryPercent,
                usbPermissionGranted = fastbootDev?.hasPermission == true,
                usbConnected = fastbootDev != null,
                onRequestCancel = { viewModel.requestFlashCancel() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(MiGoatRoute.Root.route) {
            RootScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onPickImage = { viewModel.inspectRootImage(it) }
            )
        }
        composable(MiGoatRoute.AppHealth.route) {
            AppHealthScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onRefresh = { viewModel.refreshAll() },
                onOpenSettingsAction = { viewModel.openSystemSettings(it) }
            )
        }
        composable(MiGoatRoute.RomHealth.route) {
            RomHealthScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onArchivePicked = { viewModel.inspectRomArchive(it) },
                onFolderPicked = { viewModel.inspectRomFolder(it) }
            )
        }
        composable(MiGoatRoute.Problems.route) {
            ProblemsScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onInputChanged = { viewModel.updateDiagnosticInput(it) },
                onRunAnalysis = { viewModel.runDiagnosticQuery() },
                onPickLogFile = { viewModel.analyzeDiagnosticLogFile(it) }
            )
        }
        composable(MiGoatRoute.Bootloader.route) {
            BootloaderScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onQueryDevice = { viewModel.queryConnectedFastbootDevice() },
                onSyncNtp = { viewModel.syncNtpTime() },
                onSaveStatus = { status, note -> viewModel.saveBootloaderStatus(status, note) },
                onSaveReminder = { reminder -> viewModel.saveUnlockReminder(reminder) },
                onDeleteReminder = { viewModel.deleteUnlockReminder() }
            )
        }
        composable(MiGoatRoute.Console.route) {
            FastbootConsoleScreen(
                uiState = uiState,
                favoriteCommands = favoriteCommands,
                commandHistory = commandHistory,
                onBack = { navController.popBackStack() },
                onInputChanged = { viewModel.updateConsoleInput(it) },
                onExecute = { viewModel.executeConsoleCommand(it) },
                onToggleFavorite = { viewModel.toggleFavoriteCommand(it) }
            )
        }
        composable(MiGoatRoute.Services.route) {
            ServicesHubScreen(
                adbSnapshot = uiState.adbSnapshot,
                adbPackages = uiState.adbPackages,
                isAdbBusy = uiState.isAdbBusy,
                serviceResults = uiState.serviceResults,
                isRunningSuite = uiState.isRunningServiceSuite,
                vaultEntries = uiState.vaultEntries,
                vaultHasKey = uiState.vaultHasKey,
                lastVaultMessage = uiState.lastVaultMessage,
                onBack = { navController.popBackStack() },
                onRunAllTests = { viewModel.runAllServiceTests() },
                onRunSingleTest = { viewModel.runSingleServiceTest(it) },
                onConnectAdb = { viewModel.connectAdbUsb() },
                onLoadAdbPackages = { viewModel.loadAdbPackages() },
                onUninstallPackage = { viewModel.uninstallAdbPackage(it) },
                onDisablePackage = { viewModel.disableAdbPackage(it) },
                onSaveVaultReport = { viewModel.saveEncryptedServiceReport() },
                onReadVaultReport = { viewModel.readEncryptedServiceReport(it) },
                onClearVault = { viewModel.clearEncryptedVaultAndKey() }
            )
        }
        composable(MiGoatRoute.History.route) {
            HistoryScreen(
                logs = logs,
                lastOperation = lastOperation,
                onBack = { navController.popBackStack() },
                onClearLogs = { viewModel.clearLogs() }
            )
        }
        composable(MiGoatRoute.Settings.route) {
            SettingsScreen(
                logs = logs,
                vaultCount = uiState.vaultEntries.size,
                vaultHasKey = uiState.vaultHasKey,
                onBack = { navController.popBackStack() },
                onResetOnboarding = { viewModel.resetOnboarding() },
                onClearLogs = { viewModel.clearLogs() },
                onClearVault = { viewModel.clearEncryptedVaultAndKey() },
                onExportRedactedLogs = { viewModel.buildRedactedLogsExportText() },
                onOpenHistory = { navController.navigate(MiGoatRoute.History.route) }
            )
        }
    }
}
