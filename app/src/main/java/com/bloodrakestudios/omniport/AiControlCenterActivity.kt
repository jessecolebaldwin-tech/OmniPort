package com.bloodrakestudios.omniport

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bloodrakestudios.omniport.rootmind.ai.AiRoutingMode

class AiControlCenterActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("rootmind_ai", MODE_PRIVATE) }
    private val ink = 0xFFF1F5F9.toInt()
    private val muted = 0xFF94A3B8.toInt()
    private val accent = 0xFF38BDF8.toInt()
    private val panel = 0xFF111827.toInt()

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
        root.label("Provider routing and connection preferences", 14, ink)
        root.cardTitle("01  INTELLIGENCE ROUTING")
        root.label("Choose how requests should be routed. Cloud requests still require explicit consent for that request.", 13, muted)
        val modes = AiRoutingMode.values().map {
            when (it) {
                AiRoutingMode.LOCAL_ONLY -> "Local only"
                AiRoutingMode.CLOUD_ONLY -> "Cloud only"
                AiRoutingMode.LOCAL_FIRST -> "Local first, cloud fallback"
                AiRoutingMode.ASK_BEFORE_CLOUD -> "Ask before cloud"
            }
        }
        val routing = Spinner(this).apply {
            adapter = ArrayAdapter(this@AiControlCenterActivity, android.R.layout.simple_spinner_dropdown_item, modes)
            setSelection(prefs.getInt("routing_mode", 2).coerceIn(modes.indices))
        }
        root.addView(routing, matchWidth())

        root.cardTitle("02  LOCAL MODEL")
        root.statusLine("LOCAL RUNTIME", "Not connected")
        root.label("The app has a local-model adapter interface, but no inference runtime or model is installed yet.", 13, muted)

        root.cardTitle("03  CLOUD PROVIDER")
        val endpoint = root.field("HTTPS base URL", prefs.getString("endpoint", "") ?: "")
        val model = root.field("Model identifier", prefs.getString("model", "") ?: "")
        root.label("API credentials are not collected or stored here yet. A secure Android Keystore-backed credential flow must be connected before cloud calls can run.", 13, muted)

        root.cardTitle("04  PLUGINS")
        root.statusLine("PLUGIN RUNTIME", "Registry foundation only")
        root.label("No user-installed plugins are active. Third-party code is not loaded by this screen. Each plugin will need scoped capability grants and a verified isolation boundary.", 13, muted)

        root.cardTitle("05  AUTONOMY & SAFETY")
        root.statusLine("AUTHORITY", "Permission broker foundation")
        root.label("Skill progression does not grant Android permissions. High-impact actions require fresh approval. Critical actions are never autonomous.", 13, muted)
        root.statusLine("CLOUD PRIVACY", "Per-request consent required")
        root.statusLine("EMERGENCY STOP", "Not yet wired to execution")

        val save = Button(this).apply {
            text = "SAVE AI PREFERENCES"
            setOnClickListener {
                val selected = routing.selectedItemPosition.coerceIn(0, AiRoutingMode.values().lastIndex)
                prefs.edit()
                    .putInt("routing_mode", selected)
                    .putString("endpoint", endpoint.text.toString().trim())
                    .putString("model", model.text.toString().trim())
                    .apply()
                status.text = "Preferences saved on this device. Provider runtime is not connected yet."
            }
        }
        root.addView(save, matchWidth())
        status = TextView(this).apply {
            text = "Changes are local preferences only. No AI request has been sent."
            setTextColor(muted)
            textSize = 12f
            setPadding(0, 14, 0, 0)
        }
        root.addView(status)
        setContentView(scroll)
    }

    private lateinit var status: TextView

    private fun LinearLayout.label(value: String, size: Int, color: Int, bold: Boolean = false) {
        addView(TextView(this@AiControlCenterActivity).apply {
            text = value; textSize = size.toFloat(); setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 5, 0, 5)
        })
    }

    private fun LinearLayout.cardTitle(value: String) {
        addView(TextView(this@AiControlCenterActivity).apply {
            text = value; textSize = 14f; setTextColor(accent)
            setPadding(0, 22, 0, 8)
        })
    }

    private fun LinearLayout.statusLine(key: String, value: String) {
        addView(LinearLayout(this@AiControlCenterActivity).apply {
            orientation = HORIZONTAL
            setPadding(14, 12, 14, 12)
            setBackgroundColor(panel)
            addView(TextView(this@AiControlCenterActivity).apply {
                text = key; textSize = 12f; setTextColor(muted)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(TextView(this@AiControlCenterActivity).apply {
                text = value; textSize = 12f; setTextColor(ink)
            })
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 5 })
    }

    private fun LinearLayout.field(hintText: String, initial: String): EditText {
        val edit = EditText(this@AiControlCenterActivity).apply {
            hint = hintText; setText(initial); setTextColor(ink); setHintTextColor(muted)
            textSize = 14f; singleLine = true
            setPadding(12, 8, 12, 8)
            setBackgroundColor(panel)
        }
        addView(edit, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
        return edit
    }

    private fun matchWidth() = LinearLayout.LayoutParams(-1, -2)
}
