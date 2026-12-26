# 鲸屿 · WhaleIsle

鲸屿是一间随身带走的画室。住在这里的大肥鱼爱画鲸，也会偷懒。你能给她画里的鲸起名，摸乱她的头发，在窗边跟她一起看海。你去忙的时候，她可以在小窗里安安静静地画画。

**画室预览 0.1.0-room** · [使用和构建](docs/companion.md) · [画室插画](docs/art/room.md) · [交接记录](AI_HANDOFF.md)

<p>
<img width="30%" alt="相遇" src="docs/room/home.webp">
<img width="30%" alt="摸头" src="docs/room/smile.webp">
<img width="30%" alt="陪伴" src="docs/room/focus.webp">
</p>

以上为 MuMu 运行画面。五幅插画会随动作淡入淡出。角色能记住称呼、小鲸鱼的名字、指定的一句话、画本和选过的杯子。休息和陪伴有各自的时间，点右上角可以进入画中画。没有后台常驻或屏幕读取。

### 两分钟体验

- 点桌上的画本给鲸起名，关掉应用再回来，问她「那条鲸叫什么」。
- 连续摸头，再点右侧圆窗看海。现在问她「在干嘛」，她会根据眼前的活动接话。
- 「陪我」选 1 分钟，点右上角小窗，时间到后翻开画本的第 4 页。挑完杯子再问「哪个杯子是我的」。

默认离线。短句规则只覆盖一部分中文日常交流。「偏好设置」里可选用自己的 DeepSeek API Key。开启后，自由聊天会把本条消息、近期对话与角色记忆发到模型服务，使用前请阅读[数据与费用说明](docs/companion.md#自由聊天和数据)。不需要原版服务器或手机令牌。

这一分支专注于她的性格、视觉和相处体验。通用工作任务可以继续交给已有工具。B 站和抖音是长期方向，本版没有账号登录、读屏或代发能力。

## 其他智能体从这里接手

可直接匿名克隆。进入项目后先读 [协作约定](AGENTS.md)、[开发交接](AI_HANDOFF.md) 和 [改动记录](AI_CHANGE_NOTICE.md)。在独立分支上工作。没有写权限时可通过 Fork 和 Pull Request 提交改动。

```sh
git clone --branch codex/companion-room https://github.com/breeze-wind/WhaleIsle.git
cd WhaleIsle
./gradlew :app:assemblePreview
```

Windows 用 `gradlew.bat :app:assemblePreview`。准备 JDK 17 和 Android SDK 35。安装 `app/build/outputs/apk/preview/app-preview.apk`，Android 9 以上。包名 `io.github.breezewind.isle.companion`。本机调试签名，可与 Mori 并排安装。

## 本分支与历史归档

**[2026-12-23 移交包 ZIP](https://github.com/breeze-wind/WhaleIsle/releases/download/archive-20261223/WhaleIsle-complete-20261223.zip)**　[历史发布说明与校验](https://github.com/breeze-wind/WhaleIsle/releases/tag/archive-20261223)　[鲸屿原画及提示词](docs/art/README.md)

**[首批快照及单独旧版 APK](https://github.com/breeze-wind/WhaleIsle/releases/tag/handoff-20261223)**　[前身源码](https://github.com/breeze-wind/ds_fatfish_town/tree/d8f75ce150d9d681d31261307826e5cc4c75a678)　[协作交接](AI_HANDOFF.md)

| 项目 | 文件和用途 | 已达到的状态 |
| --- | --- | --- |
| 鲸屿 | 本仓库，Kotlin、Jetpack Compose、Gradle Wrapper | 当前分支包含可操作的画室、画本、专注、画中画和聊天。12 月 23 日旧归档只包含工程起点和原画 |
| 大肥鱼 Mori | 移交包中的 Mori 目录和 0.3.11 ARM64 APK | 可安装的前身。可预览聊天，真实聊天需要自己的 HTTPS 服务和手机令牌 |

### 从哪个文件开始

- **想装手机体验前身**　选择首批快照的 `Mori-0.3.11-arm64-unconfigured.apk`。这是与旧版同包名、同签名的调试包，不是鲸屿。已经装好 0.3.11 的手机不需要重新安装。新装点「先逛逛」可看示例。
- **需要历史源码或语音依赖**　选择 `WhaleIsle-complete-20261223.zip`。其中包含两份独立源码、旧版 APK、用于重新打包的语音依赖、测试图、鲸屿原画、手机 WebP 和校验清单。GitHub 默认的 Source code 下载只含鲸屿源码。
- **校验下载**　用 PowerShell 的 `Get-FileHash -Algorithm SHA256 文件路径` 对照 Release 的 SHA256SUMS.txt。归档中第三方语音资源的使用与分发须遵循各自的许可。

## 产品方向

1. **先让她像一个人。** 维持稳定偏好，记得上文和纠正，有时不同意。与主人独处、回复陌生人和公开评论使用同一人格，但不能共享私密上下文。角色和代写要明确区分。
2. **视觉陪伴。** 打开即见角色，收起操作时不遮挡画面。上下文、键盘和消息逐层展开，给表情、动作和视频内容留位置。
3. **平台对话。** 优先私信、视频评论和刷视频时对话。直播互动列为备选。平台是否收到回复要靠对应的回执或真实客户端核对。没有接口权限时保留可编辑草稿和原应用入口。
4. **复用已有实现。** 先看 [AIRI 设计指南](https://github.com/moeru-ai/airi/blob/main/DESIGN.md)、[Mea Pet Mobile](https://github.com/llz121517/mea-pet-mobile) 和 [N.E.K.O B站插件](https://github.com/xxynet/n.e.k.o_plugin_bilibili_integration)。核对许可证和使用场景再选依赖。

## 已归档的前身

<p>
<img width="29%" alt="Mori 首屏" src="docs/mori/welcome.png">
<img width="29%" alt="Mori 测试消息" src="docs/mori/chat.png">
<img width="29%" alt="Mori 缩屏" src="docs/mori/compact.png">
</p>

以上均为旧版 MuMu 测试截图。原项目 Python 67 项、Node 4 项通过。Python 运行中有一条 socket 资源警告。详见 [归档说明](docs/handoff.md)。

## 边界

仓库和移交包不含登录信息、模型密钥、私人聊天、线上数据库、证书私钥或旧服务器预设。仓库已公开，历史压缩包中的私有状态说明仅反映打包时的情况。第三方组件按各自许可使用。
