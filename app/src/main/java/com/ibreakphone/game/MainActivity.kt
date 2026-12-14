package com.ibreakphone.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.min
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(13, 18, 32)
        window.navigationBarColor = Color.rgb(13, 18, 32)
        val root = FrameLayout(this)
        val scene = PhoneScene(this)
        root.addView(scene)
        root.addView(GameHud(scene))
        setContentView(root)
    }
}

private class PhoneScene(context: android.content.Context) : GLSurfaceView(context) {
    val phoneRenderer = PhoneRenderer()
    init {
        setEGLContextClientVersion(2)
        setRenderer(phoneRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> { phoneRenderer.touchDown(event.x, event.y); return true }
            MotionEvent.ACTION_MOVE -> { phoneRenderer.touchMove(event.x, event.y); return true }
            MotionEvent.ACTION_UP -> { phoneRenderer.touchUp(event.x, event.y, width, height); return true }
        }
        return true
    }
}

private class GameHud(private val scene: PhoneScene) : View(scene.context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val models = (1..18).map { "iPhone $it" } + "iPhone Duo"
    private val prices = intArrayOf(0, 100, 350, 900)
    private val tools = listOf("Палец", "Импульс", "Плазма", "Мега")
    private var model = 0
    private var coins = 0
    private var tool = 0
    private var hits = 0
    private var appPage = 0
    private var toast = "Проведи пальцем по телефону, чтобы вращать"
    private var toastAt = 0L
    private var hitPower = 1
    private var hammerAt = 0L
    private val scaleX get() = width.coerceAtLeast(1) / 400f
    private val scaleY get() = height.coerceAtLeast(1) / 800f

    private fun box(c: Canvas, x: Float, y: Float, w: Float, h: Float, color: Int, radius: Float = 16f) {
        paint.color = color; paint.style = Paint.Style.FILL
        c.drawRoundRect(x, y, x + w, y + h, radius, radius, paint)
    }
    private fun label(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = Color.WHITE, bold: Boolean = false) {
        paint.color = color; paint.textSize = size
        paint.typeface = if (bold) android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD) else android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        c.drawText(s, x, y, paint)
    }
    private fun center(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = Color.WHITE, bold: Boolean = false) {
        paint.textSize = size
        paint.typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        label(c, s, x - paint.measureText(s) / 2f, y, size, color, bold)
    }
    private fun toast(s: String) { toast = s; toastAt = System.currentTimeMillis(); invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save()
        canvas.scale(scaleX, scaleY)

        // Transparent overlay: the 3D scene remains visible above the control dock.
        box(canvas, 0f, 0f, 400f, 82f, Color.argb(232, 13, 18, 32), 0f)
        label(canvas, "iBreakPhone 3D", 18f, 34f, 24f, Color.WHITE, true)
        label(canvas, "3D LAB  •  PHONE SIMULATOR", 20f, 57f, 10f, Color.rgb(151, 174, 212))
        box(canvas, 282f, 17f, 104f, 42f, Color.rgb(48, 59, 88), 14f)
        center(canvas, "◆ $coins", 334f, 44f, 17f, Color.rgb(255, 220, 110), true)

        // Model and device OS selection.
        box(canvas, 16f, 490f, 368f, 118f, Color.argb(235, 27, 35, 57), 20f)
        center(canvas, models[model], 200f, 516f, 18f, Color.WHITE, true)
        center(canvas, osVersion(), 200f, 538f, 11f, Color.rgb(170, 197, 235))
        box(canvas, 27f, 550f, 48f, 42f, Color.rgb(62, 77, 111), 12f)
        box(canvas, 325f, 550f, 48f, 42f, Color.rgb(62, 77, 111), 12f)
        center(canvas, "‹", 51f, 580f, 28f)
        center(canvas, "›", 349f, 580f, 28f)
        box(canvas, 112f, 550f, 176f, 42f, Color.rgb(36, 126, 104), 12f)
        center(canvas, if (scene.phoneRenderer.displayOn) "ВЫКЛЮЧИТЬ ЭКРАН" else "ВКЛЮЧИТЬ ТЕЛЕФОН", 200f, 576f, 11f, Color.WHITE, true)
        center(canvas, "Вращай телефон пальцем • удар — зелёная кнопка", 200f, 600f, 9f, Color.rgb(183, 199, 224))

        // Simulated phone OS and working app shortcuts.
        box(canvas, 16f, 618f, 368f, 76f, Color.rgb(34, 43, 68), 17f)
        val pageTitle = if (appPage == 0) "Домашний экран" else if (appPage == 1) "Настройки устройства" else "Диагностика дисплея"
        label(canvas, pageTitle, 29f, 640f, 12f, Color.WHITE, true)
        val apps = if (appPage == 0) listOf("Камера", "Фото", "Музыка", "Часы") else if (appPage == 1) listOf("Экран", "Звук", "Батарея", "О телефоне") else listOf("Пиксели", "Сенсор", "Плата", "Назад")
        for (i in apps.indices) {
            val x = 28f + i * 91f
            box(canvas, x, 648f, 76f, 36f, if (i == 0) Color.rgb(73, 113, 174) else Color.rgb(55, 68, 99), 9f)
            center(canvas, apps[i], x + 38f, 671f, 10f, Color.WHITE, true)
        }

        // Game controls.
        box(canvas, 16f, 706f, 176f, 58f, Color.rgb(36, 166, 130), 15f)
        center(canvas, "УДАР МОЛОТКОМ  +10", 104f, 742f, 13f, Color.WHITE, true)
        box(canvas, 208f, 706f, 176f, 58f, Color.rgb(99, 86, 192), 15f)
        center(canvas, "МАГАЗИН", 296f, 742f, 16f, Color.WHITE, true)
        box(canvas, 16f, 773f, 114f, 20f, Color.rgb(51, 68, 100), 7f)
        box(canvas, 143f, 773f, 114f, 20f, Color.rgb(51, 68, 100), 7f)
        box(canvas, 270f, 773f, 114f, 20f, Color.rgb(51, 68, 100), 7f)
        center(canvas, "ВНУТРИ", 73f, 787f, 10f)
        center(canvas, "ОС", 200f, 787f, 10f)
        center(canvas, "РЕМОНТ", 327f, 787f, 10f)

        if (System.currentTimeMillis() - toastAt < 2200L) {
            box(canvas, 30f, 91f, 340f, 34f, Color.argb(225, 9, 14, 26), 11f)
            center(canvas, toast, 200f, 113f, 11f, Color.WHITE, true)
            postInvalidateDelayed(250)
        }
        val elapsed = System.currentTimeMillis() - hammerAt
        if (elapsed >= 0L && elapsed <= 520L) {
            val p = elapsed / 520f
            val angle = if (p < 0.55f) -65f + (p / 0.55f) * 105f else 40f - ((p - 0.55f) / 0.45f) * 40f
            canvas.save()
            canvas.rotate(angle, 235f, 335f)
            paint.color = Color.rgb(135, 82, 45)
            canvas.drawRoundRect(226f, 280f, 244f, 382f, 7f, 7f, paint)
            paint.color = Color.rgb(105, 112, 124)
            canvas.drawRoundRect(193f, 263f, 277f, 292f, 8f, 8f, paint)
            paint.color = Color.rgb(190, 198, 208)
            canvas.drawRoundRect(198f, 266f, 272f, 275f, 4f, 4f, paint)
            canvas.restore()
            postInvalidateDelayed(16)
        }
        canvas.restore()
    }

    private fun osVersion(): String = when {
        model <= 2 -> "iOS classic • интерфейс эпохи первых моделей"
        model <= 5 -> "iOS 7–10 inspired • классический интерфейс"
        model <= 10 -> "iOS 11–15 inspired • современный интерфейс"
        model <= 17 -> "iOS 16–18 inspired • динамический экран"
        else -> "DuoOS • двойной экран, экспериментальная система"
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_UP) return e.y > height * 0.59f
        val x = e.x / scaleX
        val y = e.y / scaleY
        if (y < 490f) return false
        when {
            y in 550f..592f && x < 100f -> { model = (model - 1 + models.size) % models.size; hits = 0; scene.phoneRenderer.updateDamage(0); scene.phoneRenderer.setModel(model); toast("Выбран " + models[model]) }
            y in 550f..592f && x > 300f -> { model = (model + 1) % models.size; hits = 0; scene.phoneRenderer.updateDamage(0); scene.phoneRenderer.setModel(model); toast("Выбран " + models[model]) }
            y in 550f..592f && x in 100f..300f -> { scene.phoneRenderer.displayOn = !scene.phoneRenderer.displayOn; toast(if (scene.phoneRenderer.displayOn) "Телефон включён" else "Экран выключен") }
            y in 648f..690f -> {
                appPage = if (x < 100f) 1 else if (x < 200f) 2 else 0
                toast(if (appPage == 1) "Открыты настройки устройства" else if (appPage == 2) "Запущена диагностика экрана" else "Домашний экран")
            }
            y in 706f..765f && x < 200f -> {
                hits++
                hammerAt = System.currentTimeMillis()
                val strength = (tool + 1) * (1 + hits / 5)
                scene.phoneRenderer.registerHit(0f, -0.15f, strength)
                coins += 10
                toast("Молоток: удар $hits • +10 монет")
            }
            y in 706f..765f && x >= 200f -> {
                if (tool == 3) toast("Уже куплен максимальный инструмент")
                else if (coins >= prices[tool + 1]) {
                    coins -= prices[tool + 1]; tool++
                    toast("Куплен инструмент: " + tools[tool])
                } else toast("Нужно ещё " + (prices[tool + 1] - coins) + " монет")
            }
            y >= 770f && x < 135f -> { scene.phoneRenderer.showInternals = !scene.phoneRenderer.showInternals; toast(if (scene.phoneRenderer.showInternals) "Режим внутренних компонентов" else "Корпус собран") }
            y >= 770f && x < 265f -> { appPage = (appPage + 1) % 3; toast("Переключён экран собственной ОС") }
            y >= 770f -> {
                scene.phoneRenderer.updateDamage(0); hits = 0
                toast("Виртуальный ремонт завершён")
            }
        }
        invalidate()
        return true
    }
}

private class PhoneRenderer : GLSurfaceView.Renderer {
    @Volatile var damage = 0
    @Volatile var showInternals = false
    @Volatile private var impactX = 0f
    @Volatile private var impactY = -0.15f
    @Volatile private var lastHitAt = 0L
    private var program = 0
    private var position = 0
    private var color = 0
    private var mvp = 0
    private var projection = FloatArray(16)
    private var view = FloatArray(16)
    private var model = FloatArray(16)
    private var temp = FloatArray(16)
    private var mvpMatrix = FloatArray(16)
    private var angleX = -8f
    private var angleY = -18f
    private var lastX = 0f
    private var lastY = 0f
    private var startX = 0f
    private var startY = 0f
    private var dragging = false
    @Volatile var displayOn = true
    @Volatile var volume = 6
    @Volatile private var modelIndex = 0
    fun setModel(index: Int) { modelIndex = index.coerceIn(0, 18) }

    private val vertexShader = """
        uniform mat4 uMVP;
        attribute vec3 aPosition;
        void main() { gl_Position = uMVP * vec4(aPosition, 1.0); }
    """
    private val fragmentShader = """
        precision mediump float;
        uniform vec4 uColor;
        void main() { gl_FragColor = uColor; }
    """

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.055f, 0.075f, 0.12f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertexShader)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs); GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        position = GLES20.glGetAttribLocation(program, "aPosition")
        color = GLES20.glGetUniformLocation(program, "uColor")
        mvp = GLES20.glGetUniformLocation(program, "uMVP")
        Matrix.setLookAtM(view, 0, 0f, 0f, 5.2f, 0f, 0f, 0f, 0f, 1f, 0f)
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source); GLES20.glCompileShader(shader)
        return shader
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        Matrix.perspectiveM(projection, 0, 39f, width.toFloat() / height.coerceAtLeast(1), 0.1f, 30f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)
        Matrix.setIdentityM(model, 0)
        Matrix.rotateM(model, 0, angleY, 0f, 1f, 0f)
        Matrix.rotateM(model, 0, angleX, 1f, 0f, 0f)
        Matrix.multiplyMM(temp, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projection, 0, temp, 0)
        val classic = modelIndex <= 5
        val duo = modelIndex == 18
        val bodyW = if (duo) 1.42f else if (classic) 1.12f else 1.20f
        val bodyH = if (classic) 2.12f else 2.22f
        drawRoundedPlate(0f, 0f, 0f, bodyW, bodyH, 0.16f, 0.15f, 0.34f, 0.38f, 0.44f)
        val screenW = bodyW - 0.10f
        drawRoundedPlate(0f, 0f, 0.086f, screenW, bodyH - 0.10f, 0.012f, 0.105f,
            if (displayOn) 0.035f else 0.006f, if (displayOn) 0.075f else 0.009f,
            if (displayOn) 0.14f else 0.014f)
        if (displayOn && !showInternals) {
            drawRoundedPlate(0f, 0.91f, 0.096f, screenW - 0.12f, 0.025f, 0.006f, 0.01f, 0.42f, 0.58f, 0.78f)
            val appColors = arrayOf(
                floatArrayOf(0.18f,0.55f,0.88f), floatArrayOf(0.22f,0.68f,0.42f),
                floatArrayOf(0.85f,0.32f,0.28f), floatArrayOf(0.88f,0.66f,0.18f),
                floatArrayOf(0.46f,0.36f,0.78f), floatArrayOf(0.18f,0.65f,0.72f),
                floatArrayOf(0.78f,0.38f,0.58f), floatArrayOf(0.34f,0.48f,0.72f),
                floatArrayOf(0.78f,0.48f,0.22f), floatArrayOf(0.28f,0.62f,0.48f),
                floatArrayOf(0.38f,0.44f,0.56f), floatArrayOf(0.68f,0.38f,0.32f))
            for (i in appColors.indices) {
                val col = i % 4
                val row = i / 4
                drawRoundedPlate(-0.36f + col * 0.24f, 0.48f - row * 0.34f, 0.102f,
                    0.16f, 0.16f, 0.008f, 0.035f, appColors[i][0], appColors[i][1], appColors[i][2])
            }
            drawRoundedPlate(0f, -0.83f, 0.101f, screenW - 0.14f, 0.20f, 0.008f, 0.07f, 0.10f, 0.16f, 0.24f)
        }
        if (duo) drawCube(0f, 0f, 0.096f, 0.018f, bodyH - 0.12f, 0.008f, 0.02f, 0.03f, 0.05f)
        else if (classic) drawCube(0f, 0.94f, 0.097f, 0.10f, 0.035f, 0.012f, 0.015f, 0.02f, 0.035f)
        else drawCube(0f, 0.98f, 0.097f, 0.30f, 0.055f, 0.012f, 0.015f, 0.02f, 0.035f)
        // Side buttons: power on the right, volume and action key on the left.
        drawCube(0.615f, 0.42f, 0f, 0.055f, 0.34f, 0.09f, 0.62f, 0.67f, 0.75f)
        drawCube(-0.615f, 0.48f, 0f, 0.055f, 0.23f, 0.09f, 0.62f, 0.67f, 0.75f)
        drawCube(-0.615f, 0.12f, 0f, 0.055f, 0.23f, 0.09f, 0.62f, 0.67f, 0.75f)
        drawCube(-0.615f, -0.22f, 0f, 0.055f, 0.16f, 0.09f, 0.62f, 0.67f, 0.75f)
        // Camera lenses on the rear.
        val cameraCount = when { modelIndex <= 2 -> 1; modelIndex <= 10 -> 2; else -> 3 }
        val cameraStart = if (duo) -0.48f else -0.39f
        for (i in 0 until cameraCount) drawCube(cameraStart + (i % 2) * 0.20f, 0.82f - (i / 2) * 0.20f, -0.09f, 0.12f, 0.12f, 0.035f, 0.025f, 0.035f, 0.055f)
        // Dynamic screen damage: dark regions, dead-pixel clusters and crack lines.
        if (damage > 0) {
            val d = damage.coerceAtMost(100) / 100f
            if (damage > 18) drawCube(-0.27f, -0.50f, 0.099f, 0.36f * d + 0.10f, 0.42f * d + 0.10f, 0.008f, 0.008f, 0.012f, 0.02f)
            if (damage > 38) drawCube(0.29f, 0.30f, 0.10f, 0.16f, 0.34f, 0.009f, 0.01f, 0.012f, 0.025f)
            if (damage > 55) {
                for (i in 0..7) drawCube(-0.42f + i * 0.12f, -0.72f + (i % 3) * 0.13f, 0.108f, 0.018f, 0.018f, 0.006f, 0.68f, 0.86f, 0.98f)
            }
            drawCracks()
        }
        if (showInternals) {
            drawCube(-0.85f, 0.25f, 0.18f, 0.32f, 0.70f, 0.07f, 0.22f, 0.48f, 0.34f)
            drawCube(0.86f, 0.10f, 0.18f, 0.38f, 0.72f, 0.045f, 0.15f, 0.18f, 0.22f)
            drawCube(0f, -1.32f, 0.20f, 0.48f, 0.16f, 0.05f, 0.72f, 0.72f, 0.76f)
            drawCube(0f, 1.35f, 0.20f, 0.30f, 0.25f, 0.08f, 0.20f, 0.25f, 0.32f)
        }
        drawHammer3D()
    }


    private fun drawHammer3D() {
        val elapsed = System.currentTimeMillis() - lastHitAt
        val swing = if (lastHitAt != 0L && elapsed in 0L..520L) {
            val p = elapsed / 520f
            if (p < 0.55f) -65f + (p / 0.55f) * 105f else 40f - ((p - 0.55f) / 0.45f) * 40f
        } else 0f
        val hammerModel = FloatArray(16)
        Matrix.setIdentityM(hammerModel, 0)
        Matrix.translateM(hammerModel, 0, 0.88f, 1.05f, 0.52f)
        Matrix.rotateM(hammerModel, 0, swing, 0f, 0f, 1f)
        Matrix.multiplyMM(temp, 0, view, 0, hammerModel, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projection, 0, temp, 0)
        // The hammer is built from two 3D metal/wood pieces, not a flat HUD drawing.
        drawCube(0f, -0.20f, 0f, 0.105f, 0.62f, 0.13f, 0.40f, 0.22f, 0.10f)
        drawCube(0f, 0.18f, 0f, 0.48f, 0.19f, 0.20f, 0.58f, 0.62f, 0.68f)
        drawCube(0f, 0.235f, 0.105f, 0.38f, 0.035f, 0.012f, 0.82f, 0.86f, 0.90f)
        // Restore the phone's matrix for the next frame.
        Matrix.multiplyMM(temp, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projection, 0, temp, 0)
    }

    private fun drawRoundedPlate(cx: Float, cy: Float, cz: Float, w: Float, h: Float,
                                 depth: Float, radius: Float, r: Float, g: Float, b: Float) {
        val rr = radius.coerceAtMost(min(w, h) * 0.48f)
        val points = ArrayList<Pair<Float, Float>>()
        val corners = arrayOf(
            Pair(cx + w/2f - rr, cy + h/2f - rr) to 0f,
            Pair(cx - w/2f + rr, cy + h/2f - rr) to 90f,
            Pair(cx - w/2f + rr, cy - h/2f + rr) to 180f,
            Pair(cx + w/2f - rr, cy - h/2f + rr) to 270f)
        for ((center, start) in corners) for (step in 0..6) {
            val a = (start + step * 15f) * (PI.toFloat() / 180f)
            points.add(Pair(center.first + cos(a) * rr, center.second + sin(a) * rr))
        }
        val verts = ArrayList<Float>()
        val front = cz + depth / 2f
        val back = cz - depth / 2f
        fun tri(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float,
                dx: Float, dy: Float, dz: Float) {
            verts.addAll(listOf(ax, ay, az, bx, by, bz, dx, dy, dz))
        }
        for (i in points.indices) {
            val p = points[i]; val q = points[(i + 1) % points.size]
            tri(cx, cy, front, p.first, p.second, front, q.first, q.second, front)
            tri(cx, cy, back, q.first, q.second, back, p.first, p.second, back)
            tri(p.first, p.second, back, q.first, q.second, back, q.first, q.second, front)
            tri(p.first, p.second, back, q.first, q.second, front, p.first, p.second, front)
        }
        drawMesh(verts.toFloatArray(), r, g, b)
    }

    private fun drawMesh(v: FloatArray, r: Float, g: Float, b: Float) {
        val fb = ByteBuffer.allocateDirect(v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(v).position(0)
        GLES20.glUniformMatrix4fv(mvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(color, r, g, b, 1f)
        GLES20.glEnableVertexAttribArray(position)
        GLES20.glVertexAttribPointer(position, 3, GLES20.GL_FLOAT, false, 0, fb)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, v.size / 3)
        GLES20.glDisableVertexAttribArray(position)
    }

    private fun drawCracks() {
        val count = min(12, damage / 6 + 1)
        for (i in 0 until count) {
            val angle = (i * 47f + 13f) * (PI.toFloat() / 180f)
            val length = 0.16f + (damage / 100f) * 0.42f
            val x = (impactX + cos(angle) * length * 0.48f).coerceIn(-0.48f, 0.48f)
            val y = (impactY + sin(angle) * length * 0.48f).coerceIn(-0.94f, 0.94f)
            drawCube(x, y, 0.111f, 0.012f, length, 0.008f, 0.72f, 0.86f, 0.96f)
            drawCube(x + cos(angle) * 0.07f, y + sin(angle) * 0.07f, 0.112f,
                0.15f, 0.012f, 0.008f, 0.72f, 0.86f, 0.96f)
        }
    }

    private fun drawCube(cx: Float, cy: Float, cz: Float, w: Float, h: Float, d: Float, r: Float, g: Float, b: Float) {
        val x0 = cx - w/2; val x1 = cx + w/2
        val y0 = cy - h/2; val y1 = cy + h/2
        val z0 = cz - d/2; val z1 = cz + d/2
        val v = floatArrayOf(
            x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y0,z1, x1,y1,z1, x0,y1,z1,
            x1,y0,z0, x0,y0,z0, x0,y1,z0, x1,y0,z0, x0,y1,z0, x1,y1,z0,
            x0,y1,z1, x1,y1,z1, x1,y1,z0, x0,y1,z1, x1,y1,z0, x0,y1,z0,
            x0,y0,z0, x1,y0,z0, x1,y0,z1, x0,y0,z0, x1,y0,z1, x0,y0,z1,
            x1,y0,z1, x1,y0,z0, x1,y1,z0, x1,y0,z1, x1,y1,z0, x1,y1,z1,
            x0,y0,z0, x0,y0,z1, x0,y1,z1, x0,y0,z0, x0,y1,z1, x0,y1,z0
        )
        val fb: FloatBuffer = ByteBuffer.allocateDirect(v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(v).position(0)
        GLES20.glUniformMatrix4fv(mvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(color, r, g, b, 1f)
        GLES20.glEnableVertexAttribArray(position)
        GLES20.glVertexAttribPointer(position, 3, GLES20.GL_FLOAT, false, 0, fb)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
        GLES20.glDisableVertexAttribArray(position)
    }

    fun updateDamage(value: Int) { damage = value.coerceIn(0, 100) }
    fun registerHit(x: Float, y: Float, strength: Int) {
        impactX = x.coerceIn(-0.48f, 0.48f)
        impactY = y.coerceIn(-0.94f, 0.94f)
        lastHitAt = System.currentTimeMillis()
        damage = (damage + strength).coerceIn(0, 100)
    }
    fun touchDown(x: Float, y: Float) { lastX = x; lastY = y; startX = x; startY = y; dragging = true }
    fun touchMove(x: Float, y: Float) {
        if (!dragging) return
        angleY += (x - lastX) * 0.55f
        angleX = (angleX + (y - lastY) * 0.28f).coerceIn(-55f, 55f)
        lastX = x; lastY = y
    }
    fun touchUp(x: Float, y: Float, width: Int, height: Int) {
        if (dragging && kotlin.math.abs(x - startX) < 14f && kotlin.math.abs(y - startY) < 14f) {
            val nx = x / width.coerceAtLeast(1)
            val ny = y / height.coerceAtLeast(1)
            // Tapping the rendered side-key positions operates the simulated hardware.
            if (nx > 0.61f && nx < 0.82f && ny > 0.34f && ny < 0.59f) {
                displayOn = !displayOn
            } else if (nx > 0.17f && nx < 0.39f && ny > 0.34f && ny < 0.59f) {
                volume = (volume + 1) % 11
            } else if (nx > 0.28f && nx < 0.72f && ny > 0.18f && ny < 0.82f) {
                val localX = ((nx - 0.5f) * 1.15f).coerceIn(-0.48f, 0.48f)
                val localY = ((0.5f - ny) * 2.0f).coerceIn(-0.94f, 0.94f)
                registerHit(localX, localY, 8)
            }
        }
        dragging = false
    }
}
