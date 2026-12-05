<div align="center">

# ChatStudy — Minecraft 실시간 채팅 번역 & 음성 읽기 (TTS)

**Chat Patches 확장 모드: 외국어 채팅 즉시 번역 · 전송 전 미리보기 · AI 음성으로 듣기**

[简体中文](README.md) | [English](README_EN.md) | [日本語](README_JA.md) | **한국어** | [Русский](README_RU.md) | [Español](README_ES.md) | [Français](README_FR.md) | [Tiếng Việt](README_VI.md)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20Fabric-62b47a?style=flat-square)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

</div>

## 📑 목차

1. [1. 크레딧 및 라이선스](#-1-크레딧-및-라이선스)
2. [2. 버튼 위치 및 미리보기](#-2-버튼-위치-및-미리보기)
3. [3. 채팅 번역 설정 (API & 로컬 모델)](#-3-채팅-번역-설정-api--로컬-모델)
   - [로컬 번역 모델 안내](#local-translation-model-guide-ko)
4. [4. 음성 읽기 (TTS) 설정](#-4-음성-읽기-tts-설정)
   - [로컬 음성 모델 안내](#local-voice-model-guide-ko)

---

## 1. 크레딧 및 라이선스

> 본 모드는 **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)**(LGPL-3.0)를 기반으로 확장되었습니다. 기존 채팅 기록, 타임스탬프, 검색, 우클릭 메뉴 기능은 모두 그대로 유지됩니다([LICENSE](LICENSE) 및 [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md) 참고).

| 프로젝트 / 리소스 | 용도 | 라이선스 |
|---|---|---|
| **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** | 원본 기반 모드 | LGPL-3.0 |
| **[franc](https://github.com/wooorm/franc)** | 언어 목록 및 문자 체계 분류 참고 | MIT |
| **[Roughly Enough Items (REI)](https://github.com/shedaniel/RoughlyEnoughItems)** | 설정 톱니바퀴 아이콘 리소스 | MIT |

**Special Thanks**: **mrbuilder1961**, **Titus Wormer**, **shedaniel**, 그리고 **Fabric / YACL / Mod Menu** 팀.

---

## 2. 버튼 위치 및 미리보기

### 열기 및 사용 방법
- **설정 톱니바퀴 ⚙️**: `T`를 눌러 채팅창을 열면 조준선 오른쪽 아래에 **톱니바퀴 버튼**이 있습니다(*채팅 및 기록* 설정에서 위치 조절 가능, 또는 **Mod Menu**에서 진입).
- **메시지 우클릭 메뉴**: 채팅 메시지를 **우클릭**하면 **다시 번역 / 음성 읽기 / 읽기 중지 / 답장(`/msg`, `@이름`) / 복사**를 바로 쓸 수 있습니다.
- **전송 전 미리보기 (`Enter` 두 번)**: 한국어로 입력 후 **`Enter`를 한 번** 누르면 입력창 위에 번역된 문장이 미리 뜹니다. 확인 후 **한 번 더 `Enter`**로 전송하거나 **`Esc`**로 취소·수정하세요(`/msg`, `/tell` 귓속말도 지원).

### 화면 미리보기

**전체 채팅 번역 및 전송 전 미리보기**

<img src="docs/images/01-overview-preview.png" width="88%" alt="전체 채팅 번역 및 미리보기" />

| 톱니바퀴 버튼 & 연결 상태 | 우클릭 메뉴 |
| :---: | :---: |
| <img src="docs/images/02-entry-gear.png" width="100%" alt="톱니바퀴 버튼 위치" /> | <img src="docs/images/03-context-menu.png" width="100%" alt="우클릭 메뉴" /> |

| 내장 설정 화면 | 85개 언어 검색 선택기 |
| :---: | :---: |
| <img src="docs/images/04-settings-ui.png" width="100%" alt="설정 화면" /> | <img src="docs/images/05-language-picker.png" width="100%" alt="언어 선택기" /> |

---

## 3. 채팅 번역 설정 (API & 로컬 모델)

무료 번역 엔진이 **기본 활성화**되어 있어 API 키 없이 설치 직후 바로 사용할 수 있습니다. 게임 속어나 오프라인 번역이 필요할 때는 클라우드 API나 로컬 LLM을 연결하세요.

### 온라인 API (무료 기본 제공 & 추천)

| 제공자 | 비용 / 키 | 특징 | 링크 |
|---|---|---|---|
| **Google / Microsoft Edge** | **무료 (키 불필요)** | 내장되어 있어 빠르고 안정적 | 기본 활성화 |
| **Bilibili Index-Translate** | **무료 (키 불필요)** | 내장됨 (`index-translate.bilibili.com/v1`), 게임/캐주얼 어투 자연스러움 | [Index-Translate GitHub](https://github.com/bilibili/Index-Translate) |
| **MyMemory** | **무료 (키 불필요)** | 짧은 문장 백업용 (72개 언어 지원) | [MyMemory API](https://mymemory.translated.net/doc/spec.php) |
| **DeepSeek** | 종량제 (매우 저렴) | 85개 언어에서 게임 용어·문맥 이해 최강 (`deepseek-chat`) | [DeepSeek Platform](https://platform.deepseek.com/) |
| **SiliconFlow** | 무료 체험 크레딧 | Qwen / DeepSeek 모델을 OpenAI 호환으로 통합 제공 | [SiliconFlow](https://cloud.siliconflow.cn/) |

---

<h3 id="local-translation-model-guide-ko">로컬 번역 모델 안내</h3>

| 모델 / 도구 | 다운로드 | 메모리 / VRAM 점유 | 추론 속도 | 주의사항 |
|---|---|---|---|---|
| **Hunyuan `Hy-MT2-1.8B`** *(테스트 완료)* | [HuggingFace](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF) | **약 1.2 GB VRAM** (CPU 시 약 2 GB RAM) | **0.2~0.5초** (GPU)<br>1~2초 (CPU) | 번역 전용 초경량 모델(기본 포트 `8090`). 주로 영↔중 번역에 특화 |
| **Ollama (`qwen2.5:3b` / `7b`)** *(테스트 완료)* | [Ollama 공식 사이트](https://ollama.com/) | `3B`: **약 2.5 GB**<br>`7B`: **약 5 GB** | **0.4~1초** (GPU)<br>2~5초 (CPU) | `ollama run qwen2.5:3b` 실행 후 `http://127.0.0.1:11434/v1` 입력. 한/일/러/스페인어에 강함 |
| **LM Studio** *(GUI 추천)* | [LM Studio 공식 사이트](https://lmstudio.ai/) | **2~3 GB** (2B~3B 모델 기준) | **약 0.5초** (GPU) | 명령어 없이 클릭만으로 로컬 서버 실행(기본 포트 `1234`) |

> **⚠️ 팁**: 8GB 이하 VRAM 그래픽카드에서 셰이더와 함께 실행할 때는 프레임 저하를 막기 위해 1.8B~3B 소형 모델을 권장합니다.

---

## 4. 음성 읽기 (TTS) 설정

- **Windows 시스템 음성**: 별도 설치 불필요 · 약 0.2초 반응 · CPU/RAM 점유 거의 없음.
- **OpenAI 호환 온라인 TTS**: `/v1/audio/speech` 연결(약 0.5~1.5초, 로컬 자원 소모 없음).

<h3 id="local-voice-model-guide-ko">로컬 음성 모델 안내</h3>

| 엔진 | 다운로드 | 자원 사용량 | 속도 | 주의사항 |
|---|---|---|---|---|
| **Piper TTS** *(테스트 완료 · 저사양 추천)* | [Piper GitHub](https://github.com/rhasspy/piper) | **CPU 전용** · **150~300 MB RAM** | **0.1~0.3초** | 가장 가볍고 빠른 신경망 TTS(30+ 언어). `piper_server.py`(포트 `8100`) 실행 필요 |
| **Kokoro-82M** *(테스트 완료 · 영어 최고 음질)* | [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) · [FastAPI](https://github.com/remsky/Kokoro-FastAPI) | **0.5~1 GB VRAM** (CPU 시 약 500 MB RAM) | **0.2~0.5초** (GPU) | 82M 크기로 매우 자연스러운 영어 발음 제공. 서버 포트(`8880`/`8101`)를 설정과 일치시키세요 |
| **GPT-SoVITS** *(테스트 완료 · 목소리 클로닝)* | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) | **2~3.5 GB VRAM** + 2~4 GB RAM (4 GB+ GPU 권장) | **1~3초** (GPU) | 원하는 캐릭터 목소리로 낭독 가능! 참조 `.wav` 파일 경로가 필요하며, 직접 학습하거나 기존 모델을 준비해야 합니다 |

---

## 📦 필수 선행 모드 (Minecraft 1.21.11 Fabric)

1. **[Fabric Loader](https://fabricmc.net/use/)** ≥ `0.19.0`
2. **[Fabric API](https://modrinth.com/mod/fabric-api)**
3. **[Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl)** v3
*(선택: [Mod Menu](https://modrinth.com/mod/modmenu))*
