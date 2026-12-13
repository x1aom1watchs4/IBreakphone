package com.ibreakphone.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(19, 24, 42)
        window.navigationBarColor = Color.rgb(19, 24, 42)
        setContentView(GameView(this))
    }
}

private class GameView(context: android.content.Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val phones = (1..18).map { "iPhone $it" } + "iPhone Duo"
    private var phoneIndex = 0
    private var coins = 0
    private var toolLevel = 0
    private var hits = 0
    private var dropMode = false
    private var toast = "Выбери телефон и нажми на него!"
    private var toastUntil = 0L
    private var scale = 1f
    private var ox = 0f
    private var oy = 0f
    private var phoneRect = floatArrayOf(0f, 0f, 0f, 0f)
    private var prevRect = floatArrayOf(0f, 0f, 0f, 0f)
    private var nextRect = floatArrayOf(0f, 0f, 0f, 0f)
    private var hitRect = floatArrayOf(0f, 0f, 0f, 0f)
    private var shopRect = floatArrayOf(0f, 0f, 0f, 0f)
    private var dropRect = floatArrayOf(0f, 0f, 0f, 0f)
    private val toolNames = listOf("Палец", "Энерго-импульс", "Плазма", "Мега-импульс")
    private val toolPrices = listOf(0, 100, 350, 900)

    private fun color(c: Int) { p.color = c; p.style = Paint.Style.FILL }
    private fun rect(c: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, col: Int) {
        color(col); c.drawRoundRect(x, y, x + w, y + h, r, r, p)
    }
    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, col: Int, bold: Boolean = false) {
        color(col); p.textSize = size
        p.typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        c.drawText(s, x, y, p)
    }
    private fun centered(c: Canvas, s: String, cx: Float, y: Float, size: Float, col: Int, bold: Boolean = false) {
        p.textSize = size
        p.typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        text(c, s, cx - p.measureText(s) / 2f, y, size, col, bold)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        scale = min(w / 400f, h / 780f)
        ox = (w - 400f * scale) / 2f
        oy = (h - 780f * scale) / 2f
        canvas.save()
        canvas.translate(ox, oy)
        canvas.scale(scale, scale)

        canvas.drawColor(Color.rgb(27, 33, 54))
        rect(canvas, 0f, 0f, 400f, 780f, 0f, Color.rgb(34, 41, 65))
        rect(canvas, 0f, 0f, 400f, 82f, 0f, Color.rgb(20, 26, 45))
        text(canvas, "iBreakPhone", 20f, 38f, 25f, Color.WHITE, true)
        text(canvas, "АРКАДА • ДОМАШНЯЯ ЛАБОРАТОРИЯ", 20f, 62f, 10f, Color.rgb(159, 178, 215))
        rect(canvas, 275f, 18f, 108f, 42f, 14f, Color.rgb(57, 69, 103))
        centered(canvas, "◆ $coins", 329f, 45f, 18f, Color.rgb(255, 220, 100), true)

        // Apartment window and stylized city skyline
        rect(canvas, 24f, 105f, 352f, 225f, 15f, Color.rgb(13, 20, 38))
        rect(canvas, 31f, 112f, 338f, 211f, 9f, Color.rgb(55, 92, 130))
        for (i in 0..6) {
            val bx = 40f + i * 48f
            val bh = 35f + ((i * 37) % 95)
            rect(canvas, bx, 323f - bh, 32f, bh, 2f, Color.rgb(33, 48, 73))
            for (j in 0..2) rect(canvas, bx + 7f, 330f - bh + j * 18f, 5f, 5f, 1f, Color.rgb(255, 211, 121))
        }
        rect(canvas, 195f, 112f, 5f, 211f, 0f, Color.rgb(195, 207, 220))
        rect(canvas, 31f, 215f, 338f, 5f, 0f, Color.rgb(195, 207, 220))
        text(canvas, "КВАРТИРА • ЭТАЖ 12", 36f, 350f, 12f, Color.rgb(185, 202, 228), true)

        rect(canvas, 43f, 590f, 314f, 16f, 8f, Color.rgb(72, 83, 111))
        rect(canvas, 62f, 606f, 276f, 10f, 4f, Color.rgb(49, 58, 83))
        rect(canvas, 18f, 365f, 364f, 218f, 20f, Color.rgb(43, 52, 79))
        centered(canvas, phones[phoneIndex], 200f, 393f, 19f, Color.WHITE, true)

        prevRect = floatArrayOf(30f, 404f, 65f, 40f)
        nextRect = floatArrayOf(305f, 404f, 65f, 40f)
        rect(canvas, 30f, 404f, 65f, 40f, 12f, Color.rgb(66, 81, 117))
        rect(canvas, 305f, 404f, 65f, 40f, 12f, Color.rgb(66, 81, 117))
        centered(canvas, "‹", 62f, 433f, 30f, Color.WHITE, true)
        centered(canvas, "›", 337f, 433f, 30f, Color.WHITE, true)

        // Original vector phone artwork
        val pw = if (phoneIndex == 18) 100f else 82f
        val ph = 143f
        val px = 200f - pw / 2f
        val py = 424f
        phoneRect = floatArrayOf(px - 15f, py - 6f, pw + 30f, ph + 20f)
        rect(canvas, px - 4f, py - 4f, pw + 8f, ph + 8f, 17f, Color.rgb(9, 12, 21))
        rect(canvas, px, py, pw, ph, 14f, Color.rgb(175, 190, 211))
        rect(canvas, px + 4f, py + 4f, pw - 8f, ph - 8f, 11f, Color.rgb(28, 38, 63))
        rect(canvas, px + 9f, py + 13f, pw - 18f, ph - 26f, 7f, Color.rgb(74, 126, 177))
        color(Color.rgb(143, 196, 233)); canvas.drawCircle(px + pw / 2f, py + 22f, 4f, p)
        centered(canvas, if (phoneIndex == 18) "DUO" else "PHONE", 200f, py + 86f, 10f, Color.WHITE, true)
        if (phoneIndex == 18) rect(canvas, px + pw / 2f - 2f, py + 4f, 4f, ph - 8f, 2f, Color.rgb(188, 203, 222))

        if (hits > 0) {
            val count = min(hits * (toolLevel + 1), 8)
            for (i in 0 until count) {
                val sx = px + pw * (0.25f + (i % 3) * 0.22f)
                val sy = py + 45f + (i % 4) * 18f
                color(Color.rgb(220, 237, 255)); p.strokeWidth = 1.6f
                canvas.drawLine(sx, sy, sx + 10f + i * 2f, sy - 12f, p)
                canvas.drawLine(sx + 10f + i * 2f, sy - 12f, sx + 19f, sy - 4f, p)
            }
        }
        centered(canvas, "Инструмент: " + toolNames[toolLevel], 200f, 556f, 11f, Color.rgb(174, 205, 244), true)
        centered(canvas, "Удары: $hits", 200f, 575f, 12f, Color.rgb(195, 211, 239))

        hitRect = floatArrayOf(18f, 635f, 174f, 62f)
        shopRect = floatArrayOf(208f, 635f, 174f, 62f)
        dropRect = floatArrayOf(18f, 710f, 364f, 48f)
        rect(canvas, 18f, 635f, 174f, 62f, 15f, Color.rgb(44, 177, 139))
        centered(canvas, "ИМПУЛЬС  +10 ◆", 105f, 673f, 15f, Color.WHITE, true)
        rect(canvas, 208f, 635f, 174f, 62f, 15f, Color.rgb(104, 93, 204))
        centered(canvas, "МАГАЗИН", 295f, 673f, 17f, Color.WHITE, true)
        rect(canvas, 18f, 710f, 364f, 48f, 13f, Color.rgb(63, 83, 119))
        centered(canvas, if (dropMode) "ТЕСТ ПАДЕНИЯ: ВКЛ" else "ЗАПУСТИТЬ ТЕСТ ПАДЕНИЯ", 200f, 740f, 13f, Color.WHITE, true)

        if (System.currentTimeMillis() < toastUntil) {
            rect(canvas, 35f, 90f, 330f, 38f, 12f, Color.rgb(13, 18, 31))
            centered(canvas, toast, 200f, 115f, 12f, Color.WHITE, true)
            postInvalidateDelayed(250)
        }
        canvas.restore()
    }

    private fun notify(message: String) {
        toast = message
        toastUntil = System.currentTimeMillis() + 1800
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val x = (event.x - ox) / scale
        val y = (event.y - oy) / scale
        fun inside(r: FloatArray) = x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]
        when {
            inside(prevRect) -> { phoneIndex = (phoneIndex - 1 + phones.size) % phones.size; hits = 0 }
            inside(nextRect) -> { phoneIndex = (phoneIndex + 1) % phones.size; hits = 0 }
            inside(hitRect) || inside(phoneRect) -> {
                hits++
                coins += 10
                notify("+10 монет! Всего: $coins")
            }
            inside(shopRect) -> {
                if (toolLevel >= toolNames.lastIndex) notify("У тебя уже лучший импульс!")
                else {
                    val price = toolPrices[toolLevel + 1]
                    if (coins >= price) {
                        coins -= price
                        toolLevel++
                        notify("Куплено: " + toolNames[toolLevel] + "!")
                    } else notify("Нужно ещё " + (price - coins) + " монет")
                }
            }
            inside(dropRect) -> {
                dropMode = !dropMode
                notify(if (dropMode) "Виртуальный тест запущен!" else "Тест остановлен")
            }
        }
        invalidate()
        return true
    }
}
