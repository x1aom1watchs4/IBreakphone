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
    private val models = listOf(
        "iPhone (2007)", "iPhone 3G", "iPhone 3GS", "iPhone 4", "iPhone 4s",
        "iPhone 5", "iPhone 5c", "iPhone 5s", "iPhone 6", "iPhone 6 Plus",
        "iPhone 6s", "iPhone 6s Plus", "iPhone SE (1-го поколения)", "iPhone 7",
        "iPhone 7 Plus", "iPhone 8", "iPhone 8 Plus", "iPhone X", "iPhone XR",
        "iPhone XS", "iPhone XS Max", "iPhone 11", "iPhone 11 Pro",
        "iPhone 11 Pro Max", "iPhone SE (2-го поколения)", "iPhone 12 mini",
        "iPhone 12", "iPhone 12 Pro", "iPhone 12 Pro Max", "iPhone 13 mini",
        "iPhone 13", "iPhone 13 Pro", "iPhone 13 Pro Max", "iPhone SE (3-го поколения)",
        "iPhone 14", "iPhone 14 Plus", "iPhone 14 Pro", "iPhone 14 Pro Max",
        "iPhone 15", "iPhone 15 Plus", "iPhone 15 Pro", "iPhone 15 Pro Max",
        "iPhone 16", "iPhone 16 Plus", "iPhone 16 Pro", "iPhone 16 Pro Max",
        "iPhone 16e", "iPhone 17", "iPhone 17 Pro", "iPhone 17 Pro Max",
        "iPhone Air", "Duo (концепт игры)"
    )
    private var model = 0
    private var appPage = 0
    private var toast = "Проведи пальцем по телефону, чтобы вращать"
    private var toastAt = 0L
    private val uiScaleX get() = width.coerceAtLeast(1) / 400f
    private val uiScaleY get() = height.coerceAtLeast(1) / 800f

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
        canvas.scale(uiScaleX, uiScaleY)
        box(canvas, 0f, 0f, 400f, 72f, Color.argb(230, 13, 18, 32), 0f)
        label(canvas, "iBreakPhone", 18f, 32f, 23f, Color.WHITE, true)
        label(canvas, if (scene.phoneRenderer.locked) "ЭКРАН БЛОКИРОВКИ • ПРОВЕДИ ВВЕРХ" else "КАСАЙСЯ ТЕЛЕФОНА, ЧТОБЫ УДАРИТЬ", 20f, 54f, 10f, Color.rgb(170, 197, 235), true)
        if (scene.phoneRenderer.locked) {
            center(canvas, "09:41", 200f, 365f, 48f, Color.WHITE, false)
            center(canvas, "Понедельник, 14 декабря", 200f, 390f, 12f)
            center(canvas, "ПРОВЕДИ ВВЕРХ, ЧТОБЫ ОТКРЫТЬ", 200f, 535f, 10f, Color.WHITE, true)
        } else {
            box(canvas, 18f, 650f, 364f, 132f, Color.argb(235, 22, 30, 49), 18f)
            center(canvas, models[model], 200f, 678f, 17f, Color.WHITE, true)
            center(canvas, osVersion(), 200f, 698f, 10f, Color.rgb(170, 197, 235))
            box(canvas, 28f, 710f, 48f, 42f, Color.rgb(62, 77, 111), 12f)
            box(canvas, 324f, 710f, 48f, 42f, Color.rgb(62, 77, 111), 12f)
            center(canvas, "‹", 52f, 739f, 28f)
            center(canvas, "›", 348f, 739f, 28f)
            box(canvas, 92f, 710f, 94f, 42f, Color.rgb(47, 91, 135), 11f)
            box(canvas, 198f, 710f, 94f, 42f, Color.rgb(36, 126, 104), 11f)
            center(canvas, if (scene.phoneRenderer.showInternals) "СОБРАТЬ" else "ВНУТРИ", 139f, 737f, 11f, Color.WHITE, true)
            center(canvas, "СБРОС", 245f, 737f, 11f, Color.WHITE, true)
            center(canvas, "УДАРЫ БЕСКОНЕЧНЫЕ • КАСАЙСЯ ЛЮБОЙ ТОЧКИ ЭКРАНА", 200f, 771f, 9f, Color.rgb(183, 199, 224))
        }
        if (System.currentTimeMillis() - toastAt < 2200L && toast.isNotEmpty()) {
            box(canvas, 30f, 86f, 340f, 34f, Color.argb(225, 9, 14, 26), 11f)
            center(canvas, toast, 200f, 108f, 11f, Color.WHITE, true)
            postInvalidateDelayed(250)
        }
        postInvalidateDelayed(16)
        canvas.restore()
    }

    private fun osVersion(): String = when {
        model <= 4 -> "iPhone OS • интерфейс первых поколений"
        model <= 16 -> "iOS 7–10 • классический интерфейс"
        model <= 33 -> "iOS 11–15 • современный интерфейс"
        model < models.size - 1 -> "iOS 16+ • современный интерфейс"
        else -> "Duo • концептуальная модель игры, не продукт Apple"
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.x / uiScaleX
        val y = e.y / uiScaleY
        if (scene.phoneRenderer.locked || y < 640f) return false
        if (e.action != MotionEvent.ACTION_UP) return true
        when {
            y >= 700f && x < 90f -> {
                model = (model - 1 + models.size) % models.size
                scene.phoneRenderer.updateDamage(0)
                scene.phoneRenderer.setModel(model)
                toast("Выбран " + models[model])
            }
            y >= 700f && x > 310f -> {
                model = (model + 1) % models.size
                scene.phoneRenderer.updateDamage(0)
                scene.phoneRenderer.setModel(model)
                toast("Выбран " + models[model])
            }
            y >= 700f && x in 90f..190f -> {
                scene.phoneRenderer.showInternals = !scene.phoneRenderer.showInternals
                toast(if (scene.phoneRenderer.showInternals) "Внутренние компоненты" else "Корпус собран")
            }
            y >= 700f && x in 190f..300f -> {
                scene.phoneRenderer.updateDamage(0)
                toast("Экран восстановлен")
            }
        }
        invalidate()
        return true
    }
}

private class PhoneRenderer : GLSurfaceView.Renderer {
    @Volatile var damage = 0
    @Volatile var showInternals = false
    @Volatile var locked = false
    @Volatile private var impactX = 0f
    @Volatile private var impactY = -0.15f
    private val impactXs = FloatArray(48)
    private val impactYs = FloatArray(48)
    @Volatile private var impactCount = 0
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
    fun setModel(index: Int) { modelIndex = index.coerceIn(0, 51) }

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
        val classic = modelIndex <= 7
        val duo = modelIndex == 51
        val bodyW = if (duo) 1.42f else if (classic) 1.12f else 1.20f
        val bodyH = if (classic) 2.12f else 2.22f
        val screenW = bodyW - 0.10f
        if (!showInternals) {
            drawRoundedPlate(0f, 0f, 0f, bodyW, bodyH, 0.16f, 0.15f, 0.34f, 0.38f, 0.44f)
            drawRoundedPlate(0f, 0f, 0.086f, screenW, bodyH - 0.10f, 0.012f, 0.105f,
                if (displayOn) 0.035f else 0.006f, if (displayOn) 0.075f else 0.009f,
                if (displayOn) 0.14f else 0.014f)
        } else {
            // Exposed chassis rails; all components remain inside the phone outline.
            drawCube(-bodyW/2f + 0.035f, 0f, 0f, 0.07f, bodyH, 0.16f, 0.38f, 0.41f, 0.46f)
            drawCube(bodyW/2f - 0.035f, 0f, 0f, 0.07f, bodyH, 0.16f, 0.38f, 0.41f, 0.46f)
            drawCube(0f, bodyH/2f - 0.035f, 0f, bodyW, 0.07f, 0.16f, 0.38f, 0.41f, 0.46f)
            drawCube(0f, -bodyH/2f + 0.035f, 0f, bodyW, 0.07f, 0.16f, 0.38f, 0.41f, 0.46f)
        }
        if (displayOn && !showInternals && !locked) {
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
        if (damage > 0 && !locked) {
            val d = damage.coerceAtMost(100) / 100f
            drawImpactMarks(bodyW, bodyH)
            if (damage > 18) drawCube(-0.27f, -0.50f, 0.099f, 0.36f * d + 0.10f, 0.42f * d + 0.10f, 0.008f, 0.008f, 0.012f, 0.02f)
            if (damage > 38) drawCube(0.29f, 0.30f, 0.10f, 0.16f, 0.34f, 0.009f, 0.01f, 0.012f, 0.025f)
            if (damage > 55) {
                for (i in 0..7) drawCube(-0.42f + i * 0.12f, -0.72f + (i % 3) * 0.13f, 0.108f, 0.018f, 0.018f, 0.006f, 0.68f, 0.86f, 0.98f)
            }
            drawCracks()
        }
        if (showInternals) drawInternalStack(bodyW, bodyH)
        if (!locked) drawHammer3D()
    }



    private fun drawInternalStack(bodyW: Float, bodyH: Float) {
        // Layered parts are drawn within the chassis footprint, not floating outside it.
        drawRoundedPlate(0f, 0f, -0.035f, bodyW - 0.16f, bodyH - 0.16f, 0.025f, 0.07f, 0.16f, 0.18f, 0.21f)
        drawRoundedPlate(-0.18f, 0.02f, 0.005f, 0.48f, 1.35f, 0.045f, 0.07f, 0.62f, 0.68f, 0.72f)
        drawRoundedPlate(0.25f, 0.20f, 0.012f, 0.36f, 0.68f, 0.035f, 0.035f, 0.12f, 0.42f, 0.28f)
        drawCube(0.25f, -0.48f, 0.015f, 0.34f, 0.48f, 0.045f, 0.72f, 0.72f, 0.75f)
        drawCube(-0.20f, 0.88f, 0.015f, 0.38f, 0.16f, 0.05f, 0.10f, 0.12f, 0.15f)
        drawCube(0.20f, 0.88f, 0.015f, 0.28f, 0.16f, 0.05f, 0.10f, 0.12f, 0.15f)
        drawCube(-0.43f, -0.88f, 0.01f, 0.16f, 0.18f, 0.04f, 0.34f, 0.36f, 0.39f)
        drawCube(0.43f, -0.88f, 0.01f, 0.16f, 0.18f, 0.04f, 0.34f, 0.36f, 0.39f)
        // Camera modules and logic-board details.
        for (i in 0..2) drawCube(-0.37f + (i % 2) * 0.18f, 0.91f - (i / 2) * 0.16f, 0.035f, 0.12f, 0.12f, 0.06f, 0.025f, 0.035f, 0.055f)
        for (i in 0..5) drawCube(-0.02f + (i % 2) * 0.09f, 0.35f - (i / 2) * 0.12f, 0.04f, 0.055f, 0.055f, 0.035f, 0.38f, 0.42f, 0.48f)
    }

    private fun drawImpactMarks(bodyW: Float, bodyH: Float) {
        val frontFacing = cos(angleY * (PI.toFloat() / 180f)) >= 0f
        val faceZ = if (frontFacing) 0.112f else -0.112f
        synchronized(this) {
            for (i in 0 until impactCount) {
                val x = impactXs[i].coerceIn(-bodyW * 0.46f, bodyW * 0.46f)
                val y = impactYs[i].coerceIn(-bodyH * 0.46f, bodyH * 0.46f)
                val size = (0.035f + (damage.coerceAtMost(120) / 120f) * 0.10f)
                // Dark recessed center with a brighter bent rim reads as a dent.
                drawCube(x, y, faceZ, size * 1.7f, size * 1.7f, 0.008f, 0.025f, 0.03f, 0.04f)
                drawCube(x - size, y + size * 0.25f, faceZ, size * 0.7f, size * 0.045f, 0.006f, 0.48f, 0.50f, 0.53f)
                drawCube(x + size, y - size * 0.25f, faceZ, size * 0.7f, size * 0.045f, 0.006f, 0.48f, 0.50f, 0.53f)
                if (damage > 30) {
                    for (shard in 0..2) {
                        val a = (shard * 2.1f + i * 0.7f)
                        val sx = x + cos(a) * size * 1.8f
                        val sy = y + sin(a) * size * 1.8f
                        drawCube(sx, sy, faceZ + if (frontFacing) 0.012f else -0.012f,
                            size * 0.30f, size * 0.12f, 0.012f, 0.68f, 0.78f, 0.86f)
                    }
                }
            }
        }
        // Increasing damage exposes the internal stack by progressively opening the shell.
        if (damage >= 100 && !showInternals) {
            drawCube(-bodyW * 0.40f, 0f, faceZ, 0.06f, bodyH * 0.72f, 0.018f, 0.08f, 0.09f, 0.11f)
            drawCube(bodyW * 0.40f, 0f, faceZ, 0.06f, bodyH * 0.72f, 0.018f, 0.08f, 0.09f, 0.11f)
        }
    }

    private fun drawHammer3D() {
        val elapsed = System.currentTimeMillis() - lastHitAt
        val swing = if (lastHitAt != 0L && elapsed in 0L..520L) {
            val p = elapsed / 520f
            if (p < 0.55f) -65f + (p / 0.55f) * 105f else 40f - ((p - 0.55f) / 0.45f) * 40f
        } else 0f
        val hammerModel = FloatArray(16)
        Matrix.setIdentityM(hammerModel, 0)
        val targetX = (impactX + 0.54f).coerceIn(-0.18f, 1.02f)
        val targetY = (impactY + 0.58f).coerceIn(-0.25f, 1.22f)
        Matrix.translateM(hammerModel, 0, targetX, targetY, 0.52f)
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
        val shadow = ArrayList<Float>()
        val highlights = ArrayList<Float>()
        fun addLine(out: ArrayList<Float>, x1: Float, y1: Float, x2: Float, y2: Float, z: Float, width: Float) {
            val dx = x2 - x1
            val dy = y2 - y1
            val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
            val ox = -dy / len * width * 0.5f
            val oy = dx / len * width * 0.5f
            out.addAll(listOf(
                x1 + ox, y1 + oy, z, x1 - ox, y1 - oy, z, x2 + ox, y2 + oy, z,
                x1 - ox, y1 - oy, z, x2 - ox, y2 - oy, z, x2 + ox, y2 + oy, z
            ))
        }
        synchronized(this) {
            val total = impactCount
            for (hit in 0 until total) {
                val cx = impactXs[hit]
                val cy = impactYs[hit]
                val rays = 6 + (damage / 25).coerceAtMost(4)
                for (i in 0 until rays) {
                    val angle = (i * 137.5f + hit * 31f + 17f) * (PI.toFloat() / 180f)
                    val length = (0.22f + damage.coerceAtMost(100) / 100f * 0.62f) * (0.68f + (i % 4) * 0.10f)
                    val ex = (cx + cos(angle) * length).coerceIn(-0.52f, 0.52f)
                    val ey = (cy + sin(angle) * length).coerceIn(-0.98f, 0.98f)
                    addLine(shadow, cx, cy, ex, ey, 0.116f, 0.014f)
                    addLine(highlights, cx, cy, ex, ey, 0.120f, 0.0045f)
                    if (i % 2 == 0) {
                        val bx = cx + cos(angle) * length * 0.56f
                        val by = cy + sin(angle) * length * 0.56f
                        val branch = angle + if (i % 4 == 0) 0.78f else -0.78f
                        val bx2 = (bx + cos(branch) * length * 0.34f).coerceIn(-0.52f, 0.52f)
                        val by2 = (by + sin(branch) * length * 0.34f).coerceIn(-0.98f, 0.98f)
                        addLine(shadow, bx, by, bx2, by2, 0.117f, 0.010f)
                        addLine(highlights, bx, by, bx2, by2, 0.121f, 0.0035f)
                    }
                }
            }
        }
        if (shadow.isNotEmpty()) drawMesh(shadow.toFloatArray(), 0.018f, 0.025f, 0.045f)
        if (highlights.isNotEmpty()) drawMesh(highlights.toFloatArray(), 0.82f, 0.91f, 0.98f)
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

    fun updateDamage(value: Int) { damage = value.coerceAtLeast(0); if (value == 0) impactCount = 0 }
    fun registerHit(x: Float, y: Float, strength: Int) {
        impactX = x.coerceIn(-0.48f, 0.48f)
        impactY = y.coerceIn(-0.94f, 0.94f)
        synchronized(this) {
            if (impactCount == impactXs.size) {
                System.arraycopy(impactXs, 1, impactXs, 0, impactXs.size - 1)
                System.arraycopy(impactYs, 1, impactYs, 0, impactYs.size - 1)
                impactCount--
            }
            impactXs[impactCount] = impactX
            impactYs[impactCount] = impactY
            impactCount++
        }
        lastHitAt = System.currentTimeMillis()
        damage = (damage + strength).coerceAtMost(Int.MAX_VALUE - 100)
    }
    fun touchDown(x: Float, y: Float) {
        lastX = x; lastY = y; startX = x; startY = y; dragging = true
    }
    fun touchMove(x: Float, y: Float) {
        if (!dragging) return
        angleY += (x - lastX) * 0.55f
        angleX = (angleX + (y - lastY) * 0.28f).coerceIn(-55f, 55f)
        lastX = x; lastY = y
    }
    fun touchUp(x: Float, y: Float, width: Int, height: Int) {
        val dx = x - startX
        val dy = y - startY
        val nx = x / width.coerceAtLeast(1)
        val ny = y / height.coerceAtLeast(1)
        if (locked) {
            if (startY - y > 45f && nx in 0.25f..0.75f && ny in 0.18f..0.82f) {
                locked = false
                lastHitAt = 0L
            }
            dragging = false
            return
        }
        if (dragging && kotlin.math.abs(dx) < 18f && kotlin.math.abs(dy) < 18f &&
            nx in 0.18f..0.82f && ny in 0.10f..0.90f) {
            val localX = ((nx - 0.5f) * 1.45f).coerceIn(-0.56f, 0.56f)
            val localY = ((0.5f - ny) * 2.25f).coerceIn(-1.02f, 1.02f)
            // A tap anywhere over the phone damages the visible face, including the frame.
            registerHit(localX, localY, 12)
        }
        dragging = false
    }
}
