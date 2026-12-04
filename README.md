<div align="center">

# ChatStudy — Chat Patches 双向翻译 & TTS 语音扩展

**看懂外文聊天 · 先预览再发外语 · 本地模型与免费源开箱即用**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-62b47a?style=flat-square)](https://www.minecraft.net/)
[![Fabric](https://img.shields.io/badge/Fabric-%E2%89%A50.19.0-eeeeee?style=flat-square)](https://fabricmc.net/)
[![Languages](https://img.shields.io/badge/Languages-85%20%E7%A7%8D%E8%AF%AD%E8%A8%80-6366f1?style=flat-square)](#-核心功能与打开方式)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

<br/>

<!-- 🧭 顶部快速导航索引 -->
[✨ 效果预览](#-效果预览) ·
[🎯 功能与打开方式](#-核心功能与打开方式) ·
[🚀 模型与 API 资源](#-推荐-api-与本地模型资源) ·
[📦 安装与构建](#-安装与进阶说明) ·
[🙏 致谢与协议](#-致谢与协议)

<br/>

<!-- 📸 图 1（镇楼首图）：打开游戏聊天栏，同时展示「入站翻译」+「输入框按 1 次回车弹出 OutgoingPreview 英文预览条」。拖入图片替换本行 -->
<!-- <img src="你的图片链接" width="85%" alt="双向翻译与回车预览效果图" /> -->

</div>

---

> 基于 **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)**（LGPL-3.0）扩展：完整保留原版聊天记录/时间戳/搜索/右键菜单，新增 **双向实时翻译**、**回车预览发送**、**术语包** 与 **多引擎 TTS 朗读**。

---

## ✨ 效果预览

> 拍好图后直接拖进对应占位位即可：

| 🖱️ 单条右键菜单（翻译 / 朗读 / 复制） | 🌐 85 种语言选择器 |
| :---: | :---: |
| <!-- 📸 图 2 --> *(拖入图 2)* | <!-- 📸 图 3 --> *(拖入图 3)* |

| ⚙️ 中文内置设置（翻译服务链） | 🔊 语音朗读与本地 TTS |
| :---: | :---: |
| <!-- 📸 图 4 --> *(拖入图 4)* | <!-- 📸 图 5 --> *(拖入图 5)* |

---

## 🎯 核心功能与打开方式

<details open>
<summary><b>📌 点击展开 / 收起：全部功能与对应入口</b></summary>

<br/>

| 功能 | 作用 | 打开 / 触发方式 |
|---|---|---|
| **⚙️ 设置面板** | 开关功能、填 API Key、切换源与语言 | 按 `T` 开聊天框点右下角 **⚙️ 齿轮**（或经 **Mod Menu** 进入） |
| **📥 入站翻译** | 自动翻译他人外文消息并折行显示 | 设置 → **翻译** → 开启主开关（默认带免费源，零配置即用） |
| **📤 回车预览** | 发中文先在输入框上方预览外文，防社死 | 打字按 **`Enter`** 预览 → 再按 **`Enter`** 发送 / **`Esc`** 取消（支持 `/msg` 私聊） |
| **🖱️ 右键菜单** | 单条消息重翻、朗读、复制 | 聊天框内 **右键点击** 任意消息 |
| **🌐 语言选择** | 85 种语言 / 124 个地区，支持搜索 | 设置 → **翻译** → 点击源/目标语言按钮 |
| **📖 术语包** | 保护黑话/缩写不被瞎翻（内置 `common` / `mia`） | 放 JSON 至 `config/chatpatches/glossary/` 或在设置开关 |
| **🔊 语音朗读** | 念出聊天内容，自动展开 `ty` 等缩写 | 设置 → **朗读** → 切换系统语音或本地神经网络 TTS |

</details>

---

## 🚀 推荐 API 与本地模型资源

<details>
<summary><b>🌐 翻译引擎列表（免费免 Key / 推荐云端 API / 本地模型下载）</b></summary>

<br/>

| 引擎 | 类型 | 特点 | 入口 / 资源链接 |
|---|---|---|---|
| **Microsoft Edge** | 内置免费 | 免费免 Key、速度快，开箱即用 | 模组内置，设置勾选即可 |
| **B站 Index-Translate** | 免费大模型 | `Index-Translate-35B-A3B`，二次元/游戏口语自然 | [Index-Translate GitHub](https://github.com/bilibili/Index-Translate) |
| **MyMemory** | 免费 GET | 72 种语言，短句免费兜底 | [MyMemory API](https://mymemory.translated.net/doc/spec.php) |
| **DeepSeek** | 推荐云端 API | 理解游戏黑话与长句最强，费用极低 | [DeepSeek 开放平台](https://platform.deepseek.com/) |
| **硅基流动 SiliconFlow** | 云端聚合 API | 聚合 Qwen / DeepSeek 等多模型，国内直连快 | [SiliconFlow 控制台](https://cloud.siliconflow.cn/) |
| **混元 Hy-MT2** | **本地专用模型** | 腾讯开源翻译小模型（默认 `Hy-MT2-1.8B`），低显存极速 | [Hunyuan HuggingFace](https://huggingface.co/tencent) · [GitHub](https://github.com/Tencent-Hunyuan) |
| **Ollama / LM Studio** | **本地通用模型** | 一键本地跑 `Qwen2.5` 等模型，支持断网翻译 | [Ollama](https://ollama.com/) · [LM Studio](https://lmstudio.ai/) |

</details>

<details>
<summary><b>🔊 语音朗读 TTS 资源（系统离线 / GPT-SoVITS / Piper / Kokoro）</b></summary>

<br/>

| 引擎 | 特点 | 资源链接 |
|---|---|---|
| **系统自带语音** | Windows 原生离线语音，免安装 | 系统内置，设置里直接选 |
| **GPT-SoVITS** | 声音克隆，用喜欢的角色音色念聊天 | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) |
| **Piper TTS** | 轻量离线神经网络 TTS，纯 CPU 流畅跑 30+ 语言 | [Piper GitHub](https://github.com/rhasspy/piper) |
| **Kokoro TTS** | 82M 超轻量高音质开源 TTS（默认 `127.0.0.1:8101`） | [Kokoro-82M HuggingFace](https://huggingface.co/hexgrad/Kokoro-82M) |

</details>

---

## 📦 安装与进阶说明

<details>
<summary><b>📥 前置依赖、安装步骤与配置目录</b></summary>

<br/>

**前置依赖（仅 3 个）**：
1. [Fabric Loader](https://fabricmc.net/use/) ≥ `0.19.0`（Minecraft **1.21.11**）
2. [Fabric API](https://modrinth.com/mod/fabric-api)
3. [Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl) v3

**安装**：从右侧 **[Releases](../../releases)** 下载 `.jar` 放入 `.minecraft/mods/` 启动即可。

**配置文件**（位于 `.minecraft/config/chatpatches/`）：
- `1-translate.json`（翻译与服务商） · `2-readaloud.json`（TTS） · `3-display.json`（显示）
- `4-glossary.json` & `glossary/*.json`（术语包） · `5-record.json`（聊天记录）

</details>

<details>
<summary><b>🛠️ 工程可靠性与源码构建（JDK 25）</b></summary>

<br/>

- **错峰对冲与熔断**：首源超时并发拉起备选源；占位符保护 `@玩家名`/坐标/命令/URL；花体字自动归一化；6 项译文质量校验。
- **构建命令**（产物在 `versions/1.21.11-fabric/build/libs/`）：
  ```bash
  ./gradlew :1.21.11-fabric:build
  ```

</details>

---

## 🙏 致谢与协议

<details>
<summary><b>📜 LGPL-3.0 开源许可与第三方致谢</b></summary>

<br/>

本项目继承上游 **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** 的 **LGPL-3.0** 协议（见 [LICENSE](LICENSE) 与 [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md)）。

| 项目 | 用途 | 许可证 |
|---|---|---|
| [Chat Patches](https://github.com/mrbuilder1961/ChatPatches) | 基础模组（fork 源） | LGPL-3.0 |
| [franc](https://github.com/wooorm/franc) | 语言代码体系与文字系统分类 | MIT |
| [Roughly Enough Items](https://github.com/shedaniel/RoughlyEnoughItems) | 设置齿轮图标素材 | MIT |

特别感谢：**mrbuilder1961**、**Titus Wormer**、**shedaniel** 以及 Fabric / YACL / Mod Menu 团队。

</details>
