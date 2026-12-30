<div align="center">

# ChatStudy — Перевод чата и озвучка (TTS) для Minecraft в реальном времени

**Расширение Chat Patches: мгновенный перевод сообщений · предпросмотр перед отправкой · озвучка нейросетями**

[简体中文](README.md) | [English](README_EN.md) | [日本語](README_JA.md) | [한국어](README_KO.md) | **Русский** | [Español](README_ES.md) | [Français](README_FR.md) | [Tiếng Việt](README_VI.md)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20Fabric-62b47a?style=flat-square)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

</div>

## 📑 Оглавление

1. [1. Благодарности и лицензия](#-1-благодарности-и-лицензия)
2. [2. Кнопки и визуальный обзор](#-2-кнопки-и-визуальный-обзор)
3. [3. Настройка перевода (API и локальные модели)](#-3-настройка-перевода-api-и-локальные-модели)
   - [Локальные модели перевода](#local-translation-model-guide-ru)
4. [4. Настройка озвучки текста (TTS)](#-4-настройка-озвучки-текста-tts)
   - [Локальные голосовые модели](#local-voice-model-guide-ru)

---

## 1. Благодарности и лицензия

> Форк мода **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** под лицензией **LGPL-3.0** (см. [LICENSE](LICENSE) и [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md)). Все оригинальные функции (история чата, время, поиск, контекстное меню) полностью сохранены.

| Проект / Ресурс | Назначение | Лицензия |
|---|---|---|
| **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** | Базовый мод | LGPL-3.0 |
| **[franc](https://github.com/wooorm/franc)** | Список языков и систем письменности | MIT |
| **[Roughly Enough Items (REI)](https://github.com/shedaniel/RoughlyEnoughItems)** | Иконка шестерёнки настроек | MIT |

Особая благодарность **mrbuilder1961**, **Titus Wormer**, **shedaniel** и командам **Fabric / YACL / Mod Menu**.

---

## 2. Кнопки и визуальный обзор

### Как открыть и пользоваться
- **Шестерёнка настроек ⚙️**: нажмите `T`, чтобы открыть чат — кнопка **шестерёнки** находится чуть ниже и правее прицела (позицию можно сдвинуть в *Чат и история*, либо открыть через **Mod Menu**).
- **Контекстное меню**: кликните **правой кнопкой мыши** по любой строке в чате для **Перевести**, **Озвучить**, **Остановить**, **Ответить (`/msg` / `@ник`)** или **Копировать**.
- **Предпросмотр перед отправкой (`Enter` дважды)**: напишите текст и нажмите **`Enter` один раз** — над строкой ввода появится перевод. Нажмите **`Enter` ещё раз** для отправки или **`Esc`** для редактирования (работает и с `/msg`, `/tell`).

### Скриншоты

**Общий перевод чата и предпросмотр перед отправкой**

<img src="docs/images/01-overview-preview.png" width="88%" alt="Перевод чата и предпросмотр" />

| Кнопка шестерёнки и статус | Меню по правому клику |
| :---: | :---: |
| <img src="docs/images/02-entry-gear.png" width="100%" alt="Расположение шестерёнки" /> | <img src="docs/images/03-context-menu.png" width="100%" alt="Контекстное меню" /> |

| Встроенные настройки | Поиск по 85 языкам |
| :---: | :---: |
| <img src="docs/images/04-settings-ui.png" width="100%" alt="Меню настроек" /> | <img src="docs/images/05-language-picker.png" width="100%" alt="Выбор языка" /> |

---

## 3. Настройка перевода (API и локальные модели)

Бесплатные переводчики **работают сразу из коробки** без API-ключей. Для лучшего понимания сленга или офлайн-игры можно подключить облачные API или локальные нейросети.

### Онлайн API (встроенные бесплатные и рекомендуемые)

| Сервис | Цена / Ключ | Особенности | Ссылка |
|---|---|---|---|
| **Google / Microsoft Edge** | **Бесплатно, без ключа** | Встроены, быстрые и надёжные для обычного общения | Включены по умолчанию |
| **Bilibili Index-Translate** | **Бесплатно, без ключа** | Встроен (`index-translate.bilibili.com/v1`), живой игровой стиль | [Index-Translate GitHub](https://github.com/bilibili/Index-Translate) |
| **MyMemory** | **Бесплатно, без ключа** | Запасной вариант для коротких фраз (72 языка) | [MyMemory API](https://mymemory.translated.net/doc/spec.php) |
| **DeepSeek** | По токенам (очень дёшево) | Лучшее понимание игрового сленга на 85 языках (`deepseek-chat`) | [DeepSeek Platform](https://platform.deepseek.com/) |
| **SiliconFlow** | Стартовые кредиты | Единый OpenAI-совместимый шлюз для Qwen / DeepSeek | [SiliconFlow](https://cloud.siliconflow.cn/) |

---

<h3 id="local-translation-model-guide-ru">Локальные модели перевода</h3>

| Модель / Инструмент | Скачать | Память / VRAM | Скорость | Примечания |
|---|---|---|---|---|
| **Hunyuan `Hy-MT2-1.8B`** *(Проверено)* | [HuggingFace](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF) | **~1.2 ГБ VRAM** (~2 ГБ RAM на CPU) | **0.2–0.5 сек** (GPU)<br>1–2 сек (CPU) | Лёгкая специализированная модель перевода (порт `8090`), фокус на EN ↔ ZH |
| **Ollama (`qwen2.5:3b` / `7b`)** *(Проверено)* | [Ollama](https://ollama.com/) | `3B`: **~2.5 ГБ**<br>`7B`: **~5 ГБ** | **0.4–1 сек** (GPU)<br>2–5 сек (CPU) | Запустите `ollama run qwen2.5:3b` и укажите `http://127.0.0.1:11434/v1`. Отлично знает русский, японский и др. |
| **LM Studio** *(Удобный GUI)* | [LM Studio](https://lmstudio.ai/) | **2–3 ГБ** (модели 2B–3B) | **~0.5 сек** (GPU) | Графический интерфейс вместо консоли (порт по умолчанию `1234`) |

> **⚠️ Совет**: при игре с шейдерами на видеокарте с 8 ГБ VRAM выбирайте модели 1.8B–3B, чтобы не терять FPS.

---

## 4. Настройка озвучки текста (TTS)

- **Системный голос Windows**: встроен, без настройки, задержка ~0.2 сек, почти не нагружает ПК.
- **OpenAI-совместимый облачный TTS**: `/v1/audio/speech` (~0.5–1.5 сек, без нагрузки на ваш ПК).

<h3 id="local-voice-model-guide-ru">Локальные голосовые модели</h3>

| Движок | Скачать | Нагрузка | Скорость | Примечания |
|---|---|---|---|---|
| **Piper TTS** *(Проверено, самый лёгкий)* | [Piper GitHub](https://github.com/rhasspy/piper) | **Только CPU**, **150–300 МБ RAM** | **0.1–0.3 сек** | Быстрый и лёгкий нейросетевой TTS (30+ языков, включая русский). Нужен `piper_server.py` (порт `8100`) |
| **Kokoro-82M** *(Проверено, лучший английский)* | [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) · [FastAPI](https://github.com/remsky/Kokoro-FastAPI) | **0.5–1 ГБ VRAM** (или ~500 МБ RAM на CPU) | **0.2–0.5 сек** (GPU) | Очень живая речь при весе всего 82M. Совместите порт (`8880` / `8101`) в настройках |
| **GPT-SoVITS** *(Проверено, клонирование голоса)* | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) | **2–3.5 ГБ VRAM** + 2–4 ГБ RAM (нужна GPU 4 ГБ+) | **1–3 сек** (GPU) | Озвучка голосом любого персонажа! Требуется путь к референсу `.wav` и обучение либо готовая модель |

---

## 📦 Требования (Minecraft 1.21.11 Fabric)

1. **[Fabric Loader](https://fabricmc.net/use/)** ≥ `0.19.0`
2. **[Fabric API](https://modrinth.com/mod/fabric-api)**
3. **[Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl)** v3
*(Необязательно: [Mod Menu](https://modrinth.com/mod/modmenu))*
