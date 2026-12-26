package io.github.breezewind.isle

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/** A little of the harbor extends around the page on a tablet or landscape screen. */
@Composable
internal fun NightWater(modifier: Modifier, pose: Pose) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val tide = when(pose) {
            Pose.NAP -> Color(0xFF795394)
            Pose.DRAW -> Color(0xFF4695AD)
            else -> Color(0xFF7B71B8)
        }
        drawRect(Brush.radialGradient(listOf(tide.copy(.31f),Color.Transparent),
            center = Offset(.92f*w, .06f*h),radius = .9f*w))
        drawRect(Brush.radialGradient(listOf(Amber.copy(.13f),Color.Transparent),
            center = Offset(w,.92f*h),radius = .55f*w))
        for (i in 0 until 41) {
            val x = w*(.09f + (i*.618034f)%1f * .9f)
            val y = h*(.1f + (i*.73205f)%1f*.87f)
            if (y > h*.32f && y < h*.76f) continue
            val r = (.55f + (i%3)*.22f).dp.toPx()
            val color = (if(i%4==0) Peach else Cream).copy(.28f+.14f*sin(i.toFloat()))
            drawCircle(color,r,Offset(x,y))
            if (i%6==0) {
                drawLine(color, Offset(x-3f*r,y),Offset(x+3f*r,y),r)
                drawLine(color, Offset(x,y-5f*r),Offset(x,y+5f*r),r)
            }
        }
        for (i in 0..5) {
            val off = 1f - i*.021f
            val p = Path().apply {
                moveTo(0f,h*(off+.1f))
                cubicTo(.35f*w, h*(off-.18f), .58f*w,h*(off+.05f),w,h*(off-.12f))
                lineTo(w,h)
                lineTo(0f,h)
                close()
            }
            drawPath(p, Brush.verticalGradient(listOf(tide.copy(.12f),Color.Transparent),h*.76f,h))
            drawPath(p, Cream.copy(.055f),style = Stroke(.65.dp.toPx()))
        }
    }
}
