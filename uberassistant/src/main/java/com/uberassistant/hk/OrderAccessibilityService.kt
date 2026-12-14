package com.uberassistant.hk

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import java.util.Locale

class OrderAccessibilityService : AccessibilityService() {
    private var overlay: TextView? = null
    private var lastText = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        ensureOverlay()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString()?.lowercase(Locale.ROOT) ?: return
        if (!pkg.contains("uber")) return
        val root = rootInActiveWindow ?: event.source ?: return
        val parts = mutableListOf<String>()
        collectText(root, parts)
        val joined = parts.distinct().joinToString(" · ")
        if (joined.isBlank() || joined == lastText) return
        lastText = joined
        val parsed = OrderParser.parse(joined)
        if (parsed.hasOrderSignal) {
            ensureOverlay()
            overlay?.text = parsed.toDisplayText()
            overlay?.visibility = android.view.View.VISIBLE
        } else {
            overlay?.visibility = android.view.View.GONE
        }
    }

    private fun collectText(node: AccessibilityNodeInfo, out: MutableList<String>) {
        node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(out::add)
        node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(out::add)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { child ->
                collectText(child, out)
                child.recycle()
            }
        }
    }

    private fun ensureOverlay() {
        if (overlay != null || !android.provider.Settings.canDrawOverlays(this)) return
        val view = TextView(this).apply {
            text = "等待 Uber 訂單…"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setTypeface(typeface, Typeface.BOLD)
            setPadding(22, 16, 22, 16)
            setBackgroundColor(0xEE14202B.toInt())
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 36
        }
        try {
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(view, params)
            overlay = view
        } catch (_: Exception) { }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        overlay?.let {
            try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } catch (_: Exception) {}
        }
        overlay = null
        super.onDestroy()
    }
}

private data class ParsedOrder(
    val tripMinutes: String?,
    val pickupMinutes: String?,
    val pickupDistance: String?,
    val direction: String?,
    val bonus: String?,
    val hasOrderSignal: Boolean
) {
    fun toDisplayText(): String = buildString {
        append("Uber 訂單分析")
        append("\n行程：").append(tripMinutes ?: "未讀到")
        append("    接客：").append(pickupMinutes ?: "未讀到")
        if (pickupDistance != null) append("（").append(pickupDistance).append("）")
        append("\n方向：").append(direction ?: "未讀到")
        append("\n加成：").append(bonus ?: "未讀到")
        append("\n基本車費：未能從目前畫面確認")
    }
}

private object OrderParser {
    private val trip = Regex("(\\d+)\\s*分鐘的行程|行程.{0,8}(\\d+)\\s*分鐘")
    private val pickup = Regex("(\\d+)\\s*分鐘\\s*\\(([^)]*)\\)\\s*後到達")
    private val directions = listOf("東北", "東南", "西北", "西南", "東", "南", "西", "北")
    private val bonus = Regex("\\+\\s*(HK\\$\\s*[0-9,]+(?:\\.[0-9]{1,2})?)")

    fun parse(text: String): ParsedOrder {
        val t = trip.find(text)
        val p = pickup.find(text)
        val d = directions.firstOrNull { text.contains(it) }
        val b = bonus.find(text)?.groupValues?.getOrNull(1)
        val signal = t != null || p != null || d != null || text.contains("Comfort") || text.contains("Uber X")
        return ParsedOrder(
            tripMinutes = t?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }?.let { "$it 分鐘" },
            pickupMinutes = p?.groupValues?.getOrNull(1)?.let { "$it 分鐘" },
            pickupDistance = p?.groupValues?.getOrNull(2),
            direction = d,
            bonus = b,
            hasOrderSignal = signal
        )
    }
}
