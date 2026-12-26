package io.github.breezewind.isle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

private val Paper = Color(0xFFFFEBCD)
private val Pencil = Color(0xFF364261)
private val Water = Color(0xFF749BAA)
private val Sun = Color(0xFFE58F60)

/** Hand-drawn paths in page coordinates. No remote assets or bitmap scaling. */
@Composable
internal fun Doodle(page: Page) {
    Canvas(Modifier.fillMaxWidth().aspectRatio(2.36f)
        .clip(RoundedCornerShape(19.dp)).background(Paper)
        .semantics { contentDescription = "手稿，${page.title}" }) {
        val s = size.width / 320f
        scale(s, s, Offset.Zero) {
            for (i in 0..10) drawLine(Water.copy(.18f),Offset(0f,8f+12*i),Offset(320f,8f+12*i),.75f)
            drawLine(Sun.copy(.42f),Offset(26f,0f),Offset(26f,140f),1f)
            for (i in 0..4) {
                val at = Offset(10f,17f+i*25)
                drawCircle(Pencil.copy(.3f),3.5f,at)
                drawLine(Ink,Offset(0f,at.y),at,3.5f, StrokeCap.Round)
            }
            fun trace(fill: Color? = null, line: Color = Pencil, width: Float = 2f, block: Path.()->Unit) {
                val p = Path().apply(block)
                if (fill != null) drawPath(p,fill)
                drawPath(p,line,style=Stroke(width,cap=StrokeCap.Round,join=StrokeJoin.Round))
            }
            fun shine(x: Float,y: Float,r: Float) {
                drawLine(Sun, Offset(x-r,y), Offset(x+r,y),1.7f,StrokeCap.Round)
                drawLine(Sun, Offset(x,y-r*1.4f), Offset(x,y+r*1.4f),1.7f,StrokeCap.Round)
            }
            fun wave(x: Float, y: Float, w: Float) {
                trace(line=Water,width=1.7f) {
                    moveTo(x,y)
                    cubicTo(x+.25f*w,y-8f,x+.68f*w,y+8f,x+w,y-1f)
                }
            }
            if (page!=Page.PAIR) {
                wave(65f,107f,187f)
                wave(86f,115f,86f)
                wave(186f,113f,44f)
                wave(240f,106f,36f)
            }
            when (page) {
                Page.WHALE -> {
                    trace(Water) {
                        moveTo(220f,69f)
                        cubicTo(212f,29f,96f,33f,94f,72f)
                        cubicTo(92f,101f,187f,120f,225f,80f)
                        cubicTo(234f,72f,245f,62f,247f,49f)
                        cubicTo(262f,48f,267f,37f,268f,25f)
                        cubicTo(257f,31f,243f,28f,240f,41f)
                        cubicTo(233f,27f,217f,32f,210f,28f)
                        cubicTo(214f,46f,224f,46f,235f,49f)
                        cubicTo(235f,59f,227f,65f,220f,69f)
                        close()
                    }
                    trace(Paper) {
                        moveTo(94f,74f)
                        cubicTo(136f,87f,189f,95f,222f,82f)
                        cubicTo(188f,119f,97f,101f,94f,74f)
                    }
                    trace(Water) {
                        moveTo(160f,76f); cubicTo(173f,97f,194f,92f,195f,89f)
                        cubicTo(188f,87f,188f,77f,179f,74f)
                    }
                    drawCircle(Pencil,3.6f,Offset(121f,65f))
                    drawCircle(Paper,1f,Offset(122f,64f))
                    drawOval(Sun,Offset(128f,68f), Size(10f,4f))
                    trace(line=Water) {
                        moveTo(139f,38f); cubicTo(138f,23f,121f,20f,122f,27f)
                        moveTo(144f,38f); cubicTo(147f,15f,166f,15f,167f,24f)
                    }
                    shine(77f,58f,4f); shine(266f,77f,6f); shine(189f,24f,3f)
                }
                Page.LIGHT -> {
                    drawCircle(Sun.copy(.21f),29f,Offset(139f,46f))
                    drawCircle(Sun.copy(.39f),19f,Offset(139f,46f))
                    trace(Water) {
                        moveTo(93f,73f); quadraticTo(161f,92f,240f,71f)
                        lineTo(220f,97f); quadraticTo(164f,105f,116f,96f); close()
                    }
                    trace(Paper) { moveTo(158f,80f);lineTo(158f,51f);lineTo(201f,51f);lineTo(209f,77f);close() }
                    trace(Sun) { moveTo(152f,51f);lineTo(168f,40f);lineTo(196f,40f);lineTo(210f,51f);close() }
                    drawRoundRect(Water,Offset(169f,58f),Size(22f,13f),CornerRadius(2f))
                    trace { moveTo(112f,77f);lineTo(112f,28f);lineTo(139f,28f);lineTo(139f,37f) }
                    drawCircle(Sun,8f,Offset(139f,46f))
                    drawCircle(Pencil,8f,Offset(139f,46f),style=Stroke(1.6f))
                    shine(250f,34f,5f);shine(79f,42f,3f)
                }
                Page.MOON -> {
                    trace(Sun.copy(.76f)) {
                        moveTo(172f,15f)
                        cubicTo(100f,22f,143f,128f,203f,65f)
                        cubicTo(156f,85f,147f,33f,172f,15f)
                    }
                    shine(191f,31f,5f);shine(214f,42f,3f);shine(95f,64f,4f)
                    trace(line=Sun) {
                        moveTo(141f,92f);lineTo(191f,92f); moveTo(154f,99f);lineTo(175f,99f)
                    }
                    wave(58f,86f,61f);wave(201f,85f,70f)
                }
                Page.PAIR -> {
                    fun cup(x: Float, y: Float, c: Color) = translate(x,y) {
                        drawOval(Pencil.copy(.15f),Offset(-35f,37f),Size(78f,12f))
                        drawOval(c,Offset(12f,2f),Size(34f,26f),style=Stroke(7f))
                        trace(c) {
                            moveTo(-30f,0f);lineTo(-24f,35f);cubicTo(-24f,44f,24f,44f,24f,35f)
                            lineTo(30f,0f);close()
                        }
                        drawOval(Paper,Offset(-30f,-7f), Size(60f,14f))
                        drawOval(Pencil,Offset(-30f,-7f), Size(60f,14f),style=Stroke(1.8f))
                        drawOval(Pencil,Offset(-23f,-3f), Size(46f,8f))
                        drawCircle(Paper,5f,Offset(-5f,23f))
                        trace(line=Pencil.copy(.7f),width=1.4f) {
                            moveTo(-8f,-15f);cubicTo(2f,-28f,-14f,-28f,-5f,-39f)
                            moveTo(4f,-14f);cubicTo(13f,-23f,0f,-24f,7f,-34f)
                        }
                    }
                    cup(115f,56f,Water);cup(214f,68f,Sun)
                    shine(66f,75f,4f);shine(261f,43f,5f)
                }
            }
        }
    }
}
