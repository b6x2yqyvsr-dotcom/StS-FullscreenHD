# Fullscreen HD · 全屏高清画质优化

**Slay the Spire 1**（Steam 版 2022-12-18 / Build 10180494）的 ModTheSpire 画质优化模组。

它解决两件事：

1. **高分屏 / Retina 全屏被降分辨率的问题**——强制以显示器真实支持的最高同比例分辨率全屏运行，避免“先以 1440×900 窗口渲染、再被 macOS 放大”导致的整体发虚。
2. **角色选择界面大立绘增强**——把低于 **2560×1600** 的选人背景在内存中重采样到 2560×1600 再绘制。对照基准是本机的“劣人TV（LieRenTV）”选人动画，它本身就是 2560×1600 的帧序列。其他角色/皮肤通常只有 1920×1200。

不需要修改游戏或任何 mod 的原文件；不改卡牌、战斗、存档与数值。

![Fullscreen HD banner](docs/banner.png)

> 测试截图（Ironclad 选人界面，基础测试配置，输出 2560×1600）见下方“实测结果”。

---

## 功能

| 功能 | 说明 |
|---|---|
| 原生高分辨率全屏 | 在 `DesktopLauncher.loadSettings()` 之后绕过旧引擎的“分辨率超过桌面模式就重置”检查，强制切换为当前显示器支持的最高同比例模式（本机 2560×1600 @ 60Hz） |
| 同步 `info.displayconfig` | 让 `Settings.WIDTH/HEIGHT/scale` 和真实帧缓冲保持一致 |
| 角色选择立绘 2.5K 增强 | 进入选人界面时，对低于 2560×1600 的静态大立绘做高质量重采样 + 轻度锐化，得到真实 2560×1600 纹理后按原布局铺满屏幕；原 mod 文件不变 |
| 自动避开自带帧动画的立绘 | 像劣人TV这样已原生使用 2560×1600 帧序列的皮肤不受影响；自带帧序列的其他动画（如 Kaguya）不会被本模组改动 |
| 游戏内配置面板 | 主菜单 **Mods → Fullscreen HD 全屏高清 → Config** 中可分别关闭全屏强制和立绘增强 |
| 无玩法改动 | 不修改卡牌、战斗、存档、数值；所有增强均在内存中完成 |

### 关于“立绘增强”的实际含义

- 目标分辨率是 **2560×1600**（本机 2.5K 屏）。原版 / 多数皮肤的角色选择大图为 **1920×1200**，在 2560×1600 全屏下会被放大。
- 本模组用高质量的 CPU 双三次重采样和轻度锐化得到 2560×1600 纹理，然后按原布局 1:1 绘制。**它不是 AI 重绘，也不会凭空补出原图没有的细节**；它做的是避免“低分辨率源图被简单双线性放大”的模糊。
- 它只处理通过标准角色选择背景（`CharacterSelectScreen.bgCharImg`）显示的静态图像。卡图、战斗角色 Spine 动画、营地图、商店/事件大图目前不在增强范围内。
- 对于使用独立帧序列自己绘制选人动画的 mod，模组会跳过，不改变其画面；劣人TV本身已经是 2560×1600。

---

## 为什么需要这个模组

在这台 MacBook Air M1（面板 2560×1600，macOS 逻辑分辨率 1440×900）上，原版启动日志是：

```text
[FULLSCREEN_MODE]
Running the game in: 2560 x 1600
[ERROR] Monitor resolution is lower than config, resetting config.
```

然后 `info.displayconfig` 被改写回 1440×900 窗口模式。旧引擎通过 AWT 得到的“桌面模式”是逻辑尺寸 1440×900，它把真实的 2560×1600 全屏模式误判为“超过显示器”，于是回退窗口；macOS 再把这个窗口放大到 2560×1600 面板，造成整体模糊。

角色选择界面的问题则更直接：选人背景固定按 1920×1200 绘制。1920×1200 的源图在 2560×1600 下需要放大，而劣人TV的选人帧原生就是 2560×1600，所以对照之下其他皮肤显得不够清晰。

---

## 安装

### Steam 创意工坊

在 [Steam 创意工坊页面](https://steamcommunity.com/sharedfiles/filedetails/?id=3864208814) 订阅，并确认已启用：

- **ModTheSpire**
- **BaseMod**
- **Fullscreen HD 全屏高清**

然后通过 Steam 的 **Play with Mods** 启动游戏。

### 手动安装

把 [`dist/FullscreenHD.jar`](dist/FullscreenHD.jar) 复制到游戏的 `mods` 目录（macOS 示例）：

```text
~/Library/Application Support/Steam/steamapps/common/SlayTheSpire/
  SlayTheSpire.app/Contents/Resources/mods/FullscreenHD.jar
```

---

## 配置

游戏内：**Mods → Fullscreen HD 全屏高清 → Config**。

- **每次启动强制全屏（最高分辨率）**（默认开启）
  - 开启：每次启动都强制切到最高同比例全屏分辨率。
  - 关闭：只有游戏内配置已为全屏时才提升分辨率，窗口模式会保留。
- **角色选择立绘增强（2560×1600）**（默认开启）
  - 开启：选人大图低于 2560×1600 时实时增强后绘制。
  - 关闭：保持原行为；下次进入角色选择界面生效。

配置文件：

```text
~/Library/Preferences/ModTheSpire/fullscreenhd/FullscreenHD.properties
```

```properties
forceFullscreen=true
hdCharacterSelect=true
```

全屏开关在下次启动生效；立绘增强在下次进入角色选择界面时生效。若想长期使用窗口模式：先关闭全屏开关，再在游戏设置中切到窗口模式并重启。

---

## 实测结果

测试环境：MacBook Air M1、2560×1600 Retina、macOS 26、ModTheSpire 3.30.3、BaseMod 5.56.0、Slay the Spire 2022-12-18。

### 全屏分辨率

```text
[WINDOWED_MODE]（原版被重置后）
[FullscreenHD] Startup override: requested 1440x900 fullscreen=false
    -> 2560 × 1600 @ 60Hz (fps=240, vsync=true, forceFullscreen=true)
[FullscreenHD] Runtime display: window=2560x1600, backbuffer=2560x1600,
    mode=1440x900@60Hz, fullscreen=true
```

`mode=1440x900@60Hz` 是 macOS 的逻辑桌面模式，不是实际后缓冲；真实的窗口/后缓冲已经是 2560×1600，`Settings` 也同步为 2560×1600。游戏主菜单正常进入和退出。

### 角色选择立绘

使用自动化测试进入 Ironclad 选人界面（测试配置：BaseMod + Fullscreen HD，另加临时测试 harness 触发选人）：

```text
[TestHarness] opened character select, bg=1920x1200
[FullscreenHD] Character-select art upscaled in memory: 1920x1200 -> 2560x1600
    (images/ui/charSelect/ironcladPortrait.jpg)
[TestHarness] screenshot 2560x1600
```

![2560x1600 character select test](docs/character-select-2560.png)

> 截图中的 Ironclad 美术来自游戏本体，仅作效果展示；用于版权说明见下。

说明：`SelectArtUpscaler` 也能处理来自 mod 的角色选择背景（文件路径或 Pixmap 纹理数据）。我尚未在“本机全部 mod 同时启用”的完整组合下逐一验证所有自定义选人界面；遇到特殊选人界面时的兼容性请以实际测试为准。基础配置下的自动测试已经通过。

---

## 兼容性与注意事项

- 依赖 **ModTheSpire**、**BaseMod**。
- 只对通过标准 `CharacterSelectScreen.bgCharImg` 显示的角色选择大图生效；自带独立选人动画的 mod 会被跳过。卡图、战斗角色、营地图、事件大图和 UI 图标不做增强。
- 立绘增强是在内存中进行的高质量重采样，不是 AI 重绘；源图缺少的细节不会凭空恢复。
- 使用 `TextureReplacer` 等 mod 后，如果选人背景变成了非常规纹理数据源，可能无法识别；这种情况不会被破坏，只会保持原样。
- 全屏分辨率逻辑在 macOS Retina 上实测；Windows / Linux 高分屏理论上同样适用，但未实测。
- 非官方模组，与 Mega Crit、ModTheSpire、BaseMod 没有隶属关系。
- 卸载：在 ModTheSpire 中取消勾选或删除 `FullscreenHD.jar` 即可。

---

## 从源码构建

需要 JDK 8+、游戏本体的 `desktop-1.0.jar`、`ModTheSpire.jar`、`BaseMod.jar`。

```bash
./build.sh
./install.sh
```

脚本默认查找 Steam / 创意工坊的安装路径，也可以用环境变量覆盖：

```bash
STS_GAME_DIR="/path/to/SlayTheSpire.app/Contents/Resources" \
MTS_JAR="/path/to/ModTheSpire.jar" \
BASEMOD_JAR="/path/to/BaseMod.jar" \
./build.sh
```

产物：`dist/FullscreenHD.jar`。

### 代码结构

```text
src/main/java/fullscreenhd/
├── FullscreenHD.java                 模组入口 + 配置面板 / 徽章
├── ModConfig.java                    SpireConfig 配置
├── DisplayModes.java                 选择最高同比例全屏模式
├── art/SelectArtUpscaler.java        选人立绘内存重采样
├── art/SelectArtCache.java           立绘纹理 LRU 缓存
└── patches/
    ├── StartupPatch.java             全屏分辨率补丁
    └── CharacterSelectHdPatch.java   角色选择立绘增强补丁
```

---

## 版本记录

- **1.1.0**：新增角色选择界面 2560×1600 立绘增强；新增第二项配置开关。
- **1.0.0**：强制原生高分辨率全屏启动，修复 Retina 全屏被降为 1440×900 的问题。

详见 [CHANGELOG.md](CHANGELOG.md)。

---

## 许可与素材说明

- 本源仓库代码采用 [MIT License](LICENSE)。
- `docs/character-select-2560.png` 中的游戏画面来自 *Slay the Spire*，相关美术与商标版权归 Mega Crit 及其许可方所有，仅作模组展示使用。
- 封面插画 `docs/cover-art.jpg` 由项目作者提供并从其截图中裁剪而来（原截图来源：`wjdwoghks37.tistory.com`，标题为 Re:Zero 的 Ferris 插画）。`docs/banner.png`、`docs/workshop-image.jpg` 是在此基础上制作的展示图；插画版权归原作者所有，仅作封面展示，不在 MIT 许可范围内。
- 本项目不包含、也不修改任何第三方 mod 的美术资源；角色选择立绘增强只在内存中处理玩家本机已有内容。
