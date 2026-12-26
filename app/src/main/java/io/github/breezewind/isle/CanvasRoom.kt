package io.github.breezewind.isle

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Pose.image: Int get() = when (this) {
    Pose.HERE -> R.drawable.harbor
    Pose.DRAW -> R.drawable.draw
    Pose.SEA -> R.drawable.sea
    Pose.SMILE -> R.drawable.smile
    Pose.NAP -> R.drawable.nap
}

/** Decode off the main thread. Only switch when the new frame is ready. */
@Composable
internal fun RoomArt(
    room: Room, active: Boolean, interactive: Boolean,
    select: (SceneAction) -> Unit, deskLimit: Float, modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    val loaded = remember(resources) { mutableStateMapOf<Pose, ImageBitmap>() }
    val target = room.pose
    val latest by rememberUpdatedState(target)
    LaunchedEffect(loaded) {
        val waiting = mutableListOf(target, Pose.SMILE, Pose.HERE, Pose.SEA, Pose.DRAW, Pose.NAP).distinct().toMutableList()
        while (waiting.isNotEmpty()) {
            val pose = latest.takeIf { it in waiting } ?: waiting.first()
            waiting.remove(pose)
            val frame = withContext(Dispatchers.Default) {
                BitmapFactory.decodeResource(resources, pose.image).apply { prepareToDraw() }.asImageBitmap()
            }
            loaded[pose] = frame
        }
    }
    var shown by remember { mutableStateOf(target) }
    var previous by remember { mutableStateOf<Pose?>(null) }
    val mix = remember { Animatable(1f) }
    LaunchedEffect(target, loaded[target], room.book.still) {
        if (loaded[target] != null && shown != target) {
            previous = if (room.book.still) null else shown
            shown = target
            if (previous != null) {
                mix.snapTo(0f)
                mix.animateTo(1f, tween(450))
            }
        }
        previous = null
    }
    BoxWithConstraints(modifier.background(Ink)) {
        val view = remember(maxWidth,maxHeight) { ArtViewport(maxWidth.value,maxHeight.value) }
        // An opaque outgoing frame avoids the brightness dip of two translucent images.
        previous?.let { old ->
            loaded[old]?.let { frame ->
                Image(frame, null, Modifier.fillMaxSize(), alignment = BiasAlignment(0f, -.34f),
                    contentScale = ContentScale.Crop)
            }
        }
        loaded[shown]?.let { frame ->
            Image(frame, null, Modifier.fillMaxSize().graphicsLayer {
                alpha = if (previous != null) mix.value else 1f
            }, alignment = BiasAlignment(0f, -.34f), contentScale = ContentScale.Crop)
        }
        if (!room.book.still && active) {
            SeaLight(target)
            PetSparks(room.book.strokes, target)
        }
        if (interactive && !room.quiet) {
            if (room.asleep) {
                Spot("轻轻叫醒她", .16f, .24f, .69f, .42f) { select(SceneAction.WAKE) }
            } else {
                val split = view.x(.752f).coerceIn(.72f,.815f)
                val top = view.y(.128f).coerceAtLeast(.093f)
                val lower = view.y(.444f)
                val right = if (view.lampVisible) .134f else .025f
                Spot("碰碰她的头发", right, top, split-right, lower-top) { select(SceneAction.HAIR) }
                Spot("一起看窗外的海", split, top, 1f-split, lower-top) { select(SceneAction.WINDOW) }
                if (view.lampVisible) {
                    Spot("关灯，打个盹", 0f, .17f, right, .20f) { select(SceneAction.LAMP) }
                }
                Spot("和她打个招呼", .2f, lower, .55f, .13f) { select(SceneAction.HELLO) }
                val edge = view.deskY - .085f
                val height = minOf(.157f,deskLimit-edge)
                if (height > .036f) {
                    Spot("桌上的画本", .15f, edge, .70f, height) { select(SceneAction.DESK) }
                }
                if (!room.book.hinted && room.pose == Pose.HERE) {
                    HintLights(view, if(height > .036f) edge + height*.5f else null)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.Spot(
    label: String, left: Float, top: Float, w: Float, h: Float, onClick: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(Modifier.offset(maxWidth * left, maxHeight * top).size(maxWidth * w, maxHeight * h)
            .semantics { contentDescription = label }
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick))
    }
}

@Composable
private fun HintLights(view: ArtViewport, desk: Float?) {
    Canvas(Modifier.fillMaxSize()) {
        val points = listOfNotNull(view.hairX to view.hairY, view.seaX to .283f, desk?.let { .548f to it })
        for (point in points) {
            if (point.second > .96f) continue
            val p = Offset(size.width * point.first, size.height * point.second)
            drawCircle(Ink.copy(.18f), 10.dp.toPx(), p)
            drawCircle(Cream.copy(.72f), 9.dp.toPx(), p, style = Stroke(1.dp.toPx()))
            drawCircle(Cream, 3.2.dp.toPx(), p)
        }
    }
}

@Composable
private fun SeaLight(pose: Pose) {
    // Only this drawing layer is invalidated. No animation or timers while hidden.
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            clock.floatValue = withFrameNanos { (it - start) / 1e9f }
            delay(48)
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = clock.floatValue
        for (i in 0 until 18) {
            val speed = .024f + (i % 4) * .008f
            val v = (i * .618f + speed * t) % 1f
            val x = .05f + .9f * (i * .414f % 1f) + .028f * sin(i + t * .6f)
            val y = .78f - v * .72f
            if (x in .23f.. .76f && y in .16f.. .51f) continue
            val strength = sin(PI.toFloat() * v) * (.45f + .25f * cos(1.35f * t + i))
            val c = if (pose == Pose.NAP) Color(0xFFB5DCFF) else Color(0xFFFFE9AA)
            val p = Offset(x * size.width, y * size.height)
            val r = (.55f + .35f * (i % 4)).dp.toPx()
            drawCircle(c.copy(alpha = strength * .16f), r * 2.7f, p)
            drawCircle(c.copy(alpha = strength), r, p)
        }
    }
}

@Composable
private fun PetSparks(strokes: Int, target: Pose) {
    val part = remember { Animatable(1f) }
    LaunchedEffect(strokes) {
        if (strokes > 0 && target == Pose.SMILE) {
            part.snapTo(0f)
            part.animateTo(1f, tween(1250))
        }
    }
    val heart = remember {
        Path().apply {
            moveTo(0f, 7f)
            cubicTo(-16f, -3f, -5f, -12f, 0f, -5f)
            cubicTo(5f, -12f, 16f, -3f, 0f, 7f)
            close()
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = part.value
        if (t >= 1f) return@Canvas
        for (i in 0..4) {
            val x = (.28f + .102f * i + sin(i * 3f + t * 3f) * .035f) * size.width
            val y = (.225f - (.11f + .035f * (i % 3)) * t) * size.height
            val factor = (1f + .4f * (i % 2)) * density * sin(t * 3.14f)
            translate(x, y) {
                rotate(-23f + 10f * i, Offset.Zero) {
                    scale(factor, factor, Offset.Zero) {
                        drawPath(heart, if (i % 2 == 0) Peach else Cream, alpha = 1f - t * t)
                    }
                }
            }
        }
    }
}
