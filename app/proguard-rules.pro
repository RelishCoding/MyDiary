# Add project specific ProGuard rules here.

# ── Room ──────────────────────────────────────────────
# Room 自带 consumer rules 通常已足够，这里仅做防御性 keep，
# 避免 Database 子类 / @Entity / @Dao 被 R8 误删或重命名导致反射失败。
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *

# ── Hilt ──────────────────────────────────────────────
# Hilt 的 consumer rules 已处理 @HiltAndroidApp / @HiltViewModel / @Inject，
# 这里额外 keep Kotlin Metadata 注解 —— Hilt 注入处理需要读取它识别主构造函数。
-keep class kotlin.Metadata { *; }

# ── 说明 ──────────────────────────────────────────────
# 本项目使用的其他库（Compose / Material3 / Navigation / DataStore / DocumentFile）
# 均自带 consumer ProGuard rules，无需在此额外配置。
# JSON 导入导出使用 org.json（系统 API），不涉及反射，不受 R8 影响。
