package com.example.aiassistant

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var resultText: TextView

    private val apps = listOf(
        listOf("টিকটক", "tiktok", "টিক টক") to "com.zhiliaoapp.musically",
        listOf("ইউটিউব", "youtube", "ইউ টিউব") to "com.google.android.youtube",
        listOf("ফেসবুক", "facebook") to "com.facebook.katana",
        listOf("মেসেঞ্জার", "messenger") to "com.facebook.orca",
        listOf("হোয়াটসঅ্যাপ", "whatsapp", "হোয়াটস অ্যাপ") to "com.whatsapp",
        listOf("ক্রোম", "chrome", "ব্রাউজার") to "com.android.chrome",
        listOf("ক্যামেরা", "camera") to "android.media.action.STILL_IMAGE_CAMERA",
        listOf("সেটিংস", "settings") to "settings",
        listOf("ইনস্টাগ্রাম", "instagram") to "com.instagram.android",
        listOf("টেলিগ্রাম", "telegram") to "org.telegram.messenger"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(48, 96, 48, 48)

        val title = TextView(this)
        title.text = "AI Assistant"
        title.textSize = 24f

        val talkButton = Button(this)
        talkButton.text = "🎤 কথা বলো"
        talkButton.textSize = 22f
        talkButton.setOnClickListener { startListening() }

        resultText = TextView(this)
        resultText.text = "বলো: টিকটক খোলো, ইউটিউব খোলো..."
        resultText.textSize = 18f
        resultText.setPadding(0, 32, 0, 32)

        val keyInput = EditText(this)
        keyInput.hint = "API key (পরে লাগবে)"
        keyInput.setText(prefs.getString("api_key", ""))

        val saveButton = Button(this)
        saveButton.text = "Key সেভ করো"
        saveButton.setOnClickListener {
            prefs.edit().putString("api_key", keyInput.text.toString().trim()).apply()
            Toast.makeText(this, "সেভ হয়েছে", Toast.LENGTH_SHORT).show()
        }

        val accessButton = Button(this)
        accessButton.text = "Accessibility সেটিংস খোলো"
        accessButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        layout.addView(title)
        layout.addView(talkButton)
        layout.addView(resultText)
        layout.addView(keyInput)
        layout.addView(saveButton)
        layout.addView(accessButton)
        setContentView(layout)

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "বলো...")
        try {
            startActivityForResult(intent, 100)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "এই ফোনে ভয়েস সার্ভিস পাওয়া যায়নি", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (spoken != null) {
                resultText.text = "তুমি বললে: $spoken"
                handleCommand(spoken.lowercase(Locale.ROOT))
            }
        }
    }

    private fun handleCommand(command: String) {
        for ((names, target) in apps) {
            if (names.any { command.contains(it) }) {
                openTarget(target)
                return
            }
        }
        resultText.text = resultText.text.toString() + "\n\nএই কমান্ড এখনো বুঝি না।"
    }

    private fun openTarget(target: String) {
        try {
            val intent = when (target) {
                "settings" -> Intent(Settings.ACTION_SETTINGS)
                "android.media.action.STILL_IMAGE_CAMERA" -> Intent(target)
                else -> packageManager.getLaunchIntentForPackage(target)
            }
            if (intent == null) {
                resultText.text = resultText.text.toString() + "\n\nঅ্যাপটা এই ফোনে ইনস্টল নেই।"
                return
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: Exception) {
            resultText.text = resultText.text.toString() + "\n\nখুলতে পারিনি।"
        }
    }
}
