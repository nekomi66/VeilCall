<div align="center">

# 隐铃 · VeilCall

**系统级原生模拟来电 · 一键优雅脱身**

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge)](LICENSE)
[![Android](https://img.shields.io/badge/Android-6.0%2B%20(API%2023%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Material 3](https://img.shields.io/badge/Material%203-Monet%20Dynamic%20Color-0061A4?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io/)

[简体中文](README.md) · [English](README_EN.md) · [架构文档](docs/ARCHITECTURE.md) · [开源声明](NOTICE)

</div>

---

**隐铃（VeilCall）** 是一款专为 Android 打造的系统级模拟来电开源应用。它不同于传统「贴图伪造界面」的假来电工具，而是深度接入 **Android Telecom 通话框架**，直接调起手机自带的系统拨号界面、真实铃声与震动，并写入系统通话记录——无论是尴尬聚会、冗长应酬还是日常提醒，都能以假乱真、从容脱身。

> **提示**：如果你正在使用 Android 6.0（API 23），首次使用前需要手动启用一次通话账户，详见下方 [Android 6（API 23）启用通话账户指南](#android-6api-23启用通话账户指南)。

## ✨ 核心特性

- **系统级原生来电**：通过注册 Android `TelecomManager` 通话账户（`PhoneAccount`），直接唤起系统原生来电界面、铃声与听筒音频路由，并自动写入通话记录，真假难辨；支持自定义运营商名称以匹配真实 SIM 卡。
- **一键脱身场景剧本**：内置 8+ 精选日常脱身剧本（老板急电、外卖/快递到了、家人急事、物业挪车、朋友救急、会议提醒、医院回访等），支持自由创建与编辑自定义剧本，并支持**接通后自动 TTS 语音播报话术**。
- **摇一摇隐蔽触发**：基于低功耗加速度传感器，无需亮屏或打开应用，在口袋或桌下轻摇手机即可悄悄触发脱身来电；提供三档灵敏度调节、防误触冷却机制与触发震动反馈。
- **桌面一键小组件**：Material 3 风格桌面小组件，直接在手机桌面一键触发「立即来电」「10 秒后」「30 秒后」，紧急场景秒级响应。
- **模拟来电历史与一键重拨**：自动保存近期模拟来电记录，在主界面即可一键快速重拨，省去重复填写号码与姓名的麻烦。
- **闹钟来电模式**：用一通「真实电话」叫醒自己或提醒重要事项；支持按星期循环、贪睡模式（挂断或通话中按 `1` 延迟）、接通后自动扬声器外放，以及自定义 TTS 语音播报（支持循环朗读）或本地音频。
- **自定义音频与 IVR 交互语音菜单**：支持导入本地音频文件在接通后自动播放；内置可视化按键路由（`0`-`9` / `*` / `#`）与 **MP3 文件夹语音导航**，并支持接通后通话录音与自定义导出目录。
- **多维快捷触发与自动化 API**：
  - 最多 5 组快捷预设，自动同步为**长按图标快捷方式**与**下拉控制中心磁贴**；
  - 支持**无障碍悬浮按钮**一键静默触发；
  - 开放标准广播接口，轻松接入 **Tasker / MacroDroid / ADB** 自动化工作流。
- **Material 3 + Monet 动态取色**：全中文原生体验，采用 Jetpack Compose 构建，完整支持深浅色模式、系统 Monet 动态配色与细腻触感微交互。

---

## ⚡ 自动化 API（Tasker / MacroDroid / ADB）

隐铃开放了标准的广播接收器，方便通过第三方自动化工具或电脑端 ADB 随时触发模拟来电，也支持在接通后监听拨号盘按键广播。

### 1. 触发模拟来电广播

- **Action**：`com.nekomi66.veilcall.TRIGGER`
- **Package**：`com.nekomi66.veilcall`
- **可选 Extras**：
  - `caller_name`（`String`）：来电显示姓名
  - `caller_number`（`String`）：来电号码
  - `delay`（`Int`）：延迟秒数（`0` 为立即来电）

> 若省略部分参数，应用将自动使用「设置 → 自动化与快捷触发默认值」中保存的默认配置。

**ADB 触发示例（推荐，指定包名）：**

```bash
adb shell am broadcast \
  -a com.nekomi66.veilcall.TRIGGER \
  -p com.nekomi66.veilcall \
  --es caller_name "张总" \
  --es caller_number "13800138000" \
  --ei delay 15
```

**显式组件调用示例（兼容旧版或受限环境）：**

```bash
adb shell am broadcast \
  -n com.nekomi66.veilcall/.ExternalTriggerReceiver \
  -a com.nekomi66.veilcall.TRIGGER \
  --es caller_name "张总" \
  --es caller_number "13800138000" \
  --ei delay 15
```

在 **Tasker** 或 **MacroDroid** 中发送广播时，只需将 `Action` 设为 `com.nekomi66.veilcall.TRIGGER`，目标包名设为 `com.nekomi66.veilcall` 即可。

### 2. 通话按键事件广播

在「设置 → 自定义按键（IVR）→ 按键广播」中勾选需要监听的按键（`0`-`9`、`*`、`#`）后，接通模拟来电并按下对应拨号键时，应用会发出如下广播：

- **Action**：`com.nekomi66.veilcall.KEY_PRESSED`
- **Extra**：`key_value`（`String`，例如 `"1"`、`"*"`、`"#"`）

该功能可单独使用，也可与自定义 IVR 路由或 MP3 文件夹语音导航同时生效。

---

## 🔋 国产 ROM 后台保活指南

为确保「定时来电」「闹钟来电」与「摇一摇触发」在锁屏或后台状态下准时生效，建议按设备系统完成以下权限配置（应用内引导页也提供一键跳转入口）：

| 系统 / 品牌 | 推荐设置路径 |
| :--- | :--- |
| **小米 / Redmi（HyperOS / MIUI）** | 设置 → 应用设置 → 应用管理 → **隐铃** → 开启「自启动」；省电策略设为「无限制」；在最近任务中下拉锁定应用。 |
| **OPPO / 真我（ColorOS）** | 设置 → 应用 → 应用管理 → **隐铃** → 耗电管理 → 开启「允许完全后台行为」与「允许应用自启动」。 |
| **一加（OxygenOS / ColorOS）** | 设置 → 应用 → 应用管理 → **隐铃** → 电池用量 → 开启「允许前台活动」「允许后台活动」「允许自启动」。 |
| **vivo / iQOO（OriginOS）** | 设置 → 应用与权限 → 应用管理 → **隐铃** → 电池 → 后台耗电管理设为「允许后台高耗电」；并在「权限 → 自启动」中开启。 |
| **三星（One UI）** | 设置 → 应用程序 → **隐铃** → 电池 → 选择「不受限制」；同时在「电池 → 后台使用限制」中将其加入「从不自动休眠的应用程序」。 |
| **Android 12+ 通用** | 确保已授予「闹钟和提醒（精确闹钟）」权限，否则定时来电可能被系统延迟。 |

---

## 📱 Android 6（API 23）启用通话账户指南

隐铃支持 Android 6.0 及以上系统（Android 5.x 不支持注册第三方通话账户）。在 **Android 6.0** 上，首次使用前需手动启用一次通话账户（该版本兼容为实验性支持，且不支持 Android 7+ 的下拉磁贴与图标长按快捷方式）。

### 方式一：在系统设置中开启

1. 先打开一次**隐铃**，完成通话账户注册。
2. 在引导页点击「打开通话账户」，或手动前往 **电话 → 设置 → 通话账户**。
3. 在列表中找到 **隐铃（VeilCall）** 并开启开关。

### 方式二：通过电脑 ADB 开启（若系统隐藏了开关）

1. 在手机上开启「开发者选项」与「USB 调试」，使用数据线连接电脑并授权调试。
2. 先打开一次**隐铃**，确保账户已注册。
3. 在电脑终端运行以下命令启用通话账户：

```bash
adb shell telecom set-phone-account-enabled com.nekomi66.veilcall/com.nekomi66.veilcall.FakeCallConnectionService fake_call_provider_account 0
```

4. 验证账户状态（输出中若以 `[[X]` 开头则表示已启用，`[[ ]` 表示未启用）：

```bash
adb shell dumpsys telecom | grep "com.nekomi66.veilcall"
```

如需关闭账户，可执行：

```bash
adb shell telecom set-phone-account-disabled com.nekomi66.veilcall/com.nekomi66.veilcall.FakeCallConnectionService fake_call_provider_account 0
```

---

## 🛠️ 从源码构建

本项目基于 Kotlin + Jetpack Compose + Gradle Kotlin DSL 构建，最低支持 API 23，目标 API 36。

```bash
git clone https://github.com/nekomi66/VeilCall.git
cd VeilCall
./gradlew assembleDebug
```

更多模块划分、Telecom 调用链、存储键与开发规范请参阅 [架构文档](docs/ARCHITECTURE.md)。

---

## 📄 开源协议与声明

本项目遵循 **GNU General Public License v3.0 (GPLv3)** 开源协议，完整协议条款请见 [LICENSE](LICENSE)。

依据 GPLv3 第 5 条规定特此声明：**隐铃（VeilCall）** 是基于 GPLv3 开源项目 **Phony**（原作者 DDOneApps）进行深度修改、功能扩展与品牌重构的衍生作品，由 **nekomi66** 于 **2026 年**修改并维护。本项目保留完整的 GPLv3 协议与自由软件授权，详细法律声明请参见 [NOTICE](NOTICE)。
