package com.example.aiassistant

import android.content.Context
import android.content.Intent
import android.provider.Settings
import java.util.Locale

object AppLauncher {

    private data class Entry(val label: String, val norm: String, val pkg: String)

    @Volatile
    private var apps: List<Entry> = emptyList()

    private val fillers = setOf(
        "ওপেন", "খোলো", "খুলো", "চালু", "করো", "কর", "দাও", "অ্যাপ", "এপ", "টা", "টি",
        "open", "launch", "start", "app", "please", "the"
    )

    private val banglaToEnglish = mapOf(
        "ফ্রী ফায়ার" to "free fire",
        "ফ্রি ফায়ার" to "free fire",
        "মাই রবি" to "my robi",
        "টিকটক" to "tiktok",
        "টিক টক" to "tiktok",
        "ইউটিউব" to "youtube",
        "ইউ টিউব" to "youtube",
        "ফেসবুক" to "facebook",
        "মেসেঞ্জার" to "messenger",
        "হোয়াটসঅ্যাপ" to "whatsapp",
        "ইনস্টাগ্রাম" to "instagram",
        "টেলিগ্রাম" to "telegram",
        "ক্রোম" to "chrome",
        "ক্যামেরা" to "camera",
        "সেটিংস" to "settings",
        "গ্যালারি" to "gallery",
        "গুগল" to "google",
        "জিমেইল" to "gmail",
        "ম্যাপ" to "maps",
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
        "স্ন্যাপচ্যাট" to "snapchat",
        "ডিসকর্ড" to "discord"
    )

    fun load(context: Context) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pm = context.packageManager
        apps = pm.queryIntentActivities(intent, 0).map {
            val label = it.loadLabel(pm).toString()
            Entry(label, normalize(label), it.activityInfo.packageName)
        }
    }

    private fun normalize(s: String): String =
        s.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9\\u0980-\\u09FF]"), "")

    private fun cleanName(command: String): String {
        var name = command.lowercase(Locale.ROOT)
        for ((bn, en) in banglaToEnglish) name = name.replace(bn, en)
        return name.split(" ").filter { it.isNotBlank() && it !in fillers }.joinToString(" ")
    }

    private fun findBest(wanted: String): Entry? {
        val wantedNorm = normalize(wanted)
        val words = wanted.split(" ").filter { it.length > 1 }
        var best: Entry? = null
        var bestScore = 0
        for (e in apps) {
            if (e.norm.isEmpty()) continue
            var score = 0
            if (e.norm == wantedNorm) {
                score = 100
            } else if (e.norm.contains(wantedNorm) || wantedNorm.contains(e.norm)) {
                score = 60 + minOf(e.norm.length, wantedNorm.length)
            } else {
                val hits = words.count { e.norm.contains(normalize(it)) }
                if (hits > 0) score = 20 + hits * 10
            }
            if (score > bestScore) {
                bestScore = score
                best = e
            }
        }
        return if (bestScore >= 30) best else null
    }

    fun open(context: Context, command: String): String {
        val wanted = cleanName(command)
        if (wanted.isEmpty()) return "অ্যাপের নাম বুঝতে পারিনি"

        if (wanted == "settings") {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return "খুলছি: Settings"
        }

        if (apps.isEmpty()) load(context)
        var match = findBest(wanted)
        if (match == null) {
            load(context)
            match = findBest(wanted)
        }
        if (match == null) return "\"$wanted\" নামে অ্যাপ পাইনি"

        val launch = context.packageManager.getLaunchIntentForPackage(match.pkg)
            ?: return "${match.label} খুলতে পারিনি"
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        return "খুলছি: ${match.label}"
    }
}
