package io.github.breezewind.isle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class Erase(val title: String, val body: String) {
    CHAT("清空这段聊天？","删除本机的聊天记录和草稿。画本、称呼和设置都会保留。"),
    KEY("忘记密钥？","停止当前请求，关闭在线聊天并删除本机保存的密钥。"),
    ALL("重新认识大肥鱼？","删除鲸屿这个预览版的画本、记录、计时和密钥。此操作无法撤销。")
}

@Composable
private fun SettingLabel(text: String) {
    Text(text,color = Peach,fontSize = 15.sp,fontWeight = FontWeight.SemiBold)
}

@Composable
private fun SettingNote(text: String) {
    Text(text,color = Haze,fontSize = 13.sp,lineHeight = 20.sp)
}

@Composable
internal fun Preferences(vm: CabinModel, close: () -> Unit) {
    val book = vm.room.book
    var nickname by rememberSaveable { mutableStateOf(book.callMe) }
    var pin by rememberSaveable { mutableStateOf(book.pinned) }
    var still by rememberSaveable { mutableStateOf(book.still) }
    var online by rememberSaveable { mutableStateOf(vm.online) }
    // Do not persist input in savedInstanceState, the ViewModel or local history.
    var secret by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var erase by remember { mutableStateOf<Erase?>(null) }
    PaperColumn {
        PanelTitle("偏好设置",Icons.Outlined.Tune,close)
        SettingLabel("她记得的事")
        OutlinedTextField(nickname,{ nickname = it.take(12) },Modifier.fillMaxWidth(),
            label = { Text("她怎么叫你") },placeholder = { Text("留空也可以") },singleLine = true)
        OutlinedTextField(pin,{ pin = it.take(200) },Modifier.fillMaxWidth(),
            label = { Text("让她记住一句话") },placeholder = { Text("比如，烦的时候陪我坐会就行") },
            maxLines = 5,minLines = 2,supportingText = { Text("本地可问「你还记得什么」  ${pin.length}/200") })
        Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
            Text("减少动态效果",Modifier.weight(1f),color = Cream)
            Switch(checked = still,onCheckedChange = { still = it })
        }
        HorizontalDivider(color = Chalk)
        Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SettingLabel("DeepSeek 自由聊天")
                SettingNote(if (vm.online) "已启用" else "当前使用本地短句")
            }
            Switch(checked = online,onCheckedChange = { online = it; error = "" },enabled = !vm.sending)
        }
        if (online) {
            SettingNote("保存后，发送自由聊天消息时，将这句话、最近 20 条已完成的消息（含离线对话）、角色状态、称呼、画本标题、杯子颜色、鲸的名字和你让她记的事发给 DeepSeek。可能产生 API 费用。房间动作和离线指令在本机完成。")
            OutlinedTextField(secret,{ secret = it.trim().take(256) },Modifier.fillMaxWidth(),
                label = { Text(if(vm.hasKey) "已保存，留空沿用" else "DeepSeek API Key") },
                singleLine = true,visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password,autoCorrectEnabled = false))
            SettingNote("密钥用 Android Keystore 加密保存，关闭开关会保留密钥。")
        } else {
            SettingNote("离线时可以摸头、起名、一起自习和聊几种短句。没有本地大模型。")
        }
        if (vm.sending) SettingNote("消息正在回复中，要更改连接请先在对话里点击停止。")
        if (error.isNotEmpty()) Text(error,color = MaterialTheme.colorScheme.error,fontSize = 14.sp)
        SunButton("保存设置",Icons.Outlined.Check,Modifier.fillMaxWidth()) {
            when {
                Room.cleanName(nickname) != nickname.trim() -> error = "称呼请用汉字、字母、数字或间隔号。"
                online && secret.isBlank() && !vm.hasKey -> error = "要开启自由聊天，请先填入密钥。"
                online && secret.any { it.code !in 33..126 } -> error = "密钥中有无效字符，请重新粘贴。"
                (online != vm.online || secret.isNotBlank()) && !vm.setOnline(online,secret) ->
                    error = "暂时无法保存。请停止发送，检查设备密钥库后重试。"
                else -> {
                    vm.setProfile(nickname,pin,still)
                    secret = ""
                    close()
                }
            }
        }
        HorizontalDivider(color = Chalk)
        SettingLabel("画室里的小动作")
        SettingNote("摸头发会笑，点圆窗去看海，点画本给鲸起名。点小灯或上方的月亮，让她打个盹。右上角小窗可以让她留在别的应用旁边，需系统允许画中画。")
        SettingLabel("本机记录")
        SettingNote("仅在鲸屿中保留最近 80 条对话、草稿和画本。清空本机记录无法撤回已经发送到模型服务的内容。")
        if (vm.hasKey) OutlinedButton({ erase = Erase.KEY },Modifier.fillMaxWidth()) { Text("忘记密钥") }
        OutlinedButton({ erase = Erase.CHAT },Modifier.fillMaxWidth()) { Text("清空聊天和草稿") }
        TextButton({ erase = Erase.ALL },Modifier.fillMaxWidth()) {
            Text("重置这间画室",color = MaterialTheme.colorScheme.error)
        }
        SettingNote("鲸屿  ${BuildConfig.VERSION_NAME}")
    }
    erase?.let { task ->
        AlertDialog(onDismissRequest = { erase = null },
            title = { Text(task.title) },text = { Text(task.body) },
            confirmButton = { TextButton({
                when(task) {
                    Erase.CHAT -> vm.clearHistory()
                    Erase.KEY -> vm.unlink()
                    Erase.ALL -> vm.reset()
                }
                secret = ""
                erase = null
                close()
            }) { Text("确认删除",color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({erase = null}) { Text("取消") } })
    }
}
