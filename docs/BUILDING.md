# 构建与发布

## 环境

- JDK 21（通过 `JAVA_HOME` 或系统 `PATH` 提供）。
- Android SDK：`platforms;android-37.2` 和 `build-tools;36.0.0`。
- 仓库自带的 Gradle Wrapper，依赖版本见 [版本目录](../gradle/libs.versions.toml)。

通过 `ANDROID_HOME` 或根目录 `local.properties` 中的 `sdk.dir` 指定 SDK 路径。例如将以下占位符替换为本机实际路径，配置文件不入库：

```properties
sdk.dir=<本机 Android SDK 路径>
```

当 Miuix 使用 GitHub Packages 快照版本时，本地构建需通过环境变量 `GITHUB_TOKEN`（或 `GPR_KEY`）、被忽略的 `local.properties` 或已授权 `read:packages` 的 GitHub CLI（`gh auth refresh -s read:packages`）提供令牌（可选配置 `GITHUB_ACTOR` 或 `GPR_USER`）；GitHub Actions 会自动复用 `GITHUB_TOKEN`。

安装 SDK 组件：

```sh
sdkmanager 'platforms;android-37.2' 'build-tools;36.0.0'
```

请使用包含完整历史的 Git 克隆。本地与 CI 均以 `git rev-list --count HEAD` 生成 APK 的 `versionCode`；源码 ZIP 缺少 `.git`，无法直接按当前配置构建，浅克隆则会产生不正确的版本号。

## 本地构建

在仓库根目录直接调用 Gradle Wrapper（Windows 使用 `gradlew.bat`）：

```sh
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

产物路径：

| 类型 | 路径 |
| --- | --- |
| 调试安装包 | `build/gradle/app/outputs/apk/debug/app-debug.apk` |
| 发布安装包 | `build/gradle/app/outputs/apk/release/c001apk_<版本名>(<版本号>).apk` |
| 应用中间产物与报告 | `build/gradle/app/` |
| Room 数据库结构 | `build/gradle/app/schemas/` |

`./gradlew clean` 只清理 `build/gradle/` 下的模块输出，不清理本地记录；不要删除整个 `build/` 来重新编译。

Debug 构建关闭 R8 与资源裁剪，Release 构建启用 R8 与资源裁剪，使用 `app/proguard-rules.pro`。排查混淆后的堆栈时，在 `build/gradle/app/outputs/mapping/release/` 中查找该次构建的映射文件。

[Android 版本配置](https://developer.android.com/studio/publish/versioning?hl=zh-cn)区分展示给用户的 `versionName` 和用于判断安装升级顺序的 `versionCode`。版本名默认取自 [app/build.gradle.kts](../app/build.gradle.kts) 的 `appVersion`。可通过 `-PappVersion=X.Y.Z` 或 `-PappVersion=X.Y.Z-beta.N` 覆盖本次构建，版本名不带 Git 标签前缀 `v`。

构建并发使用 Gradle 的 `--max-workers=N` 控制，例如：

```sh
./gradlew :app:assembleDebug --max-workers=12
./gradlew :app:lintDebug --max-workers=12
```

应用包名为 `com.example.c001apk.compose`，最低 Android 版本为 7.0（API 24），仅包含 ARM64 原生库。

## 签名

未配置发布密钥时，本地构建使用调试密钥签名，不能覆盖安装本项目发布的正式 APK。自行分发时应使用固定的发布密钥，后续更新沿用相同签名。

通过以下环境变量配置签名，也可在 `local.properties` 中使用去掉 `C001APK_` 前缀后的同名键：

```text
C001APK_KEYSTORE_PATH
C001APK_KEYSTORE_PASSWORD
C001APK_KEY_ALIAS
C001APK_KEY_PASSWORD
```

配置后执行：

```sh
./gradlew :app:assembleRelease -PrequireReleaseSigning=true
```

`-PrequireReleaseSigning=true` 会在未配置发布密钥时终止构建。密钥文件和签名凭据不要提交到仓库。

## 测试与校验

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug
```

`app` 的单元测试覆盖应用业务、图片浏览和媒体播放。本地单元测试使用同版本的 DataStore JVM 核心，避免安卓桩的版本号触发不支持覆盖文件的旧版重命名分支；应用与设备测试继续使用安卓实现。图片缓存通过 Okio 执行同目录原子替换，兼容最低 API 24，磁盘读写测试不按操作系统跳过。报告位于 `build/gradle/app/reports/`。

如需手动校验正式 APK，可直接使用 Android SDK Build Tools：

```sh
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose --print-certs <APK 路径>
"$ANDROID_HOME/build-tools/36.0.0/zipalign" -c -P 16 -v 4 <APK 路径>
```

ZIP 的 16 千字节对齐不等于原生库的内存页兼容性。仍需在目标设备实际启动；系统提示兼容模式时，应记录相关库名，不能据此声称已经完整支持 16 千字节内存页。

设备测试及需要显式启用的网络测试见 [miuix 改造说明](MIUIX_MIGRATION.md)。已有测试结果保存在[验证记录](VERIFICATION.md)中。

## GitHub Actions

正式版由 [Build Release 工作流](../.github/workflows/build-release.yml) 接收正式版本标签推送触发，Beta 由 [Build Beta 工作流](../.github/workflows/beta-release.yml) 接收 `main` 分支推送触发，两者复用 [package-release.yml](../.github/workflows/package-release.yml) 的校验、构建、签名与发布步骤，需要配置以下仓库 Secrets：

| Secret | 内容 |
| --- | --- |
| `KEYSTORE_BASE64` | 发布密钥库文件的 Base64 编码 |
| `KEYSTORE_PASSWORD` | 密钥库密码 |
| `KEY_ALIAS` | 签名密钥别名 |
| `KEY_PASSWORD` | 签名密钥密码 |
| `SIGNING_CERT_SHA256` | 预期签名证书的 SHA-256 摘要 |

构建完成后可从该次运行的 Artifacts 下载产物。Fork 需要配置自己的签名，自签名 APK 无法覆盖安装本项目正式版。

## 发布正式版

1. 按[版本号提升规则](../AGENTS.md#版本号提升规则)选定目标版本。核对上次正式版标签到待发布提交之间的实际差异。同一轮已有待发版本时，仍以上次正式版为基线，避免重复递增。
2. 更新 `app/build.gradle.kts` 中 `appVersion` 的默认值，并在[更新记录](../.github/CHANGELOG.md)顶部写入唯一、非空的 `## X.Y.Z — YYYY-MM-DD` 章节。用简体中文说明用户能感知的变化，不重复列出中间修正和已撤销的功能。
3. 以 `chore(release): prepare v<version>` 为标题创建独立版本提交。将其作为本次 `main` 推送的末尾提交以跳过 Beta，再推送指向该提交的 `vMAJOR.MINOR.PATCH` 标签。轻量标签和附注标签均可使用。
4. 推送前用 `git rev-list --count HEAD` 确认 `versionCode` 高于已分发的旧包。工作流核对标签、源码版本和对应日志，拒绝发布倒退的正式版。发布成功后核对 Latest、标签指向和签名 APK。失败时重跑原提交，后续修复使用新版本，不移动已发布标签。

## 发布 Beta

向 `main` 分支推送涉及应用构建的新提交时，[Build Beta 工作流](../.github/workflows/beta-release.yml) 为该次推送的最后一个提交发布一份 GitHub pre-release。仅修改文档、日志或工作流的提交通过 `paths-ignore` 跳过；末尾提交是 `chore(release): prepare v<version>` 版本提交或仅创建/删除分支且没有新提交时也跳过；非 `main` 分支推送不会触发 Beta 构建。连续推送会自动取消仍在验证或构建中的旧 Beta，不阻塞正式版发布，也不会中断已进入上传阶段的发布作业。

源码默认版本尚未发布时直接用它作为预览基准。已有对应的正式版标签或公开正式版时，工作流先使用下一修订号。正式版仍按本轮实际变化定级，预览序号不参与定级。

Beta 标签使用 `vX.Y.Z-beta.N`。每个基础版本从 `beta.1` 开始，新提交取该版本已有 Beta 标签或 Release 的最大序号加 1。序号是独立的数字字段，按 [SemVer 优先级](https://semver.org/lang/zh-CN/) 排序，例如 `1.9.1-beta.9 < 1.9.1-beta.10 < 1.9.1`。客户端和工作流仅识别这种 Beta 格式。旧客户端可通过正式版升级后继续跟踪 Beta。

Latest 始终指向正式版。Beta 发布说明基于 Git 历史提取自上一个版本标签到当前提交的变更摘要和比较链接；同一基础版本下的同一提交已有 Beta 时复用其标签。每次发布完成后会自动清理已被正式版覆盖的旧 Beta（Release 及对应标签），当前待发布系列最多保留最近 3 个 Beta。

## 构建产物与重跑

在 Actions 中手动运行 `Build Release` 且选择 `main` 分支时，仅生成正式版 APK 并上传到 Artifacts；手动运行 `Build Beta` 且选择 `main` 分支时会发布 Beta，勾选 `build_only` 可仅生成构建产物。选择非 `main` 分支会跳过。

预检查读取元数据和日志，固定本次提交 SHA，保存 `release-plan-<渠道>-<run_id>`。两个渠道均使用 Android ARM64、JDK 21、项目 SDK 缓存与正式签名，单元测试和 Lint 与 Release APK 的构建校验并行执行。构建阶段校验计划中的版本名、版本号、v2 签名与预期证书摘要、16 KiB ZIP 对齐、包名、最低 API、必需资源与 ARM64 压缩原生库。发布前核对校验和并核对标签指向本次构建的提交。Beta 可创建自己的标签，正式版沿用推送的版本标签。附件全部上传到草稿并核对大小与摘要后公开，随后执行旧 Beta 清理。

公开附件为 `c001apk-v<版本>-android-arm64.apk` 和对应 `.sha256` 校验文件，保存在本次运行的 `packages-<渠道>-android-arm64` artifact 中。

重跑失败作业会继续使用已保存的计划与产物。若计划已过期，或原计划的 Beta 序号已由其他提交发布，重跑全部作业会重新生成计划和 APK。同一提交已有 Beta 标签时复用该序号，已公开的同名 Release 保留原附件。

## Fork 的更新来源

应用内更新入口位于“设置 → 关于 → 应用更新”。更新仓库在构建时指定，应用内不提供自定义来源：

```sh
./gradlew :app:assembleRelease -PupdateRepository=owner/repo
```

本地构建默认读取 `KiritoXDone/c001apk`，CI 默认使用当前 GitHub 仓库。应用默认检查正式版，在应用更新设置中开启 Beta 后，自动检查和手动检查都会包含 Beta。用户可以跳过指定版本，APK 下载由浏览器处理。
