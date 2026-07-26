package com.floatingpaste

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

class PasteAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        clearCachedFocus()
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_FOCUSED,
            AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED -> {
                event.source?.let { cacheFocusedInput(it) }
            }
        }
    }

    override fun onInterrupt() = Unit

    private fun cacheFocusedInput(node: AccessibilityNodeInfo) {
        if (!isInputNode(node)) return

        clearCachedFocus()
        lastFocusedPackage = node.packageName?.toString()
        lastFocusedClassName = node.className?.toString()
        node.getBoundsInScreen(lastFocusedBounds)
        lastFocusedNode = AccessibilityNodeInfo.obtain(node)
    }

    private fun clearCachedFocus() {
        lastFocusedNode?.recycle()
        lastFocusedNode = null
        lastFocusedPackage = null
        lastFocusedClassName = null
        lastFocusedBounds.setEmpty()
    }

    companion object {
        @Volatile
        private var instance: PasteAccessibilityService? = null

        @Volatile
        private var lastFocusedNode: AccessibilityNodeInfo? = null

        @Volatile
        private var lastFocusedPackage: String? = null

        @Volatile
        private var lastFocusedClassName: String? = null

        private val lastFocusedBounds = Rect()

        private const val MAX_ATTEMPTS = 4
        private const val RETRY_DELAY_MS = 100L

        fun isEnabled(): Boolean = instance != null

        fun pasteText(context: Context, text: String): Boolean {
            val service = instance ?: return false

            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("floating_paste", text))

            repeat(MAX_ATTEMPTS) { attempt ->
                if (attempt > 0) {
                    Thread.sleep(RETRY_DELAY_MS)
                }

                val target = service.findBestInputTarget() ?: return@repeat
                if (service.performPaste(target, text)) {
                    return true
                }
            }

            return false
        }

        private fun isInputNode(node: AccessibilityNodeInfo): Boolean {
            if (node.isEditable) return true

            val className = node.className?.toString().orEmpty()
            if (className.contains("EditText", ignoreCase = true)) return true

            if (node.isFocusable && supportsTextInput(node)) return true

            return false
        }

        private fun supportsTextInput(node: AccessibilityNodeInfo): Boolean {
            val actions = node.actionList ?: return false
            return actions.any {
                it.id == AccessibilityNodeInfo.ACTION_SET_TEXT ||
                    it.id == AccessibilityNodeInfo.ACTION_PASTE
            }
        }
    }

    private fun findBestInputTarget(): AccessibilityNodeInfo? {
        findCachedNode()?.let { return it }

        windows?.forEach { window ->
            if (window.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) return@forEach
            val root = window.root ?: return@forEach
            root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.let { focused ->
                if (isInputNode(focused)) return focused
            }
        }

        windows?.forEach { window ->
            if (window.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) return@forEach
            val root = window.root ?: return@forEach
            findFocusedInputRecursive(root)?.let { return it }
        }

        windows?.forEach { window ->
            if (window.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) return@forEach
            val root = window.root ?: return@forEach
            findAnyInputRecursive(root)?.let { return it }
        }

        rootInActiveWindow?.let { root ->
            root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.let { focused ->
                if (isInputNode(focused)) return focused
            }
            findFocusedInputRecursive(root)?.let { return it }
            findAnyInputRecursive(root)?.let { return it }
        }

        return null
    }

    private fun findCachedNode(): AccessibilityNodeInfo? {
        val cached = lastFocusedNode ?: return null
        val bounds = lastFocusedBounds
        if (bounds.isEmpty) return null

        windows?.forEach { window ->
            if (window.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) return@forEach
            val root = window.root ?: return@forEach
            findNodeMatchingCache(root, bounds)?.let { return it }
        }

        if (cached.refresh() && isInputNode(cached)) {
            return AccessibilityNodeInfo.obtain(cached)
        }

        return null
    }

    private fun findNodeMatchingCache(
        node: AccessibilityNodeInfo,
        bounds: Rect
    ): AccessibilityNodeInfo? {
        if (isInputNode(node)) {
            val nodeBounds = Rect()
            node.getBoundsInScreen(nodeBounds)
            if (Rect.intersects(nodeBounds, bounds) || bounds.contains(nodeBounds)) {
                val classMatches = lastFocusedClassName == null ||
                    node.className?.toString() == lastFocusedClassName
                val packageMatches = lastFocusedPackage == null ||
                    node.packageName?.toString() == lastFocusedPackage
                if (classMatches && packageMatches) {
                    return AccessibilityNodeInfo.obtain(node)
                }
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findNodeMatchingCache(child, bounds)
            if (found != null) return found
        }

        return null
    }

    private fun findFocusedInputRecursive(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (isInputNode(node) && node.isFocused) return node

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findFocusedInputRecursive(child)
            if (found != null) return found
        }

        return null
    }

    private fun findAnyInputRecursive(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (isInputNode(node)) return node

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findAnyInputRecursive(child)
            if (found != null) return found
        }

        return null
    }

    private fun performPaste(node: AccessibilityNodeInfo, text: String): Boolean {
        node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)

        if (node.performAction(AccessibilityNodeInfo.ACTION_PASTE)) {
            return true
        }

        val existing = node.text?.toString().orEmpty()
        val selectionStart = node.textSelectionStart
        val selectionEnd = node.textSelectionEnd

        val newText = when {
            selectionStart >= 0 && selectionEnd >= 0 && selectionStart <= existing.length -> {
                existing.substring(0, selectionStart) + text + existing.substring(selectionEnd)
            }
            existing.isEmpty() -> text
            else -> existing + text
        }

        val args = Bundle().apply {
            putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                newText
            )
        }

        if (node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            return true
        }

        return node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
    }
}
