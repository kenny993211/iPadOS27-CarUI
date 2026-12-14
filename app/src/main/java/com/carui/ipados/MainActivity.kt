package com.carui.ipados

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.*
import android.graphics.drawable.Drawable
import android.provider.Settings
import android.media.AudioManager
import android.accessibilityservice.AccessibilityService
import android.view.*
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class MainActivity : Activity() {
    private val audio by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private fun changeVolume(up: Boolean) {
        val stream = AudioManager.STREAM_MUSIC
        val before = audio.getStreamVolume(stream)
        val max = audio.getStreamMaxVolume(stream)
        val target = (before + if (up) 1 else -1).coerceIn(0, max)
        try {
            audio.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI or AudioManager.FLAG_PLAY_SOUND)
        } catch (_: Exception) {
            try {
                audio.adjustStreamVolume(stream,
                    if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI)
            } catch (_: Exception) {}
        }
        val after = audio.getStreamVolume(stream)
        val message = when {
            audio.isVolumeFixed -> "車機回報：音量由系統／MCU 固定控制"
            after != before -> "媒體音量 $after/$max"
            else -> "媒體音量未變 ($after/$max)，需要檢查車機音量介面"
        }
        Toast.makeText(this, (if (up) "音量＋  " else "音量－  ") + message, Toast.LENGTH_SHORT).show()
    }
    private fun goHome() {
        // Stay inside this launcher; do not hand off to the factory HOME app.
        homeCanvas?.let {
            it.showHome()
            it.invalidate()
        }
    }
    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "車機未提供無障礙設定入口，請使用系統設定", Toast.LENGTH_LONG).show()
            try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) {}
        }
    }

    private fun goBack() {
        // Accessibility service is now enabled on the user's head unit:
        // perform a true system-wide Back first, with an in-app fallback.
        val performed = BackAccessibilityService.performBack()
        if (!performed) {
            val canvas = homeCanvas
            if (canvas != null) {
                canvas.showHome()
                canvas.invalidate()
            }
            Toast.makeText(this, "系統返回服務未連線，已返回主畫面", Toast.LENGTH_SHORT).show()
        }
    }
    private var homeCanvas: HomeCanvas? = null

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        homeCanvas?.showHome()
        homeCanvas?.invalidate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        homeCanvas = HomeCanvas()
        setContentView(homeCanvas)
    }

    private data class AppEntry(val title: String, val packageName: String, val icon: Drawable)

    private fun loadApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val raw = info.loadLabel(packageManager)?.toString() ?: pkg
                AppEntry(localize(raw, pkg), pkg, info.loadIcon(packageManager))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.title.lowercase(Locale.ROOT) }
    }

    private fun localize(raw: String, pkg: String): String {
        val s = (raw + " " + pkg).lowercase(Locale.ROOT)
        return when {
            "google maps" in s || "maps" in s || "地圖" in raw -> "地圖"
            "spotify" in s || "music" in s || "音樂" in raw -> "音樂"
            "bluetooth" in s || "藍牙" in raw -> "藍牙"
            "radio" in s || "收音機" in raw -> "收音機"
            "camera" in s || "相機" in raw -> "相機"
            "calendar" in s || "日曆" in raw -> "日曆"
            "file" in s || "檔案" in raw -> "檔案管理"
            "setting" in s || "設定" in raw -> "設定"
            "phone" in s || "電話" in raw || "dialer" in s -> "電話"
            "photo" in s || "gallery" in s || "相簿" in raw -> "相簿"
            "carlink" in s || "car link" in s -> "車機互聯"
            else -> raw
        }
    }

    inner class HomeCanvas : View(this@MainActivity) {
        private val apps = loadApps()
        private var page = 0
        private var downX = 0f
        private var downY = 0f
        private var controlCenter = false
        private val pages = maxOf(1, (apps.size + 11) / 12)
        private val hk = Locale("zh", "HK")

        private fun paint(color: Int, size: Float = 24f, bold: Boolean = false): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = size
                typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            }

        private fun rounded(c: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, color: Int, alpha: Int = 255) {
            val p = paint(color).apply { this.alpha = alpha }
            c.drawRoundRect(x, y, x + w, y + h, r, r, p)
            val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.2f
                this.color = Color.WHITE
                this.alpha = (alpha * 0.34f).toInt().coerceIn(18, 92)
            }
            c.drawRoundRect(x + 1f, y + 1f, x + w - 1f, y + h - 1f, r, r, edge)
            val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(x, y, x, y + h * 0.55f,
                    intArrayOf(0x24FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            }
            c.drawRoundRect(x + 3f, y + 3f, x + w - 3f, y + h * 0.55f, r - 3f, r - 3f, sheen)
        }

        private fun label(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = Color.WHITE, bold: Boolean = false) {
            c.drawText(s, x, y, paint(color, size, bold))
        }

        fun showHome() {
            page = 0
            controlCenter = false
        }

        private fun launch(app: AppEntry) {
            try {
                val i = packageManager.getLaunchIntentForPackage(app.packageName)
                if (i != null) startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                else Toast.makeText(context, "呢個程式暫時未能開啟", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "無法開啟「${app.title}」", Toast.LENGTH_SHORT).show()
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val c = canvas
            c.save()
            c.scale(width / 2000f, height / 1200f)

            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, 2000f, 1200f,
                    intArrayOf(Color.rgb(13, 20, 47), Color.rgb(37, 49, 91),
                        Color.rgb(88, 65, 116), Color.rgb(24, 37, 72)),
                    floatArrayOf(0f, 0.38f, 0.72f, 1f), Shader.TileMode.CLAMP)
            }
            c.drawRect(0f, 0f, 2000f, 1200f, bg)
            val aurora = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(1530f, 180f, 980f,
                    intArrayOf(0xA46CA8FF.toInt(), 0x446C8DFF, 0x006C8DFF),
                    floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP)
            }
            c.drawRect(0f, 0f, 2000f, 1200f, aurora)
            val violet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(300f, 1040f, 880f,
                    intArrayOf(0x775B78D8, 0x005B78D8), null, Shader.TileMode.CLAMP)
            }
            c.drawRect(0f, 0f, 2000f, 1200f, violet)
            val bloom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(1080f, 600f, 760f,
                    intArrayOf(0x33F3D5FF, 0x00F3D5FF), null, Shader.TileMode.CLAMP)
            }
            c.drawRect(0f, 0f, 2000f, 1200f, bloom)

            val time = SimpleDateFormat("HH:mm", hk).format(Date())
            val date = SimpleDateFormat("M月d日 EEEE", hk).format(Date())
            label(c, time, 65f, 58f, 30f, bold = true)
            label(c, "控制中心  ⌄", 1650f, 58f, 25f, 0xFFF4F2FF.toInt(), true)

            rounded(c, 62f, 105f, 650f, 270f, 42f, 0xFFB9C9F4.toInt(), 54)
            label(c, date, 105f, 165f, 27f, 0xFFDCE8FF.toInt(), true)
            label(c, "你好，歡迎使用", 105f, 235f, 49f, 0xFFFFFFFF.toInt(), true)
            label(c, "今日行程，一目了然。", 105f, 290f, 25f, 0xFFDCE8FF.toInt())

            rounded(c, 740f, 105f, 520f, 270f, 42f, 0xFFD5C9F5.toInt(), 52)
            label(c, "天氣", 785f, 160f, 25f, 0xFFDCE8FF.toInt(), true)
            label(c, "☀", 790f, 270f, 90f, 0xFFFFD76A.toInt())
            label(c, "--°", 900f, 255f, 76f, bold = true)
            label(c, "天氣資料未連接", 905f, 305f, 25f, 0xFFDCE8FF.toInt())

            rounded(c, 1288f, 105f, 650f, 270f, 42f, 0xFFB8C9F5.toInt(), 55)
            label(c, "快速設定", 1335f, 160f, 25f, 0xFFDCE8FF.toInt(), true)
            label(c, "網絡       藍牙       系統設定", 1335f, 230f, 27f)
            label(c, "點擊右上角可開啟系統設定", 1335f, 285f, 22f, 0xFFDCE8FF.toInt())

            val start = page * 12
            val visible = apps.drop(start).take(12)
            visible.forEachIndexed { index, app ->
                val col = index % 6
                val row = index / 6
                val x = 145f + col * 285f
                val y = 450f + row * 205f
                rounded(c, x, y, 112f, 112f, 27f, 0xFF344D83.toInt(), 90)
                c.save()
                app.icon.setBounds((x + 17).toInt(), (y + 17).toInt(), (x + 95).toInt(), (y + 95).toInt())
                app.icon.draw(c)
                c.restore()
                val p = paint(Color.WHITE, 24f).apply { textAlign = Paint.Align.CENTER }
                val title = if (app.title.length > 9) app.title.take(8) + "…" else app.title
                c.drawText(title, x + 56f, y + 150f, p)
            }

            rounded(c, 365f, 900f, 1270f, 155f, 48f, 0xFFEAF0FF.toInt(), 92)
            rounded(c, 370f, 905f, 1260f, 145f, 44f, 0xFFCBD8F4.toInt(), 42)
            val dock = apps.take(6)
            dock.forEachIndexed { i, app ->
                val x = 430f + i * 195f
                c.save()
                app.icon.setBounds((x + 8).toInt(), 925, (x + 97).toInt(), 1014)
                app.icon.draw(c)
                c.restore()
            }
            // Bottom system control strip
            rounded(c, 540f, 1065f, 920f, 112f, 38f, 0xFFE8EDFF.toInt(), 100)
            rounded(c, 548f, 1072f, 904f, 98f, 34f, 0xFF9EADD4.toInt(), 65)
            label(c, "⌂  主畫面", 605f, 1134f, 27f, 0xFFFFFFFF.toInt(), true)
            label(c, "‹  返回", 815f, 1134f, 27f, 0xFFFFFFFF.toInt(), true)
            label(c, "−", 1055f, 1134f, 38f, 0xFFFFFFFF.toInt(), true)
            label(c, "音量", 1120f, 1134f, 23f, 0xFFFFFFFF.toInt())
            label(c, "+", 1230f, 1134f, 38f, 0xFFFFFFFF.toInt(), true)
            label(c, "設定", 1350f, 1134f, 25f, 0xFFFFFFFF.toInt(), true)

            if (controlCenter) {
                rounded(c, 1240f, 95f, 700f, 850f, 48f, 0xFF101D38.toInt(), 235)
                rounded(c, 1255f, 110f, 670f, 820f, 42f, 0xFF8199C7.toInt(), 48)
                label(c, "控制中心", 1310f, 175f, 42f, bold = true)
                label(c, "連線與系統快捷設定", 1310f, 225f, 24f, 0xFFDCE8FF.toInt())
                rounded(c, 1305f, 270f, 270f, 145f, 28f, 0xFF385A91.toInt(), 180)
                label(c, "Wi-Fi／網絡", 1340f, 330f, 27f, bold = true)
                label(c, "開啟網絡設定", 1340f, 375f, 22f)
                rounded(c, 1600f, 270f, 270f, 145f, 28f, 0xFF385A91.toInt(), 180)
                label(c, "藍牙", 1640f, 330f, 27f, bold = true)
                label(c, "開啟藍牙設定", 1640f, 375f, 22f)
                rounded(c, 1305f, 450f, 565f, 145f, 28f, 0xFF385A91.toInt(), 180)
                label(c, "音量控制", 1340f, 505f, 27f, bold = true)
                label(c, "使用底部 −／+ 調整媒體音量", 1340f, 555f, 23f)
                rounded(c, 1305f, 630f, 565f, 125f, 28f, 0xFF385A91.toInt(), 180)
                label(c, "螢幕亮度", 1340f, 685f, 27f, bold = true)
                label(c, "前往系統顯示設定調整", 1340f, 730f, 23f)
                rounded(c, 1305f, 785f, 565f, 105f, 26f, 0xFF5476B0.toInt(), 220)
                label(c, "啟用返回功能", 1340f, 830f, 28f, bold = true)
                label(c, "前往 Android 無障礙設定", 1340f, 868f, 21f, 0xFFDCE8FF.toInt())
                label(c, "點擊面板以外位置關閉", 1340f, 920f, 20f, 0xFFDCE8FF.toInt())
            }
            c.restore()
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            val sx = width / 2000f
            val sy = height / 1200f
            if (e.action == MotionEvent.ACTION_DOWN) {
                downX = e.x
                downY = e.y
                return true
            }
            if (e.action == MotionEvent.ACTION_UP) {
                val dx = e.x - downX
                if (abs(dx) > 80f && downY < height * 0.88f) {
                    page = if (dx < 0) (page + 1) % pages else (page - 1 + pages) % pages
                    invalidate()
                    return true
                }
                val x = e.x / sx
                val y = e.y / sy
                if (y >= 1060f) {
                    when {
                        x in 580f..790f -> goHome()
                        x in 790f..1010f -> goBack()
                        x in 990f..1145f -> changeVolume(false)
                        x in 1160f..1325f -> changeVolume(true)
                        x in 1300f..1500f -> try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) {}
                    }
                } else if (controlCenter) {
                    if (x in 1300f..1580f && y in 250f..430f) {
                        try {
                            if (android.os.Build.VERSION.SDK_INT >= 29) startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
                            else startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                        } catch (_: Exception) { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                    } else if (x in 1580f..1900f && y in 250f..430f) {
                        try { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } catch (_: Exception) {}
                    } else if (x in 1300f..1900f && y in 610f..780f) {
                        try { startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) } catch (_: Exception) {}
                    } else if (x in 1300f..1900f && y in 770f..900f) {
                        openAccessibilitySettings()
                    } else { controlCenter = false; invalidate() }
                } else if (x > 1500f && y < 390f) {
                    controlCenter = true
                    invalidate()
                } else if (y in 420f..880f) {
                    val col = ((x - 145f) / 285f).toInt()
                    val row = ((y - 450f) / 205f).toInt()
                    if (col in 0..5 && row in 0..1) {
                        val index = page * 12 + row * 6 + col
                        if (index in apps.indices) launch(apps[index])
                    }
                } else if (y in 900f..1060f) {
                    val col = ((x - 430f) / 195f).toInt()
                    if (col in 0..5 && col < apps.size) launch(apps[col])
                }
                return true
            }
            return true
        }
    }
}
