package obro1961.chatpatches.translate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** One source of truth for ordering, language support and free-service gating. */
public enum TranslationRoute {
    ONLINE("openai", false), LOCAL("local", false), HUNYUAN("hunyuan", false),
    FREE("openai", true), BILIBILI("bilibili", true), GOOGLE("google", true),
    EDGE("edge", true), MYMEMORY("mymemory", true);

    public final String languageKey;
    public final boolean free;

    TranslationRoute(String languageKey, boolean free) {
        this.languageKey = languageKey;
        this.free = free;
    }

    public static TranslationRoute of(ApiProvider p) {
        if (p.route != null) return p.route;
        // Only legacy machine IDs and the protocol are consulted. Never read the display title.
        String id = p.name == null ? "" : p.name.toLowerCase(Locale.ROOT);
        if ("edge".equalsIgnoreCase(p.type) || ApiEndpoint.host(p.baseUrl).equals("api-edge.cognitive.microsofttranslator.com")) return EDGE;
        if (p.isGetType()) return LanguageSupport.getKey(p.endpoint).equals("google") ? GOOGLE : MYMEMORY;
        if (id.equals("bili") || id.equals("bilibili") || ApiEndpoint.host(p.baseUrl).equals("index-translate.bilibili.com")) return BILIBILI;
        return switch (id) {
            case "免费槽位1" -> FREE;
            case "google" -> GOOGLE;
            case "mymemory" -> MYMEMORY;
            case "edge" -> EDGE;
            case "混元", "hunyuan", "hy-mt" -> HUNYUAN;
            case "本地", "local" -> LOCAL;
            case "在线", "deepseek" -> ONLINE;
            default -> "local".equalsIgnoreCase(p.type) ? LOCAL : ONLINE;
        };
    }

    public static List<ApiProvider> ordered(TranslateConfig config, boolean outgoing) {
        var rows = new ArrayList<ApiProvider>();
        for (ApiProvider p : config.providers) {
            if (p != null && p.enabled && p.implemented && p.slot > 0 && (config.freeApiEnabled || !of(p).free)) rows.add(p);
        }
        // Preserve the user's separate free fallback chain, including legacy activeProvider=1.
        rows.sort(Comparator.comparingInt((ApiProvider p) -> priority(config, p, outgoing))
                .thenComparingInt(p -> of(p).free ? p.slot : 0));
        return rows;
    }

    private static int priority(TranslateConfig config, ApiProvider p, boolean outgoing) {
        TranslationRoute route = of(p);
        if (!route.free) {
            String slot = Integer.toString(p.slot);
            if (outgoing && slot.equals(config.outgoingProvider)) return -2;
            if (slot.equals(config.activeProvider)) return -1;
        }
        return route.ordinal();
    }
}
