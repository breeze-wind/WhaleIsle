package io.github.breezewind.isle

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.input.key.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ChatPanel(vm: CabinModel, settings: () -> Unit, close: () -> Unit) {
    val room = vm.room
    val lines = room.book.history
    val list = rememberLazyListState()
    val total = LocalWindowInfo.current.containerSize.height
    val height = if (total < with(LocalDensity.current) { 515.dp.toPx() }) .96f else .73f
    val keyboard = WindowInsets.ime
    val error = vm.lastError
    val count = lines.count { it.pending }
    var restore by remember { mutableStateOf<String?>(null) }
    // The newest queued message remains visible even as its predecessors get replies.
    LaunchedEffect(lines.lastOrNull()?.id,lines.size,count) {
        if(lines.isNotEmpty()) list.scrollToItem(0)
    }
    Column(Modifier.fillMaxWidth().fillMaxHeight(height).windowInsetsPadding(keyboard)
        .padding(horizontal = 17.dp).padding(bottom = 10.dp)) {
        PanelTitle("大肥鱼",Icons.Outlined.Forum,close) {
            Row(Modifier.clip(CircleShape).background(Foam).clickable(role = Role.Button,onClick = settings)
                .padding(vertical = 8.dp,horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(if(vm.online) Sea else Peach,CircleShape))
                Text(if(vm.online) "  DeepSeek" else "  离线短句",color = Cream,fontSize = 12.sp)
                Icon(Icons.Outlined.ChevronRight,null,Modifier.size(15.dp),tint = Haze)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (lines.isEmpty()) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 14.dp)) {
                    Bubble(Line(-1,room.caption,From.ROOM)) {}
                    if(!vm.online) Text("离线能接住一些日常短句。点右上角可设置自由聊天。",
                        Modifier.padding(start = 44.dp,top = 13.dp,end = 12.dp),color = Haze,
                        fontSize = 13.sp,lineHeight = 20.sp)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize(), state = list, reverseLayout = true,
                    verticalArrangement = Arrangement.spacedBy(13.dp),
                    contentPadding = PaddingValues(vertical = 13.dp)) {
                    items(lines.asReversed(),key={it.id}) { line ->
                        Bubble(line) {
                            if(vm.draft.isBlank() || vm.draft == line.text) vm.edit(line.text)
                            else restore = line.text
                        }
                    }
                }
            }
        }
        if(vm.sending) {
            Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(13.dp),strokeWidth = 1.6.dp)
                Text("  在听 · $count 条待回复",Modifier.weight(1f),fontSize = 13.sp,color = Haze)
                TextButton(onClick = vm::cancel) { Text("停止") }
            }
        } else if(lines.isEmpty() && vm.draft.isBlank()) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                val prompts = when {
                    room.quiet -> listOf("你在干嘛","结束专注")
                    room.asleep -> listOf("醒醒","晚安")
                    else -> listOf("你在干嘛",if(room.book.whale.isEmpty()) "鲸鱼叫小满吧" else "鲸鱼叫什么","一起看海","陪我学习")
                }
                prompts.forEach { s ->
                    Text(s,Modifier.clip(CircleShape).background(Foam).clickable { vm.edit(s) }
                        .padding(horizontal = 14.dp,vertical = 10.dp),color = Cream,fontSize = 13.sp)
                }
            }
        }
        if (error.isNotBlank()) Text(error,fontSize = 12.sp,color = Peach)
        Row(Modifier.fillMaxWidth().padding(top = 5.dp),verticalAlignment = Alignment.Bottom) {
            OutlinedTextField(vm.draft,vm::edit,Modifier.weight(1f).onPreviewKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.NumPadEnter) && !event.isShiftPressed) {
                    if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) vm.enqueue()
                    true
                } else false
            },
                placeholder = { Text("想说点什么…", color = Haze) },
                shape = RoundedCornerShape(22.dp),maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Foam,
                    focusedContainerColor = Foam,unfocusedBorderColor = Color.Transparent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { vm.enqueue() }))
            Spacer(Modifier.width(9.dp))
            IconButton(onClick = { vm.enqueue() }, enabled = vm.draft.isNotBlank(),
                modifier = Modifier.padding(bottom = 3.dp).size(50.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Peach,
                    contentColor = Ink,disabledContainerColor = Foam,disabledContentColor = Haze)) {
                Icon(Icons.AutoMirrored.Rounded.Send,"发送",Modifier.size(23.dp))
            }
        }
    }
    if(restore != null) {
        AlertDialog(onDismissRequest = { restore = null },
            title = { Text("替换现在的草稿？") },text = { Text("只取回到输入框，不会自动发送。") },
            confirmButton = { TextButton({ vm.edit(restore.orEmpty()); restore = null }) { Text("取回原文") } },
            dismissButton = { TextButton({restore = null}) { Text("保留草稿") } })
    }
}

@Composable
private fun Bubble(line: Line, restore: () -> Unit) {
    val mine = line.from == From.ME
    if (line.from == From.NOTICE) {
        Text(line.text,Modifier.fillMaxWidth().padding(horizontal = 19.dp),color = Peach,
            textAlign = TextAlign.Center,fontSize = 13.sp,lineHeight = 19.sp)
        return
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement = if(mine) Arrangement.End else Arrangement.Start) {
        if(!mine) {
            Image(painterResource(R.drawable.harbor),null,Modifier.size(35.dp).clip(CircleShape),
                alignment = BiasAlignment(0f,-.62f), contentScale = ContentScale.Crop)
            Spacer(Modifier.width(9.dp))
        }
        Column(Modifier.fillMaxWidth(if(mine) .8f else .90f),
            horizontalAlignment = if(mine) Alignment.End else Alignment.Start) {
            val shape = RoundedCornerShape(if(mine) 20.dp else 5.dp,if(mine) 5.dp else 20.dp,20.dp,20.dp)
            val box = Modifier.clip(shape).background(if(mine) Peach else Foam)
                .then(if(mine) Modifier.clickable(onClickLabel = "取回原文",onClick = restore) else Modifier)
                .padding(horizontal = 15.dp,vertical = 11.dp)
            val content: @Composable () -> Unit = {
                Text(line.text,color = if(mine) Ink else Cream,fontSize = 16.sp,lineHeight = 24.sp)
            }
            Box(box) { if(mine) content() else SelectionContainer { content() } }
            if(line.pending) Text("等待回复",Modifier.padding(top = 3.dp),fontSize = 11.sp,color = Haze)
        }
    }
}
