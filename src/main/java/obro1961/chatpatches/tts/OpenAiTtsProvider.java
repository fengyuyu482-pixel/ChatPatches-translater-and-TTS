package obro1961.chatpatches.tts;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import obro1961.chatpatches.translate.ApiProvider;
import obro1961.chatpatches.translate.ProbeResult;

import obro1961.chatpatches.translate.ApiEndpoint;
import obro1961.chatpatches.translate.SmartHttp;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * OpenAI 兼容的 TTS（{@code POST /audio/speech}）。
 *
 * <p><b>关键：让它返回 wav 或 pcm。</b>
 * 默认是 mp3，而 Java 没有 MP3 解码器 —— 要么在 mod 里塞一个解码器（体积大），
 * 要么让服务端给 wav/pcm，Java 原生就能播。这里选后者。
 *
 * <p>请求体：
 * <pre>
 * { "model":"tts-1", "input":"要读的话", "voice":"alloy",
 *   "response_format":"wav", "speed":1.0 }
 * </pre>
 */
public class OpenAiTtsProvider implements TtsProvider {

    private final Gson gson = new GsonBuilder().disableHtmlEscaping().create();

    private final ApiProvider cfg;

    public OpenAiTtsProvider(ApiProvider cfg) {
        this.cfg = cfg;
    }

    @Override
    public String id() {
        return cfg.name;
    }

    @Override
    public boolean ready() {
        return cfg.enabled
                && !"local".equalsIgnoreCase(cfg.type)
                && cfg.baseUrl != null && !cfg.baseUrl.isBlank()
                && cfg.ttsModel != null && !cfg.ttsModel.isBlank();
    }

    @Override
    public String describe() {
        return id() + " [openai-tts] host=" + ApiEndpoint.host(cfg.baseUrl) + " model=" + cfg.ttsModel
                + " voice=" + cfg.voice + " fmt=" + fmt();
    }

    private String fmt() {
        return cfg.format == null || cfg.format.isBlank() ? "wav" : cfg.format;
    }

    @Override
    public boolean rawPcm() {
        return "pcm".equalsIgnoreCase(fmt());
    }

    @Override
    public byte[] synthesize(String text) throws Exception {
        return synthesize(text, cfg.voice);
    }

    /** 用指定嗓音合成（{@code voice} 为空时退回配置里的）。 */
    public byte[] synthesize(String text, String voice) throws Exception {
        int timeout = ReadAloudConfig.synthesisTimeoutMs();

        JsonObject body = new JsonObject();
        body.addProperty("model", (cfg.ttsModel == null || cfg.ttsModel.isBlank()) ? "kokoro" : cfg.ttsModel);
        body.addProperty("input", text);
        body.addProperty("voice", voice == null || voice.isBlank() ? "alloy" : voice);
        body.addProperty("response_format", fmt());
        if (cfg.speed > 0 && cfg.speed != 1.0) {
            body.addProperty("speed", cfg.speed);
        }
        if (cfg.extraBody != null) {
            for (Map.Entry<String, Object> e : cfg.extraBody.entrySet()) {
                if (java.util.Set.of("voice_name", "input", "voice", "model", "response_format").contains(e.getKey())) continue; // UI selection, already resolved into voice
                body.add(e.getKey(), gson.toJsonTree(e.getValue()));
            }
        }

        var req = ApiEndpoint.request(cfg, ApiEndpoint.speech(cfg.baseUrl))
                .timeout(Duration.ofMillis(timeout)).header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(gson.toJson(body))).build();
        var resp = SmartHttp.api(req, HttpResponse.BodyHandlers.ofByteArray(), timeout);
        if (resp.statusCode() / 100 != 2) throw new IllegalStateException("HTTP " + resp.statusCode());
        byte[] audio = resp.body();
        String mime = resp.headers().firstValue("Content-Type").orElse("").toLowerCase(java.util.Locale.ROOT);
        if (audio == null || audio.length == 0 || mime.contains("json") || mime.startsWith("text/")) {
            throw new IllegalStateException("接口未返回音频");
        }
        if ("wav".equalsIgnoreCase(fmt()) && (audio.length < 44 || audio[0] != 'R' || audio[1] != 'I'
                || audio[2] != 'F' || audio[3] != 'F' || audio[8] != 'W' || audio[9] != 'A' || audio[10] != 'V' || audio[11] != 'E')) {
            throw new IllegalStateException("接口未返回 WAV 音频");
        }
        return audio;
    }

    @Override
    public ProbeResult probe() {
        long t0 = System.currentTimeMillis();
        try {
            // 拿一小段试合成，最实在
            byte[] a = synthesize("ok");
            return a.length > 0
                    ? ProbeResult.ok(System.currentTimeMillis() - t0, "拿到 " + a.length + " 字节音频")
                    : ProbeResult.fail("音频为空", System.currentTimeMillis() - t0);
        } catch (Exception e) {
            return ProbeResult.fail(e.toString(), System.currentTimeMillis() - t0);
        }
    }

}
