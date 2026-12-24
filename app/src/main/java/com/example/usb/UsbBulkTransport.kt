package com.example.usb

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import com.example.fastboot.FastbootTransport
import com.example.fastboot.FastbootTransportException

/**
 * Real Android USB Host bulk transport for Fastboot protocol communication.
 * Status in V1.0: Code implemented, NOT yet validated on physical Xiaomi hardware.
 */
class UsbBulkTransport(
    private val usbManager: UsbManager,
    private val device: UsbDevice,
    private val preferredInterfaceId: Int? = null
) : FastbootTransport {

    private var connection: UsbDeviceConnection? = null
    private var claimedInterface: UsbInterface? = null
    private var endpointIn: UsbEndpoint? = null
    private var endpointOut: UsbEndpoint? = null

    override val isOpen: Boolean
        get() = connection != null && endpointIn != null && endpointOut != null

    override val description: String
        get() = "${device.deviceName} (VID=0x%04X PID=0x%04X)".format(device.vendorId, device.productId)

    @Throws(FastbootTransportException::class)
    fun open() {
        if (!usbManager.hasPermission(device)) {
            throw FastbootTransportException("USB izni verilmemiş. Önce Android USB iznini onaylayın.")
        }

        val targetPair = findFastbootInterfaceAndEndpoints(device, preferredInterfaceId)
            ?: throw FastbootTransportException(
                "Cihazda uygun Fastboot Bulk IN/OUT arayüzü bulunamadı (class=0xFF, subclass=0x42, protocol=0x03)."
            )

        val conn = usbManager.openDevice(device)
            ?: throw FastbootTransportException("USB bağlantısı açılamadı. Kabloyu veya OTG adaptörünü kontrol edin.", isDisconnected = true)

        if (!conn.claimInterface(targetPair.intf, true)) {
            conn.close()
            throw FastbootTransportException("Fastboot USB arayüzü sahiplenilemedi (claimInterface başarısız).")
        }

        connection = conn
        claimedInterface = targetPair.intf
        endpointIn = targetPair.inEndpoint
        endpointOut = targetPair.outEndpoint
    }

    override fun write(data: ByteArray, offset: Int, length: Int, timeoutMs: Int): Int {
        val conn = connection ?: throw FastbootTransportException("USB bağlantısı kapalı.", isDisconnected = true)
        val outEp = endpointOut ?: throw FastbootTransportException("Bulk OUT endpoint bulunamadı.")
        if (offset < 0 || length < 0 || offset + length > data.size) {
            throw FastbootTransportException("Geçersiz USB yazma aralığı (offset=$offset, length=$length, size=${data.size}).")
        }
        if (length == 0) return 0

        val chunk = if (offset == 0 && length == data.size) data else data.copyOfRange(offset, offset + length)
        val transferred = conn.bulkTransfer(outEp, chunk, chunk.size, timeoutMs)
        if (transferred < 0) {
            throw FastbootTransportException(
                "USB yazma hatası veya zaman aşımı (bulkTransfer=$transferred).",
                isDisconnected = true
            )
        }
        return transferred
    }

    override fun read(buffer: ByteArray, timeoutMs: Int): Int {
        val conn = connection ?: throw FastbootTransportException("USB bağlantısı kapalı.", isDisconnected = true)
        val inEp = endpointIn ?: throw FastbootTransportException("Bulk IN endpoint bulunamadı.")

        val transferred = conn.bulkTransfer(inEp, buffer, buffer.size, timeoutMs)
        if (transferred < 0) {
            throw FastbootTransportException(
                "USB okuma hatası veya zaman aşımı (bulkTransfer=$transferred).",
                isDisconnected = true
            )
        }
        return transferred
    }

    override fun close() {
        val conn = connection
        val intf = claimedInterface
        if (conn != null && intf != null) {
            runCatching { conn.releaseInterface(intf) }
        }
        runCatching { conn?.close() }
        connection = null
        claimedInterface = null
        endpointIn = null
        endpointOut = null
    }

    private data class EndpointBundle(
        val intf: UsbInterface,
        val inEndpoint: UsbEndpoint,
        val outEndpoint: UsbEndpoint
    )

    private fun findFastbootInterfaceAndEndpoints(
        usbDevice: UsbDevice,
        preferredId: Int?
    ): EndpointBundle? {
        val indices = (0 until usbDevice.interfaceCount).sortedByDescending { idx ->
            val intf = usbDevice.getInterface(idx)
            when {
                preferredId != null && intf.id == preferredId -> 3
                intf.interfaceClass == 0xFF && intf.interfaceSubclass == 0x42 && intf.interfaceProtocol == 0x03 -> 2
                else -> 0
            }
        }

        for (idx in indices) {
            val intf = usbDevice.getInterface(idx)
            if (intf.interfaceClass != 0xFF || intf.interfaceSubclass != 0x42 || intf.interfaceProtocol != 0x03) {
                continue
            }
            var inEp: UsbEndpoint? = null
            var outEp: UsbEndpoint? = null
            for (e in 0 until intf.endpointCount) {
                val ep = intf.getEndpoint(e)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (ep.direction == UsbConstants.USB_DIR_IN) inEp = ep
                    if (ep.direction == UsbConstants.USB_DIR_OUT) outEp = ep
                }
            }
            if (inEp != null && outEp != null) {
                return EndpointBundle(intf, inEp, outEp)
            }
        }
        return null
    }
}
