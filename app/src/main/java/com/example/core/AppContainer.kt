package com.example.core

import android.content.Context
import com.example.core.logging.SessionLogger
import com.example.core.preferences.AppPreferences
import com.example.core.security.EncryptedTechnicianVault
import com.example.data.rom.RomArchiveInspector
import com.example.diagnostics.ModDiagnosticEngine
import com.example.health.AppHealthChecker
import com.example.root.RootImageInspector
import com.example.usb.UsbHostManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val logger = SessionLogger()
    val preferences = AppPreferences(appContext)
    val technicianVault = EncryptedTechnicianVault(appContext)
    val usbHostManager = UsbHostManager(appContext)
    val healthChecker = AppHealthChecker(appContext)
    val romInspector = RomArchiveInspector(appContext)
    val rootImageInspector = RootImageInspector(appContext)
    val diagnosticEngine = ModDiagnosticEngine(appContext)
}
