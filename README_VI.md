<div align="center">

# ChatStudy — Dịch Chat Thời Gian Thực & Đọc Giọng Nói (TTS) cho Minecraft

**Mở rộng từ Chat Patches: hiểu ngay người chơi nước ngoài nói gì · xem trước bản dịch trước khi gửi · nghe chat bằng giọng AI**

[简体中文](README.md) | [English](README_EN.md) | [日本語](README_JA.md) | [한국어](README_KO.md) | [Русский](README_RU.md) | [Español](README_ES.md) | [Français](README_FR.md) | **Tiếng Việt**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20Fabric-62b47a?style=flat-square)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

</div>

## 📑 Mục lục nhanh

1. [1. Ghi công & Giấy phép](#-1-ghi-công--giấy-phép)
2. [2. Vị trí nút bấm & Hình ảnh minh họa](#-2-vị-trí-nút-bấm--hình-ảnh-minh-họa)
3. [3. Cài đặt Dịch Chat (API & Mô hình Local)](#-3-cài-đặt-dịch-chat-api--mô-hình-local)
   - [Hướng dẫn Mô hình Dịch Chạy Local](#local-translation-model-guide-vi)
4. [4. Cài đặt Đọc Giọng Nói (TTS)](#-4-cài-đặt-đọc-giọng-nói-tts)
   - [Hướng dẫn Mô hình Giọng Nói Local](#local-voice-model-guide-vi)

---

## 1. Ghi công & Giấy phép

> Bản fork mở rộng từ **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** theo giấy phép **LGPL-3.0** (xem [LICENSE](LICENSE) và [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md)). Toàn bộ tính năng gốc (lịch sử chat, mốc thời gian, tìm kiếm, menu chuột phải) đều được giữ nguyên.

| Dự án / Tài nguyên | Mục đích | Giấy phép |
|---|---|---|
| **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** | Mod gốc nền tảng | LGPL-3.0 |
| **[franc](https://github.com/wooorm/franc)** | Danh sách ngôn ngữ và phân loại hệ chữ viết | MIT |
| **[Roughly Enough Items (REI)](https://github.com/shedaniel/RoughlyEnoughItems)** | Biểu tượng bánh răng cài đặt | MIT |

Xin cảm ơn đặc biệt tới **mrbuilder1961**, **Titus Wormer**, **shedaniel** và đội ngũ **Fabric / YACL / Mod Menu**.

---

## 2. Vị trí nút bấm & Hình ảnh minh họa

### Cách mở và sử dụng
- **Nút bánh răng cài đặt ⚙️**: nhấn `T` mở khung chat — **nút bánh răng** nằm hơi lệch xuống bên phải tâm ngắm (có thể chỉnh vị trí X/Y trong *Chat & Lịch sử*, hoặc mở qua **Mod Menu**).
- **Menu chuột phải từng tin nhắn**: **nhấp chuột phải** vào bất kỳ dòng chat nào để **Dịch lại dòng này**, **Đọc thành tiếng**, **Dừng đọc**, **Trả lời (`/msg` hoặc `@tên`)** hoặc **Sao chép**.
- **Xem trước trước khi gửi (`Enter` 2 lần)**: gõ tiếng Việt rồi nhấn **`Enter` 1 lần** để hiện bản dịch xem trước ngay phía trên ô nhập. Nhấn **`Enter` lần nữa** để gửi, hoặc **`Esc`** để hủy và sửa lại (hỗ trợ cả lệnh `/msg`, `/tell`).

### Ảnh minh họa thực tế

**Dịch tự động & xem trước bản dịch trước khi gửi**

<img src="docs/images/01-overview-preview.png" width="88%" alt="Dịch chat và xem trước trước khi gửi" />

| Vị trí bánh răng & trạng thái kết nối | Menu chuột phải từng dòng |
| :---: | :---: |
| <img src="docs/images/02-entry-gear.png" width="100%" alt="Vị trí nút bánh răng" /> | <img src="docs/images/03-context-menu.png" width="100%" alt="Menu chuột phải" /> |

| Giao diện cài đặt tích hợp | Bộ chọn & tìm kiếm 85 ngôn ngữ |
| :---: | :---: |
| <img src="docs/images/04-settings-ui.png" width="100%" alt="Giao diện cài đặt" /> | <img src="docs/images/05-language-picker.png" width="100%" alt="Chọn ngôn ngữ" /> |

---

## 3. Cài đặt Dịch Chat (API & Mô hình Local)

Các nguồn dịch miễn phí đã được **bật sẵn**, không cần API key vẫn dùng được ngay. Nếu muốn dịch chuẩn tiếng lóng game hoặc chạy ngoại tuyến, bạn có thể gắn thêm API hoặc LLM local.

### API trực tuyến (Miễn phí có sẵn & Khuyên dùng)

| Nhà cung cấp | Chi phí / Key | Ghi chú | Liên kết |
|---|---|---|---|
| **Google / Microsoft Edge** | **Miễn phí, không cần key** | Tích hợp sẵn, nhanh và ổn định cho chat hằng ngày | Bật sẵn mặc định |
| **Bilibili Index-Translate** | **Miễn phí, không cần key** | Tích hợp sẵn (`index-translate.bilibili.com/v1`), văn phong game tự nhiên | [Index-Translate GitHub](https://github.com/bilibili/Index-Translate) |
| **MyMemory** | **Miễn phí, không cần key** | Dự phòng cho câu ngắn (72 ngôn ngữ) | [MyMemory API](https://mymemory.translated.net/doc/spec.php) |
| **DeepSeek** | Trả theo lượt (rất rẻ) | Hiểu ngữ cảnh & tiếng lóng game tốt nhất trên 85 ngôn ngữ (`deepseek-chat`) | [DeepSeek Platform](https://platform.deepseek.com/) |
| **SiliconFlow** | Có hạn mức dùng thử miễn phí | Cổng chuẩn OpenAI cho các mô hình Qwen / DeepSeek | [SiliconFlow](https://cloud.siliconflow.cn/) |

---

<h3 id="local-translation-model-guide-vi">Hướng dẫn Mô hình Dịch Chạy Local</h3>

| Mô hình / Công cụ | Tải xuống | Bộ nhớ / VRAM | Tốc độ | Lưu ý |
|---|---|---|---|---|
| **Hunyuan `Hy-MT2-1.8B`** *(Đã test)* | [HuggingFace](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF) | **~1.2 GB VRAM** (~2 GB RAM trên CPU) | **0.2–0.5 giây** (GPU)<br>1–2 giây (CPU) | Mô hình chuyên dịch siêu nhẹ (cổng `8090`), mạnh nhất ở cặp Anh ↔ Trung |
| **Ollama (`qwen2.5:3b` / `7b`)** *(Đã test)* | [Ollama](https://ollama.com/) | `3B`: **~2.5 GB**<br>`7B`: **~5 GB** | **0.4–1 giây** (GPU)<br>2–5 giây (CPU) | Chạy `ollama run qwen2.5:3b` và điền `http://127.0.0.1:11434/v1`. Hỗ trợ tốt tiếng Việt, Nhật, Hàn, Nga |
| **LM Studio** *(Giao diện đồ họa)* | [LM Studio](https://lmstudio.ai/) | **2–3 GB** (mô hình 2B–3B) | **~0.5 giây** (GPU) | Giao diện bấm chuột trực quan không cần dòng lệnh (cổng `1234`) |

> **⚠️ Mẹo**: Nếu vừa chơi Minecraft bật shader trên card đồ họa 8 GB VRAM trở xuống, nên chọn mô hình 1.8B–3B để không bị tụt FPS.

---

## 4. Cài đặt Đọc Giọng Nói (TTS)

- **Giọng hệ thống Windows**: có sẵn, không cần cài thêm, độ trễ ~0.2 giây, hầu như không tốn tài nguyên.
- **TTS trực tuyến chuẩn OpenAI**: trỏ về `/v1/audio/speech` (~0.5–1.5 giây, không nặng máy).

<h3 id="local-voice-model-guide-vi">Hướng dẫn Mô hình Giọng Nói Local</h3>

| Công cụ | Tải xuống | Tài nguyên tiêu tốn | Tốc độ | Lưu ý |
|---|---|---|---|---|
| **Piper TTS** *(Đã test, nhẹ nhất)* | [Piper GitHub](https://github.com/rhasspy/piper) | **Chỉ chạy CPU**, **150–300 MB RAM** | **0.1–0.3 giây** | TTS mạng nơ-ron nhẹ và nhanh nhất (30+ ngôn ngữ). Cần chạy `piper_server.py` (cổng `8100`) |
| **Kokoro-82M** *(Đã test, tiếng Anh hay nhất)* | [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) · [FastAPI](https://github.com/remsky/Kokoro-FastAPI) | **0.5–1 GB VRAM** (~500 MB RAM trên CPU) | **0.2–0.5 giây** (GPU) | Giọng đọc cực kỳ tự nhiên chỉ với 82M tham số. Chỉnh cổng (`8880` / `8101`) khớp với server |
| **GPT-SoVITS** *(Đã test, giả lập giọng nói)* | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) | **2–3.5 GB VRAM** + 2–4 GB RAM (khuyên dùng GPU 4 GB+) | **1–3 giây** (GPU) | Đọc chat bằng giọng nhân vật bất kỳ! Cần điền đường dẫn file `.wav` mẫu và tự train hoặc dùng model có sẵn |

---

## 📦 Yêu cầu cài đặt (Minecraft 1.21.11 Fabric)

1. **[Fabric Loader](https://fabricmc.net/use/)** ≥ `0.19.0`
2. **[Fabric API](https://modrinth.com/mod/fabric-api)**
3. **[Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl)** v3
*(Tùy chọn: [Mod Menu](https://modrinth.com/mod/modmenu))*
