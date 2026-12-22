package com.ellery.finder

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** Types text into the box that has the cursor in Meta apps. Nothing is read or sent. */
class AutoType : AccessibilityService() {
    override fun onServiceConnected() { me = this }
    override fun onUnbind(i: android.content.Intent?): Boolean { me = null; return super.onUnbind(i) }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    private fun editable(n: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (n == null) return null
        if (n.isEditable && n.isVisibleToUser) return n
        for (i in 0 until n.childCount) editable(n.getChild(i))?.let { return it }
        return null
    }
    fun type(text: String): Boolean {
        val box = findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable } ?: editable(rootInActiveWindow) ?: return false
        val b = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) }
        return box.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)
    }
    companion object { var me: AutoType? = null }
}
