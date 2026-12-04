<div align="center">

# ChatStudy — Chat Patches 双向实时翻译 & TTS 语音扩展

**让跨语言 MC 联机不再切屏查词：看懂老外说话，也能先预览再发地道外语**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-62b47a?style=flat-square)](https://www.minecraft.net/)
[![Loader](https://img.shields.io/badge/Fabric-%E2%89%A50.19.0-eeeeee?style=flat-square)](https://fabricmc.net/)
[![Languages](https://img.shields.io/badge/Languages-85%20%E7%A7%8D%E8%AF%AD%E8%A8%80-6366f1?style=flat-square)](#-核心功能与打开方式)
[![Free](https://img.shields.io/badge/%E5%85%8D%E8%B4%B9%E6%BA%90-%E5%BC%80%E7%AE%B1%E5%8D%B3%E7%94%A8-34d399?style=flat-square)](#-推荐-api-厂家与本地模型资源)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

<!-- 📸 图 1（镇楼首图）：打开游戏聊天栏，同时展示「别人说的话已自动翻译」+「输入框打中文按 1 次回车弹出 OutgoingPreview 英文预览条」。拍好后直接把截图拖到这里替换本行 -->
<!-- 示例：<img src="你的图片链接" width="85%" alt="双向翻译与回车预览效果图" /> -->

</div>

---

> **本项目基于 [Chat Patches](https://github.com/mrbuilder1961/ChatPatches)（LGPL-3.0）二开扩展**，完整保留原版全部聊天记录增强功能，在其上深度集成了 **双向翻译引擎**、**出站回车预览**、**术语包系统** 与 **多引擎 TTS 朗读**。

---

## 🎯 核心功能与打开方式

| 功能模块 | 它能做什么 | 怎么打开 / 触发方式 |
|---|---|---|
| **⚙️ 一键进设置面板** | 开关翻译/朗读、填 API Key、切换引擎与语言 | 1. 打开聊天框（按 `T`），点击**输入框右侧的 ⚙️ 齿轮按钮**<br>2. 或在 **Mod Menu** 模组列表找到 `Chat Patches` → 点设置 |
| **📥 入站实时翻译** | 别人发的外文自动在下方追加折行译文（保留原格式与时间戳） | 设置面板 → **翻译** → 打开主开关（装好即默认启用免费源，无需填 Key） |
| **📤 出站回车预览** | 打中文按 **1 次回车** 在输入框上方弹出外文预览，确认无误再发 | 1. 输入中文后按 **`Enter`** → 上方弹出预览条<br>2. 再按 **`Enter`** 确认发送；按 **`Esc`** 取消发送并退回修改；`/msg` `/tell` 私聊也会只翻正文！ |
| **🖱️ 单条右键菜单** | 对某一句单独重翻、朗读、复制原文/译文 | 打开聊天框 → **鼠标右键点击**任意一条历史消息（由 Chat Patches 右键菜单扩展） |
| **🌐 85 种语言选择器** | 覆盖 85 种语言 / 124 个地区映射，带关键词搜索 | 设置面板 → **翻译** → 点击源语言 / 目标语言按钮打开 **`LanguagePickerScreen`** |
| **📖 术语包（黑话保护）** | 保留游戏缩写/服务器专有黑话不被机翻瞎翻（内置 `common.json` + `mia.json`） | 放自定义 JSON 到 `.minecraft/config/chatpatches/glossary/`，或在设置里开关内置术语包 |
| **🔊 聊天语音朗读 (TTS)** | 把聊天内容直接念出来，支持 `ty → thank you` 等英文缩写展开 | 设置面板 → **朗读** → 开启即可，支持系统离线语音及 4 种进阶神经网络语音 |

---

## 📸 界面与功能预览

> 拍好下面 3 张图后，直接拖拽到 GitHub 网页编辑框替换对应占位符，即可自动生成整齐的 2×2 展示墙：

| 🖱️ 单条消息右键菜单（翻译 / 朗读 / 复制） | 🌐 85 种语言搜索选择器 |
| :---: | :---: |
| <!-- 📸 图 2：右键消息弹出 ContextMenu 菜单截图 --> *(待拖入图 2)* | <!-- 📸 图 3：打开 LanguagePickerScreen 语言选择弹窗截图 --> *(待拖入图 3)* |

| ⚙️ 内置中文配置面板（翻译服务链） | 🔊 语音朗读与本地 TTS 设置 |
| :---: | :---: |
| <!-- 📸 图 4：聊天框点齿轮 ⚙️ 打开的翻译设置页截图 --> *(待拖入图 4)* | <!-- 📸 图 5（可选）：朗读设置页（GPT-SoVITS / Piper / Kokoro）截图 --> *(待拖入图 5)* |

---

## 🚀 推荐 API 厂家与本地模型资源

### 1. 翻译引擎：开箱免费源 + 推荐 API + 本地模型

| 引擎名称 | 类型 | 费用 / 门槛 | 特点与推荐场景 | 获取 / 官方入口 |
|---|---|---|---|---|
| **Microsoft Edge 翻译** | 内置免费 | **免费免 Key** | 速度快、稳定，零配置开箱即用 | 模组已内置，设置里勾选即可 |
| **B站 Index-Translate** | 在线大模型 | **免费免 Key** | 基于 `Index-Translate-35B-A3B`，二次元/游戏口语自然 | [B站 Index-Translate 开源主页](https://github.com/bilibili/Index-Translate) |
| **MyMemory** | 公共 GET 接口 | **免费免 Key** | 适合短句兜底（72 种语言） | [MyMemory API](https://mymemory.translated.net/doc/spec.php) |
| **DeepSeek（深度求索）** | 云端 OpenAI 兼容 | 极低付费 | 游戏术语/长句/黑话理解最强，支持全部 85 种语言 | [DeepSeek 开放平台（申请 API Key）](https://platform.deepseek.com/) |
| **硅基流动 SiliconFlow** | 云端聚合 API | 注册送额度 | 聚合 Qwen / DeepSeek 等多种模型，国内直连快 | [SiliconFlow 控制台](https://cloud.siliconflow.cn/) |
| **腾讯混元 Hy-MT2** | **本地专用小模型** | **免费开源本地跑** | 腾讯开源翻译专用模型（默认 `Hy-MT2-1.8B`），低显存极速中英互译 | [Hunyuan-MT HuggingFace](https://huggingface.co/tencent) / [GitHub](https://github.com/Tencent-Hunyuan) |
| **Ollama / LM Studio** | **本地通用大模型** | **免费开源本地跑** | 一键在本地跑 `Qwen2.5` / `Gemma` 等模型，断网也能用 | [Ollama 官网](https://ollama.com/) · [LM Studio 官网](https://lmstudio.ai/) |

### 2. 语音朗读 (TTS)：系统离线 & 开源本地语音资源

| 语音引擎 | 特点 | 适用场景 | 资源 / 开源地址 |
|---|---|---|---|
| **系统自带语音** | 零配置离线可用 | 打开即用，不额外占显卡/内存 | Windows 自带语音库（设置里切换即可） |
| **GPT-SoVITS** | **声音克隆天花板** | 用喜欢的角色/二次元音色念出聊天内容 | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) |
| **Piper TTS** | 轻量离线神经网络 TTS | 30+ 语言低延迟本地朗读，CPU 就能流畅跑 | [Piper GitHub](https://github.com/rhasspy/piper) |
| **Kokoro TTS** | 超轻量高音质开源 TTS | 仅 82M 参数，英文/多语自然度极高（默认 `127.0.0.1:8101`） | [Kokoro GitHub / HuggingFace](https://huggingface.co/hexgrad/Kokoro-82M) |
| **OpenAI 兼容 TTS** | 标准 `/v1/audio/speech` | 接入任意云端或本地兼容语音服务 | 按服务商填入 Base URL / Model / Voice |

---

## 📦 安装方法

### 前置依赖（仅需 3 个）
1. **[Fabric Loader](https://fabricmc.net/use/)** ≥ `0.19.0`（Minecraft **1.21.11**）
2. **[Fabric API](https://modrinth.com/mod/fabric-api)**
3. **[Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl)** v3
> *(可选)* [Mod Menu](https://modrinth.com/mod/modmenu) — 不装也能直接在聊天框点 ⚙️ 齿轮进设置。

### 安装步骤
1. 前往本仓库右侧 **[Releases](../../releases)** 下载最新的 `chatpatches-x.x.x+1.21.11-fabric.jar`
2. 放入 `.minecraft/mods/` 文件夹并启动游戏
3. 进游戏按 `T` 打开聊天框 → 点右下角 **⚙️ 齿轮** 即可开始使用

---

<details>
<summary>🛠️ 进阶说明：工程特性、配置文件路径与源码构建（JDK 25）</summary>

### 翻译可靠性设计
- **错峰对冲与降级链**：首选源超时自动并发拉起备用源并熔断坏节点
- **占位符严格保护**：`@玩家名`、坐标、命令、URL、数字、代码块翻译前后原样保留
- **花体字归一化**：自动把聊天里的花体/小型大写字母还原后再翻，避免机翻乱码
- **6 项质量校验**：拦截空输出、AI 自我解释、退化复读、目标文字系统错乱等

### 配置文件目录
配置文件位于 `.minecraft/config/chatpatches/`：
- `1-translate.json` — 翻译总开关、语言、服务商列表与 API Key
- `2-readaloud.json` — TTS 朗读、缩写展开表、语音服务商
- `3-display.json` — 译文显示样式
- `4-glossary.json` & `glossary/*.json` — 术语表 / 扩展包（含内置 `common.json`、`mia.json`）
- `5-record.json` — 聊天记录持久化设置

### 本地构建（需要 JDK 25）
```bash
./gradlew :1.21.11-fabric:build
```
构建产物位于 `versions/1.21.11-fabric/build/libs/`。

</details>

---

## 🙏 借用与致谢（LGPL-3.0）

本项目继承上游 **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** 的 **LGPL-3.0** 协议（见 [LICENSE](LICENSE) 与 [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md)）。

| 项目 | 用途 | 许可证 |
|---|---|---|
| [Chat Patches](https://github.com/mrbuilder1961/ChatPatches) | 基础模组（fork 源） | LGPL-3.0 |
| [franc](https://github.com/wooorm/franc) | 语言代码体系与文字系统分类 | MIT |
| [Roughly Enough Items](https://github.com/shedaniel/RoughlyEnoughItems) | 设置齿轮图标素材 | MIT |

**特别感谢**：**mrbuilder1961**（Chat Patches 原作者）、**Titus Wormer**（franc）、**shedaniel**（REI 图标）、以及 Fabric / YACL / Mod Menu 团队。
