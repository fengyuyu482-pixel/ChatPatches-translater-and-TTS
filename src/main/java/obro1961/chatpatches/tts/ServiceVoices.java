package obro1961.chatpatches.tts;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import obro1961.chatpatches.translate.LanguageRegistry;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 按语言挑音色。
 *
 * <p>音色字段可以填多个（逗号分隔），例如：
 * {@code zh_CN-huayan-medium,en_US-lessac-medium}。
 * 会按消息语言（zh/en/ja…）挑前缀匹配的那个。
 *
 * <p>留空时读服务端 {@code GET /health}：支持 Kokoro 的 {@code voices} 映射，
 * 也支持 Piper 的 {@code models} 数组。
 */
public final class ServiceVoices {

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    private ServiceVoices() {
    }

    /** @return 选中的音色；实在选不出返回 null。 */
    public static String pick(String baseUrl, String configured, String lang) {
        return pick(baseUrl, configured, lang, "openai_tts");
    }

    public static String pick(String baseUrl, String configured, String lang, String provider) {
        String spec = configured == null ? "" : configured.trim();
        if (spec.contains("=")) spec = VoiceSpec.pick(spec, lang);
        List<String> candidates = new ArrayList<>();
        for (String value : spec.split(",")) {
            if (!value.isBlank() && !"auto".equalsIgnoreCase(value.trim())) candidates.add(value.trim());
        }
        if (candidates.size() == 1) return candidates.getFirst();
        String match = match(candidates, lang, provider);
        if (match != null) return match;
        List<String> remote = listFromHealth(baseUrl, lang, provider);
        match = match(remote, lang, provider);
        if (match != null) return match;
        if (!candidates.isEmpty()) return candidates.getFirst();
        return remote.isEmpty() ? null : remote.getFirst();
    }

    private static String match(List<String> candidates, String lang, String provider) {
        String code = LanguageRegistry.forProvider(provider, lang);
        String generic = EngineCaps.normalizeLangCode(lang);
        String fallback = null;
        for (String candidate : candidates) {
            String voice = candidate.toLowerCase(Locale.ROOT).replace('-', '_');
            if (code != null) {
                String prefix = code.toLowerCase(Locale.ROOT).replace('-', '_');
                if (voice.startsWith(prefix + "_")) return candidate;
                if ("kokoro".equals(provider) && voice.matches("[a-z][fm]_.*")) {
                    if (voice.startsWith(prefix)) return candidate;
                    if (fallback == null && "en".equals(generic) && voice.matches("[ab][fm]_.*")) fallback = candidate;
                }
            }
            int end = voice.indexOf('_');
            if (fallback == null && end > 0 && generic != null && generic.equals(
                    EngineCaps.normalizeLangCode(voice.substring(0, end)))) fallback = candidate;
        }
        return fallback;
    }

    private static List<String> listFromHealth(String baseUrl, String lang, String provider) {
        List<String> out = new ArrayList<>();
        if (baseUrl == null || baseUrl.isBlank() || ("openai_tts".equals(provider)
                && !obro1961.chatpatches.translate.ApiEndpoint.local(baseUrl))) {
            return out;
        }
        String base = baseUrl.trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        try {
            HttpResponse<String> r = HTTP.send(
                    HttpRequest.newBuilder(URI.create(base + "/health")).timeout(Duration.ofSeconds(3)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) {
                return out;
            }
            JsonObject root = JsonParser.parseString(r.body()).getAsJsonObject();
            if (root.has("voices") && root.get("voices").isJsonObject()) {
                for (String k : root.getAsJsonObject("voices").keySet()) {
                    JsonElement value = root.getAsJsonObject("voices").get(k);
                    if (!value.isJsonPrimitive()) continue;
                    String code = LanguageRegistry.forProvider(provider, lang);
                    if (k.equalsIgnoreCase(code) || k.equalsIgnoreCase(EngineCaps.normalizeLangCode(lang))) {
                        return List.of(value.getAsString());
                    }
                    out.add(value.getAsString());
                }
            }
            if (root.has("models") && root.get("models").isJsonArray()) {
                JsonArray arr = root.getAsJsonArray("models");
                for (JsonElement e : arr) {
                    out.add(e.getAsString());
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }
}
