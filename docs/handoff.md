# 两份代码如何使用

本次归档作为接手时的固定起点，最终整理版标签为 archive-20261223，首批快照为 handoff-20261223。后续代码应以各仓库最新分支为准。

最终版另附鲸屿角色素材。原图和提示词位于 WhaleIsle/docs/art，手机资源位于 WhaleIsle/app/src/main/res/drawable-nodpi。鲸屿尚未实现可操作界面或平台对话。Android 目录中的安装包是旧版 Mori。

## 解压后

1. 阅读根目录的说明、来源文件和 SHA256SUMS.txt。鲸屿和 Mori 各有独立的源码根目录。
2. 前身的 Python 项目要求 Python 3.11 或更高。进入 Mori 后依次执行 `python -X utf8 -m unittest discover -s tests` 和 `node --test tests/test_dsh_plugin.mjs`。Windows 双击 Start-Mori.cmd 可启动本机服务。
3. 在 Mori 目录使用 JDK 17 和 Android SDK 35，从相邻鲸屿目录借用 Gradle 8.11.1 Wrapper 构建前身。例如 PowerShell 运行下方命令。第三方语音资源与库放在 Mori/work/asr。Gradle 首次下载依赖需要网络。输出 APK 使用本机调试签名，其他开发者签名不保证能覆盖安装。
4. 独立的 WhaleIsle 目录保留 Android 工程起点，读取其中 README 了解进度。请勿把旧 APK 改名后当作新项目发布。

```powershell
cd Mori
..\WhaleIsle\gradlew.bat -p android :app:assembleDebug '-PmoriArm64=true' '-PmoriVersionCode=21' '-PmoriVersionName=0.3.11' '-PmoriOrigin='
```

## 范围与来源

- Mori 为 [breeze-wind/ds_fatfish_town](https://github.com/breeze-wind/ds_fatfish_town/tree/d8f75ce150d9d681d31261307826e5cc4c75a678) 的固定提交。WhaleIsle 为本库相应标签的 Git 树。源码无需私人配置即可查看。
- 离线识别使用 [Vosk](https://alphacephei.com/vosk/models) 小型中文模型、JNA 和 Vosk Android，离线朗读使用 [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) 及 VITS AISHELL3 模型。保留本地构建所需的二进制输入，供仓库所有者接续使用，公开发行前需逐项核对模型和角色素材授权。
- 使用 Git 目录树和明确清单构建，排除用户数据、私人配置、真实录音、密钥、下载分块、工具链、缓存、旧日志和重复的中间产物。历史版本由各自 Git 保存。
- 前身 Android、DSH、QQ、Slack 等功能按各自说明配置。本次没有登录任何社交账号，也没有做真实外发。
