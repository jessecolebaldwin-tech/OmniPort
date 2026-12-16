package com.bloodrakestudios.omniport

import android.app.PendingIntent
import android.content.*
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bloodrakestudios.omniport.databinding.ActivityMainBinding
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

// ROOTMIND_BUILD_RECHECK: keep the CI compile pointed at the corrected navigation source.
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var usbManager: UsbManager
    private var transport: UsbAdbTransport? = null
    private var activeDadb: Dadb? = null

    private val ACTION_USB_PERMISSION = "com.bloodrakestudios.omniport.USB_PERMISSION"

    private val apkPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { installApkToTarget(it) }
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    getUsbDevice(intent)?.let { requestOrConnect(it) }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    teardownConnection()
                    binding.txtStatus.text = "Target disconnected."
                }
                ACTION_USB_PERMISSION -> {
                    if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                        getUsbDevice(intent)?.let { startAdbSession(it) }
                    } else {
                        binding.txtStatus.text = "USB Host permission denied."
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager

        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(ACTION_USB_PERMISSION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(usbReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(usbReceiver, filter)
        }

        binding.btnScan.setOnClickListener { scanAndConnect() }
        binding.btnAiControl.setOnClickListener {
            startActivity(Intent(this, AiControlCenterActivity::class.java))
        }

        binding.btnHiddenMenu.setOnClickListener {
            runRemoteCommand("am start -n com.sec.android.app.hwmoduletest/.HwModuleTest")
        }

        binding.btnUsbSettings.setOnClickListener {
            runRemoteCommand("am start -n com.sec.android.app.servicemodeapp/.SecKeyStringBroadcast -a android.provider.Telephony.SECRET_CODE -d android_secret_code://0808")
        }

        binding.btnSideload.setOnClickListener {
            if (activeDadb == null) {
                Toast.makeText(this, "Connect a target device first", Toast.LENGTH_SHORT).show()
            } else {
                apkPicker.launch("application/vnd.android.package-archive")
            }
        }

        scanAndConnect()
    }

    private fun scanAndConnect() {
        val device = usbManager.deviceList.values.firstOrNull()
        if (device == null) {
            binding.txtStatus.text = "Waiting for OTG connection..."
            return
        }
        requestOrConnect(device)
    }

    private fun requestOrConnect(device: UsbDevice) {
        if (!usbManager.hasPermission(device)) {
            binding.txtStatus.text = "Requesting USB Host access..."
            val pi = PendingIntent.getBroadcast(
                this, 0, Intent(ACTION_USB_PERMISSION), PendingIntent.FLAG_MUTABLE
            )
            usbManager.requestPermission(device, pi)
        } else {
            startAdbSession(device)
        }
    }

    private fun startAdbSession(device: UsbDevice) {
        binding.txtStatus.text = "Handshaking ADB... (Check target screen for RSA prompt)"

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                teardownConnection()
                val newTransport = UsbAdbTransport(usbManager, device, filesDir)
                val dadb = newTransport.connect()

                transport = newTransport
                activeDadb = dadb

                val manufacturer = dadb.shell("getprop ro.product.manufacturer").output.trim()
                val model = dadb.shell("getprop ro.product.model").output.trim()
                val serial = dadb.shell("getprop ro.serialno").output.trim()
                val androidVer = dadb.shell("getprop ro.build.version.release").output.trim()
                val knoxBit = dadb.shell("getprop ro.boot.warranty_bit").output.trim().ifEmpty { "N/A" }

                val rawImeiParcel = dadb.shell("service call iphonesubinfo 1").output
                val parsedImei = parseImeiFromParcel(rawImeiParcel)

                withContext(Dispatchers.Main) {
                    binding.txtStatus.text = "ONLINE // $manufacturer $model (Android $androidVer)"
                    binding.txtModel.text = "Model: $manufacturer $model"
                    binding.txtSerial.text = "Serial: $serial"
                    binding.txtImei.text = "IMEI: $parsedImei"
                    binding.txtKnox.text = "Knox Bit: $knoxBit"
                    logConsole("ADB Bridge authenticated. Telemetry synced.")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.txtStatus.text = "Connection Error: ${e.message}"
                    logConsole("ERR: ${e.message}")
                }
            }
        }
    }

    private fun parseImeiFromParcel(rawOutput: String): String {
        val sb = StringBuilder()
        val regex = Regex("'([^']*)'")
        for (match in regex.findAll(rawOutput)) {
            sb.append(match.groupValues[1].replace(".", ""))
        }
        val cleaned = sb.toString().trim()
        return if (cleaned.length >= 14) cleaned else "Restricted / Dual-SIM Slot 2 ($cleaned)"
    }

    private fun runRemoteCommand(cmd: String) {
        val dadb = activeDadb ?: run {
            Toast.makeText(this, "No active ADB session", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = dadb.shell(cmd)
                withContext(Dispatchers.Main) {
                    logConsole("$ $cmd\n${res.output.trim()}")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    logConsole("CMD Failed: ${e.message}")
                }
            }
        }
    }

    private fun installApkToTarget(uri: Uri) {
        val dadb = activeDadb ?: return
        binding.txtStatus.text = "Streaming APK over OTG..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val tempApk = File(cacheDir, "staged_payload.apk")
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempApk).use { output -> input.copyTo(output) }
                }

                dadb.install(tempApk)
                tempApk.delete()

                withContext(Dispatchers.Main) {
                    binding.txtStatus.text = "ONLINE // APK Installed Successfully"
                    logConsole("SUCCESS: Pushed & installed APK to target device.")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.txtStatus.text = "ONLINE // Install Failed"
                    logConsole("INSTALL ERR: ${e.message}")
                }
            }
        }
    }

    private fun logConsole(msg: String) {
        val current = binding.txtConsole.text.toString()
        binding.txtConsole.text = "$current\n> $msg"
    }

    private fun teardownConnection() {
        try { activeDadb?.close() } catch (_: Exception) {}
        transport?.disconnect()
        activeDadb = null
        transport = null
    }

    private fun getUsbDevice(intent: Intent): UsbDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(usbReceiver)
        teardownConnection()
    }
}
