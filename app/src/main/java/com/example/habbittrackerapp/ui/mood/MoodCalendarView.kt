package com.example.habbittrackerapp.ui.mood

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.MoodEntry
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

class MoodCalendarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var moodEntries = mapOf<String, MoodEntry>()
    private var currentDate = Calendar.getInstance()
    private var selectedDate: String? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    private val dayNames = arrayOf("S", "M", "T", "W", "T", "F", "S")
    private var cellSize = 0f
    private var startX = 0f
    private var startY = 0f

    var onDateSelected: ((String, MoodEntry?) -> Unit)? = null

    init {
        setupPaints()
    }

    private fun setupPaints() {
        // Date number paint
        textPaint.apply {
            textSize = 42f
            textAlign = Paint.Align.CENTER
            color = ContextCompat.getColor(context, android.R.color.black)
            typeface = Typeface.DEFAULT
        }

        // Header text paint
        headerPaint.apply {
            textSize = 48f
            textAlign = Paint.Align.CENTER
            color = ContextCompat.getColor(context, android.R.color.black)
            typeface = Typeface.DEFAULT_BOLD
        }

        // Selected date background
        selectedPaint.apply {
            color = ContextCompat.getColor(context, R.color.colorPrimary)
            style = Paint.Style.FILL
        }

        // Day names paint
        paint.apply {
            textSize = 36f
            textAlign = Paint.Align.CENTER
            color = ContextCompat.getColor(context, android.R.color.darker_gray)
            typeface = Typeface.DEFAULT_BOLD
        }

        // Emoji paint
        emojiPaint.apply {
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
    }

    fun setMoodEntries(entries: List<MoodEntry>) {
        moodEntries = entries.associateBy { it.date }
        invalidate()
    }

    fun setCurrentMonth(year: Int, month: Int) {
        currentDate.set(year, month, 1)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cellSize = (w - paddingLeft - paddingRight).toFloat() / 7
        startX = paddingLeft.toFloat()
        startY = paddingTop.toFloat() + 120f // Space for month/year header + day names
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // Draw month/year header
        val monthYear = monthYearFormat.format(currentDate.time)
        canvas.drawText(
            monthYear,
            (width / 2).toFloat(),
            paddingTop + 60f,
            headerPaint
        )

        // Draw day names header
        for (i in dayNames.indices) {
            canvas.drawText(
                dayNames[i],
                startX + (i + 0.5f) * cellSize,
                startY - 20f,
                paint
            )
        }

        // Calculate calendar grid
        val calendar = Calendar.getInstance()
        calendar.time = currentDate.time
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        
        val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1
        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        
        var row = 0
        var col = firstDayOfWeek

        // Draw calendar dates
        for (day in 1..daysInMonth) {
            val x = startX + (col + 0.5f) * cellSize
            val y = startY + (row + 0.5f) * cellSize

            // Create date string for this day
            calendar.set(Calendar.DAY_OF_MONTH, day)
            val dateStr = dateFormat.format(calendar.time)
            
            // Check if this date is selected
            val isSelected = dateStr == selectedDate
            
            // Draw selection background
            if (isSelected) {
                canvas.drawCircle(x, y - 10f, cellSize * 0.35f, selectedPaint)
                textPaint.color = Color.WHITE
            } else {
                textPaint.color = ContextCompat.getColor(context, android.R.color.black)
            }

            // Draw day number
            canvas.drawText(day.toString(), x, y, textPaint)

            // Draw mood emoji if exists
            val moodEntry = moodEntries[dateStr]
            if (moodEntry != null) {
                // Draw emoji below the date number
                canvas.drawText(
                    moodEntry.emoji,
                    x,
                    y + 35f, // Position emoji below date
                    emojiPaint
                )
            }

            col++
            if (col >= 7) {
                col = 0
                row++
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val x = event.x
            val y = event.y

            // Calculate which date was tapped
            if (y >= startY && y < startY + cellSize * 6) { // 6 rows max
                val col = ((x - startX) / cellSize).toInt()
                val row = ((y - startY) / cellSize).toInt()

                if (col >= 0 && col < 7) {
                    // Calculate the day number
                    val calendar = Calendar.getInstance()
                    calendar.time = currentDate.time
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    
                    val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1
                    val day = row * 7 + col - firstDayOfWeek + 1
                    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)

                    if (day >= 1 && day <= daysInMonth) {
                        calendar.set(Calendar.DAY_OF_MONTH, day)
                        val dateStr = dateFormat.format(calendar.time)
                        
                        selectedDate = dateStr
                        invalidate()
                        
                        val moodEntry = moodEntries[dateStr]
                        onDateSelected?.invoke(dateStr, moodEntry)
                        return true
                    }
                }
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = (cellSize * 7 + paddingTop + paddingBottom + 120f).toInt()
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height)
    }
}