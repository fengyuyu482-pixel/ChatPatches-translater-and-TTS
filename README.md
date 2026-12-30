<div align="center">

# ChatStudy — 我的世界聊天实时翻译 & 语音朗读

**基于 Chat Patches 的扩展示例：看懂老外说话 · 发中文自动翻外语 · 还能把聊天念出来**

**简体中文** | [English](README_EN.md) | [日本語](README_JA.md) | [한국어](README_KO.md) | [Русский](README_RU.md) | [Español](README_ES.md) | [Français](README_FR.md) | [Tiếng Việt](README_VI.md)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20Fabric-62b47a?style=flat-square)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

</div>

## 📑 目录索引

1. [一、借物表与感谢](#-一借物表与感谢)
2. [二、按钮在哪 & 整体效果](#-二按钮在哪--整体效果)
3. [三、聊天翻译怎么配（别人说的 & 我发的话）](#-三聊天翻译怎么配别人说的--我发的话)
   - [本地翻译模型小索引（下载 / 占用 / 速度 / 注意事项）](#本地翻译模型小索引)
4. [四、语音朗读 TTS 怎么配（把聊天念出来）](#-四语音朗读-tts-怎么配把聊天念出来)
   - [本地语音模型小索引（下载 / 占用 / 速度 / 注意事项）](#本地语音模型小索引)

---

## 一、借物表与感谢

> 本模组基于 **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** 二开制作，完整保留了原版的全部聊天增强功能，并严格遵守开源协议 **LGPL-3.0**（详见 [LICENSE](LICENSE) 与 [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md)）。

| 借用项目 / 组件 | 用在哪 | 开源协议 |
|---|---|---|
| **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** | 基础模组（聊天记录、时间戳、搜索、右键菜单等） | LGPL-3.0 |
| **[franc](https://github.com/wooorm/franc)** | 语言列表与文字归类参考 | MIT |
| **[Roughly Enough Items (REI)](https://github.com/shedaniel/RoughlyEnoughItems)** | 聊天界面里那个设置齿轮的图标素材 | MIT |

**特别感谢**：**mrbuilder1961**（Chat Patches 原作者）、**Titus Wormer**（franc 作者）、**shedaniel**（REI 作者），以及 **Fabric / YACL / Mod Menu** 开发团队。

---

## 二、按钮在哪 & 整体效果

### 1. 怎么打开设置和菜单？
- 按 T 打开聊天框，点击聊天区右侧的齿轮，也可通过 Mod Menu 打开设置。齿轮偏移在「聊天与记录 → 按钮位置」里调整。
- 在「语言与指南」选择收发语言，支持中文名、英文名和地区代码搜索。在「翻译」和「朗读」分别控制总开关和自动处理范围。
- 在「翻译 → 在线翻译」或「朗读 → 在线朗读」打开「我的订阅」。点「添加在线订阅」，填写名称、地址和密钥。可先保存地址，需要使用时再选择或填写模型。
- 在「我的订阅」列表直接切换每条订阅的翻译和朗读开关，点「保存」生效。开关变灰时，点「编辑订阅」补全地址、模型或密钥。列表只显示已添加的模型类型。
- 在订阅编辑页可按需设置收发首选、朗读首选、音色、鉴权和思考模式。首选只改变顺序。订阅页点保存后立即生效，外层设置的改动需单独保存。
- 同一条订阅的两种模型共用地址和密钥。旧版录入的同名或同地址条目仍然独立。要使用不同账号，请分别新建订阅。共用时仅在 1-translate.json 存储连接信息，2-readaloud.json 通过关联编号引用。备份和恢复请同时保留这两个文件，旧版无法解析新关联。
- 填写服务商给出的 API 基础路径（含版本前缀，如 `/v1`）或完整端点。获取模型列表只请求当前地址的 `GET /models`。不支持列表的服务可以手填模型名。列出模型不代表该模型已通过翻译或合成测试。
- 未指定发出消息首选时沿用收到消息的优先顺序。订阅按顺序尝试，失败时可能切换到其他已启用的服务。免费源独立兜底。仅希望使用一家时，请关闭其他源和免费 API。
- 游戏聊天建议优先使用低延迟模型。「思考模式 → 自动」只对 `api.deepseek.com` 发送 `thinking.type=disabled`。其他服务请按文档选用支持的关闭方式，或保留模型默认设置。已有自定义参数会继续使用，手动选择模式将覆盖对应的思考参数。
- 已存的密钥不会显示，留空表示保留。更改已有订阅地址时，需重新填写对应服务的密钥。请只向可信地址提交密钥，公网使用 HTTPS。密钥在本机以明文存储，请勿分享配置文件。删除自建订阅需二次确认，确认后立即删除两端关联设置。
- 除订阅编辑和删除外，切换页面会保留修改，点击「保存」后生效。服务列表中的「已启用」表示开关已打开，实际可用性取决于服务状态。
- **单条消息菜单**：打开聊天框，**鼠标右键**点任意一条聊天记录，可以单独重新翻译、朗读或复制。
- **自己发消息预览**：输入中文后按 **1 次回车**，输入框上方会弹出翻译好的外文预览条；确认没问题**再按 1 次回车**发送，想改字按 **`Esc`** 退回（私聊 `/msg` `/tell` 也能用，只会翻正文不翻命令）。

### 2. 效果截图预览

**整体聊天效果（自动翻译 + 发送前预览）**

<img src="docs/images/01-overview-preview.png" width="88%" alt="整体聊天效果与发送前预览" />

| 按钮在哪 & 连接状态 | 右键单条消息菜单 |
| :---: | :---: |
| <img src="docs/images/02-entry-gear.png" width="100%" alt="齿轮入口与入站翻译" /> | <img src="docs/images/03-context-menu.png" width="100%" alt="右键单条消息菜单" /> |

| 齿轮打开的设置界面 | 85 种语言搜索选择器 |
| :---: | :---: |
| <img src="docs/images/04-settings-ui.png" width="100%" alt="中文设置面板" /> | <img src="docs/images/05-language-picker.png" width="100%" alt="语言选择器" /> |

---

## 三、聊天翻译怎么配（别人说的 & 我发的话）

模组里**装好就已经内置了免费接口**，不想花钱也不想装本地软件的玩家，进游戏直接就能用；如果你希望翻译更准（特别是游戏黑话/长句子），或者想断网也能用，可以再配在线 API 或本地模型。

### 1. 在线接口（内置免费 & 推荐厂家）

| 名称 | 要不要钱 / Key | 实测感受 | 地址 / 怎么填 |
|---|---|---|---|
| **Google / Edge 翻译** | **免费免 Key** | 模组自带，速度快、日常聊天最稳（需要网络能连上） | 设置里默认已开，不用填 |
| **B站 Index-Translate** | **免费免 Key** | 国内直连快，二次元和口语翻得很自然 | 已内置（`index-translate.bilibili.com/v1`） |
| **MyMemory** | **免费免 Key** | 适合短句兜底，每天有免费额度 | 已内置，不用填 |
| **DeepSeek（推荐付费）** | 充几块钱能用很久 | **游戏黑话、语境理解最强**，模型填 `deepseek-chat` | [DeepSeek 开放平台申请](https://platform.deepseek.com/) |
| **硅基流动 SiliconFlow** | 注册送体验额度 | 聚合了 Qwen、DeepSeek 等多家模型，国内直连 | [硅基流动官网](https://cloud.siliconflow.cn/) |
| **智谱开放平台 / 阿里云百炼** | 均有免费体验或低价模型 | 国内大厂稳如老狗，支持通用 OpenAI 格式接口 | [智谱 AI](https://open.bigmodel.cn/) · [阿里云百炼](https://bailian.console.aliyun.com/) |

> **怎么区分「别人说的」和「我发的话」**：
> 点开齿轮 → **「翻译」**，上面可以分别选「别人发的话翻成什么」（比如自动 → 简体中文），以及「我发的话要不要顺便翻成外语」（比如简体中文 → 英语），还能勾选「先预览再发」防社死。

---

<h3 id="本地翻译模型小索引">2. 本地翻译模型小索引（自己电脑跑，免费且不限次数）</h3>

> 以下本地运行框架均走 OpenAI 兼容地址，**目前游戏里的「混元 Hy-MT2」和「Ollama / LM Studio」我已实测跑通**，另外也列了同样靠谱的轻量化替代模型供选：

| 模型 / 工具 | 怎么下载（官方地址） | 内存 / 显存占用 | 推理速度 | 实测情况 & 注意事项 |
|---|---|---|---|---|
| **腾讯混元 `Hy-MT2-1.8B`** *(已实测)* | [HuggingFace](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF) · [国内镜像](https://hf-mirror.com/tencent/Hy-MT2-1.8B-GGUF) | **约 1.2 GB 显存**（Q4 量化文件约 1GB），纯 CPU 需约 2GB 内存 | GPU **0.2–0.5 秒**出字<br>CPU 约 1–2 秒 | **专职翻译小钢炮**，游戏里专用一栏（默认端口 `8090`），只翻不聊，占用极小；注意它主要专精中/英互译 |
| **Ollama（跑 `qwen2.5:3b` / `7b`）** *(已实测)* | [Ollama 官网](https://ollama.com/) | `3B` 约占 **2.5 GB**<br>`7B` 约占 **5 GB** | GPU **0.4–1 秒**<br>纯 CPU 约 2–5 秒 | 安装后命令行敲 `ollama run qwen2.5:3b` 就能启动，模组填 `http://127.0.0.1:11434/v1`；小语种（日/韩/俄/西）比混元强 |
| **LM Studio（图形界面）** *(推荐)* | [LM Studio 官网](https://lmstudio.ai/) | 看选的模型（推荐 `Qwen2.5-3B` / `Gemma-2-2B` 约 **2–3 GB**） | GPU **0.5 秒左右** | 不想敲黑框命令行的可以用它，点几下鼠标下模型并点 Start Server（默认端口 `1234`）就行 |
| **Sakura / GalTransl 类小模型** *(推荐替代)* | [HuggingFace 搜 SakuraLLM](https://huggingface.co/SakuraLLM) | 1.5B–7B 约 **1.5–5 GB** | GPU **0.5 秒左右** | 如果主要玩日服/翻日语二次元黑话，用 Ollama 或 LM Studio 挂 Sakura 翻日语比通用模型更贴切 |

> **⚠️ 本地跑的注意事项**：一边开《我的世界》打光影、一边挂本地模型时，**显卡显存（VRAM）别吃满**。8G 显存以下强烈建议只跑 `Hy-MT2-1.8B` 或 `Qwen2.5-3B` 这种 1~3GB 的小模型，不然 MC 帧数会掉。

---

## 四、语音朗读 TTS 怎么配（把聊天念出来）

不想边玩游戏边盯左下角聊天框时，可以打开朗读功能让电脑帮你念出来（支持分别设置「念别人」「念自己」「念原文还是念译文」）。

### 1. 免折腾方案：系统自带语音 & 在线接口
- **Windows 系统自带语音（最省事）**：不用装任何东西，点开齿轮 → **「朗读」** → **「朗读服务」** → 启用 **系统语音** 就能直接响，几乎不占额外内存和 CPU，延迟约 **0.2 秒**；缺点是声音偏机械（微软语音库味道）。
- **在线朗读（OpenAI 兼容）**：支持接入 OpenAI `/v1/audio/speech` 或国内云端语音中转（例如 [硅基流动 CosyVoice / FishSpeech API](https://cloud.siliconflow.cn/)），不吃自己电脑硬件，延迟约 **0.5–1.5 秒**。

---

<h3 id="本地语音模型小索引">2. 本地语音模型小索引（开源免费，声音好听）</h3>

> **目前游戏里的 Piper、Kokoro、GPT-SoVITS 均已实测接入通过**，按你的电脑配置和需求挑一个就行：

| 语音引擎 | 下载 / 开源地址 | 硬件占用（内存/显存/CPU） | 出声音速度 | 实测效果 & 避坑注意事项 |
|---|---|---|---|---|
| **Piper TTS** *(已实测，低配首选)* | [Piper GitHub](https://github.com/rhasspy/piper) | **纯 CPU 运行**，内存仅占 **150–300 MB**，CPU 占用极低 | **0.1–0.3 秒**秒出声 | **最轻量！** 支持中/英/日/俄/法/德等 30+ 语言（中文推荐 `zh_CN-huayan-medium`）。需要跑配套的 `piper_server.py`（默认端口 `8100`），一边开 MC 完全不卡 |
| **Kokoro-82M** *(已实测，英文最强)* | [Kokoro-82M 模型](https://huggingface.co/hexgrad/Kokoro-82M)<br>[Kokoro-FastAPI 服务端](https://github.com/remsky/Kokoro-FastAPI) | **GPU 约占 0.5–1 GB 显存**（也可纯 CPU 跑，占内存约 500MB） | GPU **0.2–0.5 秒**<br>CPU 约 1–2 秒 | **体积小但声音极其自然**（仅 82M 参数），说英语比系统语音强十倍。服务端默认端口 `8880`（模组里默认配的是 `8101`，用的时候记得把两边端口改成一样的） |
| **GPT-SoVITS** *(已实测，音色克隆天花板)* | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) | **比较吃显卡**：建议 **4GB+ 显存**（占 2–3.5 GB 显存，内存约 2–4 GB）；不建议纯 CPU 跑 | GPU **1–3 秒**左右（句子越长越久） | **可以用任意喜欢的角色/主播音色念聊天！**<br>⚠️ **注意**：1) 默认跑 `api.py`（端口 `9880`），模组里必须填一条**参考音频 `.wav` 的本地绝对路径**；2) 想要像特定角色，需要**自己收集 5~10 秒干声或花时间训练专属模型**（或去网上找别人练好的开源底模），且和光影一起开要注意显存 |
| **Fish Speech / CosyVoice** *(推荐扩展)* | [Fish Speech](https://github.com/fishaudio/fish-speech) · [CosyVoice](https://github.com/FunAudioLLM/CosyVoice) | 需 **4GB 显存左右** | GPU **1–2 秒** | 如果想做中文自然情绪朗读，这两个开源项目也很靠谱，配个 OpenAI 兼容服务端接进「在线朗读」那一栏就能直接用 |

---

## 📦 简单安装提醒

安装 Fabric Loader 后，将 Fabric API、YACL v3 和模组放进实例的 mods 文件夹。
1. **[Fabric Loader](https://fabricmc.net/use/)** ≥ `0.19.0`（对应游戏版本 **1.21.11**）
2. **[Fabric API](https://modrinth.com/mod/fabric-api)**
3. **[Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl)** v3，测试版本为 3.8.2+1.21.11 Fabric

*(可选装 [Mod Menu](https://modrinth.com/mod/modmenu)，不装也能直接从聊天框点 ⚙️ 齿轮进设置)*
