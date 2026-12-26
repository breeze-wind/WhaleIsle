# 鲸屿画室使用与开发说明

这间画室只围绕一个角色展开。她是住在海边、画鲸鱼的插画师大肥鱼。她偏爱入夜前的蓝色，画线总有点歪，有时想说话，有时只想趴一会儿。打开应用，先看她在做什么。她能用画本、称呼和你们各自的杯子把前后几次见面连起来。

## 装机后先试这三件事

1. 摸一下头发，再连续摸两次。等她笑完再点圆窗，看她转头看海。点桌面画本，给鲸取个名字。重新打开应用后可以问“那条鲸叫什么”。
2. 点「陪我」，挑 1 分钟，开始后点右上角小窗。可以去做别的事。时间到了回到鲸屿，打开「画本」的第 4 页，选蓝杯或橘杯。再问“哪个杯子是我的”。提前结束不会得到这一页。
3. 点「聊一聊」。连发“叫我小风”“你在干嘛”“一起看海”“现在呢”一类短句。点自己的消息能取回到输入框。回车发送，Shift 加回车换行。手机软键盘也可直接点发送按钮。

首次进入默认使用离线短句。试试「一起看海」「陪我学习」「晚安」「醒醒」「以后叫我小风」「鲸鱼叫小满吧」「你还记得什么」。离线使用的是有限的中文短句规则，不具备通用问答能力。对话建议只是帮你填入输入框，仍需按发送。

## 房间里能做什么

| 动作 | 表现和留下的记录 |
| --- | --- |
| 摸头 | 进入笑脸，短时间内会换几种反应，之后回到原来的动作。 |
| 圆窗 | 一起看海，画本增加「海上的路灯」。 |
| 桌上的画本 | 画鲸，支持起名和改名。下方的「画本」也可以翻页。 |
| 关灯或「陪我」里的打盹 | 趴下休息 20 分钟，留下月亮一页。长屏会把裁掉的灯换成顶部月亮按钮。点她可以提前叫醒。 |
| 陪我 | 可选 1、5、15、25、45 分钟。打开小窗后保留倒计时。结束后可在第 4 页选自己的杯子。 |
| 放着不操作 | 画室可见时，她会在画画、看海之间自然切换。深夜可能睡着。设置可减少动态效果。 |

画面由五张相同尺寸的独立插画构成。切换时保持同一裁切和镜头，前后帧淡入淡出。光点、摸头小心形、四张画本小稿和横屏海浪由 Compose 直接绘制。这里没有骨骼动画、连续口型或视频。原画及四幅衍生图的完整提示词见 [原画](art/README.md) 和 [场景](art/room.md)。

画中画由右上角按钮主动开启，需要系统支持和该应用的画中画权限。系统决定位置、大小和关闭行为。按 Home 不会主动弹出小窗。应用不申请显示在其他应用上层、读取屏幕、麦克风、通知或无障碍权限。计时采用本机时间，回到前台根据截止时间结算，调整系统时间也会影响剩余时长。没有后台闹铃和主动推送，不会假装在后台看了你手机里的东西。

## 自由聊天和数据

在「偏好设置」里打开「DeepSeek 自由聊天」，填入自己的 API Key 后保存。也可以从聊天页右上角进入。保存只完成本机配置。第一条自由聊天才会实际请求 [DeepSeek 的对话服务](https://api-docs.deepseek.com/zh-cn/)，模型为 `deepseek-flash`。注意[模型费用](https://api-docs.deepseek.com/zh-cn/quick_start/pricing)。

- 识别成功的房间动作、命名等指令由本机执行。只有主动发送的自由聊天会把本条消息、最近最多 20 条已完成的上下文（含离线聊天）、角色姿态、是否专注、称呼、鲸名、杯子颜色、画本标题和主动填写的记忆发到官方 HTTPS 端点。回复没有操作其他应用或访问文件的权限。
- 本机最多保留 80 条聊天气泡及提示，另存草稿和画本等。草稿不发送。失败、取消以及被打断的消息不自动重试，也不会进入后续联网请求的上下文。已发到网络的内容无法靠本机删除撤回。接口异常会保留原文并暂停剩余队列。
- 关闭开关回到离线短句。密钥以 Android Keystore 管理的 AES-GCM 密钥加密后保存在应用私有目录，点「忘记密钥」删除。聊天、草稿和画本保存在应用私有 SharedPreferences 中，未单独加密。「清空聊天和草稿」保留画本和偏好。「重置这间画室」会清除本版本的本机记忆和密钥。
- 没有读取 Mori 配置、使用旧服务器、接入 Mika、登录 B 站或抖音，没有向真实联系人发信的流程。若未来接入对外回复，需要分开私聊与公开上下文，先展示草稿，再由用户决定。

## 构建与测试

JDK 17，Android SDK 35，Gradle Wrapper。最低 Android 9（API 28）。在项目根目录执行以下命令，macOS 或 Linux 用 `./gradlew` 替换 `.\gradlew.bat`。

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest :app:assemblePreview
```

- 本地体验包在 `app/build/outputs/apk/preview/app-preview.apk`。这是启用 R8 的预览变体，使用本机调试签名。没有生产签名或商店发布。调试包和 preview 的包名均为 `io.github.breezewind.isle.companion`，同一签名下可覆盖安装。换开发机导致签名不同，请先保留原应用数据，不要自动卸载。
- 运行设备测试请选独立测试设备或模拟器。测试界面使用单独的日志和 Keystore 名称。Android 测试工具会替换调试构建，不要在存有私人记录的设备上做安装测试。

```sh
adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
adb -s SERIAL install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s SERIAL shell am instrument -w io.github.breezewind.isle.companion.test/androidx.test.runner.AndroidJUnitRunner
adb -s SERIAL install -r app/build/outputs/apk/preview/app-preview.apk
```

## 代码入口

- [状态与画本](../app/src/main/java/io/github/breezewind/isle/Room.kt) 使用显式毫秒时间，负责姿态、摸头、休息、专注和杯子选择。
- [画室](../app/src/main/java/io/github/breezewind/isle/Cabin.kt) 组织布局和四种底部面板。[画面](../app/src/main/java/io/github/breezewind/isle/CanvasRoom.kt) 负责异步解码、淡入淡出和可触区域。[视口投影](../app/src/main/java/io/github/breezewind/isle/ArtViewport.kt) 与图片裁切对齐。[画本](../app/src/main/java/io/github/breezewind/isle/Sketch.kt) 使用矢量路径。
- [对话](../app/src/main/java/io/github/breezewind/isle/Dialogue.kt) 处理短句与人格上下文。[队列](../app/src/main/java/io/github/breezewind/isle/CabinModel.kt) 管理顺序回复、取消和持久化。[存储](../app/src/main/java/io/github/breezewind/isle/Store.kt) 负责恢复、可撤销配置与密钥。[模型客户端](../app/src/main/java/io/github/breezewind/isle/Connection.kt) 不跟随重定向。
- [单元测试](../app/src/test/java/io/github/breezewind/isle/) 覆盖状态、对话、存档、画面坐标和模拟服务。[设备测试](../app/src/androidTest/java/io/github/breezewind/isle/) 覆盖 Compose 操作、队列、草稿与密钥保存。实测范围见 [交接](../AI_HANDOFF.md)。

## 预览版运行画面

下图来自 MuMu API 32 的自测存档，名字“小满”和所有对话均为虚构测试数据。画中画图只截取应用小窗，未保留模拟器其他应用的内容。

<p>
<img width="31%" alt="她转头看海" src="room/sea.webp">
<img width="31%" alt="离线起名" src="room/chat.webp">
<img width="31%" alt="鲸的名字写进画本" src="room/book.webp">
</p>
<p>
<img width="31%" alt="夜间打盹" src="room/nap.webp">
<img width="31%" alt="一起专注" src="room/focus.webp">
<img width="31%" alt="完成后选择杯子" src="room/pair.webp">
</p>
<p>
<img width="24%" alt="画中画倒计时" src="room/pip.png">
<img width="70%" alt="横屏布局" src="room/wide.webp">
</p>
