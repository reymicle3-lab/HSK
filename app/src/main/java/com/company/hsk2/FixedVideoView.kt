package com.company.hsk2

import android.content.Context
import android.util.AttributeSet
import android.widget.VideoView

class FixedVideoView(context: Context, attrs: AttributeSet) : VideoView(context, attrs) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = getDefaultSize(0, widthMeasureSpec)
        val height = getDefaultSize(0, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }
}