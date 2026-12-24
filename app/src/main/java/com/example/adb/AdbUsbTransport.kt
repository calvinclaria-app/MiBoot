package com.example.adb

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import java.io.Closeable
import java.io.IOException

interface AdbTransport : Closeable {
    val isOpen: Boolean
    val description: String

    @Throws(IOException::class)
    fun writeMessage(message: AdbMessage, timeoutMs: Int = DEFAULT_TIMEOUT_MS)

    @Throws(IOException::class)
    fun readMessage(timeoutMs: Int = DEFAULT_TIMEOUT_MS): AdbMessage

    companion object {
        const val DEFAULT_TIMEOUT_MS = 5_000
    }
}

/**
 * Real Android USB Host bulk transport targeting ADB interfaces (class=0xFF, subclass=0x42, protocol=0x01).
 * Separated cleanly from Fastboot UsbBulkTransport (protocol=0x03).
 * Status: DONANIMDA DOĞRULANMADI.
 */
class AdbUsbTransport(
    private val usbManager: UsbManager,
    private val device: UsbDevice
) : AdbTransport {

    private var connection: UsbDeviceConnection? = null
    private var claimedInterface: UsbInterface? = null
    private var endpointIn: UsbEndpoint? = null
    private var endpointOut: UsbEndpoint? = null

    override val isOpen: Boolean
        get() = connection != null && endpointIn != null && endpointOut != null

    override val description: String
        get() = "${device.deviceName} (VID=0x%04X PID=0x%04X)".format(device.vendorId, device.productId)

    @Throws(IOException::class)
    fun open() {
        if (!usbManager.hasPermission(device)) {
            throw IOException("ADB için Android USB izni onaylanmadı.")
        }
        val bundle = findAdbInterface(device)
            ?: throw IOException("Cihazda uygun ADB Bulk IN/OUT arayüzü bulunamadı (0xFF/0x42/0x01).")

        val conn = usbManager.openDevice(device)
            ?: throw IOException("USB bağlantısı açılamadı. OTG kablosunu kontrol edin.")

        if (!conn.claimInterface(bundle.intf, true)) {
            conn.close()
            throw IOException("ADB USB arayüzü sahiplenilemedi (claimInterface başarısız).")
        }

        connection = conn
        claimedInterface = bundle.intf
        endpointIn = bundle.inEp
        endpointOut = bundle.outEp
    }

    override fun writeMessage(message: AdbMessage, timeoutMs: Int) {
        val conn = connection ?: throw IOException("ADB USB bağlantısı kapalı.")
        val outEp = endpointOut ?: throw IOException("ADB Bulk OUT endpoint bulunamadı.")
        val header = message.encodeHeader()
        writeFully(conn, outEp, header, timeoutMs)
        if (message.payload.isNotEmpty()) {
            writeFully(conn, outEp, message.payload, timeoutMs)
        }
    }

    override fun readMessage(timeoutMs: Int): AdbMessage {
        val conn = connection ?: throw IOException("ADB USB bağlantısı kapalı.")
        val inEp = endpointIn ?: throw IOException("ADB Bulk IN endpoint bulunamadı.")
        val headerBytes = readFully(conn, inEp, AdbMessage.HEADER_SIZE_BYTES, timeoutMs)
        val header = AdbMessage.decodeHeader(headerBytes)
        val payload = if (header.dataLength > 0) {
            readFully(conn, inEp, header.dataLength, timeoutMs)
        } else {
            ByteArray(0)
        }
        if (!AdbMessage.verifyChecksum(payload, header.dataCheck)) {
            throw IOException("ADB payload sağlama toplamı (checksum) doğrulanamadı.")
        }
        return AdbMessage(header.command, header.arg0, header.arg1, payload)
    }

    private fun writeFully(conn: UsbDeviceConnection, ep: UsbEndpoint, data: ByteArray, timeoutMs: Int) {
        var offset = 0
        while (offset < data.size) {
            val chunk = if (offset == 0) data else data.copyOfRange(offset, data.size)
            val written = conn.bulkTransfer(ep, chunk, chunk.size, timeoutMs)
            if (written <= 0) {
                throw IOException("ADB USB yazma başarısız veya bağlantı koptu ($written).")
            }
            offset += written
        }
    }

    private fun readFully(conn: UsbDeviceConnection, ep: UsbEndpoint, totalBytes: Int, timeoutMs: Int): ByteArray {
        val out = ByteArray(totalBytes)
        var offset = 0
        while (offset < totalBytes) {
            val remaining = totalBytes - offset
            val temp = ByteArray(minOf(remaining, 16 * 1024))
            val read = conn.bulkTransfer(ep, temp, temp.size, timeoutMs)
            if (read <= 0) {
                throw IOException("ADB USB okuma zaman aşımı veya kopma ($read).")
            }
            System.arraycopy(temp, 0, out, offset, read)
            offset += read
        }
        return out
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
        val inEp: UsbEndpoint,
        val outEp: UsbEndpoint
    )

    private fun findAdbInterface(device: UsbDevice): EndpointBundle? {
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            if (intf.interfaceClass != 0xFF || intf.interfaceSubclass != 0x42 || intf.interfaceProtocol != 0x01) {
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
