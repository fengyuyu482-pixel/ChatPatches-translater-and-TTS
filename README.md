<div align="center">

# ChatStudy

**Minecraft 聊天双向实时翻译 & 语音朗读（Chat Patches 扩展）**

[![MC 1.21.11](https://img.shields.io/badge/MC-1.21.11%20Fabric-62b47a?style=flat-square)](https://fabricmc.net/)
[![Free](https://img.shields.io/badge/%E5%85%8D%E8%B4%B9%E6%BA%90-%E8%A3%85%E4%B8%8A%E5%B0%B1%E8%83%BD%E7%94%A8-34d399?style=flat-square)](#-推荐-api-与本地模型)
[![LGPL-3.0](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

[快速开始](#-快速开始) · [主要特性](#-主要特性) · [效果预览](#-效果预览) · [模型与 API](#-推荐-api-与本地模型)

<br/>

<!-- 📸 图 1（镇楼首图）：聊天框内「入站译文 + 输入中文按回车弹出英文预览条」。拍好后直接拖到这里替换本行 -->
<!-- <img src="你的图片链接" width="85%" alt="双向翻译与回车预览效果" /> -->

</div>

---

## ✨ 主要特性

- **看懂外文**：别人说的话自动译成你的语言（支持 85 种语言），保留原格式与缩写黑话
- **先预览再发**：打中文按一次 `Enter` 在输入框上方预览外文，再按 `Enter` 发送、`Esc` 退回修改
- **装上就能用**：内置免费免 Key 引擎（Microsoft Edge / B站 Index-Translate），也支持 DeepSeek 与本地模型
- **能直接念出来**：支持系统离线语音、GPT-SoVITS、Piper、Kokoro 等语音朗读

---

## 🚀 快速开始

1. 安装前置：[Fabric API](https://modrinth.com/mod/fabric-api) + [YACL v3](https://modrinth.com/mod/yacl)
2. 下载右侧 **[Releases](../../releases)** 中的 `.jar` 放入 `.minecraft/mods/`
3. 进游戏按 `T` 打开聊天框 → 点右下角 **⚙️ 齿轮** 即可配置（对聊天消息**右键**可单独翻译/朗读）

---

## 📸 效果预览

| 🖱️ 单条右键菜单 | 🌐 85 种语言选择 | ⚙️ 内置中文设置 |
| :---: | :---: | :---: |
| <!-- 📸 图 2 --> *(拖入图 2)* | <!-- 📸 图 3 --> *(拖入图 3)* | <!-- 📸 图 4 --> *(拖入图 4)* |

---

## 📚 进阶文档（按需展开）

<details id="-推荐-api-与本地模型">
<summary><b>推荐 API 厂家与本地模型 / 语音资源</b></summary>

<br/>

**翻译源**
- **免费免 Key（内置）**：Microsoft Edge 翻译 · [B站 Index-Translate](https://github.com/bilibili/Index-Translate) · [MyMemory](https://mymemory.translated.net/doc/spec.php)
- **云端 API（最准）**：[DeepSeek 开放平台](https://platform.deepseek.com/) · [硅基流动 SiliconFlow](https://cloud.siliconflow.cn/)
- **本地离线模型**：[腾讯混元 Hy-MT2](https://huggingface.co/tencent)（中英专用小模型） · [Ollama](https://ollama.com/) · [LM Studio](https://lmstudio.ai/)

**语音朗读 (TTS)**
- 系统自带语音（免装） · [GPT-SoVITS](https://github.com/RVC-Boss/GPT-SoVITS) · [Piper](https://github.com/rhasspy/piper) · [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M)

</details>

<details>
<summary><b>功能入口大全、术语包与源码构建</b></summary>

<br/>

- **打开设置**：聊天框右下角 **⚙️ 齿轮** / Mod Menu → `Chat Patches`
- **出站预览**：输入中文按 `Enter` 预览 → 再按 `Enter` 发送 / `Esc` 取消（支持 `/msg` 私聊指令）
- **术语包路径**：`.minecraft/config/chatpatches/glossary/*.json`（内置通用包与 `mia.json`）
- **配置文件**：`.minecraft/config/chatpatches/` 下的 `1-translate.json` ~ `5-record.json`
- **构建产物**（需 JDK 25）：`./gradlew :1.21.11-fabric:build` → `versions/1.21.11-fabric/build/libs/`

</details>

<details>
<summary><b>开源协议与致谢（LGPL-3.0）</b></summary>

<br/>

基于 **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)**（LGPL-3.0）二开，详见 [LICENSE](LICENSE) 与 [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md)。感谢 **mrbuilder1961**、[franc](https://github.com/wooorm/franc)、[REI](https://github.com/shedaniel/RoughlyEnoughItems) 及 Fabric / YACL 团队。

</details>
