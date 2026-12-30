package obro1961.chatpatches.gui;

import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import obro1961.chatpatches.ChatPatches;
import obro1961.chatpatches.chatlog.RecordConfig;
import obro1961.chatpatches.config.Config;
import obro1961.chatpatches.translate.*;
import obro1961.chatpatches.tts.ReadAloudConfig;
import java.util.*;

/** One isolated draft per screen. In particular, never replace the live record sequence. */
final class SettingsDraft {
    private static final Gson GSON = new Gson();
    final TranslateConfig t = copy(ConfigStore.translate(), TranslateConfig.class);
    final ReadAloudConfig r = copy(ConfigStore.readAloud(), ReadAloudConfig.class);
    final RecordConfig history = copy(ConfigStore.record(), RecordConfig.class);
    final Config display = new Config();
    final List<ApiProvider> translations = new ArrayList<>(), voices = new ArrayList<>();
    private final Set<ApiProvider> added = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<ApiProvider,String> oldUrls = new IdentityHashMap<>();
    private final Map<ApiProvider,String> oldKeys = new IdentityHashMap<>();
    private final Set<ApiProvider> replaced = Collections.newSetFromMap(new IdentityHashMap<>());

    static <T> T copy(T source, Class<T> type) {
        return GSON.fromJson(GSON.toJsonTree(source), type);
    }

    SettingsDraft() {
        displayFields(ChatPatches.config, display);
        if (t.disabledGlossaries == null) t.disabledGlossaries = new ArrayList<>();
        collect(t.providers, ConfigStore.defaultTranslate().providers, translations);
        collect(r.providers, ConfigStore.defaultReadAloud().providers, voices);
    }

    // Keep the exact provider object for each slot. Legacy 'bili' can coexist with an empty 'bilibili'.
    private void collect(List<ApiProvider> stored, List<ApiProvider> defaults, List<ApiProvider> rows) {
        for (ApiProvider p : stored) {
            if (p == null) continue;
            oldUrls.put(p, destination(p));
            oldKeys.put(p, p.apiKey);
            if ("bilibili".equals(p.name) && !p.enabled && blank(p.baseUrl) && blank(p.endpoint)
                    && blank(p.apiKey) && blank(p.model) && stored.stream().anyMatch(x -> x != null && "bili".equals(x.name))) continue;
            rows.add(p);
        }
        for (ApiProvider p : defaults) {
            if ("在线".equals(p.name) && rows.stream().anyMatch(x -> "deepseek".equalsIgnoreCase(x.name))) continue;
            if (rows.stream().anyMatch(x -> p.name.equals(x.name) || (p.name.equals("bili") && "bilibili".equals(x.name)))) continue;
            p.enabled = false;
            p.slot = 0;
            rows.add(p);
            added.add(p);
        }
    }

    private static void syncRow(List<ApiProvider> rows, ApiProvider before, ApiProvider after) {
        if (before == null) {
            if (after != null) rows.add(after);
        } else if (after == null) rows.remove(before);
        else rows.set(rows.indexOf(before), after);
    }

    /** Save just the library toggles in one paired write, leaving the parent screen's edits pending. */
    void commitSwitches(Map<ApiProvider, Boolean> edits) {
        if (edits.isEmpty()) return;
        var chat = copy(ConfigStore.translate(), TranslateConfig.class);
        var voice = copy(ConfigStore.readAloud(), ReadAloudConfig.class);
        for (var entry : edits.entrySet()) {
            var original = entry.getKey();
            // Slot ids are scoped to one engine. Never match the other half by name or model.
            var rows = t.providers.contains(original) ? chat.providers : voice.providers;
            var target = rows.stream().filter(p -> p != null && p.slot == original.slot).findFirst().orElseThrow();
            target.enabled = entry.getValue();
        }
        ConfigStore.applySettings(chat, voice);
        edits.forEach((provider, enabled) -> provider.enabled = enabled);
        obro1961.chatpatches.chatstudy.ChatStudyBridge.applyConfigNow();
    }

    void commit(Subscriptions.Entry before, Subscriptions.Entry after) {
        commitSubscription(before, after, t.activeProvider, t.outgoingProvider, r.activeProvider);
    }

    void commitSubscription(Subscriptions.Entry before, Subscriptions.Entry after,
                            String inbound, String outbound, String voiceFirst) {
        var chat = copy(ConfigStore.translate(), TranslateConfig.class);
        var voice = copy(ConfigStore.readAloud(), ReadAloudConfig.class);
        chat.activeProvider = inbound;
        chat.outgoingProvider = outbound;
        voice.activeProvider = voiceFirst;
        var live = new Subscriptions.Entry(after.chat() == null ? null : copy(after.chat(), ApiProvider.class),
                after.speech() == null ? null : copy(after.speech(), ApiProvider.class));
        Subscriptions.update(chat, voice, before, live);
        ConfigStore.applySettings(chat, voice);
        t.activeProvider = inbound;
        t.outgoingProvider = outbound;
        r.activeProvider = voiceFirst;
        Subscriptions.update(t, r, before, after);
        syncRow(translations, before.chat(), after.chat());
        syncRow(voices, before.speech(), after.speech());
        obro1961.chatpatches.chatstudy.ChatStudyBridge.applyConfigNow();
    }

    static boolean blank(String s) { return s == null || s.isBlank(); }


    void touch(ApiProvider p) {
        if (!added.remove(p)) return;
        if (translations.contains(p)) {
            p.slot = ++t.nextSlot;
            t.providers.add(p);
        } else {
            p.slot = ++r.nextSlot;
            r.providers.add(p);
        }
    }

    private static String destination(ApiProvider p) {
        return Objects.toString(p.baseUrl, "") + "\u0000" + Objects.toString(p.endpoint, "");
    }
    void address(ApiProvider p, boolean get, String value) {
        touch(p);
        if (get) p.endpoint = value; else p.baseUrl = value;
        if (!get && oldUrls.containsKey(p) && !Objects.equals(oldUrls.get(p), destination(p))
                && p.thinkingMode == null && ThinkingMode.of(p) != ThinkingMode.CUSTOM) {
            // Do not carry a legacy vendor-specific flag to a new gateway.
            p.thinkingMode = ThinkingMode.AUTO;
        }
    }
    void key(ApiProvider p, String value) {
        if (value.isBlank()) { replaced.remove(p); p.apiKey = oldKeys.getOrDefault(p, ""); return; }
        touch(p);
        replaced.add(p);
        p.apiKey = value.trim();
    }
    boolean needsNewKey(ApiProvider p) {
        return !blank(p.apiKey) && !replaced.contains(p) && oldUrls.containsKey(p) && !Objects.equals(oldUrls.get(p), destination(p));
    }

    void save() {
        var live = ConfigStore.translate();
        boolean reload = !Objects.equals(live.disabledGlossaries, t.disabledGlossaries);
        boolean outgoingChanged = !Objects.equals(live.outgoingSourceLanguage, t.outgoingSourceLanguage);
        String preferred = outgoingChanged ? t.outgoingSourceLanguage : t.targetLanguage;
        String fallback = outgoingChanged ? t.targetLanguage : t.outgoingSourceLanguage;
        ConfigStore.applySettings(t, r);
        if (reload) Glossary.load();
        displayFields(display, ChatPatches.config);
        Config.serialize();
        var current = ConfigStore.record();
        current.restoreLimit = history.restoreLimit;
        current.restoreDays = history.restoreDays;
        current.restoreOncePerLaunch = history.restoreOncePerLaunch;
        current.historyBoundary = history.historyBoundary;
        ConfigStore.saveRecord();
        obro1961.chatpatches.chatstudy.ChatStudyBridge.applyConfigNow();
        if ("sync_mc".equals(t.languageSyncMode)) {
            var mc = Minecraft.getInstance();
            String code = LanguageRegistry.preferredLocale(preferred);
            if (code == null || !mc.getLanguageManager().getLanguages().containsKey(code)) {
                code = LanguageRegistry.preferredLocale(fallback);
            }
            if (code != null && mc.getLanguageManager().getLanguages().containsKey(code)
                    && !code.equals(mc.getLanguageManager().getSelected())) {
                mc.getLanguageManager().setSelected(code);
                mc.options.languageCode = code;
                mc.options.save();
                mc.reloadResourcePacks();
            }
        }
    }

    private static void displayFields(Config from, Config to) {
        to.gearOffsetX = from.gearOffsetX;
        to.gearOffsetY = from.gearOffsetY;
        to.contextMenu = from.contextMenu;
        to.contextDeletionWarning = from.contextDeletionWarning;
        to.contextDeletionSizzle = from.contextDeletionSizzle;
        to.contextReplyFormat = from.contextReplyFormat;
        to.time = from.time;
        to.timeDate = from.timeDate;
        to.counter = from.counter;
        to.name = from.name;
        to.chatWidth = from.chatWidth;
        to.chatHeight = from.chatHeight;
        to.chatMaxMessages = from.chatMaxMessages;
        to.search = from.search;
        to.caseSensitive = from.caseSensitive;
        to.regex = from.regex;
        to.searchEmptyShowsFullChat = from.searchEmptyShowsFullChat;
    }
}
