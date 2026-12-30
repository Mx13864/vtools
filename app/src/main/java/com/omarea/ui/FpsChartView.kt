package com.omarea.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import java.util.ArrayList

class FpsChartView : View {
    private var fpsData: ArrayList<Float> = ArrayList()
    private var temperatureData: ArrayList<Float> = ArrayList()
    private var accentColor = 0xFF03A9F4.toInt()

    private val gridPaint = Paint()
    private val fpsPaint = Paint()
    private val tempPaint = Paint()
    private val labelPaint = Paint()

    constructor(context: Context) : super(context) {
        init()
    }

    constructor(context: Context, attrs: AttributeSet) : super(context, attrs) {
        init()
    }

    constructor(context: Context, attrs: AttributeSet, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        init()
    }

    private fun init() {
        val attrsArray = intArrayOf(android.R.attr.colorAccent)
        val typedArray = context.obtainStyledAttributes(attrsArray)
        accentColor = typedArray.getColor(0, accentColor)
        typedArray.recycle()

        gridPaint.isAntiAlias = true
        gridPaint.color = 0x22888888
        gridPaint.style = Paint.Style.STROKE
        gridPaint.strokeWidth = dp2px(1f).toFloat()

        fpsPaint.isAntiAlias = true
        fpsPaint.color = accentColor
        fpsPaint.style = Paint.Style.STROKE
        fpsPaint.strokeWidth = dp2px(1.5f).toFloat()
        fpsPaint.textSize = dp2px(10f).toFloat()

        tempPaint.isAntiAlias = true
        tempPaint.color = 0xFFFF5722.toInt()
        tempPaint.style = Paint.Style.STROKE
        tempPaint.strokeWidth = dp2px(1.5f).toFloat()
        tempPaint.textSize = dp2px(10f).toFloat()

        labelPaint.isAntiAlias = true
        labelPaint.color = 0x88888888.toInt()
        labelPaint.style = Paint.Style.FILL
        labelPaint.textSize = dp2px(10f).toFloat()
    }

    private fun dp2px(dp: Float): Int {
        val scale = context.resources.displayMetrics.density
        return (dp * scale + 0.5f).toInt()
    }

    fun setData(fps: ArrayList<Float>, temperature: ArrayList<Float>) {
        this.fpsData = fps
        this.temperatureData = temperature
        invalidate()
    }

    @SuppressLint("DrawAllocation")
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()
        if (width <= 0 || height <= 0) {
            return
        }

        val paddingLeft = dp2px(34f).toFloat()
        val paddingRight = dp2px(10f).toFloat()
        val paddingTop = dp2px(8f).toFloat()
        val paddingBottom = dp2px(16f).toFloat()
        val chartWidth = width - paddingLeft - paddingRight
        val chartHeight = height - paddingTop - paddingBottom
        if (chartWidth <= 0 || chartHeight <= 0) {
            return
        }

        var maxFps = 60f
        var maxTemp = 0f
        for (value in fpsData) {
            if (value > maxFps) {
                maxFps = value
            }
        }
        for (value in temperatureData) {
            if (value > maxTemp) {
                maxTemp = value
            }
        }
        if (maxFps < 30) {
            maxFps = 30f
        }

        val fpsMaxY = maxFps * 1.1f
        val tempMaxY = if (maxTemp > 0) maxTemp * 1.2f else 45f

        // 网格与刻度
        for (i in 0..3) {
            val y = paddingTop + chartHeight * i / 3f
            canvas.drawLine(paddingLeft, y, paddingLeft + chartWidth, y, gridPaint)
            val label = Math.round(fpsMaxY * (3 - i) / 3f).toString()
            canvas.drawText(label, dp2px(2f).toFloat(), y + dp2px(3f).toFloat(), labelPaint)
        }
        if (maxTemp > 0) {
            val tempTextPaint = Paint(tempPaint)
            tempTextPaint.style = Paint.Style.FILL
            canvas.drawText("" + Math.round(tempMaxY) + "°", paddingLeft + chartWidth + dp2px(2f).toFloat(), paddingTop + dp2px(3f).toFloat(), tempTextPaint)
        }

        // FPS 折线
        if (fpsData.size > 1) {
            val path = Path()
            var lastY = 0f
            for (i in 0 until fpsData.size) {
                val x = paddingLeft + chartWidth * i / (fpsData.size - 1).toFloat()
                val y = paddingTop + chartHeight * (1 - fpsData[i] / fpsMaxY)
                if (i == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
                lastY = y
            }
            canvas.drawPath(path, fpsPaint)
            val fpsLabelPaint = Paint(fpsPaint)
            fpsLabelPaint.style = Paint.Style.FILL
            canvas.drawText("" + Math.round(fpsData.last()) + "fps", paddingLeft + chartWidth - dp2px(36f).toFloat(), Math.min(lastY - dp2px(4f).toFloat(), paddingTop + chartHeight - dp2px(2f).toFloat()), fpsLabelPaint)
        }

        // 温度折线（右侧轴）
        if (temperatureData.size > 1) {
            val path = Path()
            for (i in 0 until temperatureData.size) {
                val x = paddingLeft + chartWidth * i / (temperatureData.size - 1).toFloat()
                val y = paddingTop + chartHeight * (1 - temperatureData[i] / tempMaxY)
                if (i == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }
            canvas.drawPath(path, tempPaint)
        }

        if (fpsData.isEmpty() && temperatureData.isEmpty()) {
            labelPaint.textSize = dp2px(14f).toFloat()
            val text = "暂无记录数据"
            val textWidth = labelPaint.measureText(text)
            canvas.drawText(text, (width - textWidth) / 2f, height / 2f, labelPaint)
        }
    }
}
