package obro1961.chatpatches.translate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * Microsoft Edge 免费翻译接口（先拿匿名 JWT，再调 api-edge.cognitive.microsofttranslator.com）。
 */
public class EdgeTranslateProvider implements TranslateProvider {

    private static final String AUTH_URL = "https://edge.auth.microsoft.com/translate/auth";
    private static final String TRANSLATE_URL = "https://api-edge.cognitive.microsofttranslator.com/translate?api-version=3.0";

    private final String id;
    final ApiProvider cfg;

    private volatile String cachedJwt = "";
    private volatile long jwtFetchedAt = 0L;

    public EdgeTranslateProvider(String id, ApiProvider cfg) {
        this.id = id;
        this.cfg = cfg;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean ready() {
        return cfg != null && cfg.enabled;
    }

    @Override
    public String describe() {
        return id + " [edge-free]";
    }

    @Override
    public String translate(String text, String sourceLanguage, String targetLanguage,
                            List<String> context, List<String> glossaryHints, String styleNote,
                            long timeoutMs) throws Exception {
        long to = timeoutMs > 0 ? timeoutMs : Math.max(1000, ConfigStore.translate().timeoutMs);
        String dst = edgeLangCode(targetLanguage);
        if (dst == null || dst.isBlank()) {
            throw new IllegalStateException("Edge 不支持目标语言: " + targetLanguage);
        }
        String src = (sourceLanguage == null || sourceLanguage.isBlank()
                || "auto".equalsIgnoreCase(sourceLanguage) || "自动检测".equals(sourceLanguage.trim()))
                ? null : edgeLangCode(sourceLanguage);

        String jwt = getJwt(to);
        HttpResponse<String> resp = postTranslate(text, src, dst, jwt, to);
        if (resp.statusCode() == 401) {
            cachedJwt = "";
            jwt = getJwt(to);
            resp = postTranslate(text, src, dst, jwt, to);
        }
        if (resp.statusCode() / 100 != 2) {
            throw new IllegalStateException("Edge HTTP " + resp.statusCode());
        }
        return parseResponse(resp.body());
    }

    private synchronized String getJwt(long timeoutMs) throws Exception {
        long now = System.currentTimeMillis();
        if (!cachedJwt.isBlank() && now - jwtFetchedAt < 8 * 60_000L) {
            return cachedJwt;
        }
        HttpRequest req = HttpRequest.newBuilder(URI.create(AUTH_URL))
                .timeout(Duration.ofMillis(Math.min(timeoutMs, 4000L)))
                .header("User-Agent", "Mozilla/5.0")
                .GET()
                .build();
        HttpResponse<String> r = OpenAiCompatibleProvider.sendBounded(
                OpenAiCompatibleProvider.sharedHttp(), req, Math.min(timeoutMs, 4000L));
        if (r.statusCode() / 100 != 2 || r.body() == null || r.body().isBlank()) {
            throw new IllegalStateException("Edge auth HTTP " + r.statusCode());
        }
        cachedJwt = r.body().trim();
        jwtFetchedAt = now;
        return cachedJwt;
    }

    private HttpResponse<String> postTranslate(String text, String src, String dst, String jwt, long timeoutMs) throws Exception {
        StringBuilder url = new StringBuilder(TRANSLATE_URL)
                .append("&to=").append(URLEncoder.encode(dst, StandardCharsets.UTF_8));
        if (src != null && !src.isBlank()) {
            url.append("&from=").append(URLEncoder.encode(src, StandardCharsets.UTF_8));
        }
        JsonArray body = new JsonArray();
        JsonObject item = new JsonObject();
        item.addProperty("Text", text);
        body.add(item);

        HttpRequest req = HttpRequest.newBuilder(URI.create(url.toString()))
                .timeout(Duration.ofMillis(timeoutMs))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + jwt)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();
        return OpenAiCompatibleProvider.sendBounded(OpenAiCompatibleProvider.sharedHttp(), req, timeoutMs);
    }

    private static String parseResponse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        JsonArray arr = JsonParser.parseString(raw).getAsJsonArray();
        if (arr.isEmpty()) {
            return null;
        }
        JsonObject first = arr.get(0).getAsJsonObject();
        JsonArray trs = first.getAsJsonArray("translations");
        if (trs == null || trs.isEmpty()) {
            return null;
        }
        JsonElement txt = trs.get(0).getAsJsonObject().get("text");
        return txt == null || txt.isJsonNull() ? null : txt.getAsString().trim();
    }

    public static String edgeLangCode(String lang) {
        if (lang == null || lang.isBlank()) {
            return null;
        }
        String trimmed = lang.trim();
        String low = trimmed.toLowerCase(java.util.Locale.ROOT);
        if (low.contains("繁") || low.equals("zh_tw") || low.equals("zh-tw") || low.equals("zh_hk") || low.equals("zh-hant")) {
            return "zh-Hant";
        }
        LanguageRegistry.Lang reg = Language.find(trimmed);
        if (reg != null) {
            if ("cmn".equals(reg.id) || "zh".equalsIgnoreCase(reg.iso639_1)) {
                return "zh-Hans";
            }
            if (reg.iso639_1 != null && !reg.iso639_1.isBlank()) {
                return reg.iso639_1;
            }
        }
        if (low.contains("中文") || low.equals("zh") || low.startsWith("zh-") || low.startsWith("zh_")) {
            return "zh-Hans";
        }
        return null;
    }

    @Override
    public ProbeResult probe() {
        long t0 = System.currentTimeMillis();
        try {
            String out = translate("hello", "auto", "简体中文", List.of(), List.of(), null, 4000L);
            long ms = System.currentTimeMillis() - t0;
            return (out != null && !out.isBlank())
                    ? ProbeResult.ok(ms, "样例译文: " + out)
                    : ProbeResult.fail("返回空译文", ms);
        } catch (Exception e) {
            return ProbeResult.fail(OpenAiCompatibleProvider.rootCause(e), System.currentTimeMillis() - t0);
        }
    }
}
