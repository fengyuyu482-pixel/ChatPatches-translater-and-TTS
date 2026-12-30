package obro1961.chatpatches.translate;

import obro1961.chatpatches.tts.ReadAloudConfig;
import java.util.*;

/** A saved connection can serve either or both protocols. Slot numbers remain local to each engine. */
public final class Subscriptions {
    private Subscriptions() {}

    public static boolean online(ApiProvider p, boolean speech) {
        return p != null && (speech ? p.subscription || "在线朗读".equals(p.name)
                : TranslationRoute.of(p) == TranslationRoute.ONLINE);
    }

    public record Entry(ApiProvider chat, ApiProvider speech) {
        public ApiProvider owner() { return chat != null ? chat : speech; }
        public boolean removable() {
            return (chat == null || chat.subscription) && (speech == null || speech.subscription);
        }
        public boolean contains(ApiProvider p) { return p != null && (chat == p || speech == p); }
    }

    private static boolean linked(ApiProvider p) {
        return p.connectionId != null && !p.connectionId.isBlank();
    }

    private static Map<String,ApiProvider> unique(List<ApiProvider> providers, boolean speech) {
        var map = new HashMap<String,ApiProvider>();
        for (var p : providers) if (online(p, speech) && linked(p)) {
            String id = p.connectionId;
            map.put(id, map.containsKey(id) ? null : p);
        }
        return map;
    }

    /** Never infer identity from a name, host or a slot in the other file. */
    public static List<Entry> entries(TranslateConfig t, ReadAloudConfig r) {
        var chats = unique(t.providers, false);
        var voices = unique(r.providers, true);
        var result = new ArrayList<Entry>();
        var used = new HashSet<ApiProvider>();
        for (var p : t.providers) if (online(p, false)) {
            var voice = chats.get(p.connectionId) == p ? voices.get(p.connectionId) : null;
            if (voice != null) used.add(voice);
            result.add(new Entry(p, voice));
        }
        for (var p : r.providers) if (online(p, true) && !used.contains(p)) result.add(new Entry(null, p));
        return result;
    }

    public static void connect(ApiProvider from, ApiProvider to) {
        to.title = from.title;
        to.baseUrl = from.baseUrl;
        to.apiKey = from.apiKey;
        to.authMode = from.authMode;
        to.authHeader = from.authHeader;
        to.authPrefix = from.authPrefix;
    }

    public static void resolve(TranslateConfig t, ReadAloudConfig r) {
        for (var item : entries(t, r)) {
            var voice = item.speech();
            if (voice == null || !linked(voice)) continue;
            if (item.chat() != null) connect(item.chat(), voice);
            else {
                // Missing or ambiguous reference. Never fall back to stale credentials.
                voice.enabled = false;
                connect(new ApiProvider(), voice);
            }
        }
    }

    public static ApiProvider create(boolean speech) {
        var p = new ApiProvider();
        p.enabled = false;
        p.subscription = true;
        p.type = "openai";
        if (!speech) p.route = TranslationRoute.ONLINE;
        return p;
    }

    private static void replace(List<ApiProvider> list, ApiProvider before, ApiProvider after) {
        if (before == null) {
            if (after != null) list.add(after);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            ApiProvider p = list.get(i);
            if (p == null || p.slot != before.slot) continue;
            if (after == null) list.remove(i); else list.set(i, after);
            return;
        }
        throw new IllegalStateException("Missing subscription slot");
    }

    private static String clear(String value, ApiProvider old, ApiProvider next) {
        return old != null && next == null && Integer.toString(old.slot).equals(value) ? "" : value;
    }

    /** Apply one explicitly saved edit without committing any unrelated settings. */
    public static void update(TranslateConfig t, ReadAloudConfig r, Entry before, Entry after) {
        replace(t.providers, before.chat, after.chat);
        replace(r.providers, before.speech, after.speech);
        if (after.chat != null) t.nextSlot = Math.max(t.nextSlot, after.chat.slot);
        if (after.speech != null) r.nextSlot = Math.max(r.nextSlot, after.speech.slot);
        t.activeProvider = clear(t.activeProvider, before.chat, after.chat);
        t.outgoingProvider = clear(t.outgoingProvider, before.chat, after.chat);
        r.activeProvider = clear(r.activeProvider, before.speech, after.speech);
    }
}
