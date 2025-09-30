package com.example.habbittrackerapp.ui.habits

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.habbittrackerapp.R
import kotlin.math.min

class CircularProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var progress = 0f
    private var maxProgress = 100f
    
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 12f
        color = ContextCompat.getColor(context, R.color.modern_bg_secondary)
        strokeCap = Paint.Cap.ROUND
    }
    
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 12f
        strokeCap = Paint.Cap.ROUND
    }
    
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 18f
        color = ContextCompat.getColor(context, R.color.modern_text_primary)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    
    private val rect = RectF()
    private var centerX = 0f
    private var centerY = 0f
    private var radius = 0f
    
    private var animator: ValueAnimator? = null

    fun setProgress(newProgress: Float, animate: Boolean = true) {
        val clampedProgress = newProgress.coerceIn(0f, maxProgress)
        
        if (animate) {
            animator?.cancel()
            animator = ValueAnimator.ofFloat(progress, clampedProgress).apply {
                duration = 800
                addUpdateListener { animation ->
                    progress = animation.animatedValue as Float
                    updateProgressColor()
                    invalidate()
                }
                start()
            }
        } else {
            progress = clampedProgress
            updateProgressColor()
            invalidate()
        }
    }
    
    private fun updateProgressColor() {
        val progressPercentage = progress / maxProgress
        
        val color = when {
            progressPercentage >= 0.8f -> ContextCompat.getColor(context, R.color.modern_success)
            progressPercentage >= 0.5f -> ContextCompat.getColor(context, R.color.modern_primary)
            progressPercentage >= 0.3f -> ContextCompat.getColor(context, R.color.modern_warning)
            else -> ContextCompat.getColor(context, R.color.modern_error)
        }
        
        progressPaint.color = color
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        
        centerX = w / 2f
        centerY = h / 2f
        radius = min(w, h) / 2f - backgroundPaint.strokeWidth
        
        rect.set(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // Draw background circle
        canvas.drawCircle(centerX, centerY, radius, backgroundPaint)
        
        // Draw progress arc
        if (progress > 0) {
            val sweepAngle = (progress / maxProgress) * 360f
            canvas.drawArc(rect, -90f, sweepAngle, false, progressPaint)
        }
        
        // Draw percentage text
        val progressPercentage = (progress / maxProgress * 100).toInt()
        val text = "$progressPercentage%"
        
        // Calculate text position (center it vertically)
        val textBounds = Rect()
        textPaint.getTextBounds(text, 0, text.length, textBounds)
        val textY = centerY + textBounds.height() / 2f
        
        canvas.drawText(text, centerX, textY, textPaint)
    }
    
    fun getProgressPercentage(): Int {
        return (progress / maxProgress * 100).toInt()
    }
    
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
    }
}