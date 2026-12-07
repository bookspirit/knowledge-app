# KnowledgeApp

[![Android CI](https://github.com/bookspirit/knowledge-app/actions/workflows/android-ci.yml/badge.svg)](https://github.com/bookspirit/knowledge-app/actions/workflows/android-ci.yml)

[English](README.md) | [日本語](README.ja.md) | **中文**

KnowledgeApp 是一个专注 **Qiita 阅读体验**的 Android 客户端：发现公开文章、阅读长篇 Markdown、关注标签与作者、参与评论、离线保存文章，并在使用 Qiita 个人访问令牌登录后撰写、编辑和删除自己的文章。

> 非 Qiita 官方应用。文章内容与版权归原作者所有。

## 功能

### 首页

- **最新 / 热门**单状态切换。最新为 Qiita 时间线；热门使用 `stocks:>20` 查询，不冒充官方热榜。
- 42dp 紧凑搜索框，支持 Qiita 搜索语法（`tag:Android`、`user:foo` 等）。
- 搜索框聚焦后显示悬浮面板：最近搜索、热门标签，以及「最近搜索」标题行右侧的无边框「清除搜索历史」。
- 沉浸式分割线列表：无卡片、无阴影、无圆角行容器；作者、标题、标签、互动数据直接排版。
- 下拉刷新、无限滚动、首屏加载/错误/空态、分页 loading/error/no-more。
- 上滑自动隐藏搜索头部，下滑恢复，不夺取列表或下拉刷新手势。
- 圆形头像按钮或屏幕左边缘右滑打开全局账号抽屉。

### 文章详情

- **Compose 原生 Markdown 渲染**（`multiplatform-markdown-renderer`）：标题、段落、强调、引用、有序/无序列表、任务列表、分隔线。
- 代码块语法高亮 + 语言标题 + **复制按钮**，代码可横向滚动。
- GFM 表格、Coil 3 图片、系统浏览器打开链接。
- `math` / `latex` / `tex` 使用本地 KaTeX；`mermaid` 使用本地 Mermaid Tiny，流程图/图表离线可用。
- 不支持的 Mermaid 语法回退为原代码；PlantUML 与行内 `$...$` 公式暂不支持。
- 正文字号小/标准/大，阅读页即时切换并持久化。
- 元信息：标题、作者、发布时间、标签、点赞/评论/收藏/浏览量。
- 登录后点赞、收藏，乐观更新，失败回滚。
- 分享、浏览器打开、详情页主动离线保存。
- 沉浸式全屏：阅读时隐藏系统导航栏，退出恢复；48dp 工具栏随滚动隐藏。
- 评论区使用官方无分页接口与 Markdown 渲染；登录后可发表、编辑、删除自己的评论，删除需确认。
- 阅读进度条、回到顶部、正文 `#fragment` 锚点、规范 Qiita 文章链接应用内打开。

### 标签

- 从首页搜索面板和文章标签进入标签页，展示图标、文章数、关注者数、关注/取消关注和分页文章列表。
- 标签文章按 Qiita「最近添加标签」顺序返回，不是官方热门排序。
- 账号抽屉中的 **关注的标签** 支持分页、下拉刷新和账号隔离。

### 阅读历史

- 仅记录成功打开的公开文章，按设备本地保存，按文章 ID 去重，最新在前，最多 100 条。
- 只保存文章 ID、标题、校验后的公开 URL、作者展示信息、发布时间和本地查看时间；不保存正文、令牌、账号 ID 或私有文章。
- 从历史重新打开文章会恢复上次阅读位置；评论列表变化时安全钳制恢复位置。

### 离线阅读

- 在详情页主动保存公开文章；保存 Markdown 正文和其中的 HTTPS 图片（含引用式），不下载代码示例中的图片。
- 私有文章和非 Qiita URL 不能保存。
- 抽屉中的 **离线文章** 对访客和登录用户可用，显示保存时间、总大小和图片数；支持打开、单条移除、确认清空。
- 硬限制：20 篇、总计 50 MiB、单篇 8 MiB（含图片）；每篇最多 20 张图片，单图最多 2 MiB。失败会提示，绝不静默淘汰旧缓存。
- 数据保存在应用私有目录，排除 Android 云备份和设备迁移，不上传。
- 在线详情失败时回退离线副本并显示离线横幅；重试始终优先网络。

### 搜索筛选

- 搜索结果页「筛选」支持标签、作者、发布日期范围、最低收藏数。
- 筛选弹窗采用紧凑双列表单：标签/作者、开始/结束日期各占一行，预览与重置合并为一条，输入提示改用占位符；校验错误统一显示在字段下方，不再为每个输入框增加说明行。
- 筛选是额外 AND 条件，不改写手输 Qiita 查询；同类条件冲突、独立 `OR`、引号未闭合会被拒绝，不悄悄改变语义。
- 可只用筛选条件搜索；应用前预览最终查询，无效输入不覆盖上一有效结果。
- 输入、已应用条件和对话框草稿在旋转后保留；未提交文字不会自动搜索。

### 用户主页

- 头像、昵称、`@id`、简介、组织、地区、个人网站、文章数、关注者、关注中。
- 登录后关注/取消关注；关注者/关注中数字可进入公开关系列表，支持分页、刷新、重试和主页跳转。
- 其他用户的文章、收藏 Tab；自己的主页进入账号抽屉，不重复实现同内容页面。

### 账号抽屉

- 使用 330dp 全局 `ModalNavigationDrawer` 替代独立账号页；首页头像、各页面登录入口或左边缘右滑打开，返回/左滑/遮罩关闭。
- 头部：头像、昵称、`@id`、最多两行简介、内联「关注者 / 关注中 / 文章」统计，均可点击。
- 未登录：默认小人图标，仅提示「点击头像登录」，只显示与账号无关的条目。
- 登录后：等宽两格「我的收藏 | 关注的标签」，下方为写文章、草稿、阅读历史、离线文章。
- 底部左侧设置图标，右侧应用名与版本。设置包含主题和正文字号。
- 登录使用 Qiita 个人访问令牌（`read_qiita` + `write_qiita`），Android Keystore AES-GCM 加密；资料 JSON 缓存用于冷启动。
- 401 自动清除登录态，启动时后台校验令牌。

### 创作

- 编辑器支持标题、逗号分隔标签、Markdown 正文，编辑/预览切换，预览使用阅读页同一渲染器。
- 选区感知 Markdown 工具栏：标题、加粗、斜体、删除线、行内代码、代码块、引用、无序/有序列表、链接。
- 可见范围：**公开** 或 **限定共享**（`private`），草稿保存选择；公开文章不能改回限定共享。
- 草稿保存在应用私有 SharedPreferences，最多 50 份，停止输入约 0.7 秒自动保存，丢弃需确认。
- 发布前校验标题（≤255）、正文（≤100000）、标签 1–5 个（每个 ≤50 字符），确认后 `POST /api/v2/items`。
- 已发布文章可从文章菜单 `PATCH /api/v2/items/{id}` 编辑、`DELETE /api/v2/items/{id}` 删除；删除需确认并清理离线副本。
- Qiita API v2 无官方图片上传接口，因此不实现图片上传。

## 技术栈

- Kotlin 2.4.21
- Android Gradle Plugin 9.5.3 / Gradle 9.9.1
- compileSdk 37、minSdk 30、targetSdk 37、Java 11
- Jetpack Compose（BOM 2026.08.00）+ Material 3
- Navigation Compose 2.9.8
- AndroidX Lifecycle / ViewModel 2.11.0，StateFlow + `collectAsStateWithLifecycle`
- Retrofit 3.0.0 + Moshi 1.15.2（`KotlinJsonAdapterFactory`）
- Coil 3.6.3（`coil-compose` + `coil-network-okhttp`）
- Markdown：
  - `com.mikepenz:multiplatform-markdown-renderer:0.46.0`
  - `multiplatform-markdown-renderer-m3`
  - `multiplatform-markdown-renderer-code`
  - `multiplatform-markdown-renderer-coil3`
- JUnit 5 + MockWebServer + kotlinx-coroutines-test
- 本地捆绑 KaTeX 与 Mermaid Tiny，用于离线公式和图表

## 构建与测试

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

`local.properties` 需配置 Android SDK 路径（`sdk.dir=...`）。

设备测试使用独立 applicationId，不覆盖已安装的不同签名应用：

```powershell
.\gradlew.bat connectedDebugAndroidTest "-Pknowledge.applicationIdSuffix=.uitest"
```

若设备拒绝自动授权，可手动安装测试 APK：

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest "-Pknowledge.applicationIdSuffix=.uitest"
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r io.github.bookspirit.knowledge.uitest.test/androidx.test.runner.AndroidJUnitRunner
```

成功时输出应包含 `OK (N tests)`。开始前请点亮并解锁设备；`DeviceComposeRule` 会在不修改系统权限或休眠设置的情况下点亮屏幕、解除锁屏并启动空白测试宿主。

GitHub Actions 会在 push 和 Pull Request 时运行单元测试并编译两个 APK；推送 `v*` 标签会构建签名发布包并生成分类 Release Notes，详见 [docs/RELEASING.md](docs/RELEASING.md)。

## 目录结构

```text
app/src/main/java/io/github/bookspirit/knowledge/
  AppContainer.kt              # 手写依赖容器（网络、会话、偏好）
  KnowledgeApplication.kt      # Coil ImageLoader + 会话恢复
  MainActivity.kt              # 首页、抽屉、二级路由
  data/
    AppPreferences.kt          # 主题、字号、搜索历史
    AuthStore.kt               # token + 用户资料缓存
    SecureTokenStore.kt        # Android Keystore AES-GCM
    SessionManager.kt          # 登录态 StateFlow
    DraftStore.kt              # 本地草稿
    OfflineArticleStore.kt     # 用户主动离线副本
    ReadingHistoryStore.kt     # 设备本地阅读历史
  navigation/QiitaArticleLink.kt
  qiita/
    QiitaApiService.kt
    QiitaApiClient.kt
    QiitaRepository.kt
    QiitaModels.kt
    PagingList.kt
  ui/
    home/ search/ detail/ user/ my/ tag/ create/
    common/
    theme/
  util/TimeFormat.kt
```

## Qiita API 与限制

- 列表：`GET /api/v2/items?page=&per_page=&query=`
- 详情：`GET /api/v2/items/{id}`
- 评论：`GET/POST /api/v2/items/{id}/comments`、`PATCH/DELETE /api/v2/comments/{id}`
- 点赞/收藏：`PUT/DELETE /api/v2/items/{id}/like`、`/stock`
- 用户：`GET /api/v2/users/{id}`、`/items`、`/stocks`、`/followers`、`/followees`、`PUT/DELETE /following`
- 当前用户：`GET /api/v2/authenticated_user`、`/authenticated_user/items`
- 标签：`GET /api/v2/tags?sort=count`、`/tags/{id}`、`/tags/{id}/items`、`/users/{id}/following_tags`、`GET/PUT/DELETE /tags/{id}/following`
- 速率限制：未登录约 60 次/小时/IP，登录后 1000 次/小时；`429` 显示友好提示。

## 暂不包含

- 图片上传（无官方 API）、PlantUML、行内 `$...$` 公式
- 通知中心 / 关注动态流
- 后台同步、离线写操作
- Qiita OAuth 浏览器授权（仅个人访问令牌）
- Qiita Team / 组织功能
- 点赞者/收藏者列表

## 后续演进

见 [Qiita 客户端演进设计](docs/archive/qiita-client-roadmap.md) 与 [英文归档文档](docs/archive/README.md)。公式/图表、离线图片、阅读进度、回到顶部已实现；后续可评估目录与文内搜索、编辑器撤销/重做、更多 Markdown 创作辅助。图片上传在官方 API 提供前暂停。

## 参与贡献

- 环境搭建、验证命令、代码规范和 PR 约定见 [CONTRIBUTING.md](CONTRIBUTING.md)。
- 发布自动化与签名 Secrets 见 [docs/RELEASING.md](docs/RELEASING.md)。
- 安全问题请按 [SECURITY.md](SECURITY.md) 私下报告，不要开公开 Issue。
- 参与项目即表示遵守 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。

## 迁移说明

KnowledgeApp 是专注 Qiita 的客户端。历史设计记录已统一归档为英文，见 [`docs/archive/`](docs/archive/README.md)。
