# 开发交接

## 2026-12-23 · 首次快照 handoff-20261223

- 鲸屿使用独立 Git 和应用 ID。app 为 Android 脚手架，fixture 为测试应用脚手架。此快照只验收框架与打包，未接入平台账号，也未启动对外服务。
- 已归档的旧项目提交 d8f75ce150d9d681d31261307826e5cc4c75a678，原始业务基线 e3d26cd。Python 67 项、Node 4 项通过。ARM64 调试包按空服务地址重建并通过签名校验。
- 下一位开发者先从人格、主舞台、分享/上下文、授权回信四条路径推进。使用测试用户和模拟接收端，平台实测单独记录。归档说明与构建方式见 docs/handoff.md。
本次执行 Gradle 8.11.1 wrapper、:app:assembleDebug、:app:testDebugUnitTest 和 :app:assembleDebugAndroidTest，构建成功。初始空工程的测试任务显示 NO-SOURCE，无功能测试。

## 2026-12-23 · archive-20261223

Codex 按要求停止功能开发，基于 976c3bd 只归档剩余的插画 PNG、WebP、提示词并更新下载说明。原始 PNG 校验一致。Mori 保持 d8f75ce，未调整代码、端点和账号。这里没有已完成的平台插件。归档工具固定使用首批文件名，复核最终版请以 Release 的 SHA256SUMS.txt、包内 sources.json 及校验表为准。

## 2026-12-24 · 公开接手

项目所有者已明确授权公开 breeze-wind/WhaleIsle。Codex 在 994a535 基础上更新 README.md 与 docs/handoff.md 的访问说明。GitHub 管理接口已返回 public，两个历史 Release 的五个附件与本地 SHA-256 一致。未改代码、归档字节、标签或协作者权限。后续智能体从 main 开始，按 AGENTS.md 交接。旧包内的私有状态提示为历史记录。

## 2026-12-26 · 画室预览 0.1.0-room

本次代码和插画提交 `b2d9aca`，基线 `e183d2b`，分支 `codex/companion-room`。仓库仍为 `breeze-wind/WhaleIsle`。维护者从本分支继续，先 fetch 核对同名分支和 origin/main。保留其他人未完成的更改。旧的 Release 和 Mori 没有这次的画室。

**先运行**　JDK 17、Gradle 8.11.1、SDK 35。按[构建、安装和操作步骤](docs/companion.md)运行 `:app:assemblePreview`。preview 和 debug 共享 `io.github.breezewind.isle.companion`，前者是 R8 精简版且不可调试，签名使用开发机调试证书。没有上传签名文件。APK 仅本地交付，未向现有 Release 添文件。

**实测记录**

- `:app:assembleDebug :app:assembleDebugAndroidTest :app:assemblePreview :app:testDebugUnitTest :app:testPreviewUnitTest :app:lintDebug` 成功。相同的 35 项 JVM 测试在 debug 和 preview 两个变体各通过一遍，均无失败和跳过。Room 13 项、Dialogue 12 项、Keepsake 5 项、Connection 5 项。Connection 只向 MockWebServer 回环地址发送虚构数据，未试真实付费请求。
- 单独强制重跑 Lint 为 0 错误、10 警告。其中 9 条为更新库版本提示。另 1 条建议自动进入画中画。本版设置了来源矩形，按用户主动点击进入小窗，按 Home 可正常离开。
- MuMu Android API 32，显式安装调试 APK 和 instrumentation 测试 APK，`am instrument` 使用隔离测试记录和测试密钥别名。1080×2340 / 440 dpi、720×1280 / 360 dpi、1920×1080 / 280 dpi 各 8 项通过。短屏首轮画本点击失败，修正触点和底部留白后相同测试通过。最后补充低版本禁止备份清单，已检查最终 APK 的清单属性。
- 另用精简 APK 在同一模拟器实际冷启动，走通摸头、看海、离线命名、画本、关灯和叫醒、1 分钟专注、小窗计时、选择杯子及重启恢复。`apksigner verify` 通过，已装包与交付 APK 的 SHA-256 相同。仅本次产物的校验值为 `b6673c9f26049c003b384eb6d03ee5dce23c4752b67940f44a61e705694087ee`，4,783,911 字节。换密钥重建不会得到相同哈希。
- 编译和模拟器通过不代表真机已验收。未测品牌手机键盘、系统后台限制、真实 DeepSeek 自由聊天或长时间耗电。未接入外部平台、服务器、语音和第三方工作代理。图像是独立插画间的过渡，没有连续骨骼动作。
- 后续优先真机试用。关注软键盘出现时最后一条消息的位置、小窗恢复、低内存恢复、不同说法的重复答复。扩展人格时从有因果的共同记忆出发，避免每次走到同一套台词。需真实模型时由使用者在本机自行配置，勿复用前身凭据。任何平台代发都应先区分私人记忆和公开草稿。
