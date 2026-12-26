package io.github.breezewind.isle

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun PanelTitle(title: String, icon: ImageVector, close: () -> Unit, right: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 55.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon,null,Modifier.size(23.dp),tint = Peach)
        Text(title, Modifier.weight(1f).padding(start = 10.dp), color = Cream,
            fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        right()
        IconButton(onClick = close) {
            Icon(Icons.Rounded.Close,"收起",Modifier.size(21.dp),tint = Haze)
        }
    }
}

@Composable
internal fun PaperColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp).padding(bottom = 23.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),content = content)
}

@Composable
internal fun Sketchbook(vm: CabinModel, close: () -> Unit) {
    val b = vm.room.book
    var selected by rememberSaveable { mutableStateOf(if(vm.room.pose==Pose.DRAW && b.keeps(Page.WHALE) && !vm.room.quiet) Page.WHALE else b.pages.lastOrNull()?.page ?: Page.WHALE) }
    var name by rememberSaveable { mutableStateOf(b.whale) }
    val note = b.pages.find { it.page == selected }
    val unlocked = note != null
    val clean = Room.cleanName(name)
    fun save() {
        if (clean.isNotBlank() && clean != b.whale) {
            vm.rename(clean)
            close()
        }
    }
    PaperColumn {
        PanelTitle("窗边画本", Icons.Outlined.AutoStories, close) {
            Text("已画 ${b.pages.size} / 4", color = Haze, fontSize = 13.sp)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Page.entries.forEachIndexed { i,page ->
                val current = selected == page
                val has = b.keeps(page)
                Row(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(if(current) Peach else Foam)
                    .clickable(role = Role.Tab) { selected = page },
                    verticalAlignment = Alignment.CenterVertically,horizontalArrangement = Arrangement.Center) {
                    val c = if (current) Ink else if (has) Cream else Haze
                    Icon(when {
                        !has -> Icons.Outlined.Lock
                        page == Page.WHALE -> Icons.Outlined.Waves
                        page == Page.PAIR -> Icons.Outlined.LocalCafe
                        page == Page.MOON -> Icons.Outlined.Bedtime
                        else -> Icons.Outlined.WbTwilight
                    }, "第 ${i+1} 页",Modifier.size(17.dp),tint=c)
                    Text(" 0${i+1}",color=c,fontSize=13.sp)
                }
            }
        }
        if (unlocked) {
            Doodle(selected)
        } else {
            Box(Modifier.fillMaxWidth().aspectRatio(2.36f).background(Foam,RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Draw,null,Modifier.size(37.dp),tint = Haze)
            }
        }
        val hasName = selected == Page.WHALE && b.whale.isNotBlank()
        Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
            Text(if(hasName) b.whale else selected.title,Modifier.weight(1f),
                fontSize = 19.sp,color = Cream, fontWeight = FontWeight.Bold)
            if(note != null) {
                val date = Instant.ofEpochMilli(note.at).atZone(ZoneId.systemDefault())
                Text(date.format(DateTimeFormatter.ofPattern("M 月 d 日")),color = Haze,fontSize = 13.sp)
            }
        }
        val hint = when {
            hasName -> "这名字是你取的。尾巴翘起来那一点，是我偷偷加的。"
            selected == Page.PAIR && unlocked && b.cup != null -> "你的杯子是${b.cup.label}色。每次一起画画，桌上就多占一小块。"
            selected == Page.PAIR && unlocked -> "两只杯子挤一张桌。挑吧，你想要哪只？"
            unlocked -> selected.hint
            selected == Page.LIGHT -> "等会儿戳戳右边的圆窗，陪我看一会儿海。"
            selected == Page.MOON -> "按「陪我」让我打个盹，或者替我关灯。"
            selected == Page.PAIR -> "一起专心待满一小段时间，哪怕一分钟也行。"
            else -> "等我醒了，来翻桌上的画本。"
        }
        Text(hint,color = Haze,fontSize = 15.sp,lineHeight = 22.sp)
        if (selected == Page.PAIR && unlocked) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (cup in Cup.entries) {
                    val color = if(cup == Cup.BLUE) Sea else Peach
                    OutlinedButton({
                        vm.chooseCup(cup)
                        close()
                    },Modifier.weight(1f),contentPadding = PaddingValues(horizontal = 8.dp,vertical = 12.dp),
                        border = BorderStroke(1.dp,color.copy(.64f))) {
                        Icon(Icons.Outlined.LocalCafe,null,Modifier.size(18.dp),tint = color)
                        Text(if (b.cup == cup) " 我的${cup.label}杯" else " 要${cup.label}色的",color = color)
                    }
                }
            }
        }
        if (selected == Page.WHALE && unlocked) {
            OutlinedTextField(name,{ name = it.take(12) },Modifier.fillMaxWidth(),
                singleLine = true, shape = RoundedCornerShape(17.dp),
                label = { Text("小鲸鱼的名字") },placeholder = { Text("给它起个名字") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                supportingText = if (clean != name) ({Text("仅保留汉字、字母、数字和间隔号")}) else null)
            SunButton(if (hasName) "换个名字" else "写在画上", Icons.Outlined.Edit,
                Modifier.fillMaxWidth(), enabled = clean.isNotBlank() && clean != b.whale) { save() }
        }
    }
}

@Composable
internal fun QuietPanel(vm: CabinModel, close: () -> Unit) {
    var minutes by rememberSaveable { mutableIntStateOf(25) }
    PaperColumn {
        PanelTitle("一起待一会儿", Icons.Outlined.LocalCafe, close)
        Text("你忙你的，我在旁边画画。",fontSize = 18.sp,color = Cream,fontWeight = FontWeight.Medium)
        Text("小窗里也能看时间。离开后会继续计时，回来再看画本。到点不会响铃或发通知。",
            fontSize = 14.sp,lineHeight = 22.sp,color = Haze)
        Text("专注时长 · 分钟",color = Peach,fontSize = 14.sp)
        Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(1,5,15,25,45).forEach { n ->
                val chosen = minutes == n
                Box(Modifier.weight(1f).height(49.dp).clip(RoundedCornerShape(15.dp))
                    .background(if(chosen) Peach else Foam).clickable(role = Role.RadioButton) { minutes = n },
                    contentAlignment = Alignment.Center) {
                    Text(n.toString(),color = if(chosen) Ink else Cream,fontSize = 17.sp,fontWeight = FontWeight.Medium)
                }
            }
        }
        SunButton("一起专心 $minutes 分钟",Icons.Outlined.HourglassTop,Modifier.fillMaxWidth()) {
            vm.quiet(minutes)
            close()
        }
        TextButton(onClick = {
            vm.doAction(SceneAction.REST)
            close()
        },modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Bedtime,null,Modifier.size(18.dp),tint = Haze)
            Text(" 让她打个盹 · 20 分钟",color = Haze,fontSize = 14.sp)
        }
    }
}
