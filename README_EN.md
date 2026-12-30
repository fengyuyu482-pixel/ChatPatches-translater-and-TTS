<div align="center">

# ChatStudy — Real-Time Chat Translation & TTS for Minecraft

**Built on Chat Patches: Understand foreign players instantly, preview your message before sending, and listen with AI voices.**

[简体中文](README.md) | **English** | [日本語](README_JA.md) | [한국어](README_KO.md) | [Русский](README_RU.md) | [Español](README_ES.md) | [Français](README_FR.md) | [Tiếng Việt](README_VI.md)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20Fabric-62b47a?style=flat-square)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

</div>

## 📑 Quick Index

1. [1. Credits & License](#-1-credits--license)
2. [2. Where to Click & Visual Preview](#-2-where-to-click--visual-preview)
3. [3. Chat Translation (APIs & Local Models)](#-3-chat-translation-apis--local-models)
   - [Local Translation Model Guide](#local-translation-model-guide)
4. [4. Text-to-Speech (TTS) Guide](#-4-text-to-speech-tts-guide)
   - [Local Voice Model Guide](#local-voice-model-guide)

---

## 1. Credits & License

> Forked from **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** under **LGPL-3.0** (see [LICENSE](LICENSE) and [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md)). All original Chat Patches features (chat history, timestamps, search, context menu) remain intact.

| Project / Asset | Purpose | License |
|---|---|---|
| **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** | Upstream base mod | LGPL-3.0 |
| **[franc](https://github.com/wooorm/franc)** | Language registry & script classification | MIT |
| **[Roughly Enough Items (REI)](https://github.com/shedaniel/RoughlyEnoughItems)** | Settings gear icon texture | MIT |

Special thanks to **mrbuilder1961**, **Titus Wormer**, **shedaniel**, and the **Fabric / YACL / Mod Menu** teams.

---

## 2. Where to Click & Visual Preview

### How to open & trigger features
- **Settings Gear ⚙️**: Press `T` to open chat — the **gear button** sits slightly below-right of the crosshair (you can adjust its X/Y offset in *Chat & History*, or open settings from **Mod Menu**).
- **Per-message Context Menu**: Right-click any chat line to **Translate This**, **Read Aloud**, **Stop Reading**, **Reply (`/msg` or `@name`)**, or **Copy**.
- **Send-Preview (`Enter` twice)**: Type in your native language and press **`Enter` once** to preview the translated text right above the chat box. Press **`Enter` again** to send, or **`Esc`** to edit. Works with `/msg` and `/tell` too!

### Visual Showcase

**Overall Chat Translation & Pre-Send Preview**

<img src="docs/images/01-overview-preview.png" width="88%" alt="Chat translation and outgoing preview" />

| Gear Button & Status Indicator | Right-Click Context Menu |
| :---: | :---: |
| <img src="docs/images/02-entry-gear.png" width="100%" alt="Settings gear location" /> | <img src="docs/images/03-context-menu.png" width="100%" alt="Chat context menu" /> |

| Built-in Settings Screen | 85-Language Search Picker |
| :---: | :---: |
| <img src="docs/images/04-settings-ui.png" width="100%" alt="Settings UI" /> | <img src="docs/images/05-language-picker.png" width="100%" alt="Language picker" /> |

---

## 3. Chat Translation (APIs & Local Models)

Free translation sources are **enabled out of the box** — no API key needed. For slang-heavy servers or offline play, you can plug in cloud APIs or local LLMs.

### Online APIs (Built-in Free & Recommended)

| Provider | Cost / Key | Notes | Link |
|---|---|---|---|
| **Google / Microsoft Edge** | **Free, no key** | Built-in, fast, reliable for daily chat | Enabled by default |
| **Bilibili Index-Translate** | **Free, no key** | Built-in (`index-translate.bilibili.com/v1`), natural gaming/anime phrasing | [Index-Translate GitHub](https://github.com/bilibili/Index-Translate) |
| **MyMemory** | **Free, no key** | Built-in fallback for short sentences (72 languages) | [MyMemory API](https://mymemory.translated.net/doc/spec.php) |
| **DeepSeek** | Pay-as-you-go (very cheap) | Best context & game slang accuracy across 85 languages (`deepseek-chat`) | [DeepSeek Platform](https://platform.deepseek.com/) |
| **SiliconFlow** | Free starter credits | Unified OpenAI-compatible endpoint for Qwen / DeepSeek models | [SiliconFlow](https://cloud.siliconflow.cn/) |

---

<h3 id="local-translation-model-guide">Local Translation Model Guide</h3>

| Model / Tool | Download | Memory / VRAM | Latency | Notes & Caveats |
|---|---|---|---|---|
| **Hunyuan `Hy-MT2-1.8B`** *(Tested)* | [HuggingFace](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF) | **~1.2 GB VRAM** (~2 GB RAM on CPU) | **0.2–0.5s** (GPU)<br>1–2s (CPU) | Dedicated lightweight translation model (port `8090`). Extremely fast, mainly focused on EN ↔ ZH |
| **Ollama (`qwen2.5:3b` / `7b`)** *(Tested)* | [Ollama](https://ollama.com/) | `3B`: **~2.5 GB**<br>`7B`: **~5 GB** | **0.4–1s** (GPU)<br>2–5s (CPU) | Run `ollama run qwen2.5:3b` and set URL to `http://127.0.0.1:11434/v1`. Great for JP/KR/RU/ES |
| **LM Studio** *(Recommended GUI)* | [LM Studio](https://lmstudio.ai/) | **2–3 GB** (with 2B–3B models) | **~0.5s** (GPU) | GUI alternative to CLI (default port `1234`) |

> **⚠️ Tip**: If you play Minecraft with heavy shaders on an 8 GB VRAM GPU, stick to small 1.8B–3B models so your FPS stays smooth.

---

## 4. Text-to-Speech (TTS) Guide

- **Windows System Voice**: Built-in, zero setup, ~0.2s latency, negligible CPU/RAM.
- **OpenAI-Compatible Cloud TTS**: Point to `/v1/audio/speech` (~0.5–1.5s latency, zero local hardware load).

<h3 id="local-voice-model-guide">Local Voice Model Guide</h3>

| Engine | Download | Hardware Usage | Speed | Notes & Caveats |
|---|---|---|---|---|
| **Piper TTS** *(Tested, lightweight pick)* | [Piper GitHub](https://github.com/rhasspy/piper) | **CPU only**, **150–300 MB RAM** | **0.1–0.3s** | Fastest & lightest neural TTS (30+ languages). Run `piper_server.py` (default port `8100`) |
| **Kokoro-82M** *(Tested, best English)* | [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) · [FastAPI](https://github.com/remsky/Kokoro-FastAPI) | **0.5–1 GB VRAM** (or ~500 MB RAM on CPU) | **0.2–0.5s** (GPU) | Super natural English at only 82M params. Match server port (`8880` / `8101`) in settings |
| **GPT-SoVITS** *(Tested, voice cloning)* | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) | **2–3.5 GB VRAM** + 2–4 GB RAM (4 GB+ GPU recommended) | **1–3s** (GPU) | Clone any character voice! Requires a reference `.wav` path in settings and either fine-tuning or pre-trained weights |

---

## 📦 Requirements (Minecraft 1.21.11 Fabric)

1. **[Fabric Loader](https://fabricmc.net/use/)** ≥ `0.19.0`
2. **[Fabric API](https://modrinth.com/mod/fabric-api)**
3. **[Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl)** v3
*(Optional: [Mod Menu](https://modrinth.com/mod/modmenu))*
