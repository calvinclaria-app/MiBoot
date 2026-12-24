package com.example.fastboot

import java.io.Closeable

/**
 * Abstraction over USB bulk IN/OUT transport so FastbootProtocol can be
 * thoroughly unit-tested with a fake transport while using real UsbBulkTransport on hardware.
 */
interface FastbootTransport : Closeable {
    val isOpen: Boolean
    val description: String

    @Throws(FastbootTransportException::class)
    fun write(data: ByteArray, offset: Int = 0, length: Int = data.size, timeoutMs: Int = DEFAULT_TIMEOUT_MS): Int

    @Throws(FastbootTransportException::class)
    fun read(buffer: ByteArray, timeoutMs: Int = DEFAULT_TIMEOUT_MS): Int

    companion object {
        const val DEFAULT_TIMEOUT_MS = 5_000
    }
}

class FastbootTransportException(
    message: String,
    val isDisconnected: Boolean = false,
    cause: Throwable? = null
) : Exception(message, cause)
