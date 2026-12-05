package com.example.aiassistant

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(48, 96, 48, 48)

        val title = TextView(this)
        title.text = "AI Assistant"
        title.textSize = 24f

        val keyInput = EditText(this)
        keyInput.hint = "এখানে API key বসাও"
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
        layout.addView(keyInput)
        layout.addView(saveButton)
        layout.addView(accessButton)
        setContentView(layout)
    }
}
