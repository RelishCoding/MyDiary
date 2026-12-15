# MyDiary - 本地日记 APP

一款纯本地存储的 Android 日记应用，数据不上云、不联网，完全保护你的隐私。

## 功能特性

- **日记管理**：创建、编辑、删除日记，支持标题、正文、心情 emoji、天气 emoji
- **日历视图**：月历展示，标记有日记的日期，点击日期快速查看当天日记
- **列表视图**：按时间倒序浏览所有日记，一键切换日历/列表模式；列表模式下新建日记固定写今天，不会沿用日历里选中的历史日期
- **日记查看器**：点击日记卡片进入详情查看，可直接跳转编辑
- **关键词搜索**：全文搜索日记标题和内容，标题与正文中的匹配关键词都会高亮；输入停顿 0.3 秒才查库（连打不会逐键发查询），结果最多取 200 条，超出时提示「仅显示前 200 篇」；从搜索结果点进日记后，正文里的所有匹配处同样高亮，顶栏显示「第几处 / 共几处」并可上下跳转
- **标签管理**：自定义标签（名称+颜色），给日记分类，点击标签查看关联日记；名称不能重复，删除前会二次确认并说明影响范围；每个标签的日记篇数由单条 JOIN 聚合一次取回
- **心情记录**：每条日记可选择心情 emoji；导入备份带来的内置列表之外的取值，在编辑页会补一个已选中的 chip，可原样保留或再点一次清除
- **天气记录**：每条日记可选择天气 emoji；内置列表之外的取值处理方式与心情相同
- **日记统计**：日记总数、连续写作（写作天数 / 当前连续 / 最长连续）、字数统计（总字数 / 平均每篇 / 单篇最多）、心情分布、天气分布、标签分布、年度热力图；支持按日期范围筛选（连续写作与热力图始终基于全部日记，不受筛选影响）。心情与天气按数据里实际出现的取值聚合，导入备份带来的内置列表之外的 emoji 也会统计；各维度聚合都在 SQL 里完成，只有字数统计仍需读正文
- **密码锁**：4 位数字密码保护应用隐私，密码用 PBKDF2（随机盐 + 12 万次迭代）哈希存储；连续输错 5 次进入冷却（30 秒起逐次翻倍，封顶 5 分钟）
- **自动上锁**：退到后台超过宽限期（默认 1 分钟，可选 立即 / 1 分钟 / 5 分钟 / 从不）后重新上锁；宽限期内切回应用无需重新输密码，避免在多个 App 之间来回切换时频繁解锁
- **防截图**：可选开启，禁止截屏并避免任务概览图泄露日记内容
- **主题切换**：支持跟随系统 / 亮色模式 / 暗色模式，多款主题配色可选
- **未保存提醒**：编辑页有改动时点返回（或按系统返回键）会弹「保存 / 放弃 / 取消」，不会误丢内容
- **草稿自动保存**：停止输入 0.8 秒后把当前内容写入本地草稿；进程被杀或意外退出后重新打开同一篇日记会自动恢复，并提示「已恢复上次未保存的草稿」可一键丢弃
- **多格式导出**：支持导出为 TXT、Word、PDF、JSON、Markdown 五种格式，可自定义导出日期范围；导出过程有进度条并可中途取消；Word 的日期标题色跟随当前主题配色
- **备份导入**：从本 APP 导出的 JSON 备份文件恢复日记，自动去重（完全重复的日记跳过），缺失标签自动创建；导入过程有进度条并可中途取消（取消即整体回滚）
- **回收站**：删除的日记先移入回收站，可恢复、彻底删除或清空；超过保留期（默认 30 天，可选 7 / 30 / 90 天 / 从不）的日记在下次打开 APP 或进入回收站时自动彻底删除，每篇会显示剩余天数

## 技术栈

| 技术 | 用途 |
|------|------|
| Kotlin 2.0 | 编程语言 |
| Jetpack Compose | 声明式 UI 框架 |
| Material Design 3 | UI 设计规范，支持动态配色 |
| Room (SQLite) | 本地数据库存储 |
| Hilt (Dagger) | 依赖注入 |
| Navigation Compose | 页面导航 |
| DataStore Preferences | 偏好设置存储（密码哈希、主题模式、主题颜色） |
| Kotlin Coroutines + Flow | 异步任务与响应式数据流 |
| SAF (Storage Access Framework) | 文件导出与导入，无需申请存储权限 |

## 项目架构

```
MVVM + Repository 模式

View (Compose)  →  ViewModel  →  Repository  →  Room (SQLite)
                                             →  DataStore (PIN / 主题)
```

## 环境要求

- Android Studio Koala (2024.1.1) 或更高版本
- JDK 17
- Gradle 8.7（通过 Gradle Wrapper 自动下载）
- compileSdk / targetSdk 35
- 最低支持 Android 8.0 (API 26)

## 构建和运行

1. 用 Android Studio 打开项目根目录
2. 等待 Gradle 同步完成（Android Studio 会自动下载 Gradle Wrapper）
3. 连接 Android 设备或启动模拟器
4. 点击运行按钮（或 `Shift+F10`）

> **注意**：
> 
> 如果从命令行构建，需要先运行一次 Android Studio 的 Gradle Sync 来生成 `gradle/wrapper/gradle-wrapper.jar`。
> 
> 或者执行 `gradle wrapper --gradle-version 8.7` 生成 wrapper 文件。

## 单元测试

纯 JVM 单测放在 `app/src/test/java`，不需要设备或模拟器：

```powershell
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

当前只覆盖纯函数逻辑，共 102 条用例：

| 测试类 | 覆盖内容 |
| --- | --- |
| `DateUtilsTest` | 日期格式化、星期换算、月历网格补齐 |
| `ImportUtilsTest` | 备份解析：新版 / 旧版格式、版本校验、字段缺省、日期归一化、标签空名与默认色 |
| `ExportUtilsTest` | 文件名、文档标题、元信息行、HTML 转义、TXT / Word / Markdown / JSON 输出结构、Word 强调色、进度回调、取消、导出再导入的往返 |
| `SecurityUtilsTest` | PIN 哈希格式与盐随机、校验、旧版 SHA-256 兼容、损坏的存储值 |
| `HighlightedTextTest` | 搜索片段截取与前后省略号、关键词匹配区间（大小写不敏感、不重叠） |
| `StatisticsCalculatorTest` | 心情 / 天气与标签分布的排序、字数口径、连续写作、热力图计数转换 |
| `TrashCleanupTest` | 回收站过期清理的阈值与剩余天数换算、保留时长还原 |

两点说明：

- `android.jar` 里的 `org.json` 是抛异常的桩实现，所以测试额外依赖了真实的 `org.json:json`。
- 为了能直接测，导出与统计里与 Android 无关的纯逻辑用 `internal` 而不是 `private`（`ExportUtils` 的文本写出、`StatisticsCalculator`）。统计的聚合本身已下推到 DAO 的 SQL，不在这层，所以 SQL 部分要靠仪器测试才能覆盖。

## 静态检查

Android Lint 由 AGP 自带，不需要额外插件：

```powershell
.\gradlew.bat :app:lintDebug --console=plain
```

报告在 `app/build/reports/lint-results-debug.html`（同时生成 `.xml` 与 `.txt`）。`app/build.gradle.kts` 的 `lint` 块里 `abortOnError = true`、`warningsAsErrors = false`——只有 error 级别会让构建失败，警告只列在报告里。个别定向忽略写在 `app/lint.xml`。

## 持续集成

`.github/workflows/ci.yml` 在 push 到 `master`、对 `master` 提 PR、以及手动触发时自动跑：

1. 安装 JDK 17（temurin，带 Gradle 缓存）；用 runner 预装的 Android SDK 补装 `platforms;android-35` 与 `build-tools;35.0.0` 并接受许可；
2. `./gradlew :app:assembleDebug` —— 确保 debug APK 能完整打包；
3. `./gradlew :app:testDebugUnitTest` —— 跑全部纯 JVM 单测；
4. `./gradlew :app:lintDebug` —— 跑 Android Lint 静态检查（当前报告为 `No issues found.`）。

失败时会把 `app/build/reports/tests/testDebugUnitTest` 与 `app/build/reports/lint-results-debug.*` 打包成 artifact，便于下载查看失败用例与 lint 报告；同一分支上的新提交会取消上一次还没跑完的构建。

几点注意：

- 仓库里的 `local.properties` 被 gitignore，CI 直接用 GitHub 托管 runner 预装的 Android SDK（`ANDROID_HOME`）。这里**不用** `android-actions/setup-android`：它内部会执行 `sdkmanager tools`，而新版 cmdline-tools 已不再提供 `tools` 包，会报 `Failed to find package 'tools'` 并以退出码 1 结束。
- `gradlew` 在仓库里记录为可执行（100755），workflow 检出后还会再 `chmod +x gradlew` 兜底——Windows 上重新生成 wrapper 容易把执行位丢回 100644。
- `settings.gradle.kts` 里的阿里云镜像只在本地生效：GitHub Actions 会注入 `CI=true`，此时跳过镜像、只用官方仓库解析插件与依赖（海外 runner 访问 `maven.aliyun.com` 不稳定，会让插件解析整体失败）。
- Gradle Wrapper 的 `distributionUrl` 指向腾讯云镜像（本地加速用），CI 会在 runner 上先把它改回 `services.gradle.org` 再构建——只改工作副本，不影响仓库配置与本地下载速度。

## 数据存储说明

所有数据完全存储在设备本地：

- **日记数据**：SQLite 数据库 (`mydiary.db`)
- **密码哈希 / 主题设置**：DataStore 偏好文件。PIN 以 `PBKDF2-HMAC-SHA256` + 16 字节随机盐哈希存储（格式 `pbkdf2$<算法>$<迭代次数>$<盐>$<哈希>`）；旧版无盐 SHA-256 会在验证通过后自动升级为新格式
- **PIN 失败计数与冷却截止时间**：同样存在 DataStore，杀进程重开不会重置
- **自动上锁宽限期 / 防截图开关**：存在 DataStore；上锁判断用时间戳比对（记录退到后台的时刻），不依赖计时器
- **回收站保留时长**：存在 DataStore（默认 30 天，0 表示从不自动清理）
- **编辑器草稿**：存在 DataStore，按日记分槽（`draft_<id>` / `draft_new`），内容为编辑器快照的 JSON；保存 / 放弃 / 删除时清除
- **无任何网络请求**：应用不包含任何联网代码

> ⚠️ 卸载应用会删除所有数据，请定期使用「导出」功能备份。

## 数据库表结构

### diaries 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键，自增 |
| title | String | 标题 |
| content | String | 正文 |
| date | String | 日记日期 (yyyy-MM-dd) |
| mood | String | 心情 emoji |
| weather | String | 天气 emoji |
| createdAt | Long | 创建时间戳 |
| updatedAt | Long | 更新时间戳 |
| isDeleted | Boolean | 软删除标记，1 表示已移入回收站 |
| deletedAt | Long? | 移入回收站的时间戳，未删除为 null |

### tags 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键，自增 |
| name | String | 标签名称 |
| color | String | 标签颜色 (hex，默认 `#8E6CFF`) |

### diary_tags 关联表
| 字段 | 类型 | 说明 |
|------|------|------|
| diaryId | Long | 外键→diaries.id（级联删除） |
| tagId | Long | 外键→tags.id（级联删除） |

## 数据库迁移约定

数据库已开启 schema 导出（`exportSchema = true`），每次构建会在 `app/schemas/com.mydiary.data.db.MyDiaryDatabase/` 下生成对应版本的 `<version>.json`，**该目录必须随代码一起提交**。

修改表结构（加字段 / 加表 / 改索引）时必须同步完成以下四步：

1. 修改实体后，把 `MyDiaryDatabase` 的 `version` 加 1；
2. 在 `data/db/Migrations.kt` 新增 `MIGRATION_<旧版本>_<新版本>` 常量并写好 SQL；
3. 把新常量加入 `Migrations.ALL`（已在 `AppModule` 中通过 `addMigrations` 注册）；
4. 重新构建，提交 `app/schemas` 下新生成的 `<新版本>.json`。

> 严禁使用 `fallbackToDestructiveMigration`：缺少迁移时应让问题第一时间暴露，而不是静默清空用户日记。

## 项目结构

```
.github/workflows/ci.yml   # GitHub Actions：assembleDebug + 单元测试 + lint

app/src/main/java/com/mydiary/
├── MainActivity.kt           # 入口 Activity（自动上锁生命周期监听、锁屏叠层、防截图窗口标记）
├── MyDiaryApp.kt             # Application 类 (Hilt)
├── data/
│   ├── db/                   # Room: Entity, DAO, Database, Migrations, DiaryWithTags, StatisticsRows / TagWithCount（聚合查询的投影行）
│   ├── repository/           # DiaryRepository 数据仓库 + TrashCleaner（回收站过期清理）
│   └── settings/             # DataStore（密码、主题）+ PinAuthenticator（校验、冷却、旧哈希升级）
├── di/                       # Hilt 依赖注入模块 (AppModule)
├── ui/
│   ├── theme/                # Color、Theme、Typography
│   ├── components/           # 通用 UI 组件（CalendarWidget、DiaryCard、EmptyState、HighlightedText、DatePickerSheet、TagColor 标签颜色解析）
│   ├── navigation/           # NavHost、BottomBar、Screen 路由定义
│   └── screen/
│       ├── home/             # 首页：日历视图 + 列表视图
│       ├── editor/           # 日记创建与编辑（未保存拦截 + 草稿自动保存与恢复）
│       ├── viewer/           # 日记详情查看（从搜索进入时高亮关键词，可在多处匹配间跳转）
│       ├── search/           # 关键词搜索（高亮匹配；防抖 0.3 秒 + 结果上限 200 条；关键词随路由带进阅读页）
│       ├── tags/             # 标签列表 + 标签下的日记列表
│       ├── statistics/       # 日记统计（总数、连续写作、字数、心情/天气/标签分布、年度热力图、日期范围筛选；聚合在 DAO 的 SQL 里，排序与字数统计在 StatisticsCalculator）
│       ├── settings/         # 设置：SettingsScreen 只做顶栏与分组组装，外观 / 关于 / 隐私 / 数据 / MyDiary 五个分组各一个文件，共用的标题与卡片在 SettingsComponents.kt
│       ├── trash/            # 回收站：恢复 / 彻底删除 / 清空，保留时长设置与剩余天数提示
│       └── lock/             # 密码锁界面（全屏 Dialog 叠在导航之上，保留编辑中的草稿）
└── util/
    ├── Constants.kt          # 常量定义
    ├── DateUtils.kt          # 日期格式化工具
    ├── ExportUtils.kt        # 五种格式导出实现（TXT/Word/PDF/JSON/Markdown），统一入口 + 流式写 + 进度回调，JSON 带 schemaVersion，Word 标题色跟随主题
    ├── ImportUtils.kt        # JSON 备份解析与校验（新版带版本结构 + 旧版纯数组兼容）
    ├── PinLockout.kt         # PIN 连续错误的冷却策略（阈值、递增时长）
    ├── TrashCleanup.kt       # 回收站过期清理的阈值与剩余天数换算（纯函数）
    └── SecurityUtils.kt      # PIN 码哈希（PBKDF2）与验证，兼容旧版 SHA-256

app/src/test/java/com/mydiary/  # 纯 JVM 单测（不需要设备）
├── util/                    # DateUtils、ImportUtils、ExportUtils、SecurityUtils、TrashCleanup
└── ui/                      # HighlightedText 片段截取、统计排序与字数算法
```

## 导出格式

支持按日期范围筛选后导出，文件名自动带上日期区间。

导出全程在 IO 线程执行，并弹出进度弹窗（阶段文案 + 已处理篇数 / 总篇数），可随时点「取消」中止；进行中时其它导出/导入入口会被禁用。TXT / Word / Markdown 逐篇流式写入文件，不在内存里拼出整份字符串。

### TXT
纯文本格式，通用性强，适合在任何文本编辑器中查看。

### Word（HTML 包装的 .doc）
可在 Word 中打开并二次排版，带样式（标题、分隔线、心情/天气/标签元信息）。文件内容是 HTML 而非 OOXML，所以扩展名用 `.doc`——用 `.docx` 会被 Word 报「格式与扩展名不匹配」。

### PDF
排版固定，A4 尺寸分页，适合分享和打印，支持正文多行换行。

### JSON
保留所有结构和标签信息，用于后续导入恢复。外层带版本与元信息，导入端据此判断格式版本。
```json
{
  "schemaVersion": 1,
  "appVersion": "1.0",
  "exportedAt": 1720080000000,
  "diaries": [
    {
      "id": 1,
      "title": "日记标题",
      "content": "日记正文...",
      "date": "2026-07-04",
      "mood": "😊",
      "weather": "☀️",
      "createdAt": 1720080000000,
      "updatedAt": 1720080000000,
      "tags": [{"name": "日常", "color": "#FF8E6CFF"}]
    }
  ]
}
```

> `schemaVersion` 是备份格式版本（定义在 `Constants.BACKUP_SCHEMA_VERSION`）。改动备份结构时必须加 1，并在 `ImportUtils` 里补上对应版本的解析。`exportedAt` 为导出时刻的毫秒时间戳。

### Markdown
适合开发者和技术写作场景，结构清晰。
```markdown
# 我的日记（2026年07月04日 ~ 2026年07月09日）

## 2026年07月04日 星期六

### 日记标题

> 心情: 😊  天气: ☀️  标签: 日常

正文内容...

---
```

## 备份导入

从设置页面选择「从 JSON 备份恢复日记」，通过系统文件选择器选取本 APP 导出的 `.json` 备份文件：

- 导入前会弹出确认弹窗，显示文件名和恢复说明
- **版本校验**：新版备份带 `schemaVersion`；来自更高版本的备份会直接拒绝并提示先升级 APP，避免按旧结构读错数据
- **兼容旧备份**：旧版导出的纯数组格式（文件内容直接是 `[...]`）仍可正常导入
- **自动去重**：通过日期 + 标题 + 正文 + 心情 + 天气五字段精确匹配，完全相同的日记自动跳过
- **标签处理**：已存在的同名标签直接复用，不存在的自动创建
- **进度与取消**：导入全程在 IO 线程执行，弹窗显示阶段（读取 / 解析 / 写入）与已处理篇数；点「取消」会中止并整体回滚，不会留下写了一半的日记
- 导入完成后 Toast 提示「新增 X 篇，跳过 Y 篇」

> 目前仅支持 JSON 格式备份的导入恢复，如需后续导回本 APP，请务必保留一份 JSON 备份。

## License

MIT
