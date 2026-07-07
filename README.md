# MyDiary - 本地日记 APP

一款纯本地存储的 Android 日记应用，数据不上云、不联网，完全保护你的隐私。

## 功能特性

- **日记管理**：创建、编辑、删除日记
- **日历视图**：月历展示，标记有日记的日期，点击快速查看
- **列表视图**：按时间倒序浏览所有日记
- **关键词搜索**：全文搜索日记标题和内容
- **标签管理**：自定义标签，给日记分类
- **心情记录**：每条日记可选择心情 emoji
- **天气记录**：每条日记可选择天气 emoji
- **密码锁**：4 位数字密码保护应用隐私
- **数据导出**：导出为 JSON 或 Markdown 格式

## 技术栈

| 技术 | 用途 |
|------|------|
| Kotlin | 编程语言 |
| Jetpack Compose | 声明式 UI 框架 |
| Room (SQLite) | 本地数据库存储 |
| Hilt | 依赖注入 |
| Navigation Compose | 页面导航 |
| DataStore | 偏好设置存储 (PIN) |
| Material Design 3 | UI 设计规范 |

## 项目架构

```
MVVM + Repository 模式

View (Compose)  →  ViewModel  →  Repository  →  Room (SQLite)
                                             →  DataStore (PIN)
```

## 环境要求

- Android Studio Koala (2024.1.1) 或更高版本
- JDK 17
- Android SDK 34 (compileSdk)
- 最低支持 Android 8.0 (API 26)

## 构建和运行

1. 用 Android Studio 打开项目根目录
2. 等待 Gradle 同步完成（Android Studio 会自动下载 Gradle Wrapper）
3. 连接 Android 设备或启动模拟器
4. 点击运行按钮（或 `Shift+F10`）

> **注意**：如果从命令行构建，需要先运行一次 Android Studio 的 Gradle Sync 来生成 `gradle/wrapper/gradle-wrapper.jar`。或者执行 `gradle wrapper --gradle-version 8.7` 生成 wrapper 文件。

## 数据存储说明

所有数据完全存储在设备本地：

- **日记数据**：SQLite 数据库 (`mydiary.db`)
- **密码哈希**：DataStore 偏好文件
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

### tags 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键，自增 |
| name | String | 标签名称 |
| color | String | 标签颜色 (ARGB hex) |

### diary_tags 关联表
| 字段 | 类型 | 说明 |
|------|------|------|
| diaryId | Long | 外键→diaries.id |
| tagId | Long | 外键→tags.id |

## 项目结构

```
app/src/main/java/com/mydiary/
├── MainActivity.kt           # 入口 Activity
├── MyDiaryApp.kt             # Application 类 (Hilt)
├── data/
│   ├── db/                   # Room: Entity, DAO, Database
│   ├── repository/           # 数据仓库
│   └── settings/             # DataStore 设置
├── di/                       # Hilt 依赖注入模块
├── ui/
│   ├── theme/                # 颜色、字体、主题
│   ├── components/           # 通用 UI 组件
│   ├── navigation/           # 导航
│   └── screen/
│       ├── home/             # 首页 (日历+列表)
│       ├── editor/           # 日记编辑
│       ├── search/           # 搜索
│       ├── tags/             # 标签管理
│       ├── settings/         # 设置 (导出+密码)
│       └── lock/             # 密码锁
└── util/                     # 工具类
```

## 导出格式

### JSON
```json
[
  {
    "id": 1,
    "title": "日记标题",
    "content": "日记正文...",
    "date": "2026-07-04",
    "mood": "😊",
    "weather": "☀️",
    "tags": [{"name": "日常", "color": "#FF8E6CFF"}]
  }
]
```

### Markdown
```markdown
# 我的日记

## 2026年07月04日

### 日记标题

> 心情: 😊 天气: ☀️

标签: 日常

正文内容...

---
```

## License

MIT
