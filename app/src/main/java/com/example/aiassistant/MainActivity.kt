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
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var resultText: TextView

    private val fillerWords = listOf(
        "ওপেন", "খোলো", "খুলো", "চালু", "করো", "কর", "দাও", "অ্যাপ", "এপ", "টা", "টি",
        "open", "launch", "start", "app", "please"
    )

    private val banglaToEnglish = mapOf(
        "ফ্রী ফায়ার" to "free fire",
        "ফ্রি ফায়ার" to "free fire",
        "টিকটক" to "tiktok",
        "টিক টক" to "tiktok",
        "ইউটিউব" to "youtube",
        "ইউ টিউব" to "youtube",
        "ফেসবুক" to "facebook",
        "মেসেঞ্জার" to "messenger",
        "হোয়াটসঅ্যাপ" to "whatsapp",
        "হোয়াটস অ্যাপ" to "whatsapp",
        "ইনস্টাগ্রাম" to "instagram",
        "টেলিগ্রাম" to "telegram",
        "ক্রোম" to "chrome",
        "ক্যামেরা" to "camera",
        "সেটিংস" to "settings",
        "গ্যালারি" to "gallery",
        "গ্যালারী" to "gallery",
        "গুগল" to "google",
        "জিমেইল" to "gmail",
        "ম্যাপ" to "maps",
        "ম্যাপস" to "maps",
        "ক্যালকুলেটর" to "calculator",
        "ঘড়ি" to "clock",
        "ফোন" to "phone",
        "মেসেজ" to "messages",
        "পাবজি" to "pubg",
        "বিকাশ" to "bkash",
        "নগদ" to "nagad",
        "স্পটিফাই" to "spotify",
        "নেটফ্লিক্স" to "netflix",
        "ইমো" to "imo",
        "লাইকি" to "likee",
        "স্ন্যাপচ্যাট" to "snapchat",
        "টুইটার" to "twitter",
        "ডিসকর্ড" to "discord"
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
        resultText.text = "যেকোনো অ্যাপের নাম বলো, যেমন: ফ্রী ফায়ার ওপেন"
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
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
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
                handleCommand(spoken)
            }
        }
    }

    private fun cleanName(command: String): String {
        var name = command.lowercase(Locale.ROOT)
        for ((bn, en) in banglaToEnglish) {
            name = name.replace(bn, en)
        }
        for (w in fillerWords) {
            name = name.replace(w, " ")
        }
        return name.replace(Regex("\\s+"), " ").trim()
    }

    private fun normalize(s: String): String {
        return s.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9\\u0980-\\u09FF]"), "")
    }

    private fun handleCommand(command: String) {
        val wanted = cleanName(command)
        if (wanted.isEmpty()) {
            resultText.text = resultText.text.toString() + "\n\nঅ্যাপের নাম বুঝতে পারিনি।"
            return
        }

        if (wanted == "settings") {
            startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val installed = packageManager.queryIntentActivities(launcherIntent, 0)

        val wantedNorm = normalize(wanted)
        var bestPackage: String? = null
        var bestLabel = ""
        var bestScore = 0

        for (info in installed) {
            val label = info.loadLabel(packageManager).toString()
            val labelNorm = normalize(label)
            if (labelNorm.isEmpty()) continue

            var score = 0
            if (labelNorm == wantedNorm) {
                score = 100
            } else if (labelNorm.contains(wantedNorm) || wantedNorm.contains(labelNorm)) {
                score = 60 + minOf(labelNorm.length, wantedNorm.length)
            } else {
                val words = wanted.split(" ").filter { it.length > 1 }
                val hits = words.count { labelNorm.contains(normalize(it)) }
                if (hits > 0) score = 20 + hits * 10
            }

            if (score > bestScore) {
                bestScore = score
                bestPackage = info.activityInfo.packageName
                bestLabel = label
            }
        }

        if (bestPackage != null && bestScore >= 30) {
            val launch = packageManager.getLaunchIntentForPackage(bestPackage)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                resultText.text = resultText.text.toString() + "\n\nখুলছি: $bestLabel"
                startActivity(launch)
                return
            }
        }
        resultText.text = resultText.text.toString() + "\n\n\"$wanted\" নামে কোনো অ্যাপ খুঁজে পাইনি।"
    }
}
