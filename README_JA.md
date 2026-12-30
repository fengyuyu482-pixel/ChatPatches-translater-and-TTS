<div align="center">

# ChatStudy — Minecraft チャットリアルタイム翻訳 & 音声読み上げ (TTS)

**Chat Patches 拡張：海外プレイヤーの発言を即座に翻訳・送信前プレビューで安心チャット・AI音声で読み上げ**

[简体中文](README.md) | [English](README_EN.md) | **日本語** | [한국어](README_KO.md) | [Русский](README_RU.md) | [Español](README_ES.md) | [Français](README_FR.md) | [Tiếng Việt](README_VI.md)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20Fabric-62b47a?style=flat-square)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

</div>

## 📑 目次

1. [1. クレジットとライセンス](#-1-クレジットとライセンス)
2. [2. 操作ボタンと画面プレビュー](#-2-操作ボタンと画面プレビュー)
3. [3. チャット翻訳の設定（API & ローカルモデル）](#-3-チャット翻訳の設定api--ローカルモデル)
   - [ローカル翻訳モデル一覧](#local-translation-model-guide-ja)
4. [4. 音声読み上げ (TTS) の設定](#-4-音声読み上げ-tts-の設定)
   - [ローカル音声モデル一覧](#local-voice-model-guide-ja)

---

## 1. クレジットとライセンス

> 本 Mod は **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)**（LGPL-3.0）をベースに拡張したものです。チャット履歴・タイムスタンプ・検索・右クリックメニューなどの元機能はすべて保持されています（詳細は [LICENSE](LICENSE) および [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md) を参照）。

| プロジェクト / 素材 | 用途 | ライセンス |
|---|---|---|
| **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** | ベース Mod（フォーク元） | LGPL-3.0 |
| **[franc](https://github.com/wooorm/franc)** | 言語リストと文字体系の分類参考 | MIT |
| **[Roughly Enough Items (REI)](https://github.com/shedaniel/RoughlyEnoughItems)** | 設定歯車アイコン素材 | MIT |

**Special Thanks**：**mrbuilder1961**、**Titus Wormer**、**shedaniel**、および **Fabric / YACL / Mod Menu** 開発チーム。

---

## 2. 操作ボタンと画面プレビュー

### 開き方と基本操作
- **設定ギア ⚙️**：`T` キーでチャット欄を開くと、照準の少し右下に**歯車ボタン**が表示されます（位置は「チャットと履歴」設定で調整可能、または **Mod Menu** からも開けます）。
- **個別メッセージメニュー**：チャット行を**右クリック**すると、「この行を翻訳 / 読み上げ / 読み上げ停止 / 返信 (`/msg`・`@名前`) / コピー」が使えます。
- **送信前プレビュー（`Enter` 2回）**：日本語で打って **`Enter` を1回**押すと、入力欄の上に翻訳結果がプレビュー表示されます。問題なければ**もう一度 `Enter`** で送信、`Esc` でキャンセルして編集できます（`/msg` や `/tell` にも対応）。

### プレビュー

**チャット自動翻訳 & 送信前プレビュー**

<img src="docs/images/01-overview-preview.png" width="88%" alt="チャット翻訳と送信前プレビュー" />

| 歯車ボタン & 接続ステータス | 右クリックメニュー |
| :---: | :---: |
| <img src="docs/images/02-entry-gear.png" width="100%" alt="歯車ボタン位置" /> | <img src="docs/images/03-context-menu.png" width="100%" alt="右クリックメニュー" /> |

| 内蔵設定画面 | 85言語検索ピッカー |
| :---: | :---: |
| <img src="docs/images/04-settings-ui.png" width="100%" alt="設定画面" /> | <img src="docs/images/05-language-picker.png" width="100%" alt="言語選択画面" /> |

---

## 3. チャット翻訳の設定（API & ローカルモデル）

無料の翻訳ソースは**初期状態で有効**になっているため、APIキーなしですぐ使えます。ゲームスラングを正確に訳したい場合やオフライン利用時は、クラウド API やローカル LLM を追加できます。

### オンライン API（無料 & おすすめ）

| サービス名 | 料金 / キー | 特徴 | リンク |
|---|---|---|---|
| **Google / Microsoft Edge** | **無料・キー不要** | 内蔵済み。高速で日常会話に最適 | デフォルト有効 |
| **Bilibili Index-Translate** | **無料・キー不要** | 内蔵済み（`index-translate.bilibili.com/v1`）。自然なゲーム・アニメ口調 | [Index-Translate GitHub](https://github.com/bilibili/Index-Translate) |
| **MyMemory** | **無料・キー不要** | 短文のフォールバック用（72言語対応） | [MyMemory API](https://mymemory.translated.net/doc/spec.php) |
| **DeepSeek** | 従量課金（非常に安価） | 85言語でゲーム用語や文脈理解が最も優秀（`deepseek-chat`） | [DeepSeek Platform](https://platform.deepseek.com/) |
| **SiliconFlow** | 無料体験枠あり | Qwen / DeepSeek などを OpenAI 互換でまとめて利用可能 | [SiliconFlow](https://cloud.siliconflow.cn/) |

---

<h3 id="local-translation-model-guide-ja">ローカル翻訳モデル一覧</h3>

| モデル / ツール | ダウンロード | 消費メモリ / VRAM | 推論速度 | 注意点 |
|---|---|---|---|---|
| **Hunyuan `Hy-MT2-1.8B`** *(動作確認済み)* | [HuggingFace](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF) | **約 1.2 GB VRAM**（CPU時は約 2 GB RAM） | **0.2〜0.5秒** (GPU)<br>1〜2秒 (CPU) | 翻訳専用の超軽量モデル（ポート `8090`）。主に中・英翻訳向け |
| **Ollama (`qwen2.5:3b` / `7b`)** *(動作確認済み)* | [Ollama 公式サイト](https://ollama.com/) | `3B`: **約 2.5 GB**<br>`7B`: **約 5 GB** | **0.4〜1秒** (GPU)<br>2〜5秒 (CPU) | `ollama run qwen2.5:3b` で起動し、`http://127.0.0.1:11434/v1` を指定。日/韓/露/西語にも強い |
| **LM Studio** *(GUI 推奨)* | [LM Studio 公式サイト](https://lmstudio.ai/) | **2〜3 GB**（2B〜3B モデル時） | **約 0.5秒** (GPU) | 画面クリックだけで起動できる（デフォルトポート `1234`） |

> **⚠️ ヒント**：8GB VRAM 以下の環境でシェーダーと併用する場合は、FPS 低下を防ぐため 1.8B〜3B クラスの軽量モデルを推奨します。

---

## 4. 音声読み上げ (TTS) の設定

- **Windows システム音声**：追加インストール不要・約 0.2秒で発声・負荷ほぼゼロ。
- **OpenAI 互換オンライン TTS**：`/v1/audio/speech` を指定（約 0.5〜1.5秒、ローカル負荷ゼロ）。

<h3 id="local-voice-model-guide-ja">ローカル音声モデル一覧</h3>

| エンジン | ダウンロード | 消費リソース | 速度 | 注意点 |
|---|---|---|---|---|
| **Piper TTS** *(動作確認済み・軽量推奨)* | [Piper GitHub](https://github.com/rhasspy/piper) | **CPU のみ**・**150〜300 MB RAM** | **0.1〜0.3秒** | 最軽量・最速のニューラル TTS（30+ 言語対応）。`piper_server.py`（ポート `8100`）を使用 |
| **Kokoro-82M** *(動作確認済み・英語最高品質)* | [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) · [FastAPI](https://github.com/remsky/Kokoro-FastAPI) | **0.5〜1 GB VRAM**（CPU時は約 500 MB RAM） | **0.2〜0.5秒** (GPU) | 82M パラメータながら非常に自然な英語音声。ポート番号（`8880` / `8101`）を設定と合わせてください |
| **GPT-SoVITS** *(動作確認済み・声質クローン)* | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) | **2〜3.5 GB VRAM** + 2〜4 GB RAM（4 GB+ GPU 推奨） | **1〜3秒** (GPU) | 好きなキャラの声で読み上げ可能。参照 `.wav` パスの指定と、音声学習または配布モデルの用意が必要です |

---

## 📦 動作要件 (Minecraft 1.21.11 Fabric)

1. **[Fabric Loader](https://fabricmc.net/use/)** ≥ `0.19.0`
2. **[Fabric API](https://modrinth.com/mod/fabric-api)**
3. **[Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl)** v3
*(任意：[Mod Menu](https://modrinth.com/mod/modmenu))*
