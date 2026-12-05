package com.example.aiassistant

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import android.widget.Toast

class AssistantService : AccessibilityService() {

    private lateinit var wm: WindowManager
    private lateinit var button: TextView
    private lateinit var params: WindowManager.LayoutParams
    private var recognizer: SpeechRecognizer? = null
    private var alwaysOn = false
    private var listening = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        AppLauncher.load(this)
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        button = TextView(this)
        button.text = "🎤"
        button.textSize = 26f
        button.gravity = Gravity.CENTER
        button.setPadding(28, 20, 28, 20)
        val bg = GradientDrawable()
        bg.shape = GradientDrawable.OVAL
        bg.setColor(Color.parseColor("#CC1565C0"))
        button.background = bg

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 0
        params.y = 400

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        button.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (Math.abs(dx) > 15 || Math.abs(dy) > 15) moved = true
                    if (moved) {
                        params.x = startX + dx
                        params.y = startY + dy
                        wm.updateViewLayout(button, params)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggle()
                }
            }
            true
        }

        wm.addView(button, params)
    }

    private fun toggle() {
        if (alwaysOn) {
            alwaysOn = false
            handler.removeCallbacksAndMessages(null)
            recognizer?.cancel()
            listening = false
            button.text = "🎤"
            Toast.makeText(this, "শোনা বন্ধ", Toast.LENGTH_SHORT).show()
        } else {
            alwaysOn = true
            Toast.makeText(this, "শোনা চালু, বলো", Toast.LENGTH_SHORT).show()
            startListening()
        }
    }

    private fun scheduleNext(delayMs: Long) {
        listening = false
        if (alwaysOn) {
            button.text = "🎧"
            handler.postDelayed({ if (alwaysOn) startListening() }, delayMs)
        } else {
            button.text = "🎤"
        }
    }

    private fun startListening() {
        if (listening || !alwaysOn) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "ভয়েস সার্ভিস নেই", Toast.LENGTH_LONG).show()
            alwaysOn = false
            button.text = "🎤"
            return
        }
        val lang = getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getString("lang", "en-US") ?: "en-US"

        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (text != null) {
                        val msg = AppLauncher.open(this@AssistantService, text)
                        Toast.makeText(this@AssistantService, "$text → $msg", Toast.LENGTH_SHORT).show()
                    }
                    scheduleNext(1500)
                }

                override fun onError(error: Int) {
                    // কিছু শোনা না গেলে চুপচাপ আবার শোনা শুরু
                    val delay = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1500L else 600L
                    if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        alwaysOn = false
                        Toast.makeText(this@AssistantService, "মাইকের অনুমতি দাও", Toast.LENGTH_LONG).show()
                    }
                    scheduleNext(delay)
                }

                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 600L)
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 600L)

        listening = true
        button.text = "🎧"
        recognizer?.startListening(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        alwaysOn = false
        handler.removeCallbacksAndMessages(null)
        try {
            wm.removeView(button)
        } catch (e: Exception) {
        }
        recognizer?.destroy()
        super.onDestroy()
    }
}
