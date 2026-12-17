package uz.altron.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.min

enum class CoreState(val label: String, val spinMs: Long) {
    IDLE("TAYYOR", 8000), LISTENING("TINGLAYAPMAN", 2500), THINKING("O‘YLAYAPMAN", 1200),
    SPEAKING("GAPIRYAPMAN", 3000), ERROR("XATO", 8000)
}

class CoreView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private var angle = 0f
    private val spin = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 8000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { angle = it.animatedValue as Float; invalidate() }
    }
    var state = CoreState.IDLE
        set(v) { field = v; spin.duration = v.spinMs; level = 0f; invalidate() }
    var level = 0f
        set(v) { field = v.coerceIn(0f, 1f) }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); spin.start() }
    override fun onDetachedFromWindow() { spin.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(canvas: Canvas) {
        val x = width / 2f
        val y = height / 2f
        val r = min(x, y) * 0.92f
        paint.color = if (state == CoreState.ERROR) Color.rgb(255, 90, 90) else Color.rgb(0, 229, 255)
        paint.style = Paint.Style.FILL
        for (i in 1..3) {
            paint.alpha = 45
            canvas.drawCircle(x, y, r * 0.13f * i * (1 + level * 0.4f), paint)
        }
        paint.alpha = 255
        paint.style = Paint.Style.STROKE
        for (i in 0..2) {
            val ring = r * (0.6f + i * 0.18f)
            paint.strokeWidth = 9f - i * 2.5f
            box.set(x - ring, y - ring, x + ring, y + ring)
            val turn = angle * (i + 1) * (if (i == 1) -1 else 1)
            for (k in 0..2) canvas.drawArc(box, turn + k * 120, 75f - i * 12, false, paint)
        }
    }
}
