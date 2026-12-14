package com.carui.ipados

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.*
import android.widget.Toast
import kotlin.math.abs

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        setContentView(HomeCanvas())
    }

    inner class HomeCanvas : View(this@MainActivity) {
        private val apps = listOf(
            Triple("Maps","➤", Color.rgb(45,185,115)), Triple("Music","♫", Color.rgb(245,65,95)),
            Triple("Phone","☎", Color.rgb(40,190,115)), Triple("Bluetooth","ᛒ", Color.rgb(45,125,245)),
            Triple("Settings","⚙", Color.rgb(125,135,150)), Triple("Radio","◉", Color.rgb(245,155,45)),
            Triple("Photos","✿", Color.rgb(245,105,115)), Triple("Files","▤", Color.rgb(65,145,235)),
            Triple("Camera","◎", Color.rgb(90,100,115)), Triple("Calendar","14", Color.WHITE),
            Triple("Car Link","↗", Color.rgb(40,145,245)), Triple("Apps","⋯", Color.rgb(115,120,140))
        )
        private var downX = 0f
        private var downY = 0f
        private fun rounded(c: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, color: Int, alpha: Int = 255) {
            val q = Paint(3).apply { this.color = color; this.alpha = alpha }
            c.drawRoundRect(x, y, x+w, y+h, r, r, q)
        }
        private fun label(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = Color.WHITE, bold: Boolean = false) {
            val q = Paint(3).apply {
                this.color = color; textSize = size
                typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            c.drawText(s, x, y, q)
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val c = canvas
            c.save()
            c.scale(width / 2000f, height / 1200f)
            val bg = Paint(3).apply {
                shader = LinearGradient(0f, 0f, 2000f, 1200f,
                    intArrayOf(Color.rgb(13,25,61), Color.rgb(42,58,119), Color.rgb(105,72,139)),
                    null, Shader.TileMode.CLAMP)
            }
            c.drawRect(0f,0f,2000f,1200f,bg)
            val glow = Paint(3).apply {
                shader = RadialGradient(1450f,350f,850f,
                    intArrayOf(0x8859A8FF.toInt(),0x0059A8FF),null,Shader.TileMode.CLAMP)
            }
            c.drawRect(0f,0f,2000f,1200f,glow)

            label(c,"9:41",62f,58f,30f,bold=true)
            label(c,"●  ●  Wi-Fi     100%",1740f,58f,25f,bold=true)

            rounded(c,62f,105f,650f,270f,42f,0xFF253B70.toInt(),155)
            label(c,"MONDAY, DECEMBER 14",105f,165f,25f,0xFFDCE8FF.toInt(),true)
            label(c,"Good afternoon",105f,235f,49f,bold=true)
            label(c,"Your day, at a glance.",105f,290f,25f,0xFFDCE8FF.toInt())

            rounded(c,740f,105f,520f,270f,42f,0xFF263D72.toInt(),150)
            label(c,"WEATHER",785f,160f,22f,0xFFDCE8FF.toInt(),true)
            label(c,"☀",790f,270f,90f,0xFFFFD76A.toInt())
            label(c,"24°",900f,255f,76f,bold=true)
            label(c,"Clear skies",905f,305f,25f,0xFFDCE8FF.toInt())

            rounded(c,1288f,105f,650f,270f,42f,0xFF263D72.toInt(),150)
            label(c,"QUICK STATUS",1335f,160f,22f,0xFFDCE8FF.toInt(),true)
            label(c,"Wi-Fi       Bluetooth       Audio",1335f,230f,27f)
            label(c,"Connected       Ready            On",1335f,285f,22f,0xFFDCE8FF.toInt())

            val startX=145f
            val startY=470f
            val colGap=285f
            val rowGap=205f
            for (i in apps.indices) {
                val a=apps[i]
                val col=i%6
                val row=i/6
                val x=startX+col*colGap
                val y=startY+row*rowGap
                rounded(c,x,y,112f,112f,27f,a.third)
                if (a.first=="Calendar") {
                    label(c,"DEC",x+25f,y+32f,17f,0xFFE34E58.toInt(),true)
                    label(c,"14",x+27f,y+82f,47f,0xFF30343B.toInt(),true)
                } else {
                    label(c,a.second,x+31f,y+76f,52f,bold=true)
                }
                val lp=Paint(3).apply { color=Color.WHITE; textSize=24f; textAlign=Paint.Align.CENTER }
                c.drawText(a.first,x+56f,y+150f,lp)
            }

            rounded(c,365f,945f,1270f,155f,48f,0xFFCBD9F4.toInt(),75)
            rounded(c,370f,950f,1260f,145f,44f,0xFF172544.toInt(),105)
            val dock=listOf("☎","♫","➤","⚙","▤","⋯")
            val colors=listOf(0xFF38B875.toInt(),0xFFE84E6A.toInt(),0xFF3999F4.toInt(),0xFF7F8998.toInt(),0xFF4799E8.toInt(),0xFF77839B.toInt())
            for(i in dock.indices) {
                val x=430f+i*195f
                rounded(c,x,970f,105f,105f,27f,colors[i])
                label(c,dock[i],x+29f,1040f,49f,bold=true)
            }
            label(c,"●   ○   ○",930f,1160f,22f,0xFFEAF0FF.toInt())
            c.restore()
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if(e.action==MotionEvent.ACTION_DOWN) { downX=e.x; downY=e.y; return true }
            if(e.action==MotionEvent.ACTION_UP) {
                val x=e.x*2000f/width
                val y=e.y*1200f/height
                if(abs(e.x-downX)>80f) { invalidate(); return true }
                if(y in 450f..900f) {
                    val col=((x-145f)/285f).toInt()
                    val row=((y-470f)/205f).toInt()
                    val index=row*6+col
                    if(index in apps.indices) Toast.makeText(context,apps[index].first+" · Demo",Toast.LENGTH_SHORT).show()
                } else if(y>930f) Toast.makeText(context,"Dock · Demo",Toast.LENGTH_SHORT).show()
                return true
            }
            return true
        }
    }
}
