package com.uberassistant.hk

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36, 28, 36, 28)
            setBackgroundColor(0xFF101820.toInt())
        }
        val title = TextView(this).apply {
            text = "Uber Driver Assistant"
            textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val desc = TextView(this).apply {
            text = "V1 測試版\n讀取訂單卡可見文字：行程分鐘、接客分鐘、方向及加成。\n不會修改 Uber 原版程式或虛構基本車費。"
            textSize = 17f
            setTextColor(0xFFD7E2EA.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 24)
        }
        val overlay = Button(this).apply {
            text = "1. 開啟懸浮窗權限"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                }
            }
        }
        val accessibility = Button(this).apply {
            text = "2. 開啟訂單畫面讀取服務"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val note = TextView(this).apply {
            text = "完成兩項設定後，返回 Uber Driver。出現訂單卡時，Assistant 會嘗試讀取畫面文字。"
            textSize = 14f
            setTextColor(0xFF9FB0BE.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 0)
        }
        root.addView(title)
        root.addView(desc)
        root.addView(overlay)
        root.addView(accessibility)
        root.addView(note)
        setContentView(root)
    }
}
