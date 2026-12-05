package com.example.aiassistant

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    private lateinit var resultText: TextView
    private lateinit var langButton: Button

    private fun prefs() = getSharedPreferences("settings", Context.MODE_PRIVATE)

    private fun lang(): String = prefs().getString("lang", "en-US") ?: "en-US"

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
        talkButton.text = "🎤 কথা বলো (শুধু অ্যাপ খোলা)"
        talkButton.setOnClickListener { startListening() }

        resultText = TextView(this)
        resultText.text = "বলো: open YouTube"
        resultText.textSize = 16f
        resultText.setPadding(0, 24, 0, 24)

        langButton = Button(this)
        langButton.text = langLabel()
        langButton.setOnClickListener {
            val next = if (lang() == "bn-BD") "en-US" else "bn-BD"
            prefs().edit().putString("lang", next).apply()
            langButton.text = langLabel()
        }

        val keyLabel = TextView(this)
        keyLabel.text = "Gemini API key (এটা দিলে পুরো ফোন চালাবে):"
        keyLabel.setPadding(0, 24, 0, 0)

        val keyInput = EditText(this)
        keyInput.hint = "এখানে key বসাও"
        keyInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        keyInput.setText(prefs().getString("api_key", ""))

        val saveButton = Button(this)
        saveButton.text = "Key সেভ করো"
        saveButton.setOnClickListener {
            prefs().edit().putString("api_key", keyInput.text.toString().trim()).apply()
            Toast.makeText(this, "সেভ হয়েছে", Toast.LENGTH_SHORT).show()
        }

        val info = TextView(this)
        info.text = "অন্য অ্যাপে থেকে ব্যবহার করতে নিচের বাটনে গিয়ে AI Assistant চালু করো। তখন স্ক্রিনে ভাসমান 🎤 আসবে। চাপলে 🎧 হবে, তখন যা বলবে তাই করবে।"
        info.setPadding(0, 24, 0, 16)

        val accessButton = Button(this)
        accessButton.text = "Accessibility সেটিংস খোলো"
        accessButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        layout.addView(title)
        layout.addView(keyLabel)
        layout.addView(keyInput)
        layout.addView(saveButton)
        layout.addView(info)
        layout.addView(accessButton)
        layout.addView(langButton)
        layout.addView(talkButton)
        layout.addView(resultText)

        val scroll = ScrollView(this)
        scroll.addView(layout)
        setContentView(scroll)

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
