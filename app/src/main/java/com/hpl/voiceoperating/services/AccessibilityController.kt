package com.hpl.voiceoperating.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.hpl.voiceoperating.models.ScrollDir
import com.hpl.voiceoperating.utils.TextUtils

/** Acts only when the user gives a command. It records and uploads nothing. */
class AccessibilityController : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    fun scroll(dir: ScrollDir): Boolean {
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels.toFloat()
        val h = metrics.heightPixels.toFloat()
        val path = Path()
        // "Scroll down" shows what is below, so the finger moves up.
        when (dir) {
            ScrollDir.DOWN -> { path.moveTo(w / 2, h * 0.75f); path.lineTo(w / 2, h * 0.3f) }
            ScrollDir.UP -> { path.moveTo(w / 2, h * 0.3f); path.lineTo(w / 2, h * 0.75f) }
            ScrollDir.RIGHT -> { path.moveTo(w * 0.85f, h / 2); path.lineTo(w * 0.15f, h / 2) }
            ScrollDir.LEFT -> { path.moveTo(w * 0.15f, h / 2); path.lineTo(w * 0.85f, h / 2) }
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun nodes(): List<AccessibilityNodeInfo> {
        val out = mutableListOf<AccessibilityNodeInfo>()
        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 40 || out.size > 600) return
            if (node.isVisibleToUser) out.add(node)
            for (i in 0 until node.childCount) walk(node.getChild(i), depth + 1)
        }
        walk(rootInActiveWindow, 0)
        return out
    }

    private fun label(node: AccessibilityNodeInfo): String =
        (node.text ?: node.contentDescription)?.toString().orEmpty()

    /** True when something on screen is clearly named like [spoken]. */
    fun hasLabel(spoken: String): Boolean =
        nodes().any { label(it).isNotBlank() && TextUtils.matchScore(spoken, label(it)) >= 95 }

    fun click(spoken: String): Boolean {
        var node: AccessibilityNodeInfo? =
            TextUtils.best(spoken, nodes().filter { label(it).isNotBlank() }) { label(it) }
        while (node != null && !node.isClickable) node = node.parent
        return node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
    }

    fun typeText(text: String): Boolean {
        val field = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        if (field.isPassword) return false
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun readScreen(): String = nodes()
        .filter { !it.isPassword }
        .map { label(it).trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString(". ")
        .take(900)

    companion object {
        var instance: AccessibilityController? = null
            private set
    }
}
