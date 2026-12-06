package com.bloodrakestudios.omniport

import android.hardware.usb.*
import dev.mobile.dadb.AdbKeyPair
import dev.mobile.dadb.Dadb
import okio.Buffer
import okio.Sink
import okio.Source
import okio.Timeout
import java.io.File
import java.io.IOException

class UsbAdbTransport(
    private val usbManager: UsbManager,
    private val device: UsbDevice,
    private val keyDir: File
) {
    private var connection: UsbDeviceConnection? = null
    private var adbInterface: UsbInterface? = null
    private var endpointIn: UsbEndpoint? = null
    private var endpointOut: UsbEndpoint? = null

    companion object {
        private const val ADB_CLASS = 255
        private const val ADB_SUBCLASS = 66
        private const val ADB_PROTOCOL = 1
    }

    fun connect(): Dadb {
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            if (intf.interfaceClass == ADB_CLASS &&
                intf.interfaceSubclass == ADB_SUBCLASS &&
                intf.interfaceProtocol == ADB_PROTOCOL
            ) {
                adbInterface = intf
                break
            }
        }

        val targetIntf = adbInterface
            ?: throw IOException("No ADB Interface found. Ensure USB Debugging is ON on target device.")

        for (i in 0 until targetIntf.endpointCount) {
            val ep = targetIntf.getEndpoint(i)
            if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                if (ep.direction == UsbConstants.USB_DIR_IN) endpointIn = ep
                else if (ep.direction == UsbConstants.USB_DIR_OUT) endpointOut = ep
            }
        }

        val epIn = endpointIn ?: throw IOException("Missing USB Bulk IN endpoint")
        val epOut = endpointOut ?: throw IOException("Missing USB Bulk OUT endpoint")

        val conn = usbManager.openDevice(device)
            ?: throw IOException("Failed to open USB Device Connection")

        if (!conn.claimInterface(targetIntf, true)) {
            conn.close()
            throw IOException("Could not claim ADB USB interface")
        }
        connection = conn

        val privKey = File(keyDir, "adbkey")
        val pubKey = File(keyDir, "adbkey.pub")
        if (!privKey.exists() || !pubKey.exists()) {
            AdbKeyPair.generate(privKey, pubKey)
        }
        val keyPair = AdbKeyPair.read(privKey, pubKey)

        val usbSource = object : Source {
            private val readBuffer = ByteArray(epIn.maxPacketSize)
            override fun read(sink: Buffer, byteCount: Long): Long {
                val bytesRead = conn.bulkTransfer(epIn, readBuffer, readBuffer.size, 0)
                if (bytesRead < 0) throw IOException("USB Bulk Read Error ($bytesRead)")
                sink.write(readBuffer, 0, bytesRead)
                return bytesRead.toLong()
            }
            override fun timeout(): Timeout = Timeout.NONE
            override fun close() { disconnect() }
        }

        val usbSink = object : Sink {
            override fun write(source: Buffer, byteCount: Long) {
                var remaining = byteCount
                while (remaining > 0) {
                    val chunkSize = minOf(remaining, epOut.maxPacketSize.toLong()).toInt()
                    val chunk = source.readByteArray(chunkSize.toLong())
                    val sent = conn.bulkTransfer(epOut, chunk, chunk.size, 5000)
                    if (sent < 0) throw IOException("USB Bulk Write Error ($sent)")
                    remaining -= sent
                }
            }
            override fun flush() {}
            override fun timeout(): Timeout = Timeout.NONE
            override fun close() { disconnect() }
        }

        return Dadb.create(usbSource, usbSink, keyPair)
    }

    fun disconnect() {
        try {
            adbInterface?.let { connection?.releaseInterface(it) }
            connection?.close()
        } catch (_: Exception) {}
        connection = null
    }
}
