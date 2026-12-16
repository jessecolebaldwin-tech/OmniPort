package com.bloodrakestudios.omniport

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bloodrakestudios.omniport.rootmind.ai.AiMessage
import com.bloodrakestudios.omniport.rootmind.ai.AiProviderKind
import com.bloodrakestudios.omniport.rootmind.ai.AiRequest
import com.bloodrakestudios.omniport.rootmind.ai.AiRoutingMode
import com.bloodrakestudios.omniport.rootmind.ai.AiRoutingPolicy
import com.bloodrakestudios.omniport.rootmind.ai.AndroidKeystoreSecretProvider
import com.bloodrakestudios.omniport.rootmind.ai.CloudChatCompletionsProvider
import com.bloodrakestudios.omniport.rootmind.ai.CloudEndpointConfig
import com.bloodrakestudios.omniport.rootmind.ai.HybridAiRouter
import com.bloodrakestudios.omniport.rootmind.ai.LiteRtLocalModelRuntime
import com.bloodrakestudios.omniport.rootmind.ai.LocalAiProvider
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class AiControlCenterActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("rootmind_ai", MODE_PRIVATE) }
    private val secrets by lazy { AndroidKeystoreSecretProvider(this) }
    private val ink = 0xFFF1F5F9.toInt()
    private val muted = 0xFF94A3B8.toInt()
    private val accent = 0xFF38BDF8.toInt()
    private val panel = 0xFF111827.toInt()
    private var localRuntime: LiteRtLocalModelRuntime? = null
    private lateinit var localStatus: TextView
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var prompt: EditText
    private lateinit var routing: Spinner
    private lateinit var endpoint: EditText
    private lateinit var model: EditText
    private lateinit var apiKey: EditText

    private val modelPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { importLocalModel(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "ROOT//MIND · AI CONTROL"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 28)
            setBackgroundColor(0xFF090D16.toInt())
        }
        val scroll = ScrollView(this).apply { addView(root) }

        root.label("ROOT//MIND", 25, accent, true)
        root.label("AI CONTROL CENTER", 13, muted, true)
        root.label("Connect on-device intelligence and cloud providers.", 14, ink)
        root.cardTitle("01  INTELLIGENCE ROUTING")
        root.label("Cloud use always requires approval for each request.", 13, muted)
        val modes = listOf("Local only", "Cloud only", "Local first, cloud fallback", "Ask before cloud")
        routing = Spinner(this).apply {
            adapter = ArrayAdapter(this@AiControlCenterActivity, android.R.layout.simple_spinner_dropdown_item, modes)
            setSelection(prefs.getInt("routing_mode", 2).coerceIn(modes.indices))
        }
        root.addView(routing, matchWidth())

        root.cardTitle("02  LOCAL MODEL · LITERT-LM")
        localStatus = root.statusLine("LOCAL RUNTIME", currentModelStatus())
        root.label("Choose a .litertlm model file. It is copied into ROOT//MIND's private storage and runs on-device. A small Qwen 0.6B model is a reasonable first test; model files can be hundreds of MB.", 13, muted)
        root.actionButton("IMPORT LOCAL MODEL FILE") { modelPicker.launch(arrayOf("*/*")) }

        root.cardTitle("03  CLOUD PROVIDER · OPENAI-COMPATIBLE")
        endpoint = root.field("HTTPS base URL (example: https://api.openai.com/v1)", prefs.getString("endpoint", "") ?: "")
        model = root.field("Model identifier (provider-specific)", prefs.getString("model", "") ?: "")
        apiKey = root.field("API key (encrypted with Android Keystore)", "")
        apiKey.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        root.label("Your API key is encrypted on this device using Android Keystore. Do not paste it into chat. Use a provider's HTTPS API base URL and a model name supported by that provider.", 12, muted)
        root.actionButton("SAVE PROVIDER SETTINGS") { saveSettings() }

        root.cardTitle("04  LIVE AI CHAT")
        transcript = TextView(this).apply {
            text = "ROOT//MIND ready. Load a local model or configure a cloud provider to begin."
            textSize = 14f; setTextColor(ink); setPadding(14, 14, 14, 14); setBackgroundColor(panel)
        }
        root.addView(transcript, matchWidth())
        prompt = root.field("Message ROOT//MIND…", "")
        root.actionButton("SEND MESSAGE") { sendMessage() }

        root.cardTitle("05  SAFETY")
        root.statusLine("CLOUD CONSENT", "Fresh approval per request")
        root.statusLine("CREDENTIAL STORAGE", "Android Keystore encryption")
        root.statusLine("PLUGIN EXECUTION", "Not yet connected to chat")
        root.statusLine("EMERGENCY STOP", "Not yet wired to execution")
        status = TextView(this).apply {
            text = "Provider settings stay on this device. Requests are sent only after you press Send and approve cloud use when needed."
            setTextColor(muted); textSize = 12f; setPadding(0, 14, 0, 0)
        }
        root.addView(status)
        setContentView(scroll)
    }

    private fun importLocalModel(uri: Uri) {
        status.text = "Importing local model… Large files may take several minutes."
        lifecycleScope.launch {
            try {
                val target = withContext(Dispatchers.IO) {
                    val file = File(filesDir, "rootmind-model.litertlm")
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(file).use { output -> input.copyTo(output) }
                    } ?: error("Could not open the selected model file.")
                    require(file.length() > 1024L * 1024L) { "The selected file is too small to be a language model." }
                    file
                }
                val runtime = LiteRtLocalModelRuntime(target, cacheDir)
                status.text = "Loading local model. First startup can take a while…"
                withContext(Dispatchers.IO) { runtime.initialize() }
                localRuntime?.close()
                localRuntime = runtime
                localStatus.text = "READY · ${target.length() / (1024 * 1024)} MB · CPU"
                status.text = "Local model loaded. Local requests can now run without internet."
            } catch (e: Exception) {
                status.text = "Local model error: ${e.message}"
            }
        }
    }

    private fun saveSettings() {
        val url = endpoint.text.toString().trim()
        val modelName = model.text.toString().trim()
        if (url.isNotBlank() && !url.startsWith("https://")) {
            status.text = "Cloud endpoint must start with https://"
            return
        }
        prefs.edit()
            .putInt("routing_mode", routing.selectedItemPosition)
            .putString("endpoint", url)
            .putString("model", modelName)
            .apply()
        val key = apiKey.text.toString()
        try {
            if (key.isNotBlank()) secrets.saveCloudApiKey(key)
            apiKey.setText("")
            status.text = "Settings saved. API key encrypted in Android Keystore."
        } catch (e: Exception) {
            status.text = "Could not save credential: ${e.message}"
        }
    }

    private fun sendMessage() {
        val text = prompt.text.toString().trim()
        if (text.isBlank()) { status.text = "Enter a message first."; return }
        saveSettingsIfValid() ?: return
        val mode = AiRoutingMode.values()[routing.selectedItemPosition.coerceIn(0, AiRoutingMode.values().lastIndex)]
        val cloudMayBeNeeded = mode != AiRoutingMode.LOCAL_ONLY
        val run = { consent: Boolean ->
            prompt.setText("")
            transcript.append("\n\nYOU: $text\nROOT//MIND: thinking…")
            status.text = "Routing request…"
            lifecycleScope.launch {
                try {
                    val endpointConfig = CloudEndpointConfig(
                        baseUrl = endpoint.text.toString().trim(),
                        model = model.text.toString().trim(),
                        allowCloud = true
                    )
                    val cloud = CloudChatCompletionsProvider(endpointConfig, secrets)
                    val local = localRuntime?.let { LocalAiProvider(it, "LiteRT-LM local model") }
                    val router = HybridAiRouter(local, cloud)
                    val response = withContext(Dispatchers.IO) {
                        router.generate(
                            AiRequest(listOf(AiMessage("user", text))),
                            AiRoutingPolicy(mode = mode, cloudConsentForThisRequest = consent)
                        )
                    }
                    transcript.append("\n\n[${response.provider.name} · ${response.model}]\n${response.text}")
                    status.text = "Reply received from ${response.provider.name.lowercase()} provider."
                } catch (e: Exception) {
                    transcript.append("\n\n[Request failed]\n${e.message}")
                    status.text = "AI request failed: ${e.message}"
                }
            }
        }
        if (cloudMayBeNeeded) {
            AlertDialog.Builder(this)
                .setTitle("Allow cloud AI for this request?")
                .setMessage("If local inference is unavailable or cloud routing is selected, this message will be sent to the configured provider. It may be processed under that provider's privacy policy.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Allow once") { _, _ -> run(true) }
                .show()
        } else run(false)
    }

    private fun saveSettingsIfValid(): Boolean? {
        val url = endpoint.text.toString().trim()
        if (url.isNotBlank() && !url.startsWith("https://")) {
            status.text = "Cloud endpoint must use HTTPS."
            return null
        }
        prefs.edit().putInt("routing_mode", routing.selectedItemPosition)
            .putString("endpoint", url).putString("model", model.text.toString().trim()).apply()
        val key = apiKey.text.toString()
        if (key.isNotBlank()) {
            try { secrets.saveCloudApiKey(key); apiKey.setText("") }
            catch (e: Exception) { status.text = "Credential error: ${e.message}"; return null }
        }
        return true
    }

    private fun currentModelStatus(): String =
        if (File(filesDir, "rootmind-model.litertlm").exists()) "MODEL FILE IMPORTED · LOAD AFTER OPEN" else "No model selected"

    override fun onDestroy() {
        localRuntime?.close()
        localRuntime = null
        super.onDestroy()
    }

    private fun LinearLayout.label(value: String, size: Int, color: Int, bold: Boolean = false) {
        addView(TextView(this@AiControlCenterActivity).apply {
            text = value; textSize = size.toFloat(); setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 5, 0, 5)
        })
    }

    private fun LinearLayout.cardTitle(value: String) {
        addView(TextView(this@AiControlCenterActivity).apply {
            text = value; textSize = 14f; setTextColor(accent); setPadding(0, 22, 0, 8)
        })
    }

    private fun LinearLayout.statusLine(key: String, value: String): TextView {
        val result = TextView(this@AiControlCenterActivity).apply {
            text = "$key     $value"; textSize = 12f; setTextColor(ink)
            setPadding(14, 12, 14, 12); setBackgroundColor(panel)
        }
        addView(result, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 5 })
        return result
    }

    private fun LinearLayout.field(hintText: String, initial: String): EditText {
        val edit = EditText(this@AiControlCenterActivity).apply {
            hint = hintText; setText(initial); setTextColor(ink); setHintTextColor(muted)
            textSize = 14f; singleLine = true; setPadding(12, 8, 12, 8); setBackgroundColor(panel)
        }
        addView(edit, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
        return edit
    }

    private fun LinearLayout.actionButton(label: String, action: () -> Unit) {
        addView(Button(this@AiControlCenterActivity).apply {
            text = label; setOnClickListener { action() }
        }, matchWidth())
    }

    private fun matchWidth() = LinearLayout.LayoutParams(-1, -2)
}
