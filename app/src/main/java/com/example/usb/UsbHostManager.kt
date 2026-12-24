package com.example.usb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.core.model.ProtocolMode
import com.example.core.model.UsbDeviceSummary
import com.example.core.model.UsbInterfaceSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Real Android USB Host manager that inspects actual attached USB devices,
 * interfaces, and bulk IN/OUT endpoints without mocking or simulation.
 */
class UsbHostManager(private val context: Context) {

    val usbManager: UsbManager? = context.getSystemService(Context.USB_SERVICE) as? UsbManager

    private val _isUsbHostSupported = MutableStateFlow(checkUsbHostSupport())
    val isUsbHostSupported: StateFlow<Boolean> = _isUsbHostSupported.asStateFlow()

    private val _attachedDevices = MutableStateFlow<List<UsbDeviceSummary>>(emptyList())
    val attachedDevices: StateFlow<List<UsbDeviceSummary>> = _attachedDevices.asStateFlow()

    private val _lastScanTimeMillis = MutableStateFlow<Long?>(null)
    val lastScanTimeMillis: StateFlow<Long?> = _lastScanTimeMillis.asStateFlow()

    private val _lastErrorCode = MutableStateFlow<String?>(null)
    val lastErrorCode: StateFlow<String?> = _lastErrorCode.asStateFlow()

    private val _rawDevices = mutableMapOf<String, UsbDevice>()
    private val _connectedSinceByDevice = mutableMapOf<String, Long>()
    private var receiverRegistered = false

    private val usbEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED,
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    scanDevices()
                }
            }
        }
    }

    fun checkUsbHostSupport(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
    }

    fun startListening() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            ContextCompat.registerReceiver(
                context,
                usbEventReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        }
        scanDevices()
    }

    fun stopListening() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(usbEventReceiver) }
            receiverRegistered = false
        }
    }

    fun scanDevices(): List<UsbDeviceSummary> {
        val now = System.currentTimeMillis()
        _lastScanTimeMillis.value = now
        _isUsbHostSupported.value = checkUsbHostSupport()
        val manager = usbManager ?: run {
            _rawDevices.clear()
            _connectedSinceByDevice.clear()
            _attachedDevices.value = emptyList()
            _lastErrorCode.value = "USB_SERVICE_UNAVAILABLE"
            return emptyList()
        }

        val deviceMap = try {
            _lastErrorCode.value = null
            manager.deviceList
        } catch (_: SecurityException) {
            _lastErrorCode.value = "USB_SECURITY_EXCEPTION"
            emptyMap()
        } catch (_: Exception) {
            _lastErrorCode.value = "USB_SCAN_ERROR"
            emptyMap()
        }

        val currentNames = deviceMap.values.map { it.deviceName }.toSet()
        _connectedSinceByDevice.keys.retainAll(currentNames)

        _rawDevices.clear()
        val summaries = deviceMap.values.map { device ->
            _rawDevices[device.deviceName] = device
            val connectedSince = _connectedSinceByDevice.getOrPut(device.deviceName) { now }
            toSummary(device, manager, connectedSince)
        }.sortedByDescending {
            when (it.detectedMode) {
                ProtocolMode.FASTBOOT_BOOTLOADER, ProtocolMode.FASTBOOTD -> 3
                ProtocolMode.ADB -> 2
                else -> if (it.isXiaomiFamily) 1 else 0
            }
        }

        _attachedDevices.value = summaries
        return summaries
    }

    fun getRawDevice(deviceName: String): UsbDevice? {
        return _rawDevices[deviceName] ?: usbManager?.deviceList?.get(deviceName)
    }

    private fun toSummary(
        device: UsbDevice,
        manager: UsbManager,
        connectedSinceMillis: Long?
    ): UsbDeviceSummary {
        val hasPermission = manager.hasPermission(device)
        val interfaceSummaries = mutableListOf<UsbInterfaceSummary>()
        var fastbootInterfaceId: Int? = null
        var detectedMode = ProtocolMode.UNKNOWN_USB

        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            var hasBulkIn = false
            var hasBulkOut = false
            for (e in 0 until intf.endpointCount) {
                val ep = intf.getEndpoint(e)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (ep.direction == UsbConstants.USB_DIR_IN) hasBulkIn = true
                    if (ep.direction == UsbConstants.USB_DIR_OUT) hasBulkOut = true
                }
            }

            val intfMode = classifyInterface(
                intfClass = intf.interfaceClass,
                intfSubclass = intf.interfaceSubclass,
                intfProtocol = intf.interfaceProtocol,
                hasBulkEndpoints = hasBulkIn && hasBulkOut
            )

            if (intfMode == ProtocolMode.FASTBOOT_BOOTLOADER && fastbootInterfaceId == null) {
                fastbootInterfaceId = intf.id
                detectedMode = ProtocolMode.FASTBOOT_BOOTLOADER
            } else if (intfMode == ProtocolMode.ADB && detectedMode == ProtocolMode.UNKNOWN_USB) {
                detectedMode = ProtocolMode.ADB
            }

            interfaceSummaries.add(
                UsbInterfaceSummary(
                    interfaceId = intf.id,
                    interfaceClass = intf.interfaceClass,
                    interfaceSubclass = intf.interfaceSubclass,
                    interfaceProtocol = intf.interfaceProtocol,
                    hasBulkIn = hasBulkIn,
                    hasBulkOut = hasBulkOut,
                    detectedMode = intfMode
                )
            )
        }

        val serial = if (hasPermission) {
            runCatching { device.serialNumber ?: "UNKNOWN" }.getOrDefault("UNKNOWN")
        } else {
            "İzin gerekli"
        }

        val manufacturer = runCatching { device.manufacturerName }.getOrNull().orEmpty().ifBlank { "UNKNOWN" }
        val product = runCatching { device.productName }.getOrNull().orEmpty().ifBlank { "UNKNOWN" }

        return UsbDeviceSummary(
            deviceName = device.deviceName,
            vendorId = device.vendorId,
            productId = device.productId,
            manufacturerName = manufacturer,
            productName = product,
            serialNumber = serial,
            deviceClass = device.deviceClass,
            deviceSubclass = device.deviceSubclass,
            hasPermission = hasPermission,
            isXiaomiFamily = device.vendorId in KNOWN_XIAOMI_VENDOR_IDS,
            detectedMode = detectedMode,
            interfaces = interfaceSummaries,
            fastbootInterfaceId = fastbootInterfaceId,
            connectedSinceMillis = connectedSinceMillis
        )
    }

    companion object {
        const val VENDOR_XIAOMI = 0x2717
        const val VENDOR_GOOGLE = 0x18D1
        const val VENDOR_QUALCOMM = 0x05C6
        const val VENDOR_MEDIATEK = 0x0E8D

        val KNOWN_XIAOMI_VENDOR_IDS = setOf(VENDOR_XIAOMI, VENDOR_GOOGLE, VENDOR_QUALCOMM, VENDOR_MEDIATEK)

        fun classifyInterface(
            intfClass: Int,
            intfSubclass: Int,
            intfProtocol: Int,
            hasBulkEndpoints: Boolean
        ): ProtocolMode {
            if (!hasBulkEndpoints) return ProtocolMode.UNKNOWN_USB
            return if (intfClass == 0xFF && intfSubclass == 0x42) {
                when (intfProtocol) {
                    0x03 -> ProtocolMode.FASTBOOT_BOOTLOADER
                    0x01 -> ProtocolMode.ADB
                    else -> ProtocolMode.UNKNOWN_USB
                }
            } else {
                ProtocolMode.UNKNOWN_USB
            }
        }
    }
}

fun Intent.extractUsbDeviceExtra(): UsbDevice? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
    } else {
        @Suppress("DEPRECATION")
        getParcelableExtra(UsbManager.EXTRA_DEVICE)
    }
}
