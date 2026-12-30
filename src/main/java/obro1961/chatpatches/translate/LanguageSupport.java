package obro1961.chatpatches.translate;

import java.util.Locale;

/** Resolve transport capabilities through the same routing rules as the scheduler. */
public final class LanguageSupport {

    private LanguageSupport() {
    }

    /**
     * 这个服务商能不能翻这门语言。
     *
     * @param p              服务商配置
     * @param targetLanguage 目标语言（配置里写的中文名/英文名/代码都行）
     * @return {@code false} 时降级链<b>直接跳过</b>这个源，不发请求
     */
    public static boolean supports(ApiProvider p, String targetLanguage) {
        return supports(p, null, targetLanguage);
    }

    /**
     * 这个服务商能不能翻这组「源语言 → 目标语言」。
     *
     * @param p              服务商配置
     * @param sourceLanguage 源语言（{@code null}/{@code auto}/{@code 自动检测} 时只检查目标语言）
     * @param targetLanguage 目标语言（配置里写的中文名/英文名/代码都行）
     * @return {@code false} 时降级链<b>直接跳过</b>这个源，不发请求
     */
    public static boolean supports(ApiProvider p, String sourceLanguage, String targetLanguage) {
        return skipReason(p, sourceLanguage, targetLanguage) == null;
    }

    public static String skipReason(ApiProvider p, String targetLanguage) {
        return skipReason(p, null, targetLanguage);
    }

    /**
     * 为什么跳过这个源 —— 给日志用的一句话。
     *
     * <p>降级链每跳一个源都打一行，这样"某条消息为什么没翻"能直接从日志读出来，
     * 不用猜（这是排查翻译问题最费时间的地方）。
     *
     * @return 可读原因；{@code null} 表示支持（不该被跳过）
     */
    public static String skipReason(ApiProvider p, String sourceLanguage, String targetLanguage) {
        if (p == null) {
            return null;
        }
        if (!LanguageRegistry.enabled()) {
            return "语言注册表未加载";
        }
        String provider = providerKey(p);
        if (provider == null) {
            return "不在能力表内（认不出是哪家服务）";
        }
        if (!isAutoOrBlank(sourceLanguage) && !available(provider, sourceLanguage)) {
            return "不支持源语言 " + sourceLanguage + " (" + provider + ")";
        }
        if (targetLanguage != null && !targetLanguage.isBlank() && !available(provider, targetLanguage)) {
            return "不支持目标语言 " + targetLanguage + " (" + provider + ")";
        }
        return null;
    }

    private static boolean available(String provider, String raw) {
        LanguageRegistry.Lang lang = Language.find(raw);
        return lang != null && lang.supports(provider) && LanguageRegistry.forProvider(provider, raw) != null;
    }

    public static boolean isEdge(ApiProvider p) {
        return p != null && TranslationRoute.of(p) == TranslationRoute.EDGE;
    }

    static String getKey(String endpoint) {
        return nz(endpoint).toLowerCase(Locale.ROOT).contains("translate.googleapis.com") ? "google" : "mymemory";
    }

    private static boolean isAutoOrBlank(String lang) {
        if (lang == null || lang.isBlank()) {
            return true;
        }
        String t = lang.trim();
        return "auto".equalsIgnoreCase(t) || "自动检测".equals(t);
    }

    public static String providerKey(ApiProvider p) {
        return p == null ? null : TranslationRoute.of(p).languageKey;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
