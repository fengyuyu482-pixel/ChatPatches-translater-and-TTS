package obro1961.chatpatches.gui;

import dev.isxander.yacl3.api.*;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.CyclingListControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.gui.YACLScreen;
import dev.isxander.yacl3.gui.controllers.LabelController;
import dev.isxander.yacl3.gui.controllers.string.StringController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import obro1961.chatpatches.translate.*;
import obro1961.chatpatches.tts.EngineCaps;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;

import static obro1961.chatpatches.gui.SettingsDraft.blank;

/** YACL service groups. Subscription edits are independent of the outer settings draft. */
final class YaclServices {
    private YaclServices() {}
    static Component label(String key) {
        return Component.translatable("chatstudy.ui." + (key.contains(".") ? key : "opt." + key));
    }
    // YACL's stock label uses the English placeholder "Label Option" in the detail pane.
    static Option<Component> note(String title, Component content) {
        return Option.<Component>createBuilder().name(label(title)).description(OptionDescription.of(content))
                .stateManager(StateManager.createImmutable(content)).customController(LabelController::new).build();
    }
    private static String nz(String s) { return Objects.toString(s, ""); }
    private static void open(Screen screen) { Minecraft.getInstance().setScreen(screen); }
    private static ButtonOption button(Component title, String help, Consumer<YACLScreen> action) {
        return ButtonOption.createBuilder().name(title).description(OptionDescription.of(label(help)))
                .action((screen, opt) -> action.accept(screen)).build();
    }
    private static Option<Boolean> toggle(String key, boolean initial, Consumer<Boolean> set) {
        return Option.<Boolean>createBuilder().name(label(key)).binding(initial, () -> initial, set)
                .controller(o -> BooleanControllerBuilder.create(o).coloured(true)).build();
    }
    private static Option<String> text(String key, String initial, Consumer<String> set) {
        return Option.<String>createBuilder().name(label(key)).binding(nz(initial), () -> nz(initial), set)
                .controller(StringControllerBuilder::create).build();
    }
    private static Option<String> secret(ApiProvider p, Consumer<String> set) {
        // A stored credential must never enter the editable string or its clipboard selection.
        return Option.<String>createBuilder().name(label("apiKey"))
                .description(OptionDescription.of(label(blank(p.apiKey) ? "s.paste" : "s.saved"), label("s.keyHelp")))
                .binding("", () -> "", set).customController(o -> new StringController(o) {
                    @Override public Component formatValue() {
                        return Component.literal("*".repeat(getString().length()));
                    }
                }).build();
    }
    private static String extra(ApiProvider p, String key) {
        return p.extraBody == null ? "" : Objects.toString(p.extraBody.get(key), "");
    }
    private static void extra(ApiProvider p, String key, String v) {
        if (p.extraBody == null) p.extraBody = new LinkedHashMap<>();
        if (v.isBlank()) p.extraBody.remove(key); else p.extraBody.put(key, v);
    }
    static List<OptionGroup> localGroups(SettingsDraft d, boolean speech) {
        List<OptionGroup> groups = new ArrayList<>();
        for (ApiProvider p : speech ? d.voices : d.translations) {
            if (Subscriptions.online(p, speech)) continue;
            String engine = speech ? EngineCaps.providerKey(p) : "";
            boolean system = "system".equals(engine), ref = "sovits".equals(engine);
            boolean get = !speech && (p.isGetType() || (blank(p.baseUrl) && ("google".equals(p.name) || "mymemory".equals(p.name))));
            boolean edge = !speech && LanguageSupport.isEdge(p);
            boolean cloud = !system && !ref && !edge && !get && (speech ? "openai_tts".equals(engine) : !"local".equals(p.type));
            var g = OptionGroup.createBuilder().name(providerTitle(p)).collapsed(!system)
                    .option(toggle("s.use", p.enabled, v -> { d.touch(p); p.enabled = v; }));
            if (!system && !edge) g.option(text("url", get ? p.endpoint : p.baseUrl, v -> d.address(p, get, v.trim())));
            if (!system && !edge && !ref && !get && (!speech || cloud)) {
                g.option(text("model", speech ? p.ttsModel : p.model, v -> {
                    d.touch(p);
                    if (speech) p.ttsModel = v.trim(); else p.model = v.trim();
                }));
            }
            if (!blank(p.apiKey) || (cloud && (speech || !TranslationManager.looksFree(p))))
                g.option(secret(p, v -> d.key(p, v)));
            if (speech) {
                if (system || ref) g.option(text(ref ? "refAudio" : "voice", p.voice, v -> { d.touch(p); p.voice = v; }));
                if (!system) {
                    String key = ref ? "prompt_text" : "voice_name";
                    g.option(text(ref ? "refText" : "voice", extra(p, key), v -> { d.touch(p); extra(p, key, v); }));
                }
            } else if (TranslationManager.looksFree(p) && !edge) {
                g.option(text("s.title", p.title, v -> { d.touch(p); p.title = v; }));
            }
            groups.add(g.build());
        }
        return groups;
    }
    private static Component providerTitle(ApiProvider p) {
        if (TranslationManager.looksFree(p) && !blank(p.title) && !p.title.startsWith("免费") && !p.title.equals(p.name))
            return Component.literal(p.title);
        return switch (nz(p.name)) {
            case "本地" -> label("group.local");
            case "混元" -> label("group.hunyuan");
            case "本地朗读" -> label("s.localVoice");
            case "系统语音" -> label("group.systemVoice");
            case "免费槽位1" -> label("group.customFree");
            case "google" -> Component.literal("Google");
            case "edge" -> Component.literal("Microsoft Edge");
            case "bili", "bilibili" -> Component.literal("Bilibili");
            case "mymemory" -> Component.literal("MyMemory");
            default -> Component.literal(blank(p.displayTitle()) ? "#" + p.slot : p.displayTitle());
        };
    }
    static OptionGroup online(SettingsDraft d, boolean speech) {
        return OptionGroup.createBuilder().name(label(speech ? "group.onlineTts" : "group.online"))
                .option(button(label("s.library"), "s.sharedHint", parent -> library(d, parent))).build();
    }
    private static Component title(Subscriptions.Entry item) {
        var p = item.owner();
        String name = blank(p.title) ? ApiEndpoint.host(p.baseUrl) : p.title;
        return Component.literal((blank(name) ? label("s.subscription").getString() : name)
                + (item.chat() == null ? "  V#" : "  #") + p.slot);
    }
    private static String incomplete(ApiProvider p, boolean speech) {
        if (!p.implemented) return "s.missing";
        if (blank(speech ? p.ttsModel : p.model)) return "s.noModelName";
        if (!ApiEndpoint.valid(p.baseUrl)) return "s.badUrl";
        if (blank(p.apiKey) && !ApiEndpoint.local(p.baseUrl) && !"none".equals(p.authMode)) return "s.noKey";
        return null;
    }

    private static Option<Boolean> serviceSwitch(SettingsDraft d, ApiProvider p, boolean speech) {
        String model = speech ? p.ttsModel : p.model;
        String issue = incomplete(p, speech);
        var name = label(speech ? "s.voiceModel" : "s.chatModel").copy().append("  ");
        if (first(p, speech ? d.r.activeProvider : d.t.activeProvider))
            name.append(label(speech ? "s.voiceFirst" : "s.chatFirst")).append("  ");
        if (!speech && first(p, d.t.outgoingProvider)) name.append(label("s.outFirst")).append("  ");
        name.append(blank(model) ? label("s.noModels") : Component.literal(model));
        return Option.<Boolean>createBuilder().name(name)
                .description(OptionDescription.of(issue == null ? label("s.toggleHelp")
                        : label("s.edit").copy().append(" · ").append(label(issue))))
                // An incomplete legacy subscription can still be switched off.
                .available(p.enabled || issue == null)
                .binding(p.enabled, () -> p.enabled, value -> p.enabled = value)
                .controller(o -> BooleanControllerBuilder.create(o).coloured(true)
                        .formatValue(on -> Component.translatable(on ? "text.chatpatches.on" : "text.chatpatches.off")))
                .build();
    }

    private static boolean pendingSwitches(YACLScreen screen) {
        if (!screen.pendingChanges()) return false;
        warn(screen, "s.saveSwitches");
        return true;
    }

    private static void library(SettingsDraft d, YACLScreen parent) {
        var switches = new LinkedHashMap<ApiProvider, Option<Boolean>>();
        var page = ConfigCategory.createBuilder().name(label("s.library"))
                .option(button(label("s.add"), "s.newHint", s -> {
                    if (!pendingSwitches(s)) edit(d, parent, new Subscriptions.Entry(null, null));
                }));
        for (var item : Subscriptions.entries(d.t, d.r)) {
            var p = item.owner();
            if (!p.subscription && !p.enabled && blank(p.baseUrl) && blank(p.apiKey) && blank(p.model)
                    && blank(p.ttsModel) && p.connectionId == null) continue;
            var group = OptionGroup.createBuilder().name(title(item));
            for (boolean speech : new boolean[]{false, true}) {
                var part = speech ? item.speech() : item.chat();
                if (part == null) continue;
                var option = serviceSwitch(d, part, speech);
                switches.put(part, option);
                group.option(option);
            }
            group.option(button(label("s.edit"), "s.voiceHint", s -> {
                if (!pendingSwitches(s)) edit(d, parent, item);
            }));
            if (item.removable()) group.option(button(label("s.remove"), "s.removeConfirm", s -> {
                if (pendingSwitches(s)) return;
                open(new ConfirmScreen(ok -> {
                    if (!ok) { open(s); return; }
                    try { d.commit(item, new Subscriptions.Entry(null, null)); library(d, parent); }
                    catch (java.io.UncheckedIOException failure) { open(s); warn(s, "s.writeFail"); }
                }, label("s.removeConfirm"), title(item), label("s.remove"), label("s.cancel")));
            }));
            page.group(group.build());
        }
        var yacl = YetAnotherConfigLib.createBuilder().title(label("s.library")).category(page.build()).build();
        open(new YACLScreen(yacl, parent) {
            @Override public void finishOrSave() {
                if (!pendingChanges()) { onClose(); return; }
                var edits = new IdentityHashMap<ApiProvider, Boolean>();
                switches.forEach((p, option) -> {
                    if (option.changed() && option.available()) edits.put(p, option.pendingValue());
                });
                try { d.commitSwitches(edits); }
                catch (java.io.UncheckedIOException failure) { warn(this, "s.writeFail"); return; }
                library(d, parent);
            }
        });
    }
    private static void warn(YACLScreen screen, String key) {
        screen.setSaveButtonMessage(label(key), label(key));
    }
    private static Option<String> cycle(String key, String initial, List<String> list, Consumer<String> set) {
        var values = new ArrayList<>(list);
        if (!values.contains(initial)) values.add(initial);
        return Option.<String>createBuilder().name(label(key)).binding(initial, () -> initial, set)
                .controller(o -> CyclingListControllerBuilder.create(o).values(values)
                        .formatValue(v -> v.startsWith("s.") ? label(v) : Component.literal(v))).build();
    }
    private static String modeName(ThinkingMode mode) {
        return switch (mode) {
            case AUTO -> "s.autoThink";
            case DEFAULT -> "s.defaultThink";
            case DISABLED -> "s.disableThinking";
            case ENABLE_THINKING_FALSE -> "s.falseThinking";
            case EFFORT_NONE -> "s.noEffort";
            case CUSTOM -> "s.custom";
        };
    }
    private static void auth(ApiProvider p, String mode) {
        p.authMode = "s.noAuth".equals(mode) ? "none" : null;
        p.authHeader = ("Bearer".equals(mode) || p.authMode != null) ? "" : mode;
        p.authPrefix = p.authHeader.isEmpty() ? null : "";
    }
    private static String prefer(String current, ApiProvider provider, boolean selected) {
        if (provider == null) return current;
        String id = Integer.toString(provider.slot);
        return selected ? id : id.equals(current) ? "" : current;
    }
    private static boolean first(ApiProvider p, String value) {
        return p != null && p.slot > 0 && Integer.toString(p.slot).equals(value);
    }
    private static void edit(SettingsDraft d, YACLScreen parent, Subscriptions.Entry item) {
        var p = new SubscriptionEditor(item);
        var a = p.chat;
        var b = p.speech;
        var url = text("url", a.baseUrl, v -> a.baseUrl = v.trim());
        var key = secret(a, p::key);
        var chatModel = text("s.chatModel", a.model, v -> a.model = v.trim());
        var voiceModel = text("s.voiceModel", b.ttsModel, v -> b.ttsModel = v.trim());
        String header = "none".equals(a.authMode) ? "s.noAuth" : blank(a.authHeader) ? "Bearer" : a.authHeader;
        var authMode = cycle("s.auth", header, List.of("Bearer", "api-key", "x-api-key", "s.noAuth"), v -> auth(a, v));
        var modes = Arrays.stream(ThinkingMode.values()).filter(m -> m != ThinkingMode.CUSTOM || ThinkingMode.hasCustom(a)).toList();
        var thinking = cycle("s.thinking", modeName(ThinkingMode.of(a)), modes.stream().map(YaclServices::modeName).toList(),
                v -> a.thinkingMode = modes.stream().filter(m -> modeName(m).equals(v)).findFirst().orElseThrow());
        var in = toggle("s.preferIn", first(item.chat(), d.t.activeProvider), v -> {});
        var out = toggle("s.preferOut", first(item.chat(), d.t.outgoingProvider), v -> {});
        var voice = toggle("s.preferVoice", first(item.speech(), d.r.activeProvider), v -> {});
        Runnable back = () -> library(d, parent);
        var main = OptionGroup.createBuilder().name(label("s.subscription"))
                .option(text("s.title", a.title, v -> a.title = v.strip())).option(url).option(key).option(authMode)
                .option(note("s.subscription", label("s.sharedHint")))
                .option(note("s.options", label("s.preferHelp"))).build();
        var translator = OptionGroup.createBuilder().name(label("s.chatModel"))
                .option(chatModel).option(button(label("s.loadModels"), "s.optional", screen ->
                        models(screen, item, url, key, authMode, header, chatModel, false)))
                .option(thinking).option(toggle("s.chatSwitch", a.enabled, v -> a.enabled = v))
                .option(in).option(out).build();
        var reader = OptionGroup.createBuilder().name(label("s.voiceModel"))
                .option(voiceModel).option(button(label("s.loadModels"), "s.optional", screen ->
                        models(screen, item, url, key, authMode, header, voiceModel, true)))
                .option(text("voice", extra(b, "voice_name"), v -> extra(b, "voice_name", v)))
                .option(toggle("s.voiceSwitch", b.enabled, v -> b.enabled = v)).option(voice).build();
        var page = ConfigCategory.createBuilder().name(label(item.owner() == null ? "s.add" : "s.edit"))
                .group(main).group(translator).group(reader).build();
        var yacl = YetAnotherConfigLib.createBuilder().title(label("s.edit")).category(page).build();
        open(new YACLScreen(yacl, parent) {
            @Override public void onClose() { back.run(); }
            @Override public void finishOrSave() {
                if (!pendingChanges()) { onClose(); return; }
                // Read all controls on every attempt, including edits reverted after a validation error.
                for (var group : page.groups()) for (var o : group.options()) {
                    if (o == authMode && !o.changed()) {
                        var original = new SubscriptionEditor(item).chat;
                        a.authMode = original.authMode;
                        a.authHeader = original.authHeader;
                        a.authPrefix = original.authPrefix;
                    } else if (o == thinking && !o.changed()) {
                        a.thinkingMode = item.chat() == null ? null : item.chat().thinkingMode;
                    } else copyPending(o);
                }
                if ((in.pendingValue() || out.pendingValue()) && blank(a.model)
                        || voice.pendingValue() && blank(b.ttsModel)) { warn(this, "s.noModelName"); return; }
                String error = p.error();
                if (error != null) { warn(this, error); return; }
                var next = p.finish(d);
                try {
                    d.commitSubscription(item, next, prefer(d.t.activeProvider, next.chat(), in.pendingValue()),
                            prefer(d.t.outgoingProvider, next.chat(), out.pendingValue()),
                            prefer(d.r.activeProvider, next.speech(), voice.pendingValue()));
                    back.run();
                } catch (java.io.UncheckedIOException failure) { warn(this, "s.writeFail"); }
            }
        });
    }
    static <T> void copyPending(Option<T> o) {
        if (o instanceof ButtonOption || o.controller() instanceof LabelController) return;
        o.binding().setValue(o.pendingValue());
    }
    private static void models(YACLScreen screen, Subscriptions.Entry item, Option<String> url, Option<String> key,
                               Option<String> mode, String originalMode, Option<String> target, boolean speech) {
        var probe = new SubscriptionEditor(item);
        probe.chat.baseUrl = url.pendingValue().trim();
        probe.key(key.pendingValue());
        if (!originalMode.equals(mode.pendingValue())) auth(probe.chat, mode.pendingValue());
        if (probe.moved() && !probe.replaced && !blank(probe.chat.apiKey)) { warn(screen, "s.replaceKey"); return; }
        if (!ApiEndpoint.valid(probe.chat.baseUrl)) { warn(screen, "s.badUrl"); return; }
        if (blank(probe.chat.apiKey) && !"none".equals(probe.chat.authMode) && !ApiEndpoint.local(probe.chat.baseUrl)) {
            warn(screen, "s.noKey"); return;
        }
        var wait = YetAnotherConfigLib.createBuilder().title(label("s.loadModels")).category(
                ConfigCategory.createBuilder().name(label("s.loadModels")).option(note("s.loadModels", label("s.loading"))).build())
                .build().generateScreen(screen);
        open(wait);
        var mc = Minecraft.getInstance();
        CompletableFuture.supplyAsync(() -> ModelCatalog.fetch(probe.chat, speech)).thenAccept(result -> mc.execute(() -> {
            if (mc.screen != wait) return;
            var page = ConfigCategory.createBuilder().name(label("s.loadModels"));
            if (result.error() != null) {
                page.option(note("s.loadModels", label("s.unlisted")))
                        .option(button(label("s.retry"), "s.loadModels", s ->
                                models(screen, item, url, key, mode, originalMode, target, speech)));
            }
            for (String id : result.models()) page.option(button(Component.literal(id), "s.choose", s -> {
                target.requestSet(id);
                open(screen);
            }));
            open(YetAnotherConfigLib.createBuilder().title(label("s.loadModels")).category(page.build()).build().generateScreen(screen));
        }));
    }
}
