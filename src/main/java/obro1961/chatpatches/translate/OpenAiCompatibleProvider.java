package obro1961.chatpatches.translate;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import static obro1961.chatpatches.ChatPatches.LOGGER;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** OpenAI 兼容的 POST 型接口：官方 / 中转 / Ollama / LM Studio / llama.cpp 通吃。 */
public class OpenAiCompatibleProvider implements TranslateProvider {

    private static final Gson GSON = new Gson();
    private static final HttpClient SHARED_HTTP = SmartHttp.defaultClient();

    public static HttpClient sharedHttp() {
        return SHARED_HTTP;
    }

    private final String id;
    private final ApiProvider cfg;

    public OpenAiCompatibleProvider(String id, ApiProvider cfg) {
        this.id = id;
        this.cfg = cfg;
    }

    boolean sameEndpoint(OpenAiCompatibleProvider other) {
        return java.util.Objects.equals(cfg.baseUrl, other.cfg.baseUrl)
                && java.util.Objects.equals(cfg.model, other.cfg.model)
                && java.util.Objects.equals(cfg.apiKey, other.cfg.apiKey)
                && java.util.Objects.equals(cfg.authHeader, other.cfg.authHeader)
                && java.util.Objects.equals(cfg.authPrefix, other.cfg.authPrefix)
                && java.util.Objects.equals(cfg.authMode, other.cfg.authMode)
                && ThinkingMode.of(cfg) == ThinkingMode.of(other.cfg);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean ready() { return readiness(cfg) == null; }

    public static String readiness(ApiProvider cfg) {
        if (cfg == null || !cfg.enabled) return "未启用";
        if (cfg.isGetType()) return cfg.endpoint.contains("{text}") ? null : "缺少 {text}";
        if (!ApiEndpoint.valid(cfg.baseUrl)) return "需要有效的 HTTP(S) 地址";
        if (cfg.model == null || cfg.model.isBlank()) return "未填模型名";
        if (cfg.apiKey != null && !cfg.apiKey.isBlank()) return null;
        if (isFreeEndpoint(cfg.baseUrl) || isLocalEndpoint(cfg.baseUrl) || "none".equals(cfg.authMode)) return null;
        return "未填 API Key";
    }

    public static boolean isFreeEndpoint(String url) { return ApiEndpoint.host(url).equals("index-translate.bilibili.com"); }
    public static boolean isLocalEndpoint(String url) { return ApiEndpoint.local(url); }
    public static String chatCompletionsUrl(String url) { return ApiEndpoint.chat(url).toString(); }

    @Override
    public String describe() {
        return id + " [openai] host=" + ApiEndpoint.host(cfg.baseUrl) + " model=" + cfg.model;
    }

    /** 可见性放宽到 public 是为了让自测能钉住"提示词里不许出现中文语言名"这条。 */
    public static String systemPrompt(String sourceLanguage, String targetLanguage,
                                      List<String> glossaryHints, String styleNote) {
        return systemPrompt("openai", sourceLanguage, targetLanguage, glossaryHints, styleNote);
    }

    private static String label(String key, String raw) {
        String name = LanguageRegistry.forProvider(key, raw);
        return name == null ? Language.promptName(raw) : name;
    }

    private static String systemPrompt(String key, String sourceLanguage, String targetLanguage,
                                       List<String> glossaryHints, String styleNote) {
        String src = (sourceLanguage == null || sourceLanguage.isBlank()
                || "auto".equalsIgnoreCase(sourceLanguage)
                || "自动检测".equals(sourceLanguage.trim()))
                ? "The text may be in any language; detect it yourself."
                : "The source language is " + label(key, sourceLanguage) + ".";
        StringBuilder sb = new StringBuilder();
        sb.append("You are a translation engine for in-game chat. ").append(src)
                // ★ 目标语言必须用【英语名】发给模型 ✗ 中文名会被当成"翻成中文"
                //   实测（同一个端点）：写「越南语」时 oh 出来是「不错」；
                //   写 Vietnamese 才对（oh → ồ、yes → Vâng）✓
                .append(" Translate the text into ")
                .append(label(key, targetLanguage)).append(".")
                .append(" The text is casual chat: often fragmented, misspelled, or abbreviated."
                        + " Translate the INTENDED meaning naturally, do not translate word by word.")
                .append(" Keep player names, numbers, item names and game terms unchanged.")
                .append(" Output ONLY the translation in ")
                .append(label(key, targetLanguage))
                .append(", no quotes, no explanation.");
        if (glossaryHints != null && !glossaryHints.isEmpty()) {
            sb.append("\nTerm hints (MUST follow these exact meanings): ")
                    .append(String.join("; ", glossaryHints)).append('.');
        }
        if (styleNote != null && !styleNote.isBlank()) {
            sb.append('\n').append(styleNote);
        }
        return sb.toString();
    }

    private JsonObject buildBody(String text, String sourceLanguage, String targetLanguage,
                                 List<String> context, List<String> glossaryHints, String styleNote) {
        StringBuilder user = new StringBuilder();
        if (context != null && !context.isEmpty()) {
            user.append("Context (reference only, do NOT translate):\n");
            for (String c : context) {
                user.append("- ").append(c).append('\n');
            }
            user.append("\nTranslate this:\n");
        }
        user.append(text);

        JsonObject body = new JsonObject();
        body.addProperty("model", cfg.model == null ? "" : cfg.model);

        JsonArray msgs = new JsonArray();
        JsonObject sys = new JsonObject();
        sys.addProperty("role", "system");
        sys.addProperty("content", systemPrompt(LanguageSupport.providerKey(cfg), sourceLanguage, targetLanguage, glossaryHints, styleNote));
        JsonObject usr = new JsonObject();
        usr.addProperty("role", "user");
        usr.addProperty("content", user.toString());
        msgs.add(sys);
        msgs.add(usr);
        body.add("messages", msgs);
        body.addProperty("temperature", 0.2);

        int cap = Math.max(64, Math.min(1024, text.length() * 3 + 32));
        body.addProperty("max_tokens", cap);

        // 厂商特性开关：原样合并，允许覆盖上面的默认值
        applyExtraBody(body, cfg.extraBody);
        if (body.has("max_completion_tokens")) body.remove("max_tokens");
        ThinkingMode.of(cfg).apply(body, cfg.baseUrl);
        return body;
    }

    /**
     * 把 {@code extraBody} 合进请求体，并把<b>整数</b>还原成整数。
     *
     * <p><b>为什么需要这一步</b>（2026-10-20 实测）：{@code extraBody} 的类型是
     * {@code Map<String,Object>}，Gson 解析 JSON 时会把所有数字变成 {@code Double} ——
     * 于是 {@code {"max_tokens": 512}} 发出去变成 {@code 512.0}，
     * 而 DeepSeek 直接 422：
     * <pre>
     *   max_tokens: invalid type: floating point `512.0`, expected u32
     * </pre>
     * 也就是说：<b>extraBody 里凡是数字，一直是坏的</b>（只是以前没人用它传数字）。
     * 这里把"值等于自身的整数"转成 long，其余（小数/字符串/对象）保持原样。
     */
    public static void applyExtraBody(JsonObject body, Map<String, Object> extraBody) {
        if (body == null || extraBody == null) {
            return;
        }
        for (Map.Entry<String, Object> e : extraBody.entrySet()) {
            if (e.getKey() == null || e.getValue() == null || List.of("model", "messages", "stream").contains(e.getKey())) {
                continue;
            }
            Object v = e.getValue();
            if (v instanceof Number n) {
                double d = n.doubleValue();
                if (d == Math.rint(d) && !Double.isInfinite(d)) {
                    body.addProperty(e.getKey(), (long) d);
                    continue;
                }
            }
            body.add(e.getKey(), GSON.toJsonTree(v));
        }
    }

    private HttpResponse<String> send(JsonObject body, long timeoutMs) throws Exception {
        long to = effectiveTimeout(timeoutMs);
        HttpRequest request = ApiEndpoint.request(cfg, ApiEndpoint.chat(cfg.baseUrl))
                .timeout(Duration.ofMillis(to)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body), StandardCharsets.UTF_8)).build();
        return SmartHttp.api(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8), to);
    }

    /**
     * 发请求 —— <b>由我们自己说了算"最多等多久"</b>。
     *
     * <p><b>为什么不能只靠 {@code HttpRequest.timeout}</b>：实测踩到过。
     * 配置写的是 8000ms，日志里却出现：
     * <pre>
     * [09:40:25] [chatstudy-worker/INFO] deepseek 翻译成功 (16142ms)
     * </pre>
     * 16142 ≈ 2 × 8000 —— <b>JDK 的 HttpClient 内部又重试了一次</b>，
     * 而 {@code HttpRequest.timeout} 是<b>单次尝试</b>的超时，管不住整段。
     * 于是"总预算 8 秒"照样能变成 16 秒，用户看到的就是"翻译卡住了"。
     *
     * <p>所以改成 async + {@code cf.get(to, ...)}：等待时长由调用方的预算决定，
     * 超时或被上层对冲 {@code cancel(true)} 中断时，同步取消底层 {@code CompletableFuture}。
     *
     * <p>public 是为了能单独测（{@code build-check/TimeoutTest.java}）——
     * 它用"只接受连接、永不回应"的本地黑洞服务器，确定性验证"不会干等"。
     */
    public static HttpResponse<String> sendBounded(HttpClient client, HttpRequest request, long to) throws Exception {
        return sendBounded(client, request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8), to);
    }

    public static <T> HttpResponse<T> sendBounded(HttpClient client, HttpRequest request,
                                                  HttpResponse.BodyHandler<T> handler, long to) throws Exception {
        if (client == SHARED_HTTP || client == null) {
            return SmartHttp.sendSmart(request, handler, to);
        }
        return SmartHttp.sendOnce(client, request, handler, to);
    }

    /**
     * 本次请求该用多少超时。
     *
     * @param timeoutMs 调用方给的预算；{@code <=0} = 用配置默认
     */
    private static long effectiveTimeout(long timeoutMs) {
        return timeoutMs > 0 ? timeoutMs : ConfigStore.translate().timeoutMs;
    }

    @Override
    public String translate(String text, String sourceLanguage, String targetLanguage,
                            List<String> context, List<String> glossaryHints, String styleNote,
                            long timeoutMs) throws Exception {
        JsonObject body = buildBody(text, sourceLanguage, targetLanguage,
                context, glossaryHints, styleNote);
        long started = System.nanoTime();
        HttpResponse<String> resp = send(body, timeoutMs);

        // ★ 有的服务商不认 max_tokens（新版 OpenAI 推理模型只认 max_completion_tokens）。
        //   表现是 400 + 报错里提到 max_tokens。这里【换名字重试一次】，
        //   而不是让整个源废掉 —— "任何一个 api 接入就能用"就是靠这种兜底堆出来的。
        if ((resp.statusCode() == 400 || resp.statusCode() == 422) && mentionsTokenLimit(resp.body()) && body.has("max_tokens")) {
            long remaining = effectiveTimeout(timeoutMs) - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
            if (remaining <= 0) throw new TimeoutException();
            JsonObject retry = body.deepCopy();
            retry.remove("max_tokens");
            retry.add("max_completion_tokens", body.get("max_tokens"));
            LOGGER.info("[chatpatch] {} 不认 max_tokens，改用 max_completion_tokens 重试", id);
            resp = send(retry, remaining);
        }

        if (resp.statusCode() / 100 != 2) {
            throw new IllegalStateException("HTTP " + resp.statusCode());
        }
        return parseChatCompletions(resp.body());
    }

    /** 报错里有没有在说"输出上限字段"。public 是为了让自测能钉住这条判据。 */
    public static boolean mentionsTokenLimit(String body) {
        if (body == null) {
            return false;
        }
        String b = body.toLowerCase(java.util.Locale.ROOT);
        return b.contains("max_tokens") || b.contains("max_completion_tokens");
    }

    @Override
    public ProbeResult probe() {
        long start = System.nanoTime();
        if (!ready()) return ProbeResult.fail(readiness(cfg), 0);
        ModelCatalog.Result result = ModelCatalog.fetch(cfg);
        long ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        if (!result.models().contains(cfg.model)) return ProbeResult.fail(result.error() == null ? "未列出该模型" : result.error(), ms);
        return ProbeResult.ok(ms, "模型在列表中，未执行翻译");
    }

    static String rootCause(Throwable failure) {
        while (failure.getCause() != null && failure.getCause() != failure) failure = failure.getCause();
        return failure.getClass().getSimpleName();
    }

    public static String parseChatCompletions(String raw) {
        JsonObject o = JsonParser.parseString(raw).getAsJsonObject();
        JsonArray choices = o.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) throw new IllegalStateException("响应缺少 choices");
        int index = 0;
        JsonObject choice = choices.get(index).getAsJsonObject();
        if (choice.has("finish_reason") && choice.get("finish_reason").isJsonPrimitive()
                && "length".equals(choice.get("finish_reason").getAsString())) throw new IllegalStateException("模型输出被截断");
        JsonElement message = choice.get("message");
        String out = message != null && message.isJsonObject() ? textOf(message.getAsJsonObject().get("content")) : null;
        if (out == null || out.isBlank()) out = textOf(choice.get("text"));
        if (out == null || out.isBlank()) throw new IllegalStateException("模型没有返回译文");
        out = out.replaceAll("(?is)<think>.*?</think>", "").trim();
        if (out.isEmpty() || out.toLowerCase(java.util.Locale.ROOT).contains("<think>")
                || out.toLowerCase(java.util.Locale.ROOT).contains("</think>")) throw new IllegalStateException("模型只返回了思考过程");
        return out;
    }

    public static String textOf(JsonElement e) {
        if (e == null || e.isJsonNull()) {
            return null;
        }
        if (e.isJsonPrimitive()) {
            return e.getAsString().trim();
        }
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("type") && o.get("type").isJsonPrimitive()
                    && !List.of("text", "output_text").contains(o.get("type").getAsString())) return null;
            // 优先 text，其次 content（有些是 {"content":{"text":...}} 再套一层）
            String t = textOf(o.get("text"));
            return t != null && !t.isBlank() ? t : textOf(o.get("content"));
        }
        if (e.isJsonArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonElement part : e.getAsJsonArray()) {
                String t = textOf(part);
                if (t != null && !t.isBlank()) {
                    sb.append(t);
                }
            }
            return sb.toString().trim();
        }
        return null;
    }

}
