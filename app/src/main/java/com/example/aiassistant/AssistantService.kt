package com.example.aiassistant

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class AssistantService : AccessibilityService() {

    private lateinit var wm: WindowManager
    private lateinit var button: TextView
    private lateinit var params: WindowManager.LayoutParams
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var alwaysOn = false
    private var listening = false
    private var busy = false
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var agent: PhoneAgent

    override fun onServiceConnected() {
        super.onServiceConnected()
        AppLauncher.load(this)
        agent = PhoneAgent(this)
        tts = TextToSpeech(this) { }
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

    private fun toast(s: String) {
        handler.post { Toast.makeText(this, s, Toast.LENGTH_SHORT).show() }
    }

    private fun speak(s: String) {
        if (s.isBlank()) return
        val bn = s.any { it in '\u0980'..'\u09FF' }
        tts?.language = if (bn) Locale("bn", "BD") else Locale.US
        tts?.speak(s, TextToSpeech.QUEUE_FLUSH, null, "say")
    }

    private fun toggle() {
        if (alwaysOn) {
            alwaysOn = false
            handler.removeCallbacksAndMessages(null)
            recognizer?.cancel()
            listening = false
            button.text = "🎤"
            toast("শোনা বন্ধ")
        } else {
            alwaysOn = true
            toast("শোনা চালু, বলো")
            startListening()
        }
    }

    private fun scheduleNext(delayMs: Long) {
        listening = false
        if (alwaysOn) {
            button.text = if (busy) "⏳" else "🎧"
            handler.postDelayed({ if (alwaysOn) startListening() }, delayMs)
        } else {
            button.text = "🎤"
        }
    }

    private fun startListening() {
        if (listening || !alwaysOn) return
        if (busy) {
            scheduleNext(1000)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("ভয়েস সার্ভিস নেই")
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
                    if (text != null) runCommand(text)
                    scheduleNext(1500)
                }

                override fun onError(error: Int) {
                    val delay = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1500L else 600L
                    if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        alwaysOn = false
                        toast("মাইকের অনুমতি দাও")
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
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 700L)
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 700L)

        listening = true
        button.text = "🎧"
        recognizer?.startListening(intent)
    }

    private fun runCommand(command: String) {
        val key = getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getString("api_key", "")?.trim().orEmpty()

        if (key.isEmpty()) {
            val msg = AppLauncher.open(this, command)
            toast("$command → $msg")
            return
        }

        busy = true
        toast("বুঝছি: $command")
        Thread {
            val history = ArrayList<String>()
            var lastSay = ""
            try {
                for (step in 1..12) {
                    if (!alwaysOn) break
                    Thread.sleep(if (step == 1) 300 else 1200)
                    val screen = agent.readScreen()
                    val r = GeminiClient.nextStep(key, command, screen, history) ?: break
                    val action = r.optString("action")
                    val target = r.optString("target")
                    val text = r.optString("text")
                    val say = r.optString("say")
                    if (say.isNotBlank()) lastSay = say

                    var ok = true
                    when (action) {
                        "open_app" -> {
                            val m = AppLauncher.open(this, "open $target")
                            ok = m.startsWith("খুলছি")
                            Thread.sleep(1500)
                        }
                        "tap" -> ok = agent.tap(target)
                        "type" -> ok = agent.type(target, text)
                        "scroll_down" -> ok = agent.scroll(true)
                        "scroll_up" -> ok = agent.scroll(false)
                        "back" -> ok = agent.back()
                        "home" -> ok = agent.home()
                        "done", "cannot" -> {
                            speak(if (say.isNotBlank()) say else lastSay)
                            if (action == "cannot") toast(say)
                            break
                        }
                        else -> break
                    }
                    history.add("$step. $action $target $text -> " + (if (ok) "ok" else "failed"))
                }
            } catch (e: Exception) {
                toast("সমস্যা হয়েছে")
            }
            busy = false
        }.start()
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
        tts?.shutdown()
        super.onDestroy()
    }
}
