package obro1961.chatpatches.tts;

import obro1961.chatpatches.translate.ApiProvider;

import java.util.Locale;
import java.util.Set;

/**
 * 引擎能力表：<b>静态声明</b>，不靠运行时试错。
 *
 * <p>这里回答三个问题：
 * <ul>
 *   <li>这引擎会哪些语言（{@link #langs}）</li>
 *   <li>要不要按语言切段（{@link #segment}）——只有“换语言=换音色/换嗓音”的引擎才需要</li>
 *   <li>能同时发几个请求（{@link #concurrency}）</li>
 * </ul>
 *
 * <p>实测依据（同一句混合文本）：
 * Piper 3 段并行 220ms、系统语音 3 段并行 0.74s、SoVITS 并行 4.9s（比整句慢）、
 * Kokoro 中文直接 500 → 只声明英文。
 */
public final class EngineCaps {

    /** 语言码集合（{@code langs == null} 表示支持全部注册表语言）。 */
    public record Caps(Set<String> langs, boolean segment, int concurrency) {

        public boolean supports(String lang) {
            if (lang == null || langs == null) {
                return true;
            }
            String norm = normalizeLangCode(lang);
            return norm == null || langs.contains(norm);
        }
    }

    /** 将语言显示名/区域码（如「简体中文」「日本語」「zh-CN」）统一为两字母 TTS 语言码。 */
    public static String normalizeLangCode(String lang) {
        if (lang == null || lang.isBlank()) {
            return null;
        }
        String s = lang.trim();
        String code = obro1961.chatpatches.translate.DialogLanguages.codeOf(s);
        if (code != null) return code;
        String low = s.toLowerCase(Locale.ROOT).replace('_', '-');
        int dash = low.indexOf('-');
        return dash > 0 ? low.substring(0, dash) : low;
    }

    public static String providerKey(ApiProvider p) {
        String type = p.type == null ? "" : p.type.toLowerCase(Locale.ROOT);
        if (type.equals("local") || type.equals("system")) return "system";
        if (type.equals("piper") || type.equals("kokoro") || type.equals("sovits")) return type;
        if (p.subscription || type.equals("openai")) return "openai_tts";
        if (p.baseUrl != null && p.baseUrl.contains(":9880")) return "sovits";
        return "openai_tts";
    }

    private EngineCaps() {
    }

    /** 查表；未知类型与全语言引擎（OpenAI/Piper）支持全部注册表语言。 */
    public static Caps of(ApiProvider p) {
        if (p == null || p.type == null) {
            return new Caps(null, false, 1);
        }
        return switch (providerKey(p)) {
            // Piper：多线程，换语言靠换音色 → 分段 + 4 并行（语音包由服务端 /health 决定，不写死语言）
            case "piper" -> new Caps(null, true, 4);
            // 系统语音：最后一道兜底，不拦截语种（未知语种由 LocalTts 用系统默认语音兜底念出）
            case "system" -> new Caps(null, true, 4);
            // GPT-SoVITS：单实例串行，支持多语 → 整句一次
            case "sovits" -> new Caps(obro1961.chatpatches.translate.LanguageRegistry.explicitCodes("sovits"), false, 1);
            // Kokoro：轻量多语（支持中/英/日等，不锁死仅英文）
            case "kokoro" -> new Caps(null, false, 1);
            // OpenAI 兼容等：全语言，整句一次（避免云端并发限流）
            default -> new Caps(null, false, 1);
        };
    }
}
