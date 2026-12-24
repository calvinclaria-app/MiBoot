package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adb.AdbAvailabilityChecker
import com.example.adb.AdbStatusReport
import com.example.core.AppContainer
import com.example.core.model.ConsoleEntry
import com.example.core.model.DiagnosticFinding
import com.example.core.model.FlashOption
import com.example.core.model.FlashPlan
import com.example.core.model.HealthCheckItem
import com.example.core.model.LogEntry
import com.example.core.model.ProtocolMode
import com.example.core.model.RomHealthReport
import com.example.core.model.RomManifest
import com.example.core.model.RootImageReport
import com.example.core.model.SafetyGate
import com.example.core.model.StructuredError
import com.example.core.model.TargetDeviceInfo
import com.example.core.model.UsbDeviceSummary
import com.example.data.profiles.DeviceProfile
import com.example.data.profiles.DeviceProfiles
import com.example.fastboot.CommandPolicyDecision
import com.example.fastboot.FastbootCommandPolicy
import com.example.fastboot.FastbootProtocol
import com.example.flash.FlashPlanner
import com.example.flash.FlashSafetyEngine
import com.example.health.RomHealthChecker
import com.example.usb.UsbBulkTransport
import com.example.usb.UsbPermissionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MiGoatUiState(
    val isUsbHostSupported: Boolean = false,
    val attachedDevices: List<UsbDeviceSummary> = emptyList(),
    val adbReport: AdbStatusReport = AdbStatusReport(false, false, "Henüz taranmadı", ""),
    val targetDevice: TargetDeviceInfo = TargetDeviceInfo(),
    val isQueryingDevice: Boolean = false,
    val lastError: StructuredError? = null,
    val healthChecks: List<HealthCheckItem> = emptyList(),
    val batteryPercent: Int = -1,
    val freeStorageBytes: Long = -1L,
    val romManifest: RomManifest? = null,
    val romHealthReport: RomHealthReport? = null,
    val isScanningRom: Boolean = false,
    val romScanStatus: String = "",
    val selectedFlashOption: FlashOption = FlashOption.CLEAN_ALL,
    val userConfirmedDataWipe: Boolean = false,
    val finalUserApproved: Boolean = false,
    val safetyGates: List<SafetyGate> = emptyList(),
    val flashPlan: FlashPlan? = null,
    val rootImageReport: RootImageReport? = null,
    val isInspectingRootImage: Boolean = false,
    val diagnosticInput: String = "3.0.305.0.WOFMIXM.C10",
    val diagnosticFindings: List<DiagnosticFinding> = emptyList(),
    val referenceProfile: DeviceProfile = DeviceProfiles.REDMI_NOTE_14_PRO_4G_OBSIDIAN_REF,
    val consoleEntries: List<ConsoleEntry> = emptyList(),
    val consoleInput: String = "getvar product",
    val isSendingConsoleCommand: Boolean = false,
    val statusBannerMessage: String? = null
)

class MiGoatViewModel(application: Application) : AndroidViewModel(application) {

    private val container = AppContainer(application)
    private val usbHostManager = container.usbHostManager
    private val logger = container.logger
    private val preferences = container.preferences

    private val permissionHandler = UsbPermissionHandler(
        context = application,
        usbManager = usbHostManager.usbManager,
        onResult = { deviceName, granted ->
            if (granted) {
                logger.info("USB", "USB izni onaylandı: ${deviceName ?: "bilinmeyen cihaz"}")
                _uiState.update { it.copy(lastError = null, statusBannerMessage = "USB izni onaylandı. Fastboot sorgusu yapılabilir.") }
            } else {
                logger.warn("USB", "USB izni reddedildi: ${deviceName ?: "bilinmeyen cihaz"}")
                _uiState.update {
                    it.copy(
                        lastError = StructuredError(
                            code = "USB_PERMISSION_DENIED",
                            whatHappened = "Android USB izni reddedildi.",
                            possibleCause = "İzin penceresinde 'İptal' seçilmiş veya sistem USB iletişimini kısıtlamış olabilir.",
                            safeNextStep = "Kabloyu çıkarıp yeniden takın ve USB izin isteğini onaylayın."
                        )
                    )
                }
            }
            refreshAll()
        }
    )

    val onboardingCompleted: StateFlow<Boolean?> = preferences.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val favoriteCommands: StateFlow<Set<String>> = preferences.favoriteCommands
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val commandHistory: StateFlow<List<String>> = preferences.commandHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sessionLogs: StateFlow<List<LogEntry>> = logger.logs
    val lastOperation: StateFlow<String> = logger.lastOperation

    private val _uiState = MutableStateFlow(MiGoatUiState())
    val uiState: StateFlow<MiGoatUiState> = _uiState.asStateFlow()

    init {
        permissionHandler.register()
        usbHostManager.startListening()
        viewModelScope.launch {
            usbHostManager.attachedDevices.collect { devices ->
                recomputeState(devices = devices)
            }
        }
        // Seed initial non-speculative WOFMIXM.C10 guidance without claiming any diagnosis
        val initialFindings = container.diagnosticEngine.analyzeQuery("3.0.305.0.WOFMIXM.C10")
        _uiState.update { it.copy(diagnosticFindings = initialFindings) }
        logger.info("MiGoat", "V1.0 başlatıldı — gerçek Android USB Host taraması aktif (donanımda doğrulanmadı).")
        refreshAll()
    }

    override fun onCleared() {
        permissionHandler.unregister()
        usbHostManager.stopListening()
        super.onCleared()
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(true)
            logger.info("Onboarding", "İlk kurulum tamamlandı.")
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(false)
            logger.info("Onboarding", "İlk kurulum sıfırlandı.")
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(lastError = null) }
    }

    fun clearLogs() {
        logger.clear()
    }

    fun openSystemSettings(action: String) {
        container.healthChecker.openSystemSettings(action)
    }

    fun refreshAll() {
        val supported = usbHostManager.checkUsbHostSupport()
        val devices = usbHostManager.scanDevices()
        val adbReport = AdbAvailabilityChecker.inspect(devices)
        val snapshot = container.healthChecker.evaluateHost(
            isUsbHostSupported = supported,
            attachedDevices = devices,
            romLoaded = _uiState.value.romManifest != null
        )

        _uiState.update { current ->
            val nextTarget = if (devices.isEmpty()) {
                TargetDeviceInfo(protocolMode = ProtocolMode.DISCONNECTED)
            } else {
                current.targetDevice
            }
            current.copy(
                isUsbHostSupported = supported,
                attachedDevices = devices,
                adbReport = adbReport,
                targetDevice = nextTarget,
                healthChecks = snapshot.checks,
                batteryPercent = snapshot.batteryPercent,
                freeStorageBytes = snapshot.freeStorageBytes
            )
        }
        recomputeSafetyAndPlan()
    }

    private fun recomputeState(devices: List<UsbDeviceSummary>) {
        val supported = usbHostManager.isUsbHostSupported.value
        val adbReport = AdbAvailabilityChecker.inspect(devices)
        val snapshot = container.healthChecker.evaluateHost(
            isUsbHostSupported = supported,
            attachedDevices = devices,
            romLoaded = _uiState.value.romManifest != null
        )
        _uiState.update { current ->
            val nextTarget = if (devices.none {
                    it.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER || it.detectedMode == ProtocolMode.FASTBOOTD
                }
            ) {
                if (devices.any { it.detectedMode == ProtocolMode.ADB }) {
                    TargetDeviceInfo(protocolMode = ProtocolMode.ADB)
                } else {
                    TargetDeviceInfo(protocolMode = ProtocolMode.DISCONNECTED)
                }
            } else {
                current.targetDevice
            }
            current.copy(
                isUsbHostSupported = supported,
                attachedDevices = devices,
                adbReport = adbReport,
                targetDevice = nextTarget,
                healthChecks = snapshot.checks,
                batteryPercent = snapshot.batteryPercent,
                freeStorageBytes = snapshot.freeStorageBytes
            )
        }
        recomputeSafetyAndPlan()
    }

    fun requestUsbPermission(deviceName: String) {
        val raw = usbHostManager.getRawDevice(deviceName)
        if (raw == null) {
            _uiState.update {
                it.copy(
                    lastError = StructuredError(
                        code = "USB_DEVICE_NOT_FOUND",
                        whatHappened = "Seçilen USB cihazı artık bağlı değil.",
                        possibleCause = "OTG kablosu oynamış veya cihaz yeniden başlatılmış olabilir.",
                        safeNextStep = "Kabloyu kontrol edip 'Yeniden Tara' düğmesine dokunun."
                    )
                )
            }
            return
        }
        logger.info("USB", "Android USB izni isteniyor: ${raw.deviceName}")
        permissionHandler.requestPermission(raw)
    }

    fun queryConnectedFastbootDevice() {
        val candidate = _uiState.value.attachedDevices.firstOrNull {
            it.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER || it.detectedMode == ProtocolMode.FASTBOOTD
        }
        if (candidate == null) {
            _uiState.update {
                it.copy(
                    lastError = StructuredError(
                        code = "FASTBOOT_NOT_VISIBLE",
                        whatHappened = "Fastboot modunda bağlı bir USB cihazı görünmüyor.",
                        possibleCause = "Hedef cihaz normal Android/ADB modunda, kapalı veya OTG kablosu veri aktarmıyor olabilir.",
                        safeNextStep = "Hedef Xiaomi cihazını Fastboot ekranına alın (Güç + Ses Kısma) ve veri destekli OTG kablosu kullanın."
                    )
                )
            }
            return
        }
        if (!candidate.hasPermission) {
            requestUsbPermission(candidate.deviceName)
            return
        }
        val raw = usbHostManager.getRawDevice(candidate.deviceName) ?: return

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isQueryingDevice = true, lastError = null) }
            val transport = usbHostManager.usbManager?.let { UsbBulkTransport(it, raw, candidate.fastbootInterfaceId) }
            if (transport == null) {
                _uiState.update {
                    it.copy(
                        isQueryingDevice = false,
                        lastError = StructuredError(
                            code = "USB_MANAGER_MISSING",
                            whatHappened = "Android UsbManager hizmetine erişilemedi.",
                            possibleCause = "Cihaz USB Host servisini sunmuyor olabilir.",
                            safeNextStep = "Farklı bir OTG destekli Android cihaz deneyin."
                        )
                    )
                }
                return@launch
            }

            try {
                transport.open()
                val protocol = FastbootProtocol(transport)
                val info = protocol.queryTargetDeviceInfo(
                    usbSummaryLabel = "${candidate.vendorHex}:${candidate.productHex} (${candidate.deviceName})"
                )
                logger.info("Fastboot", "Cihaz sorgulandı — product=${info.product}, unlocked=${info.unlocked}")
                _uiState.update {
                    it.copy(
                        targetDevice = info,
                        isQueryingDevice = false,
                        statusBannerMessage = "Gerçek Fastboot sorgusu tamamlandı (product: ${info.product})."
                    )
                }
            } catch (e: Exception) {
                logger.error("Fastboot", "Sorgu hatası: ${e.message}")
                _uiState.update {
                    it.copy(
                        isQueryingDevice = false,
                        lastError = StructuredError(
                            code = "FASTBOOT_QUERY_FAILED",
                            whatHappened = "Fastboot sorgusu başarısız oldu: ${e.message ?: "Bilinmeyen hata"}",
                            possibleCause = "USB bağlantısı kesilmiş, bootloader komutu yanıtlamamış veya arayüz uyumsuz olabilir.",
                            safeNextStep = "Cihazı Fastboot ekranında tutup kabloyu yeniden bağlayın. V1.0 fiziksel Xiaomi donanımında henüz test edilmedi."
                        )
                    )
                }
            } finally {
                transport.close()
                recomputeSafetyAndPlan()
            }
        }
    }

    fun inspectRomArchive(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningRom = true, romScanStatus = "Arşiv açılıyor...", lastError = null) }
            val manifest = container.romInspector.inspectArchiveUri(uri) { step ->
                _uiState.update { it.copy(romScanStatus = step) }
            }
            val report = RomHealthChecker.evaluate(manifest, _uiState.value.targetDevice)
            logger.info("ROM", "Arşiv tarandı: ${manifest.sourceLabel} -> ${report.suitability.labelTr}")
            _uiState.update {
                it.copy(
                    romManifest = manifest,
                    romHealthReport = report,
                    isScanningRom = false,
                    romScanStatus = "",
                    userConfirmedDataWipe = false,
                    finalUserApproved = false
                )
            }
            refreshAll()
        }
    }

    fun inspectRomFolder(treeUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningRom = true, romScanStatus = "Klasör taranıyor...", lastError = null) }
            val manifest = container.romInspector.inspectFolderUri(treeUri) { step ->
                _uiState.update { it.copy(romScanStatus = step) }
            }
            val report = RomHealthChecker.evaluate(manifest, _uiState.value.targetDevice)
            logger.info("ROM", "Klasör tarandı: ${manifest.sourceLabel} -> ${report.suitability.labelTr}")
            _uiState.update {
                it.copy(
                    romManifest = manifest,
                    romHealthReport = report,
                    isScanningRom = false,
                    romScanStatus = "",
                    userConfirmedDataWipe = false,
                    finalUserApproved = false
                )
            }
            refreshAll()
        }
    }

    fun selectFlashOption(option: FlashOption) {
        _uiState.update {
            it.copy(
                selectedFlashOption = option,
                userConfirmedDataWipe = if (!option.wipesUserData) false else it.userConfirmedDataWipe,
                finalUserApproved = false
            )
        }
        recomputeSafetyAndPlan()
    }

    fun setDataWipeConfirmed(confirmed: Boolean) {
        _uiState.update { it.copy(userConfirmedDataWipe = confirmed) }
        recomputeSafetyAndPlan()
    }

    fun setFinalUserApproved(approved: Boolean) {
        _uiState.update { it.copy(finalUserApproved = approved) }
        recomputeSafetyAndPlan()
    }

    private fun recomputeSafetyAndPlan() {
        val state = _uiState.value
        val hasPerm = state.attachedDevices.any {
            it.hasPermission && (it.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER || it.detectedMode == ProtocolMode.FASTBOOTD)
        }
        val gates = FlashSafetyEngine.evaluateGates(
            hasUsbPermission = hasPerm,
            targetDevice = state.targetDevice,
            manifest = state.romManifest,
            selectedOption = state.selectedFlashOption,
            batteryPercent = state.batteryPercent,
            freeStorageBytes = state.freeStorageBytes,
            userConfirmedDataWipe = state.userConfirmedDataWipe,
            finalUserApproved = state.finalUserApproved,
            hasVerifiedDeviceProfile = false, // V1.0 honesty: reference profile is unverified
            softwareBuildHint = state.referenceProfile.reportedSoftwareExample
        )
        val plan = FlashPlanner.buildPlan(
            option = state.selectedFlashOption,
            targetDevice = state.targetDevice,
            manifest = state.romManifest,
            gates = gates
        )
        _uiState.update { it.copy(safetyGates = gates, flashPlan = plan) }
    }

    fun inspectRootImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isInspectingRootImage = true, lastError = null) }
            container.rootImageInspector.inspectUri(uri)
                .onSuccess { report ->
                    logger.info("Root", "İmaj analiz edildi: ${report.fileName} (${report.sizeBytes} B)")
                    _uiState.update { it.copy(rootImageReport = report, isInspectingRootImage = false) }
                }
                .onFailure { err ->
                    logger.error("Root", "İmaj okuma hatası: ${err.message}")
                    _uiState.update {
                        it.copy(
                            isInspectingRootImage = false,
                            lastError = StructuredError(
                                code = "ROOT_IMG_READ_ERROR",
                                whatHappened = "Seçilen imaj okunamadı: ${err.message}",
                                possibleCause = "Dosya izni iptal edilmiş veya dosya bozuk olabilir.",
                                safeNextStep = "Kendi ROM'unuza ait boot.img veya init_boot.img dosyasını yeniden seçin."
                            )
                        )
                    }
                }
        }
    }

    fun updateDiagnosticInput(text: String) {
        _uiState.update { it.copy(diagnosticInput = text) }
    }

    fun runDiagnosticQuery() {
        val input = _uiState.value.diagnosticInput
        val findings = container.diagnosticEngine.analyzeQuery(input)
        logger.info("Tanılama", "Metin analizi yapıldı: '${input.take(40)}'")
        _uiState.update { it.copy(diagnosticFindings = findings) }
    }

    fun analyzeDiagnosticLogFile(uri: Uri) {
        viewModelScope.launch {
            val findings = container.diagnosticEngine.analyzeLogUri(uri, _uiState.value.diagnosticInput)
            logger.info("Tanılama", "Log dosyası salt-okunur tarandı (${findings.size} bulgu).")
            _uiState.update { it.copy(diagnosticFindings = findings) }
        }
    }

    fun updateConsoleInput(cmd: String) {
        _uiState.update { it.copy(consoleInput = cmd) }
    }

    fun toggleFavoriteCommand(cmd: String) {
        viewModelScope.launch { preferences.toggleFavoriteCommand(cmd) }
    }

    fun executeConsoleCommand(rawCommand: String = _uiState.value.consoleInput) {
        val decision = FastbootCommandPolicy.evaluate(rawCommand)
        when (decision) {
            is CommandPolicyDecision.Blocked -> {
                logger.warn("Console", "Engellenen komut: $rawCommand")
                appendConsoleEntry(
                    ConsoleEntry(
                        protocol = ProtocolMode.FASTBOOT_BOOTLOADER,
                        command = rawCommand.trim(),
                        responseLines = listOf(
                            "ENGELLENDİ: ${decision.reason}",
                            "Öneri: ${decision.suggestion}"
                        ),
                        isError = true
                    )
                )
            }
            is CommandPolicyDecision.Allowed -> {
                viewModelScope.launch { preferences.recordCommandHistory(rawCommand.trim()) }
                val candidate = _uiState.value.attachedDevices.firstOrNull {
                    it.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER || it.detectedMode == ProtocolMode.FASTBOOTD
                }
                if (candidate == null) {
                    appendConsoleEntry(
                        ConsoleEntry(
                            protocol = ProtocolMode.FASTBOOT_BOOTLOADER,
                            command = decision.normalizedCommand,
                            responseLines = listOf(
                                "Ne oldu? Hedef Fastboot cihazı bağlı değil.",
                                "Neden olabilir? OTG kablosu takılı değil veya cihaz normal Android/ADB modunda.",
                                "Güvenli sonraki adım: Cihazı Fastboot moduna alıp USB iznini onaylayın."
                            ),
                            isError = true
                        )
                    )
                    return
                }
                if (!candidate.hasPermission) {
                    requestUsbPermission(candidate.deviceName)
                    return
                }
                val raw = usbHostManager.getRawDevice(candidate.deviceName) ?: return

                viewModelScope.launch(Dispatchers.IO) {
                    _uiState.update { it.copy(isSendingConsoleCommand = true) }
                    val transport = usbHostManager.usbManager?.let { UsbBulkTransport(it, raw, candidate.fastbootInterfaceId) }
                    if (transport == null) {
                        _uiState.update { it.copy(isSendingConsoleCommand = false) }
                        return@launch
                    }
                    try {
                        transport.open()
                        val protocol = FastbootProtocol(transport)
                        val result = protocol.sendCommand(decision.normalizedCommand)
                        val lines = buildList {
                            result.infoLines.forEach { add("INFO: $it") }
                            if (result.succeeded) {
                                add("OKAY: ${result.payload}")
                            } else {
                                add("FAIL: ${result.errorMessage ?: "Bilinmeyen hata"}")
                            }
                        }
                        appendConsoleEntry(
                            ConsoleEntry(
                                protocol = ProtocolMode.FASTBOOT_BOOTLOADER,
                                command = decision.normalizedCommand,
                                responseLines = lines,
                                isError = !result.succeeded
                            )
                        )
                        logger.info("Console", "${decision.normalizedCommand} -> ${if (result.succeeded) "OKAY" else "FAIL"}")
                    } catch (e: Exception) {
                        appendConsoleEntry(
                            ConsoleEntry(
                                protocol = ProtocolMode.FASTBOOT_BOOTLOADER,
                                command = decision.normalizedCommand,
                                responseLines = listOf("USB HATASI: ${e.message ?: "Bağlantı koptu"}"),
                                isError = true
                            )
                        )
                        logger.error("Console", "${decision.normalizedCommand} USB hatası: ${e.message}")
                    } finally {
                        transport.close()
                        _uiState.update { it.copy(isSendingConsoleCommand = false) }
                    }
                }
            }
        }
    }

    private fun appendConsoleEntry(entry: ConsoleEntry) {
        _uiState.update { current ->
            current.copy(consoleEntries = (listOf(entry) + current.consoleEntries).take(60))
        }
    }
}
