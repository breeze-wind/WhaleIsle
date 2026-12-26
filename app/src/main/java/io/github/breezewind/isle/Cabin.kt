package io.github.breezewind.isle

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

internal val Ink = Color(0xFF101526)
internal val Sheet = Color(0xFF191F33)
internal val Foam = Color(0xFF2A314A)
internal val Cream = Color(0xFFFFF7EB)
internal val Peach = Color(0xFFFFCEA6)
internal val Amber = Color(0xFFFFB380)
internal val Sea = Color(0xFFAEE6DE)
internal val Haze = Color(0xFFB7BED1)
internal val Glass = Color(0xFF11182B).copy(.56f)
internal val Chalk = Cream.copy(.12f)
private val scheme = darkColorScheme(primary = Peach, onPrimary = Ink, secondary = Sea,
    background = Ink, surface = Sheet, onSurface = Cream, onBackground = Cream,
    surfaceContainer = Foam, onSurfaceVariant = Haze, outline = Haze.copy(.54f), error = Color(0xFFFFACA7))

internal enum class Panel { BOOK, QUIET, CHAT, SETTINGS }

internal fun timeLeft(until: Long, now: Long): String {
    val sec = (until - now + 999L).coerceAtLeast(0L) / 1000L
    return String.format(Locale.ROOT, "%02d:%02d", sec / 60, sec % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Cabin(vm: CabinModel, mini: Boolean, visible: Boolean, pin: () -> Unit) {
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val room = vm.room
    val active = visible && panel == null
    LaunchedEffect(visible, panel) {
        while (visible) {
            now = System.currentTimeMillis()
            vm.tick(now, panel == null)
            delay(1000L - now % 1000L)
        }
    }
    fun book() {
        if (!room.quiet && !room.asleep && !room.book.keeps(Page.WHALE)) vm.doAction(SceneAction.DESK)
        panel = Panel.BOOK
    }
    fun act(action: SceneAction) {
        if (action == SceneAction.DESK) {
            vm.doAction(action)
            panel = Panel.BOOK
        } else vm.doAction(action)
    }
    MaterialTheme(colorScheme = scheme) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Ink)) {
            val wide = !mini && maxWidth > maxHeight * 1.02f && maxWidth >= 530.dp
            val compact = mini || maxWidth < 255.dp || maxHeight < 275.dp
            val left = if (wide) minOf(.49f, .79f * maxHeight.value / maxWidth.value) else 1f
            val crop = ArtViewport(maxWidth.value * left, maxHeight.value)
            val short = !wide && maxHeight < 690.dp
            val pixels = constraints.maxHeight
            var deskLimit by remember(constraints) { mutableFloatStateOf(1f) }
            RoomArt(room, active, !compact, ::act, if(wide) 1f else deskLimit,
                Modifier.fillMaxWidth(left).fillMaxHeight())
            if (compact) {
                if (room.quiet || room.asleep) {
                    Text(timeLeft(maxOf(room.book.quietUntil,room.book.napUntil),now),
                        Modifier.align(Alignment.BottomCenter).padding(8.dp)
                            .background(Glass,CircleShape).padding(horizontal = 10.dp,vertical = 3.dp),
                        color = Cream,fontSize = 14.sp,fontFamily = FontFamily.Monospace)
                }
            } else {
                if (!wide) {
                    val shade = (1f - ((if(short) 142f else 185f) * LocalDensity.current.fontScale) / maxHeight.value)
                        .coerceIn(.52f,.80f)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        0f to Ink.copy(.66f), .18f to Color.Transparent, shade-.19f to Color.Transparent,
                        shade-.06f to Ink.copy(.34f), shade+.03f to Ink.copy(.89f), 1f to Ink.copy(.985f)
                    )))
                }
                if (wide) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(1f-left+.09f).align(Alignment.CenterEnd)
                        .background(Brush.horizontalGradient(0f to Color.Transparent,.145f to Ink,1f to Ink)))
                    NightWater(Modifier.fillMaxWidth(1f-left).fillMaxHeight().align(Alignment.CenterEnd),room.pose)
                    Box(Modifier.fillMaxWidth().fillMaxHeight(.2f).background(
                        Brush.verticalGradient(listOf(Ink.copy(.68f),Color.Transparent))))
                }
                Row(Modifier.fillMaxWidth().statusBarsPadding().displayCutoutPadding()
                    .padding(horizontal = 17.dp, vertical = 9.dp),verticalAlignment = Alignment.CenterVertically) {
                    Crest()
                    Column(Modifier.padding(start = 9.dp).weight(1f)) {
                        Text("鲸 屿",color = Cream,fontSize = 20.sp,fontWeight = FontWeight.Bold,letterSpacing = 1.8.sp)
                        Text("相伴第 ${room.book.days(now)} 天",color = Cream.copy(.8f),fontSize = 11.sp)
                    }
                    if (!crop.lampVisible && !room.asleep && !room.quiet) {
                        GlassButton(Icons.Outlined.Bedtime, "关灯，打个盹") { act(SceneAction.LAMP) }
                        Spacer(Modifier.width(2.dp))
                    }
                    GlassButton(Icons.Outlined.PictureInPictureAlt,"小窗陪伴",pin)
                    Spacer(Modifier.width(6.dp))
                    GlassButton(Icons.Outlined.Tune,"偏好设置") { panel = Panel.SETTINGS }
                }
                val position = if (wide) Alignment.CenterEnd else Alignment.BottomCenter
                val body = Modifier.align(position).fillMaxWidth(if (wide) 1f - left else 1f)
                    .navigationBarsPadding().displayCutoutPadding()
                    .padding(horizontal = if(maxWidth < 358.dp) 15.dp else 23.dp)
                    .padding(top = if(wide) 78.dp else 0.dp, bottom = if (wide) 5.dp else if(short) 8.dp else 17.dp)
                val spacious = wide && maxHeight >= 400.dp && maxWidth >= 680.dp
                Box(body, contentAlignment = Alignment.Center) {
                    RoomControls(room, now, Modifier.widthIn(max = 490.dp).fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            if (!wide && pixels > 0) deskLimit = coords.positionInRoot().y / pixels - .008f
                        }, spacious, short, vm::doAction, ::book) { panel = it }
                }
            }
        }
        if (panel != null && !mini) {
            val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { panel = null }, sheetState = state,
                containerColor = Sheet, contentColor = Cream, scrimColor = Ink.copy(.36f),
                shape = RoundedCornerShape(topStart = 29.dp, topEnd = 29.dp),
                dragHandle = {
                    Box(Modifier.padding(top = 9.dp,bottom = 4.dp).size(36.dp,4.dp)
                        .background(Haze.copy(.32f),CircleShape))
                }
            ) {
                when (panel) {
                    Panel.CHAT -> ChatPanel(vm, settings = { panel = Panel.SETTINGS }) { panel = null }
                    Panel.BOOK -> Sketchbook(vm) { panel = null }
                    Panel.QUIET -> QuietPanel(vm) { panel = null }
                    Panel.SETTINGS -> Preferences(vm) { panel = null }
                    null -> Unit
                }
            }
        }
    }
}


@Composable
private fun RoomControls(
    room: Room, now: Long, modifier: Modifier, spacious: Boolean, short: Boolean, act: (SceneAction) -> Unit,
    book: () -> Unit, open: (Panel) -> Unit
) {
    val quiet = room.quiet
    val nap = room.asleep
    val subject = if (quiet) "陪你专心" else room.pose.label
    Column(modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(bottom = if(short) 4.dp else 8.dp),verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).background(if(quiet) Sea else Peach,CircleShape))
            Text("大肥鱼",Modifier.padding(start = 9.dp),color = Peach,fontWeight = FontWeight.SemiBold,
                fontSize = if(spacious) 23.sp else 15.sp,letterSpacing = .6.sp)
            Text("  ·  $subject",color = Cream.copy(.84f),fontSize = if(spacious) 16.sp else 13.sp)
            if (quiet || nap) {
                Spacer(Modifier.weight(1f))
                Text(timeLeft(maxOf(room.book.napUntil,room.book.quietUntil),now),color = Sea,
                    fontWeight = FontWeight.Bold, fontSize = 17.sp, fontFamily = FontFamily.Monospace)
            }
        }
        val words: @Composable (String) -> Unit = { line ->
            Text(line,Modifier.fillMaxWidth().heightIn(min = if(short) 44.dp else 54.dp).clickable { open(Panel.CHAT) },
                color = Cream,fontSize = if(spacious) 21.sp else if(short) 17.sp else 18.sp,
                lineHeight = if(spacious) 31.sp else if(short) 22.sp else 26.sp,letterSpacing = .25.sp,
                maxLines = 3,overflow = TextOverflow.Ellipsis)
        }
        if (room.book.still) words(room.caption)
        else AnimatedContent(room.caption, label = "caption") { words(it) }
        Spacer(Modifier.height(if(spacious) 26.dp else if(short) 8.dp else 16.dp))
        Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (quiet || nap) {
                Dock(Icons.Outlined.AutoStories,"画本",book)
                Dock(Icons.Outlined.ChatBubbleOutline,"聊天") { open(Panel.CHAT) }
                Spacer(Modifier.weight(.08f))
                SunButton(if (quiet) "结束专注" else "叫醒她",
                    if (quiet) Icons.Rounded.Pause else Icons.Outlined.WbSunny,
                    Modifier.weight(1f)) { act(if (quiet) SceneAction.BREAK else SceneAction.WAKE) }
            } else {
                Dock(Icons.Outlined.FavoriteBorder,"摸摸") { act(SceneAction.HAIR) }
                Dock(Icons.Outlined.AutoStories,"画本",book)
                Dock(Icons.Outlined.LocalCafe,"陪我") { open(Panel.QUIET) }
                Spacer(Modifier.weight(.08f))
                SunButton("聊一聊",Icons.Rounded.ChatBubble, Modifier.weight(1f)) { open(Panel.CHAT) }
            }
        }
    }
}

@Composable
private fun Dock(icon: ImageVector,label: String,click: () -> Unit) {
    Column(Modifier.width(48.dp).clip(RoundedCornerShape(16.dp))
        .clickable(role = Role.Button,onClick = click).padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon,null,Modifier.size(24.dp),tint = Cream)
        Text(label,Modifier.padding(top = 4.dp),color = Cream,fontSize = 12.sp,maxLines = 1)
    }
}

@Composable
internal fun SunButton(
    label: String, icon: ImageVector?, modifier: Modifier = Modifier,
    enabled: Boolean = true, onClick: () -> Unit
) {
    Row(modifier.heightIn(min = 51.dp).clip(CircleShape)
        .background(if(enabled) Brush.linearGradient(listOf(Color(0xFFFFDBB1),Amber))
            else Brush.linearGradient(listOf(Foam,Foam)))
        .clickable(enabled = enabled,role = Role.Button,onClick = onClick).padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.Center,verticalAlignment = Alignment.CenterVertically) {
        val c = if (enabled) Ink else Haze
        if (icon != null) {
            Icon(icon,null,Modifier.size(19.dp),tint = c)
            Spacer(Modifier.width(7.dp))
        }
        Text(label,color = c,fontSize = 15.sp,fontWeight = FontWeight.Bold,maxLines = 1)
    }
}

@Composable
private fun GlassButton(icon: ImageVector,label: String,click: () -> Unit) {
    IconButton(onClick = click) {
        Box(Modifier.size(40.dp).background(Glass,CircleShape).border(.75.dp,Chalk,CircleShape),
            contentAlignment = Alignment.Center) { Icon(icon,label,Modifier.size(21.dp),tint = Cream) }
    }
}

@Composable
internal fun Crest(modifier: Modifier = Modifier) {
    Canvas(modifier.size(36.dp)) {
        val s = size.minDimension / 36f
        scaleFromCorner(s) {
            val moon = Path().apply {
                moveTo(28f,21f); cubicTo(38f,2f,11f,-2f,6f,13f)
                cubicTo(4f,18f,5f,22f,7f,24f)
            }
            drawPath(moon,Peach,style = Stroke(1.7f,cap = StrokeCap.Round))
            drawCircle(Peach,1.5f,Offset(25f,11f))
            val tail = Path().apply {
                moveTo(17f,27f); cubicTo(16f,19f,10f,24f,9f,14f)
                cubicTo(14f,15f,16f,15f,18f,19f)
                cubicTo(21f,15f,26f,17f,29f,14f)
                cubicTo(27f,23f,21f,20f,19f,27f)
                close()
            }
            drawPath(tail,Cream)
            for (y in listOf(26f,30f)) {
                val wave = Path().apply {
                    moveTo(4f,y); cubicTo(12f,y-5f,22f,y+5f,32f,y)
                }
                drawPath(wave,Cream,style = Stroke(1.65f,cap = StrokeCap.Round))
            }
        }
    }
}
private fun androidx.compose.ui.graphics.drawscope.DrawScope.scaleFromCorner(
    by: Float, block: androidx.compose.ui.graphics.drawscope.DrawScope.()->Unit
) {
    drawContext.canvas.save()
    drawContext.canvas.scale(by,by)
    block()
    drawContext.canvas.restore()
}
