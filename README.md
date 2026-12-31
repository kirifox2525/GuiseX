# GuiseX

[![Release](https://img.shields.io/github/v/release/kirifox2525/GuiseX?include_prereleases&sort=semver&display_name=tag&style=flat-square&label=Release)](https://github.com/kirifox2525/GuiseX/releases)
[![Release downloads](https://img.shields.io/github/downloads/kirifox2525/GuiseX/total?style=flat-square&label=Downloads&color=2ea44f)](https://github.com/kirifox2525/GuiseX/releases)
[![Android CI](https://github.com/kirifox2525/GuiseX/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/kirifox2525/GuiseX/actions/workflows/android.yml)
[![License](https://img.shields.io/github/license/kirifox2525/GuiseX?style=flat-square&label=License)](LICENSE)
[![Last commit](https://img.shields.io/github/last-commit/kirifox2525/GuiseX?style=flat-square&label=Last%20commit)](https://github.com/kirifox2525/GuiseX/commits/main)
[![Commit activity](https://img.shields.io/github/commit-activity/m/kirifox2525/GuiseX?style=flat-square&label=Commits)](https://github.com/kirifox2525/GuiseX/commits/main)

[![Android 10+](https://img.shields.io/badge/Android-10%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/about/versions/10)
[![minSdk 29](https://img.shields.io/badge/minSdk-29-3DDC84?style=flat-square)](https://developer.android.com/tools/releases/platforms#10)
[![targetSdk 37](https://img.shields.io/badge/targetSdk-37-3DDC84?style=flat-square)](https://developer.android.com/about/versions/17)
[![arm64-v8a / x86_64](https://img.shields.io/badge/ABI-arm64--v8a%20%2F%20x86__64-6f42c1?style=flat-square)](#当前技术基线)
[![Modern Xposed API 102](https://img.shields.io/badge/Modern%20Xposed-API%20102-8b5cf6?style=flat-square)](https://github.com/libxposed)
[![Kotlin](https://img.shields.io/github/languages/top/kirifox2525/GuiseX?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Miuix](https://img.shields.io/badge/Design-Miuix-3482FF?style=flat-square)](https://github.com/compose-miuix-ui/miuix)

[![Stars](https://img.shields.io/github/stars/kirifox2525/GuiseX?style=flat-square&logo=github&label=Stars)](https://github.com/kirifox2525/GuiseX/stargazers)
[![Forks](https://img.shields.io/github/forks/kirifox2525/GuiseX?style=flat-square&logo=github&label=Forks)](https://github.com/kirifox2525/GuiseX/forks)
[![Watchers](https://img.shields.io/github/watchers/kirifox2525/GuiseX?style=flat-square&logo=github&label=Watchers)](https://github.com/kirifox2525/GuiseX/watchers)
[![Contributors](https://img.shields.io/github/contributors/kirifox2525/GuiseX?style=flat-square&label=Contributors)](https://github.com/kirifox2525/GuiseX/graphs/contributors)
[![Open issues](https://img.shields.io/github/issues/kirifox2525/GuiseX?style=flat-square&label=Issues)](https://github.com/kirifox2525/GuiseX/issues)
[![Code size](https://img.shields.io/github/languages/code-size/kirifox2525/GuiseX?style=flat-square&label=Code%20size)](https://github.com/kirifox2525/GuiseX)
[![Repository size](https://img.shields.io/github/repo-size/kirifox2525/GuiseX?style=flat-square&label=Repo%20size)](https://github.com/kirifox2525/GuiseX)

GuiseX 是基于 [Guise Reborn](https://github.com/daxiaamu/Guise_Reborn) 二次开发与持续演进的社区分支，是一个面向 LSPosed / Modern Xposed 的应用运行环境伪装模块。它可针对用户明确选中的目标应用，修改设备、系统、标识符、网络、SIM、Wi-Fi、定位、基站、语言、时区、电池及隐私相关 API 的返回结果。

本仓库完整保留公开源码仓库的 Git 历史，传承关系如下：

- 直接上游：[daxiaamu/Guise_Reborn](https://github.com/daxiaamu/Guise_Reborn)（由大侠阿木维护）
- 原项目：[Houvven/Guise](https://github.com/Houvven/Guise)
- 历史源码上游：[AlliotTech/Guise](https://github.com/AlliotTech/Guise)（Fork 自 [shenghuang147/Guise](https://github.com/shenghuang147/Guise)）

> 维护者：Kirifox。

## GuiseX 的主要演进

在继承 Guise Reborn 核心 Hook 能力与 Modern Xposed 架构的基础上，GuiseX 重点围绕 Miuix 设计语言进行了重构与优化：

## 当前技术基线

| 项目 | 当前状态 |
| --- | --- |
| 应用包名 | `com.kiri.project.guisex` |
| 最低系统 | Android 10 / API 29 |
| 编译与目标版本 | Android 17 / API 37（Compile SDK 37.2，Build-Tools 37.0.0） |
| CPU 架构 | `arm64-v8a`、`x86_64` |
| Java/Kotlin | `app` 为 Java 21 字节码（`ktx-xposed`、`guise-test` 为 Java 17）、Kotlin 2.5.0 |
| 构建系统 | Gradle 9.9.4、Android Gradle Plugin 9.3.1、KSP 2.3.6 |
| UI | Jetpack Compose BOM `2026.06.01`、Miuix `0.9.5-rc06`（含 Glass / Blur / Preference / Symbol / Nav）、`navigationevent-compose 1.2.0`、edge-to-edge |
| Xposed | libxposed Modern API 102 与 Xposed service 102 |
| 数据与异步 | MMKV 2.4.1、Room 2.8.4、kotlinx.coroutines 1.11.0、kotlinx.serialization 1.11.0、CameraX 1.6.1、ZXing Core 3.5.4、commonmark 0.26.0 |
| 发布优化 | Release 启用 R8、资源收缩及 Baseline Profile |

Release 提供 `arm64-v8a`、`x86_64` 和 `universal` 三种 APK。不确定设备架构时请选择 `universal`，它包含上述两种 64 位架构，不支持 32 位系统。应用内更新会保持当前安装的包类型。

## 内置数据规模

当前内置设备与运营商数据：

| 数据 | 当前规模 |
| --- | ---: |
| 内置设备品牌 | 25 个 |
| 内置可选机型 | 7,436 个 |
| 全球运营商记录 | 1,597 条 |
| 运营商覆盖国家/地区 | 226 个 |
| MCC 覆盖 | 233 个 |

机型数量按配置界面实际支持的 Android 手机、平板、电视、电视盒子和手表类型去重统计，已排除 Apple、笔记本、耳机等非 Android 设备；运营商数量按内置有效 MCC/MNC 记录统计。设备品牌、真实 Build 品牌/制造商值及其全部型号统一维护在单个 `devices.json`；对应数据版本和许可证见 `devices.NOTICE.txt` 与 `carriers.NOTICE.txt`。

跟随上游 Guise Reborn，与原版 Guise 1.1.2 相比，面向目标应用的独立伪装/隐私配置由 35 项增加到 40 项。

## 基于原版的维护与重构

GuiseX 继承了 Guise Reborn 的全部核心重构，并持续迭代界面与体验。维护版保留按应用伪装的核心思路和原有主要 Hook，同时重构管理端、Xposed 运行层、配置与作用域语义、日志、模板、更新及发布链路。

### 配置与模板

- 在「配置」中勾选应用即可启用并同步 LSPosed 作用域。取消勾选会保留配置，保存空配置则会自动取消勾选。更改后请重启目标应用。
- 列表支持搜索、筛选和排序。切换功能页或下拉刷新后，已启用的应用会排在前面。
- 通用模板可应用到多个应用，专属模板绑定指定包名。

### 功能与限制

GuiseX 可调整目标应用读取的设备型号、系统与应用版本、标识符、网络与 SIM 信息、位置、语言、时区、屏幕密度和电池状态。还可控制截图限制，或让联系人和媒体查询返回空结果。

这些设置只影响目标进程中的相关接口，不会改动系统属性、设备时钟或实际显示设置。原生接口、厂商服务或基于 IP 的定位仍可能返回不同结果。

### 架构与兼容性

配置保存在应用私有存储中，通过 Xposed Remote Preferences 提供给目标进程。框架服务重连后，GuiseX 会按勾选状态重新同步作用域。日志和列表数据在后台加载。

当前版本使用 Modern Xposed API 102，不再支持旧版 XposedBridge。

## 数据来源与预设

- 品牌与型号目录来自 [KHwang9883/MobileModels](https://github.com/KHwang9883/MobileModels) 的[官方 CSV 导出](https://github.com/KHwang9883/MobileModels-csv)，设备数据部分遵循 [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/)。来源版本与转换说明见 `app/src/main/assets/devices.NOTICE.txt`。
- 全球运营商预设来自 [pbakondy/mcc-mnc-list](https://github.com/pbakondy/mcc-mnc-list)，采用 MIT License。筛选规则与来源版本见 `app/src/main/assets/carriers.NOTICE.txt`。
- Android 版本、SDK/API、DPI、网络和语言等预设位于 `app/src/main/res/raw/presets.json`。
- 时区列表由系统标准时区 ID 生成，并支持搜索与随机选择。

## 项目模块与构建

| 模块 | 用途 |
| --- | --- |
| `app` | GuiseX 管理界面、配置存储、更新和 Hook |
| `ktx-xposed` | Modern Xposed API 适配与日志 |
| `guise-test` | 独立测试应用 GuiseX 测试（`com.kiri.project.guisex.test`） |

安装 JDK 21、Android SDK Platform 37.0 和 37.2、Build-Tools 37.0.0。在仓库根目录的 `local.properties` 中指定 SDK 路径（如 `sdk.dir=D:/AndroidSDK`），然后按需执行：

```powershell
# Debug 构建与检查
.\gradlew.bat assembleDebug lintDebug

# 主应用 Release
.\gradlew.bat :app:assembleRelease

# 独立测试应用
.\gradlew.bat :guise-test:assembleDebug :guise-test:lintDebug
```

安装 `guise-test/build/outputs/apk/debug/guise-test-debug.apk` 后，在 GuiseX 中为测试应用配置易识别的值并启用。强行停止并重新打开测试应用，对照页面显示的 API 返回值与配置。权限不足或设备缺少 SIM 卡也可能导致读取失败。

## 许可证与致谢

GuiseX 的应用代码采用 [GNU General Public License v3.0 or later](LICENSE) 发布。Copyright © 2026 Kirifox、大侠阿木及项目贡献者。您可以在遵守该许可证、保留版权与许可证声明并公开相应源代码的前提下使用、修改和分发。

上游项目：[Guise Reborn](https://github.com/daxiaamu/Guise_Reborn)（[GPL v3.0 or later](https://github.com/daxiaamu/Guise_Reborn/blob/main/LICENSE)）。原始 Guise 与上游项目的作者署名和 Git 历史均保留。数据资产适用各自的许可证，第三方依赖及许可信息见「关于 → 开放源代码许可」。

---

## 【以下为 Guise 原作者说明】

原项目：[Houvven/Guise](https://github.com/Houvven/Guise)

本说明所在的源码仓库：[AlliotTech/Guise](https://github.com/AlliotTech/Guise)

这个软件从第一个版本发布到现在应该有一年多了，具体哪天发布的我已经忘记了，也懒得去看。

只记得在某天晚上下载了王者荣耀发现其并没有开发我当时使用的设备的120帧开关，于是我想要去改机型，当时应用变量和应用伪装最后一个免费版本在我的设备上已经无法使用。我去了解了源计划，但是那个时候我还是大学生，50块钱的永久会员对于那时候的我有点肉疼，于是我便趁着寒假自己开发了一个类似的软件，后面开学后就一直没有更新。至于为什么最近更新了，有点难评…… 我马上毕业了，我在学校主修的方向是Java后端开发，但是无奈一直找不到工作。其实这次更新是想加入一些付费内容，可以看到最新的alpha版本移除了内置的机型库，我其实是想从这方面收费的，基础功能免费且继续开源。这几天也想了很多，这个APP诞生的初衷就是为了免费，我并不想违背我的初衷，而且这个APP并没有什么技术含量，属于非常简单的，任何一个计算机专业的大一学生可以做出来一个类似的。

说了这么多也不知道说了说什么，还是说说重点吧，这个APP我已经决定停更,感兴趣的可以接手继续开发。感谢这段时间大家的支持。
