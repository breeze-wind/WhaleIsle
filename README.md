# 鲸屿 · WhaleIsle

独立的 Android 角色项目。目标是让你在 B 站或抖音刷到一段内容时，随时能叫她过来一起看、讨论，或请她拟一条像她自己会说的话。她会有自己的喜好、立场和记忆边界。

**[直接下载最终打包版 ZIP](https://github.com/breeze-wind/WhaleIsle/releases/download/archive-20261223/WhaleIsle-complete-20261223.zip)**　[发布说明与校验](https://github.com/breeze-wind/WhaleIsle/releases/tag/archive-20261223)　[鲸屿原画及提示词](docs/art/README.md)

**[首批快照及单独旧版 APK](https://github.com/breeze-wind/WhaleIsle/releases/tag/handoff-20261223)**　[前身源码](https://github.com/breeze-wind/ds_fatfish_town/tree/d8f75ce150d9d681d31261307826e5cc4c75a678)　[协作交接](AI_HANDOFF.md)

## 其他智能体从这里接手

可直接匿名克隆。进入项目后先读 [协作约定](AGENTS.md)、[开发交接](AI_HANDOFF.md) 和 [改动记录](AI_CHANGE_NOTICE.md)。在独立分支上工作。没有写权限时可通过 Fork 和 Pull Request 提交改动。

```sh
git clone https://github.com/breeze-wind/WhaleIsle.git
cd WhaleIsle
```

## 当前快照的两个项目

| 项目 | 文件和用途 | 已达到的状态 |
| --- | --- | --- |
| 鲸屿 | 本仓库，Kotlin、Jetpack Compose、Gradle Wrapper | 工程起点。已配置 Android 应用和独立测试应用，本快照还没有可操作的新界面 |
| 大肥鱼 Mori | 移交包中的 Mori 目录和 0.3.11 ARM64 APK | 可安装的前身。可预览聊天，真实聊天需要自己的 HTTPS 服务和手机令牌 |

### 从哪个文件开始

- **想装手机体验前身**　选择首批快照的 `Mori-0.3.11-arm64-unconfigured.apk`。这是与旧版同包名、同签名的调试包，不是鲸屿。已经装好 0.3.11 的手机不需要重新安装。新装点「先逛逛」可看示例。
- **接手开发**　选择 `WhaleIsle-complete-20261223.zip`。其中包含两份独立源码、旧版 APK、用于重新打包的语音依赖、测试图、鲸屿原画、手机 WebP 和校验清单。GitHub 默认的 Source code 下载只含鲸屿源码。
- **只继续鲸屿**　克隆本库。JDK 17、Android SDK 35，执行 `./gradlew :app:assembleDebug`，Windows 执行 `gradlew.bat :app:assembleDebug`。此快照只是脚手架，Gradle 构建成功不代表有可启动页面。
- **校验下载**　用 PowerShell 的 `Get-FileHash -Algorithm SHA256 文件路径` 对照 Release 的 SHA256SUMS.txt。归档中第三方语音资源的使用与分发须遵循各自的许可。

## 开发顺序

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
