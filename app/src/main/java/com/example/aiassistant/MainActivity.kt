package com.example.aiassistant

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    private lateinit var resultText: TextView
    private lateinit var langButton: Button

    private fun lang(): String =
        getSharedPreferences("settings", Context.MODE_PRIVATE).getString("lang", "en-US") ?: "en-US"

    private fun langLabel(): String =
        if (lang() == "bn-BD") "ভাষা: বাংলা (চাপলে ইংরেজি হবে)" else "Language: English (tap for Bangla)"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
        resultText.text = "বলো: open YouTube"
        resultText.textSize = 18f
        resultText.setPadding(0, 32, 0, 32)

        langButton = Button(this)
        langButton.text = langLabel()
        langButton.setOnClickListener {
            val next = if (lang() == "bn-BD") "en-US" else "bn-BD"
            getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("lang", next).apply()
            langButton.text = langLabel()
        }

        val info = TextView(this)
        info.text = "ইউটিউব বা অন্য অ্যাপে থেকেও ব্যবহার করতে নিচের বাটনে গিয়ে AI Assistant চালু করো। তখন স্ক্রিনে ভাসমান 🎤 বাটন আসবে।"
        info.setPadding(0, 32, 0, 16)

        val accessButton = Button(this)
        accessButton.text = "Accessibility সেটিংস খোলো"
        accessButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        layout.addView(title)
        layout.addView(talkButton)
        layout.addView(resultText)
        layout.addView(langButton)
        layout.addView(info)
        layout.addView(accessButton)
        setContentView(layout)

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }
        AppLauncher.load(this)
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang())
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
                val msg = AppLauncher.open(this, spoken)
                resultText.text = "তুমি বললে: $spoken\n\n$msg"
            }
        }
    }
}
