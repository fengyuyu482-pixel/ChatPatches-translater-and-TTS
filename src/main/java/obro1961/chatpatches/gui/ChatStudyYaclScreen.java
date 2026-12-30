package obro1961.chatpatches.gui;

import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import obro1961.chatpatches.chatlog.RecordConfig;
import obro1961.chatpatches.config.Config;
import obro1961.chatpatches.translate.ApiProvider;
import obro1961.chatpatches.translate.TranslateConfig;
import obro1961.chatpatches.tts.ReadAloudConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;


/** The four original categories, backed by the current paired settings store. */
public final class ChatStudyYaclScreen {
    private ChatStudyYaclScreen() {}

    public static Screen build(Screen parent) {
        SettingsDraft d = new SettingsDraft();
        YetAnotherConfigLib yacl = YetAnotherConfigLib.createBuilder()
                .title(tr("聊天补丁 · 详细配置"))
                .category(languageAndGuideCategory(d.t))
                .category(translateCategory(d))
                .category(readAloudCategory(d))
                .category(chatAndHistoryCategory(d.display, d.history))
                .build();
        return new YACLScreen(yacl, parent) {
            private final java.util.Set<Option<?>> edited = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            @Override public void finishOrSave() {
                if (!pendingChanges()) { onClose(); return; }
                // Validate against a detached draft. Keep every pending value editable on failure.
                config.categories().forEach(c -> c.groups().forEach(group ->
                        group.options().forEach(o -> {
                            if (o.changed()) edited.add(o);
                            if (edited.contains(o)) YaclServices.copyPending(o);
                        })));
                try {
                    new java.text.SimpleDateFormat(d.display.timeDate);
                } catch (IllegalArgumentException badFormat) {
                    setSaveButtonMessage(YaclServices.label("s.badTime"), YaclServices.label("timeFormat"));
                    return;
                }
                for (var rows : List.of(d.translations, d.voices)) for (ApiProvider p : rows) {
                    if (d.needsNewKey(p)) {
                        setSaveButtonMessage(YaclServices.label("s.replaceKey"), Component.literal(p.displayTitle()));
                        return;
                    }
                }
                try { d.save(); }
                catch (java.io.UncheckedIOException failure) {
                    setSaveButtonMessage(YaclServices.label("s.writeFail"), YaclServices.label("s.writeFail"));
                    return;
                }
                int index = tabNavigationBar.getTabs().indexOf(tabManager.getCurrentTab());
                var fresh = (YACLScreen) build(parent);
                minecraft.setScreen(fresh);
                fresh.tabNavigationBar.selectTab(Math.max(0, index), false);
            }
        };
    }

    private static String joinWords(List<String> list) {
        return list == null || list.isEmpty() ? "" : String.join(", ", list);
    }

    private static List<String> splitCommandPatterns(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isBlank()) return out;
        for (String part : raw.split("[,，]+")) {
            String s = part.trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
            if (s.startsWith("/")) s = s.substring(1).trim();
            if (!s.isEmpty() && !out.contains(s)) {
                out.add(s);
            }
        }
        return out;
    }

    // ------------------------------------------------------------ 语言与指南

    private static ConfigCategory languageAndGuideCategory(TranslateConfig t) {
        return ConfigCategory.createBuilder()
                .name(tr("语言与指南"))
                .group(OptionGroup.createBuilder()
                        .name(tr("语言设置与同步"))
                        .option(bool("同步设置语言", "开启后，保存时自动将 Minecraft 设置语言切换为这里的源/母语（以出站源语言/入站目标语言为准）", false,
                                () -> "sync_mc".equals(t.languageSyncMode),
                                v -> t.languageSyncMode = v ? "sync_mc" : "off"))
                        .option(lang("入站源语言", "别人说的话本来是什么语言。支持语言：英语/English、简体中文/中文、日语/日本語、韩语/한국어、俄语、西班牙语、法语、德语、葡萄牙语、意大利语、越南语、泰语、阿拉伯语、土耳其语、印尼语；也可填「自动检测」", t.sourceLanguage, true,
                                () -> t.sourceLanguage, v -> t.sourceLanguage = v))
                        .option(lang("入站目标语言", "翻译成什么语言。支持语言：英语/English、简体中文/中文、日语/日本語、韩语/한국어、俄语、西班牙语、法语、德语、葡萄牙语、意大利语、越南语、泰语、阿拉伯语、土耳其语、印尼语（不能填自动检测）", t.targetLanguage, false,
                                () -> t.targetLanguage, v -> t.targetLanguage = v))
                        .option(lang("出站源语言", "我打的话是什么语言。支持语言：英语/English、简体中文/中文、日语/日本語、韩语/한국어、俄语、西班牙语、法语、德语、葡萄牙语、意大利语、越南语、泰语、阿拉伯语、土耳其语、印尼语", t.outgoingSourceLanguage, false,
                                () -> t.outgoingSourceLanguage, v -> t.outgoingSourceLanguage = v))
                        .option(lang("出站目标语言", "翻成对方语言。支持语言：英语/English、简体中文/中文、日语/日本語、韩语/한국어、俄语、西班牙语、法语、德语、葡萄牙语、意大利语、越南语、泰语、阿拉伯语、土耳其语、印尼语", t.outgoingTargetLanguage, false,
                                () -> t.outgoingTargetLanguage, v -> t.outgoingTargetLanguage = v))
                        .build())
                .group(OptionGroup.createBuilder()
                        .name(tr("使用教程与指引"))
                        .option(YaclServices.note("group.guide", YaclServices.label("guide.start")))
                        .build())
                .build();
    }

    // ------------------------------------------------------------ 翻译

    private static ConfigCategory translateCategory(SettingsDraft d) {
        TranslateConfig t = d.t;
        return ConfigCategory.createBuilder()
                .name(tr("翻译"))
                .group(OptionGroup.createBuilder()
                        .name(tr("总开关"))
                        .option(bool("启用翻译", "总开关；关掉后自动翻译与出站翻译都不生效", true,
                                () -> t.enabled, v -> t.enabled = v))
                        .option(bool("自动翻译", "收到消息自动翻译", true,
                                () -> t.autoEnabled && !t.translateOnClick, v -> { t.autoEnabled = v; t.translateOnClick = false; }))
                        .build())
                .group(OptionGroup.createBuilder()
                        .name(tr("入站翻译（别人说的话）"))
                        .option(bool("翻译系统消息", "服务器公告等系统消息也翻译", false,
                                () -> t.translateSystemMessages, v -> t.translateSystemMessages = v))
                        .option(bool("翻译自己说的话", "默认关：自己打的字不必再翻。打开后连服务器回显给你的那条也翻 —— 注意出站已经翻过一次，可能出现往返失真", false,
                                () -> t.translateOwnMessages, v -> t.translateOwnMessages = v))
                        .build())
                .group(OptionGroup.createBuilder()
                        .name(tr("出站翻译（我发的消息）"))
                        .option(bool("出站翻译", "自己发的话自动翻成对方语言", true,
                                () -> t.translateOutgoing, v -> t.translateOutgoing = v))
                        .option(bool("发送前回车预览", "开启后首次按 Enter 在输入框上方预览译文，再按 Enter 发送（Esc 取消）", false,
                                () -> t.outgoingPreview, v -> t.outgoingPreview = v))
                        .option(str("出站命令", "需要翻译正文的命令（逗号分隔，不含 /）。不带 * 整段翻译，带 * 跳过第 1 个参数（如玩家名）再翻正文",
                                "g, gc, global, l, lc, local, ch, channel, r, reply, msg *, tell *, w *, whisper *",
                                () -> joinWords(t.channelCommands),
                                v -> t.channelCommands = splitCommandPatterns(v)))
                        .build())
                .group(glossaryGroup(t))
                .group(YaclServices.online(d, false))
                .group(OptionGroup.createBuilder()
                        .name(tr("免费 API"))
                        .option(bool("启用免费 API", "关掉后所有免费源全部不参与", true,
                                () -> t.freeApiEnabled, v -> t.freeApiEnabled = v))
                        .build())
                .groups(YaclServices.localGroups(d, false))
                .group(OptionGroup.createBuilder()
                        .name(tr("限流与健康诊断"))
                        .option(integer("超时 (ms)", "单次翻译超时", 4000, 1000, 60000, 500,
                                () -> t.timeoutMs, v -> t.timeoutMs = v))
                        .option(integer("429 退避起点 (ms)", "被限流后的第一次等待", t.rateLimitBackoffMs, 1000, 60000, 1000,
                                () -> t.rateLimitBackoffMs, v -> t.rateLimitBackoffMs = v))
                        .option(integer("429 退避上限 (ms)", "退避最长等待", t.rateLimitBackoffMaxMs, 30000, 300000, 5000,
                                () -> t.rateLimitBackoffMaxMs, v -> t.rateLimitBackoffMaxMs = v))
                        .option(YaclServices.note("group.rateLimitHealth", Component.literal(obro1961.chatpatches.translate.TranslationManager.healthSummary())))
                        .option(ButtonOption.createBuilder()
                                .name(tr("重置熔断状态"))
                                .description(OptionDescription.of(tr("立刻清除所有翻译源的熔断与 429 冷却状态")))
                                .action((scr, opt) -> { obro1961.chatpatches.translate.TranslationManager.resetCircuitBreakers(); })
                                .build())
                        .collapsed(true)
                        .build())
                .build();
    }
    private static OptionGroup glossaryGroup(TranslateConfig t) {
        var b = OptionGroup.createBuilder().name(tr("术语表（通用 + 服务器包）")).collapsed(true);
        for (obro1961.chatpatches.translate.GlossaryPack.PackInfo pack : obro1961.chatpatches.translate.Glossary.listPacks()) {
            String fn = pack.fileName();
            b.option(Option.<Boolean>createBuilder()
                    .name(Component.literal(fn))
                    .description(OptionDescription.of(Component.translatable("chatstudy.ui.desc.glossaryPack", fn, pack.entryCount())))
                    .binding(true,
                            () -> !t.disabledGlossaries.contains(fn),
                            v -> { t.disabledGlossaries.remove(fn); if (!v) t.disabledGlossaries.add(fn); })
                    .controller(TickBoxControllerBuilder::create)
                    .build());
        }
        b.option(ButtonOption.createBuilder()
                .name(tr("打开术语表文件夹"))
                .description(OptionDescription.of(tr("把别人分享的 .json 术语包放进这里即可生效")))
                .action((scr, opt) -> net.minecraft.util.Util.getPlatform().openPath(obro1961.chatpatches.translate.Glossary.dir()))
                .build());
        b.option(ButtonOption.createBuilder()
                .name(tr("重载术语表"))
                .description(OptionDescription.of(tr("立刻重新读取 glossary/ 文件夹中的所有启用包")))
                .action((scr, opt) -> { obro1961.chatpatches.translate.Glossary.load(); })
                .build());
        return b.build();
    }

    private static ConfigCategory readAloudCategory(SettingsDraft d) {
        ReadAloudConfig r = d.r;
        return ConfigCategory.createBuilder()
                .name(tr("朗读"))
                .group(OptionGroup.createBuilder()
                        .name(tr("基础"))
                        .option(bool("启用朗读", "TTS 总开关；关掉后右键「朗读这条」仍可用", true,
                                () -> r.enabled, v -> r.enabled = v))
                        .option(bool("读原文", "朗读原消息（名字 + 原文）", true,
                                () -> r.readOriginal, v -> r.readOriginal = v))
                        .option(bool("读译文", "在原文之后朗读译文", false,
                                () -> r.readTranslation, v -> r.readTranslation = v))
                        .option(bool("读自己的消息", "自己发的也朗读", true,
                                () -> r.speakOwnMessages, v -> r.speakOwnMessages = v))
                        .option(bool("读系统消息", "服务器公告等系统消息也朗读", false,
                                () -> r.speakSystemMessages, v -> r.speakSystemMessages = v))
                        .build())
                .group(OptionGroup.createBuilder()
                        .name(tr("参数"))
                        .option(integer("最短长度", "太短的消息不朗读", r.minLength, 1, 50, 1,
                                () -> r.minLength, v -> r.minLength = v))
                        .option(integer("最长长度", "超长消息截断", r.maxLength, 50, 1000, 10,
                                () -> r.maxLength, v -> r.maxLength = v))
                        .option(flt("音量", "朗读音量", r.volume, 0f, 1f, 0.05f,
                                () -> r.volume, v -> r.volume = v))
                        .option(integer("超时 (ms)", "单次合成超时", r.timeoutMs, 5000, 60000, 1000,
                                () -> r.timeoutMs, v -> r.timeoutMs = v))
                        .option(integerKey("chatstudy.ui.opt.maxQueueSeconds", "自动朗读最长等待（秒）",
                                "chatstudy.ui.desc.maxQueueSeconds", "超时跳过旧消息，0 表示不限。手动朗读不受影响。",
                                8, 0, 60, 1, () -> r.maxQueueSeconds, v -> r.maxQueueSeconds = v))
                        .option(integer("缓存条数", "0 = 不缓存", r.cacheSize, 0, 256, 8,
                                () -> r.cacheSize, v -> r.cacheSize = v))
                        .build())
                .group(YaclServices.online(d, true))
                .groups(YaclServices.localGroups(d, true))
                .build();
    }

    // ------------------------------------------------------------ 聊天与记录

    private static ConfigCategory chatAndHistoryCategory(Config c, RecordConfig rec) {
        Option<Integer> gearX = integerKey("text.chatpatches.gearOffsetX", "设置按钮 X 偏移", "text.chatpatches.desc.gearOffsetX", "相对聊天栏右下角：正=右，负=左", 0, -240, 240, 1,
                () -> c.gearOffsetX, v -> c.gearOffsetX = v);
        Option<Integer> gearY = integerKey("text.chatpatches.gearOffsetY", "设置按钮 Y 偏移", "text.chatpatches.desc.gearOffsetY", "相对聊天栏右下角：正=上，负=下", 0, -240, 240, 1,
                () -> c.gearOffsetY, v -> c.gearOffsetY = v);

        return ConfigCategory.createBuilder()
                .name(tr("聊天与记录"))
                .group(OptionGroup.createBuilder()
                        .name(tr("右键菜单"))
                        .option(bool("启用右键菜单", "左键点消息弹出菜单", true,
                                () -> c.contextMenu, v -> c.contextMenu = v))
                        .option(bool("删除前警告", "删除消息前弹确认框", true,
                                () -> c.contextDeletionWarning, v -> c.contextDeletionWarning = v))
                        .option(bool("删除音效", "删除时的呲啦声", true,
                                () -> c.contextDeletionSizzle, v -> c.contextDeletionSizzle = v))
                        .option(str("回复格式", "回复按钮生成的命令，$ 是占位符", "/msg $ ",
                                () -> c.contextReplyFormat, v -> c.contextReplyFormat = v))
                        .build())
                .group(OptionGroup.createBuilder()
                        .name(tr("聊天栏外观"))
                        .option(bool("时间戳", "消息前显示时间", c.time, () -> c.time, v -> c.time = v))
                        .option(str("时间格式", "HH:mm:ss", c.timeDate, () -> c.timeDate, v -> c.timeDate = v))
                        .option(bool("消息计数", "显示第几条消息", c.counter, () -> c.counter, v -> c.counter = v))
                        .option(bool("显示名字", "消息前显示玩家名", c.name, () -> c.name, v -> c.name = v))
                        .option(integer("聊天宽度", "0 = 默认", c.chatWidth, 0, 600, 10, () -> c.chatWidth, v -> c.chatWidth = v))
                        .option(integer("聊天高度", "0 = 默认", c.chatHeight, 0, 600, 10, () -> c.chatHeight, v -> c.chatHeight = v))
                        .option(integer("最大消息数", "0 = 默认", c.chatMaxMessages, 0, 32767, 1,
                                () -> c.chatMaxMessages, v -> c.chatMaxMessages = v))
                        .collapsed(true)
                        .build())
                .group(OptionGroup.createBuilder()
                        .name(tr("聊天搜索"))
                        .option(bool("启用搜索", "聊天搜索框", c.search, () -> c.search, v -> c.search = v))
                        .option(bool("区分大小写", "搜索匹配区分大小写", c.caseSensitive,
                                () -> c.caseSensitive, v -> c.caseSensitive = v))
                        .option(bool("正则搜索", "把输入当作正则表达式", c.regex,
                                () -> c.regex, v -> c.regex = v))
                        .option(bool("空搜索显示全部", "关键字为空时显示全部消息", c.searchEmptyShowsFullChat,
                                () -> c.searchEmptyShowsFullChat, v -> c.searchEmptyShowsFullChat = v))
                        .collapsed(true)
                        .build())
                .group(OptionGroup.createBuilder()
                        .name(trKey("text.chatpatches.group.buttonPosition", "按钮位置"))
                        .option(gearX).option(gearY)
                        .collapsed(true)
                        .build())
                .group(OptionGroup.createBuilder()
                        .name(tr("历史聊天记录"))
                        .option(integer("历史加载上限", "重进游戏后最多把多少条旧消息加载回聊天栏", rec.restoreLimit, 100, 10000, 100,
                                () -> rec.restoreLimit, v -> rec.restoreLimit = v))
                        .option(integer("历史加载天数", "往前加载最近几天的聊天记录", rec.restoreDays, 1, 30, 1,
                                () -> rec.restoreDays, v -> rec.restoreDays = v))
                        .option(bool("每次启动只加载一次", "避免切换世界或重连时重复灌回旧消息", rec.restoreOncePerLaunch,
                                () -> rec.restoreOncePerLaunch, v -> rec.restoreOncePerLaunch = v))
                        .option(bool("历史分界", "在加载出的旧消息上下显示分割线", rec.historyBoundary.enabled,
                                () -> rec.historyBoundary.enabled, v -> rec.historyBoundary.enabled = v))
                        .option(str("分界起始文本", "{date} 会替换成日期", rec.historyBoundary.startFormat,
                                () -> rec.historyBoundary.startFormat, v -> rec.historyBoundary.startFormat = v))
                        .option(str("分界结束文本", "历史记录结束行", rec.historyBoundary.endText,
                                () -> rec.historyBoundary.endText, v -> rec.historyBoundary.endText = v))
                        .collapsed(true)
                        .build())
                .build();
    }
    private static Option<Boolean> bool(String name, String desc, boolean def, Supplier<Boolean> get, Consumer<Boolean> set) {
        return Option.<Boolean>createBuilder()
                .name(tr(name))
                .description(OptionDescription.of(tr(desc)))
                .binding(def, get, set)
                .controller(o -> BooleanControllerBuilder.create(o).coloured(true)
                        .formatValue(state -> trKey(
                                state ? "text.chatpatches.on" : "text.chatpatches.off",
                                state ? "开" : "关")))
                .build();
    }

    private static Option<Integer> integerKey(String key, String fallback, String descKey, String descFallback,
                                               int def, int min, int max, int step,
                                               Supplier<Integer> get, Consumer<Integer> set) {
        return Option.<Integer>createBuilder()
                .name(trKey(key, fallback))
                .description(OptionDescription.of(trKey(descKey, descFallback)))
                .binding(def, get, set)
                .controller(o -> IntegerSliderControllerBuilder.create(o).range(min, max).step(step))
                .build();
    }
    private static Option<Integer> integer(String name, String desc, int def, int min, int max, int step, Supplier<Integer> get, Consumer<Integer> set) {
        return Option.<Integer>createBuilder()
                .name(tr(name))
                .description(OptionDescription.of(tr(desc)))
                .binding(def, get, set)
                .controller(o -> IntegerSliderControllerBuilder.create(o).range(min, max).step(step))
                .build();
    }

    private static Option<Float> flt(String name, String desc, float def, float min, float max, float step, Supplier<Float> get, Consumer<Float> set) {
        return Option.<Float>createBuilder()
                .name(tr(name))
                .description(OptionDescription.of(tr(desc)))
                .binding(def, get, set)
                .controller(o -> FloatSliderControllerBuilder.create(o).range(min, max).step(step))
                .build();
    }
    /** 稳定翻译 key；缺失时由 Minecraft 自动回退到 en_us.json。 */
    private static Component trKey(String key, String zhFallback) {
        return Component.translatable(key);
    }
    /**
     * <b>中文文案 → 规范 key 的映射表。</b>
     *
     * <h2>为什么需要它</h2>
     * <p>这套界面最早是把<b>中文原文当 key</b> 用的（{@code Component.translatable("翻译")}）。
     * 那样能跑，但<b>没法做多语言</b>：
     * <pre>
     *   代码:  tr("翻译")
     *   语言文件: "翻译": "Translation"
     *   问题: 德语文件里写 "翻译": "Übersetzung" 的含义是什么？译者看不懂 key。
     *        而且 key 里带中文，任何基于 ASCII 的工具链都会出岔子。
     * </pre>
     *
     * <h2>现在怎么做</h2>
     * <p>调用点<b>一个字都不用改</b>（继续写人们看得懂的中文），
     * 但 {@link #tr(String)} 会先查这张表转成规范 key：
     * <pre>
     *   tr("翻译")  →  "chatstudy.ui.tab.translate"
     *                   ↓ 语言文件里按 locale 找
     *                  en: Translation / de: Übersetzung / ja: 翻訳
     * </pre>
     *
     * <p>表里没有的（新加的文案还没登记）→ <b>原样当中文 key 用</b>，
     * 至少不会显示成一串 {@code chatstudy.ui.xxx}。
     */
    private static final Map<String, String> KEY_MAP = Map.ofEntries(
            // ---- 顶层 ----
            Map.entry("聊天补丁 · 详细配置", "chatstudy.ui.title"),
            // ---- 分组名 ----
            Map.entry("翻译", "chatstudy.ui.tab.translate"),
            Map.entry("朗读", "chatstudy.ui.tab.tts"),
            Map.entry("基础", "chatstudy.ui.group.basic"),
            Map.entry("高级", "chatstudy.ui.group.advanced"),
            Map.entry("参数", "chatstudy.ui.group.params"),
            Map.entry("在线翻译", "chatstudy.ui.group.online"),
            Map.entry("本地翻译", "chatstudy.ui.group.local"),
            Map.entry("混元专属（Hy-MT2）", "chatstudy.ui.group.hunyuan"),
            Map.entry("免费 API", "chatstudy.ui.group.freeApi"),
            Map.entry("在线朗读（OpenAI 兼容）", "chatstudy.ui.group.onlineTts"),
            Map.entry("系统语音", "chatstudy.ui.group.systemVoice"),
            Map.entry("GPT-SoVITS", "chatstudy.ui.group.sovits"),
            Map.entry("Piper", "chatstudy.ui.group.piper"),
            Map.entry("Kokoro", "chatstudy.ui.group.kokoro"),
            // ---- 选项名 ----
            Map.entry("启用翻译", "chatstudy.ui.opt.enableTranslate"),
            Map.entry("自动翻译", "chatstudy.ui.opt.autoTranslate"),
            Map.entry("入站源语言", "chatstudy.ui.opt.inSource"),
            Map.entry("入站目标语言", "chatstudy.ui.opt.inTarget"),
            Map.entry("翻译系统消息", "chatstudy.ui.opt.translateSystem"),
            Map.entry("翻译自己说的话", "chatstudy.ui.opt.translateOwn"),
            Map.entry("出站翻译", "chatstudy.ui.opt.outgoing"),
            Map.entry("出站源语言", "chatstudy.ui.opt.outSource"),
            Map.entry("出站目标语言", "chatstudy.ui.opt.outTarget"),
            Map.entry("启用在线翻译", "chatstudy.ui.opt.enableOnline"),
            Map.entry("启用本地翻译", "chatstudy.ui.opt.enableLocal"),
            Map.entry("启用混元", "chatstudy.ui.opt.enableHunyuan"),
            Map.entry("启用免费 API", "chatstudy.ui.opt.enableFreeApi"),
            Map.entry("模型名", "chatstudy.ui.opt.model"),
            Map.entry("地址", "chatstudy.ui.opt.url"),
            Map.entry("音色", "chatstudy.ui.opt.voice"),
            Map.entry("超时 (ms)", "chatstudy.ui.opt.timeout"),
            Map.entry("退避最长等待", "chatstudy.ui.opt.backoffMax"),
            Map.entry("启用系统语音", "chatstudy.ui.opt.enableSystemVoice"),
            Map.entry("朗读音量", "chatstudy.ui.opt.volume"),
            Map.entry("太短的消息不朗读", "chatstudy.ui.opt.skipShort"),
            Map.entry("读原文", "chatstudy.ui.opt.readOriginal"),
            Map.entry("读系统消息", "chatstudy.ui.opt.readSystem"),
            Map.entry("自己发的也朗读", "chatstudy.ui.opt.readOwn"),
            Map.entry("启用右键菜单", "chatstudy.ui.opt.enableMenu"),
            Map.entry("消息前显示玩家名", "chatstudy.ui.opt.showName"),
            Map.entry("时间格式", "chatstudy.ui.opt.timeFormat"),
            Map.entry("最大消息数", "chatstudy.ui.opt.maxMessages"),
            Map.entry("缓存条数", "chatstudy.ui.opt.cacheSize"),
            Map.entry("恢复天数", "chatstudy.ui.opt.restoreDays"),
            Map.entry("每次启动只恢复一次", "chatstudy.ui.opt.restoreOnce"),
            Map.entry("搜索语言", "chatstudy.ui.opt.searchLang"),
            // ---- 值 ----
            Map.entry("开", "chatstudy.ui.val.on"),
            Map.entry("关", "chatstudy.ui.val.off"),
            Map.entry("自动", "chatstudy.ui.val.auto"),
            Map.entry("自填", "chatstudy.ui.val.custom"),
            Map.entry("默认 bilibili", "chatstudy.ui.val.defaultBili"),
            Map.entry("留空 = 不使用", "chatstudy.ui.val.emptyUnused"),
            Map.entry("留空 = 自动", "chatstudy.ui.val.emptyAuto"),
            Map.entry("留空 = 自动（服务端 /health）", "chatstudy.ui.val.emptyHealth")
    );

    /**
     * 其余文案的映射 —— <b>选项名与说明文本</b>。
     *
     * <p>数量大（102 条），{@code Map.ofEntries} 塞一起太长，单独一张表，
     * 和 {@link #KEY_MAP} 合并查询。表内顺序无所谓。
     */
    private static final Map<String, String> KEY_MAP_MORE = buildMoreKeys();

    private static Map<String, String> buildMoreKeys() {
        Map<String, String> m = new java.util.LinkedHashMap<>();
        // ==================== 选项名（续） ====================
        m.put("429 退避上限 (ms)", "chatstudy.ui.opt.backoffCap");
        m.put("429 退避起点 (ms)", "chatstudy.ui.opt.backoffBase");
        m.put("API Key", "chatstudy.ui.opt.apiKey");
        m.put("URL", "chatstudy.ui.opt.urlFull");
        m.put("免费API 1 名字", "chatstudy.ui.opt.free1Name");
        m.put("免费API 1 地址", "chatstudy.ui.opt.free1Url");
        m.put("免费API 2 名字", "chatstudy.ui.opt.free2Name");
        m.put("免费API 2 地址", "chatstudy.ui.opt.free2Url");
        m.put("免费API 3 名字", "chatstudy.ui.opt.free3Name");
        m.put("免费API 3 地址", "chatstudy.ui.opt.free3Url");
        m.put("分界结束文本", "chatstudy.ui.opt.boundaryEnd");
        m.put("分界起始文本", "chatstudy.ui.opt.boundaryStart");
        m.put("删除前警告", "chatstudy.ui.opt.deleteWarn");
        m.put("删除音效", "chatstudy.ui.opt.deleteSound");
        m.put("区分大小写", "chatstudy.ui.opt.caseSensitive");
        m.put("历史分界", "chatstudy.ui.opt.historyBoundary");
        m.put("参考文本", "chatstudy.ui.opt.refText");
        m.put("参考音频", "chatstudy.ui.opt.refAudio");
        m.put("启用 GPT-SoVITS", "chatstudy.ui.opt.enableSovits");
        m.put("启用 Kokoro", "chatstudy.ui.opt.enableKokoro");
        m.put("启用 Piper", "chatstudy.ui.opt.enablePiper");
        m.put("启用在线朗读", "chatstudy.ui.opt.enableOnlineTts");
        m.put("启用搜索", "chatstudy.ui.opt.enableSearch");
        m.put("启用朗读", "chatstudy.ui.opt.enableTts");
        m.put("回复格式", "chatstudy.ui.opt.replyFormat");
        m.put("恢复上限", "chatstudy.ui.opt.restoreLimit");
        m.put("时间戳", "chatstudy.ui.opt.timestamp");
        m.put("显示名字", "chatstudy.ui.opt.showNameFull");
        m.put("最短长度", "chatstudy.ui.opt.minLength");
        m.put("最长长度", "chatstudy.ui.opt.maxLength");
        m.put("正则搜索", "chatstudy.ui.opt.regexSearch");
        m.put("消息计数", "chatstudy.ui.opt.counter");
        m.put("空搜索显示全部", "chatstudy.ui.opt.emptySearchAll");
        m.put("聊天宽度", "chatstudy.ui.opt.chatWidth");
        m.put("聊天高度", "chatstudy.ui.opt.chatHeight");
        m.put("读自己的消息", "chatstudy.ui.opt.readOwnFull");
        m.put("读译文", "chatstudy.ui.opt.readTranslation");
        m.put("音量", "chatstudy.ui.opt.volumeFull");
        // ==================== 说明文本 ====================
        m.put("0 = 不缓存", "chatstudy.ui.desc.danijof");
        m.put("0 = 默认", "chatstudy.ui.desc.dn9mo3j");
        m.put("GPT-SoVITS 声音克隆 TTS：支持中文/日语/英语/韩语/粤语。项目：https://github.com/RVC-Boss/GPT-SoVITS （api.py 默认端口 9880）", "chatstudy.ui.desc.d867gfm");
        m.put("HH:mm:ss", "chatstudy.ui.desc.dzv2ohs");
        m.put("Kokoro 是轻量开源 TTS：支持英语/中文/日语/西班牙语/法语等。服务端：https://github.com/remsky/Kokoro-FastAPI （默认端口 8880，若用其它端口请改地址）", "chatstudy.ui.desc.dsr4ksq");
        m.put("OpenAI 兼容地址", "chatstudy.ui.desc.d24oc7v");
        m.put("Piper 是离线神经网络 TTS，支持中/英/俄/西/法/德等 30+ 语言。走 piper_server.py 的 HTTP 接口", "chatstudy.ui.desc.d12no8uf");
        m.put("TTS 总开关；关掉后右键「朗读这条」仍可用", "chatstudy.ui.desc.dijbpq0");
        m.put("Windows 自带 TTS", "chatstudy.ui.desc.d3806mk");
        m.put("bilibili 接口地址", "chatstudy.ui.desc.d300lty");
        m.put("https://api.openai.com/v1 或本地兼容服务", "chatstudy.ui.desc.ddhuxil");
        m.put("mymemory GET 地址（含 {text} 占位）", "chatstudy.ui.desc.d6hiy01");
        m.put("piper_server.py 的服务地址。示例：http://127.0.0.1:8100", "chatstudy.ui.desc.dmis24g");
        m.put("{date} 会替换成日期", "chatstudy.ui.desc.dqpsqzd");
        m.put("任意 OpenAI 兼容的云服务：DeepSeek（https://platform.deepseek.com ，模型 deepseek-chat）、硅基流动、各类中转站；地址通常以 /v1 结尾", "chatstudy.ui.desc.dsd331b");
        m.put("任意 OpenAI 兼容的本地模型：Ollama（https://ollama.com ，默认 11434）、LM Studio（1234）、vLLM（8000）。能翻哪些语言取决于你装的模型", "chatstudy.ui.desc.dwyzaav");
        m.put("例如 deepseek-chat", "chatstudy.ui.desc.d19ikwt4");
        m.put("例如 http://127.0.0.1:11434/v1", "chatstudy.ui.desc.drxc2wr");
        m.put("例如 http://127.0.0.1:9880", "chatstudy.ui.desc.dyyyyf1");
        m.put("例如 tts-1 / kokoro；留空 = kokoro", "chatstudy.ui.desc.dgdfv5g");
        m.put("关掉后 bilibili / mymemory / 免费槽 全部不参与", "chatstudy.ui.desc.d1s2q293");
        m.put("关键字为空时显示全部消息", "chatstudy.ui.desc.d1q22upp");
        m.put("关闭 = 不用这一栏", "chatstudy.ui.desc.drda6g4");
        m.put("删除时的呲啦声", "chatstudy.ui.desc.d1m2lune");
        m.put("删除消息前弹确认框", "chatstudy.ui.desc.dpxa7y1");
        m.put("别人说的话本来是什么语言。支持语言：英语/English、简体中文/中文、日语/日本語、韩语/한국어、俄语、西班牙语、法语、德语、葡萄牙语、意大利语、越南语、泰语、阿拉伯语、土耳其语、印尼语；也可填「自动检测」", "chatstudy.ui.desc.dt2l2go");
        m.put("单次合成超时", "chatstudy.ui.desc.dhxilj9");
        m.put("历史记录结束行", "chatstudy.ui.desc.dvsscbz");
        m.put("参考音频里那句话，可留空", "chatstudy.ui.desc.db6w5hu");
        m.put("回复按钮生成的命令，$ 是占位符", "chatstudy.ui.desc.d2uu73g");
        m.put("在原文之后朗读译文", "chatstudy.ui.desc.d6yaka5");
        m.put("左键点消息弹出菜单", "chatstudy.ui.desc.d9ube2a");
        m.put("往前恢复几天", "chatstudy.ui.desc.d1bnf8w1");
        m.put("总开关；关掉后自动翻译与出站翻译都不生效", "chatstudy.ui.desc.dn86kot");
        m.put("我打的话是什么语言。支持语言：英语/English、简体中文/中文、日语/日本語、韩语/한국어、俄语、西班牙语、法语、德语、葡萄牙语、意大利语、越南语、泰语、阿拉伯语、土耳其语、印尼语", "chatstudy.ui.desc.d1yz6cro");
        m.put("把输入当作正则表达式", "chatstudy.ui.desc.dxebpy6");
        m.put("搜索匹配区分大小写", "chatstudy.ui.desc.d1kih07f");
        m.put("收到消息自动翻译", "chatstudy.ui.desc.d1pklyl1");
        m.put("明文保存", "chatstudy.ui.desc.ddanj10");
        m.put("明文保存，本地服务可空", "chatstudy.ui.desc.d1jnapaz");
        m.put("显示/隐藏分界行", "chatstudy.ui.desc.d11c60yc");
        m.put("显示第几条消息", "chatstudy.ui.desc.do7borc");
        m.put("最多恢复多少条", "chatstudy.ui.desc.daf5isl");
        m.put("服务器公告等系统消息也朗读", "chatstudy.ui.desc.dryrif5");
        m.put("服务器公告等系统消息也翻译", "chatstudy.ui.desc.dryvqsz");
        m.put("服务器本地 wav 绝对路径（必填）", "chatstudy.ui.desc.d13vc62w");
        m.put("服务端已加载的模型名，可访问 地址/health 查看。示例：zh_CN-huayan-medium", "chatstudy.ui.desc.dzitbgy");
        m.put("朗读原消息（名字 + 原文）", "chatstudy.ui.desc.d1nr1djw");
        m.put("本地模型名，例如 qwen2.5:7b", "chatstudy.ui.desc.dexznyv");
        m.put("消息前显示时间", "chatstudy.ui.desc.dsxeo5c");
        m.put("混元 Hy-MT2 是腾讯的翻译专用小模型（1.8B，Q4 约 1GB），只做翻译、不做朗读。模型：https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF （国内可用 https://hf-mirror.com）", "chatstudy.ui.desc.d1jtln57");
        m.put("留空 = 按语言自动取（/health）", "chatstudy.ui.desc.dw3eako");
        m.put("翻成对方语言。支持语言：英语/English、简体中文/中文、日语/日本語、韩语/한국어、俄语、西班牙语、法语、德语、葡萄牙语、意大利语、越南语、泰语、阿拉伯语、土耳其语、印尼语", "chatstudy.ui.desc.de9qo7f");
        m.put("翻译成什么语言。支持语言：英语/English、简体中文/中文、日语/日本語、韩语/한국어、俄语、西班牙语、法语、德语、葡萄牙语、意大利语、越南语、泰语、阿拉伯语、土耳其语、印尼语（不能填自动检测）", "chatstudy.ui.desc.dhlkytr");
        m.put("聊天搜索框", "chatstudy.ui.desc.dg26rcx");
        m.put("自己发的话自动翻成对方语言", "chatstudy.ui.desc.dna5sqx");
        m.put("被限流后的第一次等待", "chatstudy.ui.desc.dxsjhcn");
        m.put("超长消息截断", "chatstudy.ui.desc.d1tj86mc");
        m.put("避免重复灌回", "chatstudy.ui.desc.dm5vzj4");
        m.put("默认 Hy-MT2-1.8B", "chatstudy.ui.desc.d1eco3wx");
        m.put("默认 http://127.0.0.1:8090/v1", "chatstudy.ui.desc.d10k0w0");
        m.put("默认 http://127.0.0.1:8101", "chatstudy.ui.desc.dm88pn9");
        m.put("默认 mymemory", "chatstudy.ui.desc.d1bdrn9d");
        m.put("默认关：自己打的字不必再翻。打开后连服务器回显给你的那条也翻 —— 注意出站已经翻过一次，可能出现往返失真", "chatstudy.ui.desc.dm926lu");


        // ---- 最后补齐的分组名 ----
        m.put("右键菜单", "chatstudy.ui.group.contextMenu");
        m.put("开发者", "chatstudy.ui.group.developer");
        m.put("搜索", "chatstudy.ui.group.search");
        m.put("显示", "chatstudy.ui.group.display");
        m.put("记录与恢复", "chatstudy.ui.group.record");
        // ---- 重构分类与新增选项 ----
        m.put("翻译引擎", "chatstudy.ui.tab.translateEngines");
        m.put("聊天与记录", "chatstudy.ui.tab.chatAndHistory");
        m.put("总开关与语言同步", "chatstudy.ui.group.generalSync");
        m.put("入站翻译（别人说的话）", "chatstudy.ui.group.inbound");
        m.put("出站翻译（我发的消息）", "chatstudy.ui.group.outbound");
        m.put("术语表（通用 + 服务器包）", "chatstudy.ui.group.glossary");
        m.put("自定义免费槽位", "chatstudy.ui.group.customFree");
        m.put("限流与健康诊断", "chatstudy.ui.group.rateLimitHealth");
        m.put("聊天栏外观", "chatstudy.ui.group.chatAppearance");
        m.put("聊天搜索", "chatstudy.ui.group.chatSearch");
        m.put("历史聊天记录", "chatstudy.ui.group.chatHistory");
        m.put("同步设置语言", "chatstudy.ui.opt.syncGameLanguage");
        m.put("发送前回车预览", "chatstudy.ui.opt.outgoingPreview");
        m.put("出站命令", "chatstudy.ui.opt.outgoingCommands");
        m.put("打开术语表文件夹", "chatstudy.ui.opt.openGlossaryFolder");
        m.put("重载术语表", "chatstudy.ui.opt.reloadGlossary");
        m.put("重置熔断状态", "chatstudy.ui.opt.resetCircuitBreakers");
        m.put("启用免费槽位 1", "chatstudy.ui.opt.enableFreeSlot1");
        m.put("启用 B站 Index-Translate", "chatstudy.ui.opt.enableBili");
        m.put("B站接口名字", "chatstudy.ui.opt.biliName");
        m.put("B站接口地址", "chatstudy.ui.opt.biliUrl");
        m.put("启用 Google 翻译", "chatstudy.ui.opt.enableGoogle");
        m.put("Google 翻译地址", "chatstudy.ui.opt.googleUrl");
        m.put("启用 Microsoft Edge", "chatstudy.ui.opt.enableEdge");
        m.put("启用 MyMemory", "chatstudy.ui.opt.enableMyMemory");
        m.put("MyMemory 名字", "chatstudy.ui.opt.mymemoryName");
        m.put("MyMemory 地址", "chatstudy.ui.opt.mymemoryUrl");
        m.put("历史加载上限", "chatstudy.ui.opt.historyLoadLimit");
        m.put("历史加载天数", "chatstudy.ui.opt.historyLoadDays");
        m.put("每次启动只加载一次", "chatstudy.ui.opt.historyLoadOnce");
        m.put("开启后，保存时自动将 Minecraft 设置语言切换为这里的源/母语（以出站源语言/入站目标语言为准）", "chatstudy.ui.desc.syncGameLanguage");
        m.put("开启后首次按 Enter 在输入框上方预览译文，再按 Enter 发送（Esc 取消）", "chatstudy.ui.desc.outgoingPreview");
        m.put("需要翻译正文的命令（逗号分隔，不含 /）。不带 * 整段翻译，带 * 跳过第 1 个参数（如玩家名）再翻正文", "chatstudy.ui.desc.outgoingCommands");
        m.put("把别人分享的 .json 术语包放进这里即可生效", "chatstudy.ui.desc.openGlossaryFolder");
        m.put("立刻重新读取 glossary/ 文件夹中的所有启用包", "chatstudy.ui.desc.reloadGlossary");
        m.put("立刻清除所有翻译源的熔断与 429 冷却状态", "chatstudy.ui.desc.resetCircuitBreakers");
        m.put("重进游戏后最多把多少条旧消息加载回聊天栏", "chatstudy.ui.desc.historyLoadLimit");
        m.put("往前加载最近几天的聊天记录", "chatstudy.ui.desc.historyLoadDays");
        m.put("避免切换世界或重连时重复灌回旧消息", "chatstudy.ui.desc.historyLoadOnce");
        m.put("在加载出的旧消息上下显示分割线", "chatstudy.ui.desc.historyBoundary");
        m.put("关掉后所有免费源全部不参与", "chatstudy.ui.desc.freeApiAll");
        m.put("单独开关 Google GTX 免费翻译", "chatstudy.ui.desc.enableGoogle");
        m.put("Google GTX GET 地址（含 {text} 占位）", "chatstudy.ui.desc.googleUrl");
        m.put("单独开关 Edge 免费翻译", "chatstudy.ui.desc.enableEdge");
        m.put("单独开关 B站免费翻译", "chatstudy.ui.desc.enableBili");
        m.put("单独开关 MyMemory 免费翻译", "chatstudy.ui.desc.enableMyMemory");
        m.put("单独开关自定义免费槽位 1", "chatstudy.ui.desc.enableFreeSlot1");
        m.put("语言与指南", "chatstudy.ui.tab.languageGuide");
        m.put("语言设置与同步", "chatstudy.ui.group.languageSync");
        m.put("使用教程与指引", "chatstudy.ui.group.guide");
        m.put("使用教程与各引擎配置指引将在后续版本补充。", "chatstudy.ui.guide.placeholder");
        m.put("总开关", "chatstudy.ui.group.translateMaster");
        return java.util.Collections.unmodifiableMap(m);
    }

    /**
     * 中文文案 → 显示文字。
     *
     * <p>先查 {@link #KEY_MAP} / {@link #KEY_MAP_MORE} 转成规范 key，
     * 再交给 MC 按当前语言解析。两张表都没有的原样当中文 key
     * （至少显示中文，不会变成 {@code chatstudy.ui.xxx}）。
     */
    private static Component tr(String zh) {
        String key = KEY_MAP.get(zh);
        if (key == null) {
            key = KEY_MAP_MORE.get(zh);
        }
        return key == null ? Component.translatable(zh) : Component.translatable(key);
    }
    private static Option<String> lang(String name, String desc, String def, boolean allowAuto,
                                       Supplier<String> get, Consumer<String> set) {
        return Option.<String>createBuilder()
                .name(tr(name))
                .description(OptionDescription.of(tr(desc)))
                .binding(def, get, set)
                .controller(o -> () -> new LanguageController(o, allowAuto))
                .build();
    }

    private static Option<String> str(String name, String desc, String def, Supplier<String> get, Consumer<String> set) {
        return Option.<String>createBuilder()
                .name(tr(name))
                .description(OptionDescription.of(tr(desc)))
                .binding(def, get, set)
                .controller(o -> StringControllerBuilder.create(o))
                .build();
    }
}
