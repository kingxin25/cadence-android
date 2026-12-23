<div align="center">

<img src="docs/images/logo.svg" width="84" height="84" alt="续律 Cadence Logo" />

# 续律 · Cadence

**让每一次续费，都有清晰的节律**  
苹果原生「液态质感 × 暖纸美学」Android 订阅提醒 App · 主打三尺寸 Jetpack Glance 桌面小组件

<p>
  <a href="https://github.com/kingxin25/cadence-android/actions/workflows/build-apk.yml">
    <img src="https://github.com/kingxin25/cadence-android/actions/workflows/build-apk.yml/badge.svg" alt="Build Cadence Android APK" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.0" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Desktop%20Widgets-StackView%20%2B%20RemoteCollectionItems-2A64F6" alt="Desktop Widgets" />
</p>

<p>
  <a href="#-视觉预览深浅双模式">视觉预览</a> •
  <a href="#-主打特性三尺寸桌面小组件">桌面小组件</a> •
  <a href="#-app-核心界面一览">App 界面</a> •
  <a href="#-设计美学与细节规范">设计语言</a> •
  <a href="#-快速下载与安装-apk">下载安装</a>
</p>

</div>

---

## ✨ 视觉预览（深浅双模式）

**续律（Cadence）** 将原本令人焦虑的扣费账单，重新设计为手机桌面上安静、克制、**0.5 秒即可扫读**的时间节律仪表。全界面采用「暖纸浅色 / 液态黑曜石深色」双模式自适应，无论浅色或深色壁纸均保持高可读性与温润光影层次。

<div align="center">
  <img src="docs/images/hero-light.png" alt="续律 Cadence — 暖纸浅色模式与三尺寸小组件" width="100%" />
  <p><sub><b>暖纸浅色（Warm Paper Light）</b>：桌面 2×2 + 4×2 实景与三尺寸 1:1 小组件家族</sub></p>
</div>

<br />

<div align="center">
  <img src="docs/images/hero-dark.png" alt="续律 Cadence — 液态深色模式与 4×4 全景总览" width="100%" />
  <p><sub><b>液态深色（Liquid Obsidian Dark）</b>：4×4 全景月度总览与高对比度玻璃折射质感</sub></p>
</div>

---

## 🧩 主打特性：三尺寸桌面小组件

三款小组件基于 Android 原生 **整卡上滑翻页（`StackView`）+ Android 12+ `RemoteCollectionItems` 离线快照** 构建——不仅支持手指上滑整张卡片翻页（仅保留极简 `1/N` 页码），还具备**抗杀后台永不白板**特性，并在微件高度被压扁时自动降级为贴边防遮挡滚动条（`outsideOverlay`）：

| 小组件规格 | 视觉定位 | 展示信息与交互亮点 |
| :--- | :--- | :--- |
| **`2×2` 聚焦胶囊** | 首页最醒目单点聚焦 | 锁定单一项订阅，大字号等宽倒计时 + 周期进度条 + 到期日 + 原币种价格；支持**整卡上滑翻页**浏览全部订阅（含 `1/N` 页码胶囊），手动项支持桌面直点续费。 |
| **`4×2` 紧凑清单** | 高频日常主力清单 | 连同顶栏「30 天待付 RMB + `1/N` 页码」**整卡上滑翻页**，每行含紧迫度色条、图标、到期日、剩余天数/续费按钮与价格；矮屏自动转贴边滚动。 |
| **`4×4` 全景月度总览** | 免开 App 金融仪表台 | 包含月均折算支出（RMB）、未来 7 天待付额、订阅周期进度条、年度预估与 `1/N` 页码，**整卡上滑翻页**，手动项支持桌面直接一键续费。 |

> **桌面直点闭环**：标记为「**手动续费**」的订阅在小组件上直接提供精致的 **`续费`** 按钮，轻点即可切换为松针绿 **`✓ 已续费`**，无需打开 App，同时自动扣减顶栏待付金额并同步刷新全部小组件。

---

## 📱 App 核心界面一览

<div align="center">
<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/images/app-main.png" alt="订阅清单与手动续费" width="100%" />
      <br />
      <b>订阅清单与手动续费</b>
      <br />
      <sub>清晰区分「自动/手动续费」，多币种附 RMB 参考折算，一键「续费 → ✓ 已续费」</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/images/app-editor.png" alt="新增订阅与多币种" width="100%" />
      <br />
      <b>新增/编辑与多币种</b>
      <br />
      <sub>8 款常见服务预设，支持 7 种货币单位切换，提醒下方一键选自动/手动续费</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/images/app-calendar.png" alt="月度扣费日历" width="100%" />
      <br />
      <b>月度扣费日历</b>
      <br />
      <sub>彩色紧迫度圆点直观标注当月扣费日期，轻点任意日期筛选当日账单</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/images/app-insights.png" alt="消费分类洞察" width="100%" />
      <br />
      <b>消费分类洞察</b>
      <br />
      <sub>按分类统计月均占比、高亮核心支出项，并统一折算季度与年度 RMB 预估</sub>
    </td>
  </tr>
</table>
</div>

### 核心能力亮点

- **💱 单项目多币种 + 总付/待付统一折算 RMB**  
  支持 **`¥ CNY`**、**`$ USD`**、**`HK$ HKD`**、**`€ EUR`**、**`£ GBP`**、**`JP¥ JPY`**、**`NT$ TWD`** 7 种常用货币；单条卡片与小组件忠实保留原币种价格（如 ChatGPT Plus `$20/月`），所有「月均折算支出 / 30 天待付 / 未来 7 天待付 / 年度预估」均自动统一换算为 **RMB (`¥`)**。
- **🔁 自动续费 & 手动续费双模式**  
  新增订阅默认「**自动续费**」；切换为「**手动续费**」后，App 列表、详情弹窗与三尺寸桌面小组件均提供一键 **`续费 → ✓ 已续费`** 状态切换（再次轻点可撤销）。
- **🔔 WorkManager 定时到期提醒**  
  支持按订阅单独设定「提前 1 天 / 3 天 / 7 天」提醒策略，后台周期任务自动刷新桌面小组件倒计时并在到期前推送本地通知（已手动续费的项目自动免打扰）。
- **🌗 深浅外观自适应**  
  支持跟随系统深浅色，也可在首页右上角一键切换暖纸浅色与液态深色主题。

---

## 🎨 设计美学与细节规范

| 维度 | 设计规范 |
| :--- | :--- |
| **双模式底色** | 暖纸浅色 `#F3EFE8` / `#FDFCF9` · 液态黑曜石深色 `#111110` / `#1C1B19`（摒弃生硬纯白与纯黑） |
| **三阶紧迫度色标** | 🔴 `≤ 3 天` 暖珊瑚 `#DC4B36` · 🟠 `4–10 天` 琥珀金 `#C97D12` · 🟢 `> 10 天 / 已续费` 松针绿 `#26845F` |
| **等宽数字排版** | 全部价格、剩余天数与到期日期启用 `tabular-nums`（`tnum`），货币符号轻量降阶对齐，纵向工整 |
| **同心圆角几何** | 桌面小组件外圆角 `24dp`、内嵌总览卡片 `14dp`、服务图标 Squircle `11dp / 8dp`，圆角过渡自然贴合 |

---

## 📦 快速下载与安装 APK

### 方式一：直接从 GitHub Releases 一键下载（最方便 · 无需登录）
1. 打开右侧 **[Releases · v1.0.0](https://github.com/kingxin25/cadence-android/releases/latest)**，直接点击下载 **`Cadence-v1.0.0.apk`** 到安卓手机（Android 8.0+）安装即可。
2. 安装完成后，**长按手机桌面空白处 → 添加小组件 → 搜索「续律」**，即可拖出 `2×2`、`4×2`、`4×4` 三款桌面小组件。

### 方式二：从 GitHub Actions 下载最新提交构建包
1. 点击仓库顶部的 **[Actions](https://github.com/kingxin25/cadence-android/actions/workflows/build-apk.yml)**，进入最新绿色构建记录。
2. 在页面底部 **Artifacts** 下载 **`Cadence-续律-Android-APK`**，解压后安装 `release/app-release.apk`。

### 方式三：Android Studio 本地编译
- 环境要求：Android Studio Ladybug (2024.2+) · JDK 17 · Gradle 8.7 · Android SDK 35
- 使用 Android Studio 打开本仓库根目录，等待 Gradle 同步完成后直接点击 **Run** 部署到真机或模拟器。

---

## 🏗️ 技术架构与目录结构

```text
android-cadence/
├── .github/workflows/
│   └── build-apk.yml               # GitHub Actions 云端自动编译 Debug & Release APK
├── docs/images/                    # README 视觉预览素材与品牌 Logo
└── app/src/main/java/com/cadence/subreminder/
    ├── CadenceApp.kt               # Application 入口，初始化通知渠道与定时任务
    ├── MainActivity.kt             # Edge-to-Edge 根容器与悬浮暖纸底部导航栏
    ├── data/
    │   ├── CadenceModels.kt        # 多币种汇率引擎、周期计算、紧迫度模型
    │   ├── SubscriptionEntity.kt   # Room 数据表结构（含币种与自动/手动续费字段）
    │   ├── SubscriptionDao.kt      # Room DAO 查询与响应式 Flow
    │   ├── CadenceDatabase.kt      # Room 本地数据库单例
    │   └── SubscriptionRepository.kt # 仓库层 + 预置数据 + 变更自动刷新全部小组件
    ├── widget/
    │   ├── WidgetCommon.kt         # 自适应布局决策 + Android 12+ RemoteCollectionItems 离线直出
    │   ├── WidgetPageBuilder.kt    # 整卡页面与单行组件统一构建器
    │   ├── CadenceWidgetService.kt # Android 8–11 RemoteViewsService 兼容层
    │   ├── WidgetActionReceiver.kt # 桌面直点「续费 → ✓ 已续费」与打开 App 回调
    │   ├── FocusWidget2x2.kt       # 2×2 聚焦胶囊小组件 Receiver
    │   ├── CompactWidget4x2.kt     # 4×2 紧凑清单小组件 Receiver
    │   └── PanoramaWidget4x4.kt    # 4×4 全景月度总览小组件 Receiver
    ├── ui/
    │   ├── theme/CadenceTheme.kt   # 暖纸浅色 & 液态深色主题色板
    │   ├── CadenceViewModel.kt     # 状态管理与增删改查逻辑
    │   ├── Components.kt           # 服务图标徽章、紧迫度胶囊、续费按钮、等宽价格组件
    │   ├── Screens.kt              # 订阅列表页、月度日历页、消费洞察页
    │   └── Sheets.kt               # 订阅详情弹窗、新增/编辑弹窗（含币种选择与日期选择）
    └── worker/
        └── ReminderWorker.kt       # WorkManager 周期刷新小组件与到期本地推送
```

<div align="center">
  <sub>Crafted with Kotlin, Jetpack Compose & Android AppWidgets · 续律 Cadence</sub>
</div>
