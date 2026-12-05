package com.example.aiassistant

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo

class PhoneAgent(private val service: AccessibilityService) {

    private var nodes: List<AccessibilityNodeInfo> = emptyList()

    fun readScreen(): String {
        val root = service.rootInActiveWindow ?: return "(screen not readable)"
        val list = ArrayList<AccessibilityNodeInfo>()
        val sb = StringBuilder()
        sb.append("App: ").append(root.packageName).append("\n")
        walk(root, list, sb)
        nodes = list
        return sb.toString().take(6000)
    }

    private fun walk(n: AccessibilityNodeInfo, list: ArrayList<AccessibilityNodeInfo>, sb: StringBuilder) {
        if (list.size > 80) return
        val text = n.text?.toString()?.trim().orEmpty()
        val desc = n.contentDescription?.toString()?.trim().orEmpty()
        val useful = n.isVisibleToUser &&
                (n.isClickable || n.isEditable || n.isScrollable || text.isNotEmpty() || desc.isNotEmpty())
        if (useful && (n.isClickable || n.isEditable || text.isNotEmpty() || desc.isNotEmpty())) {
            val idx = list.size
            list.add(n)
            val kind = when {
                n.isEditable -> "textbox"
                n.isClickable -> "button"
                else -> "label"
            }
            val label = if (text.isNotEmpty()) text else desc
            sb.append("[").append(idx).append("] ").append(kind)
            if (label.isNotEmpty()) sb.append(": ").append(label.take(60))
            sb.append("\n")
        }
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            walk(c, list, sb)
        }
    }

    private fun nodeAt(target: String?): AccessibilityNodeInfo? {
        val i = target?.trim()?.toIntOrNull() ?: return null
        return nodes.getOrNull(i)
    }

    fun tap(target: String?): Boolean {
        val n = nodeAt(target) ?: return false
        var cur: AccessibilityNodeInfo? = n
        var hops = 0
        while (cur != null && hops < 6) {
            if (cur.isClickable && cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            cur = cur.parent
            hops++
        }
        val r = Rect()
        n.getBoundsInScreen(r)
        return tapXY(r.centerX().toFloat(), r.centerY().toFloat())
    }

    fun type(target: String?, text: String?): Boolean {
        val n = nodeAt(target) ?: return false
        n.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text ?: "")
        return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun scroll(down: Boolean): Boolean {
        val dm = service.resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()
        val p = Path()
        if (down) {
            p.moveTo(w / 2, h * 0.7f)
            p.lineTo(w / 2, h * 0.3f)
        } else {
            p.moveTo(w / 2, h * 0.3f)
            p.lineTo(w / 2, h * 0.7f)
        }
        return gesture(p, 300)
    }

    private fun tapXY(x: Float, y: Float): Boolean {
        val p = Path()
        p.moveTo(x, y)
        return gesture(p, 60)
    }

    private fun gesture(p: Path, duration: Long): Boolean {
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, duration))
            .build()
        return service.dispatchGesture(g, null, null)
    }

    fun back() = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)

    fun home() = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
}
