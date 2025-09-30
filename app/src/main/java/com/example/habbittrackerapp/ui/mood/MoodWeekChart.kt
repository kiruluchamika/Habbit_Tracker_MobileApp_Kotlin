package com.example.habbittrackerapp.ui.mood

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.MoodEntry
import kotlin.math.max
import kotlin.math.min

class MoodWeekChart @JvmOverloads constructor(
    context: Context, 
    attrs: AttributeSet? = null, 
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    private var moodData = listOf<Float>()
    private var dayLabels = listOf<String>()
    private var maxScore = 5f
    private var minScore = 1f
    
    private val padding = 40f
    private val pointRadius = 8f
    
    init {
        setupPaints()
    }
    
    private fun setupPaints() {
        // Main line paint
        paint.apply {
            color = ContextCompat.getColor(context, R.color.dc_primary)
            strokeWidth = 6f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        
        // Text paint for labels
        textPaint.apply {
            color = ContextCompat.getColor(context, R.color.dc_text_muted)
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        
        // Grid paint
        gridPaint.apply {
            color = ContextCompat.getColor(context, R.color.dc_stroke)
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        
        // Fill paint for area under curve
        fillPaint.apply {
            color = ContextCompat.getColor(context, R.color.dc_primary_light)
            alpha = 50
            style = Paint.Style.FILL
        }
    }
    
    fun setMoodData(entries: List<MoodEntry>, labels: List<String>) {
        moodData = entries.map { it.score.toFloat() }
        dayLabels = labels
        
        // Calculate range for better visualization
        if (moodData.isNotEmpty()) {
            val dataMax = moodData.maxOrNull() ?: 5f
            val dataMin = moodData.minOrNull() ?: 1f
            
            // Add some padding to the range
            maxScore = min(5f, dataMax + 0.5f)
            minScore = max(1f, dataMin - 0.5f)
        }
        
        invalidate() // Trigger redraw
    }
    
    fun setMoodScores(scores: List<Float>, labels: List<String>) {
        moodData = scores
        dayLabels = labels
        
        // Calculate range for better visualization
        if (moodData.isNotEmpty()) {
            val dataMax = moodData.filter { it > 0 }.maxOrNull() ?: 5f
            val dataMin = moodData.filter { it > 0 }.minOrNull() ?: 1f
            
            // Add some padding to the range
            maxScore = min(5f, dataMax + 0.5f)
            minScore = max(1f, dataMin - 0.5f)
        }
        
        invalidate() // Trigger redraw
    }
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        if (moodData.isEmpty()) return
        
        val chartWidth = width - (padding * 2)
        val chartHeight = height - (padding * 2)
        val chartTop = padding
        val chartBottom = height - padding
        val chartLeft = padding
        
        // Draw grid lines
        drawGrid(canvas, chartLeft, chartTop, chartWidth, chartHeight)
        
        // Draw mood line and points
        drawMoodLine(canvas, chartLeft, chartTop, chartWidth, chartHeight)
        
        // Draw day labels
        drawLabels(canvas, chartLeft, chartWidth, chartBottom)
    }
    
    private fun drawGrid(canvas: Canvas, left: Float, top: Float, width: Float, height: Float) {
        // Horizontal grid lines for mood levels
        for (i in 1..5) {
            val y = top + height - ((i - minScore) / (maxScore - minScore)) * height
            canvas.drawLine(left, y, left + width, y, gridPaint)
        }
    }
    
    private fun drawMoodLine(canvas: Canvas, left: Float, top: Float, width: Float, height: Float) {
        val path = Path()
        val fillPath = Path()
        val points = mutableListOf<PointF>()
        
        // Calculate points
        for (i in moodData.indices) {
            val x = left + (i * width / (moodData.size - 1).coerceAtLeast(1))
            val score = if (moodData[i] > 0) moodData[i] else 0f
            val y = if (score > 0) {
                top + height - ((score - minScore) / (maxScore - minScore)) * height
            } else {
                top + height // Bottom line for no data
            }
            points.add(PointF(x, y))
        }
        
        // Create smooth path
        if (points.size > 1) {
            path.moveTo(points[0].x, points[0].y)
            fillPath.moveTo(points[0].x, top + height) // Start fill from bottom
            fillPath.lineTo(points[0].x, points[0].y)
            
            for (i in 1 until points.size) {
                val prevPoint = points[i - 1]
                val currentPoint = points[i]
                
                // Create smooth curve using quadratic bezier
                val midX = (prevPoint.x + currentPoint.x) / 2
                path.quadTo(prevPoint.x, prevPoint.y, midX, (prevPoint.y + currentPoint.y) / 2)
                fillPath.quadTo(prevPoint.x, prevPoint.y, midX, (prevPoint.y + currentPoint.y) / 2)
                
                if (i == points.size - 1) {
                    path.quadTo(midX, (prevPoint.y + currentPoint.y) / 2, currentPoint.x, currentPoint.y)
                    fillPath.quadTo(midX, (prevPoint.y + currentPoint.y) / 2, currentPoint.x, currentPoint.y)
                }
            }
            
            // Complete fill area
            fillPath.lineTo(points.last().x, top + height)
            fillPath.close()
            
            // Draw fill first
            canvas.drawPath(fillPath, fillPaint)
            
            // Draw line
            canvas.drawPath(path, paint)
        }
        
        // Draw points
        points.forEachIndexed { index, point ->
            if (moodData[index] > 0) { // Only draw points where there's actual data
                // Draw white background circle
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(point.x, point.y, pointRadius + 2, bgPaint)
                
                // Draw colored circle
                val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ContextCompat.getColor(context, R.color.dc_primary)
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(point.x, point.y, pointRadius, pointPaint)
            }
        }
    }
    
    private fun drawLabels(canvas: Canvas, left: Float, width: Float, bottom: Float) {
        for (i in dayLabels.indices) {
            val x = left + (i * width / (dayLabels.size - 1).coerceAtLeast(1))
            val label = dayLabels.getOrNull(i) ?: ""
            canvas.drawText(label, x, bottom + 30, textPaint)
        }
    }
}