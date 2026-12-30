<div align="center">

# ChatStudy — Traducción de Chat en Tiempo Real y TTS para Minecraft

**Basado en Chat Patches: entiende a otros jugadores al instante, previsualiza tu mensaje antes de enviarlo y escúchalo con voces IA**

[简体中文](README.md) | [English](README_EN.md) | [日本語](README_JA.md) | [한국어](README_KO.md) | [Русский](README_RU.md) | **Español** | [Français](README_FR.md) | [Tiếng Việt](README_VI.md)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20Fabric-62b47a?style=flat-square)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

</div>

## 📑 Índice rápido

1. [1. Créditos y Licencia](#-1-créditos-y-licencia)
2. [2. Botones y Vista Previa](#-2-botones-y-vista-previa)
3. [3. Traducción de Chat (APIs y Modelos Locales)](#-3-traducción-de-chat-apis-y-modelos-locales)
   - [Guía de Modelos Locales de Traducción](#local-translation-model-guide-es)
4. [4. Lectura de Voz (TTS)](#-4-lectura-de-voz-tts)
   - [Guía de Modelos Locales de Voz](#local-voice-model-guide-es)

---

## 1. Créditos y Licencia

> Derivado de **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** bajo licencia **LGPL-3.0** (consulta [LICENSE](LICENSE) y [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md)). Todas las funciones originales (historial, marcas de tiempo, búsqueda, menú contextual) permanecen intactas.

| Proyecto / Recurso | Uso | Licencia |
|---|---|---|
| **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** | Mod base original | LGPL-3.0 |
| **[franc](https://github.com/wooorm/franc)** | Catálogo de idiomas y escritura | MIT |
| **[Roughly Enough Items (REI)](https://github.com/shedaniel/RoughlyEnoughItems)** | Icono de engranaje de ajustes | MIT |

Agradecimientos especiales a **mrbuilder1961**, **Titus Wormer**, **shedaniel** y los equipos de **Fabric / YACL / Mod Menu**.

---

## 2. Botones y Vista Previa

### Cómo abrir y usar las funciones
- **Engranaje de ajustes ⚙️**: pulsa `T` para abrir el chat — el **botón de engranaje** aparece abajo a la derecha de la mira (puedes ajustar su posición en *Chat e Historial*, o entrar desde **Mod Menu**).
- **Menú contextual**: haz **clic derecho** en cualquier mensaje para **Traducir**, **Leer en voz alta**, **Detener lectura**, **Responder (`/msg` o `@nombre`)** o **Copiar**.
- **Vista previa al enviar (`Enter` dos veces)**: escribe en tu idioma y pulsa **`Enter` una vez** para ver la traducción encima del cuadro de texto. Pulsa **`Enter` otra vez** para enviar o **`Esc`** para editar (compatible con `/msg` y `/tell`).

### Capturas de pantalla

**Traducción automática y vista previa antes de enviar**

<img src="docs/images/01-overview-preview.png" width="88%" alt="Traducción de chat y vista previa" />

| Botón de engranaje y estado | Menú de clic derecho |
| :---: | :---: |
| <img src="docs/images/02-entry-gear.png" width="100%" alt="Ubicación del engranaje" /> | <img src="docs/images/03-context-menu.png" width="100%" alt="Menú contextual" /> |

| Pantalla de ajustes | Selector de 85 idiomas |
| :---: | :---: |
| <img src="docs/images/04-settings-ui.png" width="100%" alt="Ajustes integrados" /> | <img src="docs/images/05-language-picker.png" width="100%" alt="Selector de idiomas" /> |

---

## 3. Traducción de Chat (APIs y Modelos Locales)

Los motores gratuitos vienen **activados por defecto** sin necesidad de clave API. Para jerga de servidor o uso sin conexión, puedes conectar APIs en la nube o modelos locales.

### APIs en línea (Gratis integradas y recomendadas)

| Proveedor | Coste / Clave | Notas | Enlace |
|---|---|---|---|
| **Google / Microsoft Edge** | **Gratis, sin clave** | Integrados, rápidos y fiables para chat diario | Activos por defecto |
| **Bilibili Index-Translate** | **Gratis, sin clave** | Integrado (`index-translate.bilibili.com/v1`), tono natural para juegos | [Index-Translate GitHub](https://github.com/bilibili/Index-Translate) |
| **MyMemory** | **Gratis, sin clave** | Respaldo integrado para frases cortas (72 idiomas) | [MyMemory API](https://mymemory.translated.net/doc/spec.php) |
| **DeepSeek** | Pago por uso (muy barato) | Mejor comprensión de jerga gamer en 85 idiomas (`deepseek-chat`) | [DeepSeek Platform](https://platform.deepseek.com/) |
| **SiliconFlow** | Créditos iniciales | Endpoint compatible con OpenAI para modelos Qwen / DeepSeek | [SiliconFlow](https://cloud.siliconflow.cn/) |

---

<h3 id="local-translation-model-guide-es">Guía de Modelos Locales de Traducción</h3>

| Modelo / Herramienta | Descarga | Memoria / VRAM | Latencia | Notas |
|---|---|---|---|---|
| **Hunyuan `Hy-MT2-1.8B`** *(Probado)* | [HuggingFace](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF) | **~1.2 GB VRAM** (~2 GB RAM en CPU) | **0.2–0.5s** (GPU)<br>1–2s (CPU) | Modelo ligero dedicado a traducción (puerto `8090`), enfocado en EN ↔ ZH |
| **Ollama (`qwen2.5:3b` / `7b`)** *(Probado)* | [Ollama](https://ollama.com/) | `3B`: **~2.5 GB**<br>`7B`: **~5 GB** | **0.4–1s** (GPU)<br>2–5s (CPU) | Ejecuta `ollama run qwen2.5:3b` y usa `http://127.0.0.1:11434/v1`. Muy bueno en español, japonés, etc. |
| **LM Studio** *(GUI recomendada)* | [LM Studio](https://lmstudio.ai/) | **2–3 GB** (modelos 2B–3B) | **~0.5s** (GPU) | Interfaz gráfica sin consola (puerto `1234`) |

> **⚠️ Consejo**: si juegas con shaders en una GPU de 8 GB de VRAM o menos, usa modelos de 1.8B–3B para mantener buenos FPS.

---

## 4. Lectura de Voz (TTS)

- **Voz del sistema Windows**: integrada, sin configuración, ~0.2s de latencia, consumo casi nulo.
- **TTS en línea compatible con OpenAI**: apunta a `/v1/audio/speech` (~0.5–1.5s, sin carga local).

<h3 id="local-voice-model-guide-es">Guía de Modelos Locales de Voz</h3>

| Motor | Descarga | Consumo | Velocidad | Notas |
|---|---|---|---|---|
| **Piper TTS** *(Probado, opción ligera)* | [Piper GitHub](https://github.com/rhasspy/piper) | **Solo CPU**, **150–300 MB RAM** | **0.1–0.3s** | TTS neuronal ultraligero (30+ idiomas, incluido español). Usa `piper_server.py` (puerto `8100`) |
| **Kokoro-82M** *(Probado, mejor inglés)* | [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) · [FastAPI](https://github.com/remsky/Kokoro-FastAPI) | **0.5–1 GB VRAM** (~500 MB RAM en CPU) | **0.2–0.5s** (GPU) | Voz muy natural con solo 82M parámetros. Ajusta el puerto (`8880` / `8101`) en la configuración |
| **GPT-SoVITS** *(Probado, clonación de voz)* | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) | **2–3.5 GB VRAM** + 2–4 GB RAM (GPU 4 GB+ recom.) | **1–3s** (GPU) | Clona cualquier voz. Requiere ruta a un audio `.wav` de referencia y entrenamiento previo o pesos listos |

---

## 📦 Requisitos (Minecraft 1.21.11 Fabric)

1. **[Fabric Loader](https://fabricmc.net/use/)** ≥ `0.19.0`
2. **[Fabric API](https://modrinth.com/mod/fabric-api)**
3. **[Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl)** v3
*(Opcional: [Mod Menu](https://modrinth.com/mod/modmenu))*
