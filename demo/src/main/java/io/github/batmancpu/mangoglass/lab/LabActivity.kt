package io.github.batmancpu.mangoglass.lab

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.graphics.*
import android.view.MotionEvent
import io.github.batmancpu.mangoglass.GlassLens
import io.github.batmancpu.mangoglass.PressController
import io.github.batmancpu.mangoglass.GlassInput
import io.github.batmancpu.mangoglass.FrameKey
import io.github.batmancpu.mangoglass.Region
import kotlin.math.*

class LabActivity : Activity() {
    internal lateinit var scene: LabScene
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scene = LabScene(this)
        root.addView(scene, LinearLayout.LayoutParams(-1, 0, 1f))
        val controls = LinearLayout(this)
        fun control(label: String, action: () -> Unit) {
            controls.addView(Button(this).apply {
                text = label
                setOnClickListener { action(); scene.invalidate() }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        control("Source") { scene.sourceEnabled = !scene.sourceEnabled }
        control("Mode") { scene.opaque = !scene.opaque }
        control("Clock") { scene.moving = !scene.moving }
        root.addView(controls)
        setContentView(root)
    }
}

/** All pixels are synthetic. The control is excluded from the sampled bitmap. */
internal class LabScene(context: android.content.Context) : View(context) {
    private val lens = GlassLens()
    private val controller = PressController()
    private var tick = 0L
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grid = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
    private val shader = BitmapShader(grid, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    private val matrix = Matrix()
    private val bounds = RectF()
    var sourceEnabled = true
    var opaque = false
    var moving = true
    var live = false
        private set
    var frames = 0L
        private set
    private var down = false
    private var originX = 0f
    private var originY = 0f
    private var fingerX = 0f
    private var fingerY = 0f
    private var startNs = 0L
    private var phase = 0f
    init {
        val c = Canvas(grid)
        c.drawColor(0xff172039.toInt())
        for (y in 0 until 512 step 16) for (x in 0 until 512 step 16) {
            paint.color = if ((x / 16 + y / 16) % 2 == 0) 0xff6686c5.toInt() else 0xff293652.toInt()
            c.drawRect(x.toFloat(), y.toFloat(), x + 16f, y + 16f, paint)
        }
        paint.color = 0xfffaab49.toInt()
        paint.strokeWidth = 3f
        for (x in 0 until 512 step 64) c.drawLine(x.toFloat(), 0f, x.toFloat(), 512f, paint)
        paint.color = -1
        paint.textSize = 24f
        c.drawText("MANGO 012345", 20f, 80f, paint)
    }
    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        if (startNs == 0L) startNs = now
        if (moving) phase = ((now - startNs) / 1e9 * 35 % 512).toFloat()
        matrix.setTranslate(-phase, phase * .5f)
        shader.setLocalMatrix(matrix)
        paint.shader = shader
        paint.color = -1
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
        val d = resources.displayMetrics.density
        val half = min(62f * d, width * .3f)
        bounds.set(width / 2f - half, height / 2f - 26f * d, width / 2f + half, height / 2f + 26f * d)
        val scenePose = controller.advance(FrameKey(1, ++tick, now))
        val pose = scenePose.lensPose()
        live = lens.draw(canvas, bounds, 26f * d, if (sourceEnabled) shader else null, pose,
            fingerX, fingerY, scenePose.light, opaque)
        paint.color = -1
        paint.textSize = 16f * d
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("Hold and drag", bounds.centerX() + pose.x, bounds.centerY() + 5f * d + pose.y, paint)
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 12f * d
        canvas.drawText("${if (live) "Refractive" else "Opaque"} · frame ${++frames}", 12f * d, 28f * d, paint)
        if (moving || !scenePose.settled) postInvalidateOnAnimation()
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!bounds.contains(event.x, event.y)) return false
                originX = event.x; originY = event.y
                fingerX = event.x; fingerY = event.y; down = true
            }
            MotionEvent.ACTION_MOVE -> { fingerX = event.x; fingerY = event.y }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> down = false
        }
        val kind = when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> GlassInput.Kind.Down
            MotionEvent.ACTION_MOVE -> GlassInput.Kind.Move
            MotionEvent.ACTION_UP -> GlassInput.Kind.Up
            else -> GlassInput.Kind.Cancel
        }
        controller.input(GlassInput(1, event.x, event.y, event.eventTime * 1_000_000, kind),
            Region(bounds.left, bounds.top, bounds.right, bounds.bottom))
        invalidate()
        return true
    }
}
