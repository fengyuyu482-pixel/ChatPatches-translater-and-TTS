package obro1961.chatpatches.translate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import obro1961.chatpatches.ChatPatches;
import obro1961.chatpatches.translate.ConfigStore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 两张表：<b>术语表</b>（固定译法）+ <b>不翻译表</b>（原样保留）。
 *
 * <pre>
 * {
 *   "glossary":     { "wb": "欢迎回来", "ty": "谢谢", "l2": "第二层" },
 *   "keepOriginal": [ "awa", "qwq", "quq", "QAQ", "233", "orz" ]
 * }
 * </pre>
 *
 * <p>生效方式：
 * <ol>
 *   <li><b>整句命中术语表</b> → 直接返回该译文，<b>不发 API</b></li>
 *   <li><b>整句命中不翻译表</b> → 原样保留，也不发 API</li>
 *   <li><b>只是句子里混了</b> → 把命中项当"术语提示"塞进提示词让模型遵守</li>
 * </ol>
 *
 * <p>两张表都支持<b>叠词归一化</b>：{@code tyyyyy}→{@code ty}、{@code wbb}→{@code wb}、
 * {@code 2333}→{@code 233}。
 */
public final class Glossary {

    /** 提示模型「这个词原样保留」时用的措辞。 */
    private static final String KEEP_HINT = "(表情/拟声，原样保留，不要翻译)";

    /**
     * 查表结果。
     *
     * @param full         非空表示整句命中术语表，直接用这个译文
     * @param hints        要喂给模型的术语提示
     * @param keepOriginal true = 原样保留，不要翻译
     */
    public record Match(String full, List<String> hints, boolean keepOriginal) {
        public static final Match EMPTY = new Match(null, List.of(), false);
        public static final Match KEEP = new Match(null, List.of(), true);
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static Map<String, String> terms = new LinkedHashMap<>();
    private static Set<String> keep = new LinkedHashSet<>();

    /**
     * <b>英→英 展开表</b>：缩写 → 完整写法（{@code lmk = let me know}）。
     *
     * <p><b>为什么要它</b>：原来喂给模型的提示是「{@code wb = 欢迎回来}」这种<b>中文</b>提示 ——
     * 模型很容易照抄，而且翻别的语言就没用了。
     * 换成「{@code wb = welcome back}」是让模型<b>先把口语还原成完整英文</b>再翻，
     * 译文质量明显更稳，而且与目标语言无关。
     *
     * <p><b>同一张表还有第二个方向</b>：出站（你打中文、要发英文）时反过来用 ——
     * 把这张表的 key 当成"建议使用的简写"喂给出站提示词，
     * 让模型写出 {@code lmk} / {@code idk} / {@code u} 这种<b>真正的外服口语</b>，
     * 而不是教科书式的 "let me know" / "I do not know"。
     *
     * <p>⚠️ 这张表<b>只作为提示</b>喂给模型，<b>不做字符串替换</b> ——
     * 所以 {@code u} 不会把 {@code you} 里的字母也换掉（替换才会踩那个坑）。
     */
    private static Map<String, String> expand = new LinkedHashMap<>();

    private Glossary() {
    }

    /** 术语表文件夹（{@code config/chatpatches/glossary/}）：放通用表 {@code common.json} 与各服务器包 {@code *.json}。 */
    public static Path dir() {
        return ConfigStore.dir().resolve("glossary");
    }

    /** 兼容旧调用点：返回通用术语表路径 {@code glossary/common.json}。 */
    public static Path file() {
        return dir().resolve("common.json");
    }

    public static Map<String, String> terms() {
        return terms;
    }

    public static Set<String> keepOriginal() {
        return keep;
    }

    /** 英→英 展开表（缩写 → 完整写法）。出站提示词也用它。 */
    public static Map<String, String> expandTerms() {
        return expand;
    }

    /** 直接替换两张表（供 load 与自测使用）。 */
    public static void apply(Map<String, String> newTerms, Collection<String> newKeep) {
        apply(newTerms, newKeep, null);
    }

    /** 直接替换三张表。{@code newExpand} 传 {@code null} 表示保留现有展开表。 */
    public static void apply(Map<String, String> newTerms, Collection<String> newKeep,
                             Map<String, String> newExpand) {
        apply(newTerms, newKeep, newExpand, null);
    }

    /** 直接替换四张表。{@code newExpand} / {@code newByLanguage} 传 {@code null} 表示保留现有的。 */
    public static void apply(Map<String, String> newTerms, Collection<String> newKeep,
                             Map<String, String> newExpand,
                             Map<String, Map<String, String>> newByLanguage) {
        terms = newTerms == null ? new LinkedHashMap<>() : new LinkedHashMap<>(newTerms);
        keep = newKeep == null ? new LinkedHashSet<>() : new LinkedHashSet<>(newKeep);
        if (newExpand != null) {
            expand = new LinkedHashMap<>(newExpand);
        }
        if (newByLanguage != null) {
            byLanguage = new LinkedHashMap<>(newByLanguage);
        }
    }

    /**
     * 扫描 {@code config/chatpatches/glossary/*.json} 并按「common.json 优先，服务器包覆盖」合并加载。
     * 文件夹为空时自动释放默认 {@code common.json} 与 {@code mia.json}。
     */
    public static void load() {
        try {
            Path d = dir();
            GlossaryPack.ensureStarterPacks(d);

            List<Path> files = scanPackFiles(d);
            Set<String> disabled = disabledSet();

            Map<String, String> mergedTerms = new LinkedHashMap<>();
            Set<String> mergedKeep = new LinkedHashSet<>();
            Map<String, String> mergedExpand = new LinkedHashMap<>();
            Map<String, Map<String, String>> mergedByLang = new LinkedHashMap<>();
            int loadedPacks = 0;

            for (Path p : files) {
                String fn = p.getFileName().toString();
                if (disabled.contains(fn)) {
                    continue;
                }
                try {
                    String json = Files.readString(p, StandardCharsets.UTF_8);
                    GlossaryPack.mergeInto(json, mergedTerms, mergedKeep, mergedExpand, mergedByLang);
                    loadedPacks++;
                } catch (Exception bad) {
                    ChatPatches.LOGGER.warn("[chatpatch] 术语包读取失败（已跳过，不覆盖文件）{}: {}", fn, bad.toString());
                }
            }

            if (loadedPacks == 0 && files.isEmpty()) {
                loadBuiltinFallback(mergedTerms, mergedKeep, mergedExpand, mergedByLang);
            }
            apply(mergedTerms, mergedKeep, mergedExpand, mergedByLang);
            ChatPatches.LOGGER.info("[chatpatch] 已加载 {} 个术语包（术语 {} 条 / 不翻译 {} 条 / 展开 {} 条 / 分语言 {} 种）",
                    loadedPacks, terms.size(), keep.size(), expand.size(), byLanguage.size());
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 术语表文件夹加载失败，改用内置默认包", e);
            Map<String, String> t = new LinkedHashMap<>();
            Set<String> k = new LinkedHashSet<>();
            Map<String, String> ex = new LinkedHashMap<>();
            Map<String, Map<String, String>> bl = new LinkedHashMap<>();
            loadBuiltinFallback(t, k, ex, bl);
            apply(t, k, ex, bl);
        }
    }

    private static List<Path> scanPackFiles(Path d) {
        List<Path> out = new ArrayList<>();
        if (!Files.isDirectory(d)) {
            return out;
        }
        try (var stream = Files.list(d)) {
            stream.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".json"))
                    .sorted((a, b) -> {
                        String na = a.getFileName().toString();
                        String nb = b.getFileName().toString();
                        if ("common.json".equalsIgnoreCase(na) && !"common.json".equalsIgnoreCase(nb)) return -1;
                        if (!"common.json".equalsIgnoreCase(na) && "common.json".equalsIgnoreCase(nb)) return 1;
                        return na.compareToIgnoreCase(nb);
                    })
                    .forEach(out::add);
        } catch (Exception ignored) {}
        return out;
    }

    private static Set<String> disabledSet() {
        TranslateConfig cfg = ConfigStore.translate();
        if (cfg == null || cfg.disabledGlossaries == null) {
            return Set.of();
        }
        Set<String> s = new LinkedHashSet<>();
        for (String name : cfg.disabledGlossaries) {
            if (name != null && !name.isBlank()) {
                s.add(name.trim());
            }
        }
        return s;
    }

    private static void loadBuiltinFallback(
            Map<String, String> t, Set<String> k, Map<String, String> ex, Map<String, Map<String, String>> bl) {
        GlossaryPack.mergeBuiltinResource("common.json", t, k, ex, bl);
        GlossaryPack.mergeBuiltinResource("mia.json", t, k, ex, bl);
    }

    /** 列出 {@code glossary/} 下所有术语包及其启用状态（供设置界面使用）。 */
    public static List<GlossaryPack.PackInfo> listPacks() {
        Path d = dir();
        GlossaryPack.ensureStarterPacks(d);
        Set<String> disabled = disabledSet();
        List<GlossaryPack.PackInfo> list = new ArrayList<>();
        for (Path p : scanPackFiles(d)) {
            String fn = p.getFileName().toString();
            int count = 0;
            try {
                String json = Files.readString(p, StandardCharsets.UTF_8);
                count = GlossaryPack.mergeInto(json, new LinkedHashMap<>(), new LinkedHashSet<>(),
                        new LinkedHashMap<>(), new LinkedHashMap<>());
            } catch (Exception ignored) {}
            list.add(new GlossaryPack.PackInfo(fn, !disabled.contains(fn), count));
        }
        return list;
    }

    public static boolean isPackEnabled(String fileName) {
        return fileName != null && !disabledSet().contains(fileName.trim());
    }

    public static void setPackEnabled(String fileName, boolean enabled) {
        TranslateConfig cfg = ConfigStore.translate();
        if (cfg == null || fileName == null || fileName.isBlank()) {
            return;
        }
        if (cfg.disabledGlossaries == null) {
            cfg.disabledGlossaries = new ArrayList<>();
        }
        String fn = fileName.trim();
        cfg.disabledGlossaries.removeIf(s -> s != null && s.equalsIgnoreCase(fn));
        if (!enabled) {
            cfg.disabledGlossaries.add(fn);
        }
        ConfigStore.saveTranslate();
        load();
    }

    /** 从单个 JSON 文本载入，支持新版 {@code entries} 本体格式与简写格式。 */
    public static void loadFromJson(String json) {
        JsonObject root = null;
        try {
            root = JsonParser.parseString(json).getAsJsonObject();
        } catch (Exception ignored) {}
        if (root != null && (root.has("entries") || root.has("glossary") || root.has("keepOriginal")
                || root.has("expand") || root.has("byLanguage"))) {
            Map<String, String> t = new LinkedHashMap<>();
            Set<String> k = new LinkedHashSet<>();
            Map<String, String> ex = new LinkedHashMap<>();
            Map<String, Map<String, String>> bl = new LinkedHashMap<>();
            GlossaryPack.mergeInto(json, t, k, ex, bl);
            apply(t, k, ex, bl);
        } else {
            readLegacy(json);
        }
    }

    /**
     * <b>术语表是双向的</b>：一张表，两个方向都用。
     *
     * <pre>
     *   入站（别人说英文）：gg  →  整句命中就直接出「打得好」；出现在句子里就作为提示喂给模型
     *   出站（你打中文）  ：打「祝贺 / 恭喜 / 打得好」 →  反过来查出 gg，提示模型用 gg
     * </pre>
     *
     * <p><b>所以中文侧要写全会用到的说法，用 {@code /} 分隔</b>，例如
     * {@code "gg": "打得好/恭喜/祝贺"}。原因（用户实测的原话）：
     * <blockquote>「我的想法是，我打祝贺能出现 gg」</blockquote>
     * 而原来 {@code gg} 的值只有「打得好」、{@code congrats} 只有「恭喜」——
     * 打「祝贺」反查不到任何东西，模型只好自己写正式英文。
     *
     * <p><b>显示只取第一个说法</b>，所以整句快译不会输出 {@code 打得好/恭喜/祝贺} 这种四不像。
     */
    private static String display(String value) {
        if (value == null) {
            return null;
        }
        int i = value.indexOf('/');
        return i < 0 ? value : value.substring(0, i).trim();
    }

    /** 把中文侧拆成所有说法（双向表里"反着查"要全都认）。 */
    private static List<String> aliases(String value) {
        List<String> out = new ArrayList<>();
        if (value == null) {
            return out;
        }
        for (String s : value.split("/")) {
            String t = s.trim();
            if (!t.isEmpty()) {
                out.add(t);
            }
        }
        return out;
    }

    /** 查表。匹配前按 {@link #candidates} 生成候选 key 依次试。 */
    public static Match lookup(String text) {
        return lookup(text, null);
    }

    /**
     * <b>带目标语言的查表 —— 语言与表【锁死】</b>。
     *
     * <p>★ 锁定规则（用户要求「把配置的语言跟对照表锁死，以免出bug」）：
     * <pre>
     *   targetLanguage = 简体中文  → 只用 glossary（中文表）
     *   targetLanguage = 越南语    → 只用 byLanguage[越南语]
     *   该语言【没有】自己的表     → 返回空 → 调用方走 API（绝不跨语言回落 ✗）
     * </pre>
     *
     * <p><b>为什么必须锁死</b>：跨语言回落正是那个 bug 的根子 ✗ ——
     * 越南语目标下，`pls` 在越南语表里没命中就落到中文表，
     * 拿到提示「{@code pls = 求你了}」→ 模型照抄 →
     * 翻出「{@code Tui nghèo quá, 求你了 donate đi.}」（越南语里嵌中文）✗
     * （用户实测：「pls 又翻译成求你了…这个越南版要完全越南语」）。
     *
     * <p>锁死之后：表里有的用表（零成本、语言一定对 ✓），
     * 表里没有的交给 API（慢一点，但语言也一定对 ✓）—— <b>两条路都不会出中文</b> ✓
     *
     * @param targetLanguage 目标语言；{@code null} = 只查中文表（老行为）
     */
    public static Match lookup(String text, String targetLanguage) {
        if (text == null || text.isBlank() || (terms.isEmpty() && keep.isEmpty())) {
            return Match.EMPTY;
        }
        String body = obro1961.chatpatches.util.FancyFontNormalizer.normalize(text).trim();
        // ★ 锁死：简体中文用 terms；其他语言有专属表就用专属表，没有则置空（只走 expand 英文原义，绝不拿中文污染外语）
        Map<String, String> langTable = termsFor(targetLanguage);
        boolean isZh = targetLanguage == null || targetLanguage.isBlank() || sameLanguage("简体中文", targetLanguage);
        Map<String, String> valueTable = isZh ? terms : langTable;

        // 路径 1：整句命中
        if (hits(keep, body)) {
            return Match.KEEP;
        }
        // ★ 大写 UK = 英国：不当成 "you okay"（用户反馈过这个歧义）。
        //   小写 uk / Uk 仍然走 you okay 的术语提示。
        boolean ukCountry = hasUpperUk(body);
        String whole = ukCountry ? null : valueTable.get(hitKey(valueTable, body));
        if (whole != null) {
            // ★ 双向表：值可能是「打得好/恭喜/祝贺」这种多说法写法 ——
            //   整句快译只出【第一个】，别把斜杠一起显示出来。
            return new Match(display(whole), List.of(), false);
        }

        // 路径 2：词级命中 → 术语提示（同样只用锁定的那张表 ✓）
        List<String> hints = new ArrayList<>();
        for (String token : body.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}/']+")) {
            if (token.isBlank()) {
                continue;
            }
            if ("uk".equals(token) && ukCountry) {
                continue;
            }
            if (hits(keep, token)) {
                hints.add(token + " = " + KEEP_HINT);
                continue;
            }
            String t = valueTable.get(hitKey(valueTable, token));
            if (t != null && !t.isBlank()) {
                hints.add(token + " = " + t);
                continue;
            }
            // 英→英 展开：让模型先把口语还原成完整英文，再翻成目标语言
            // （这张表是语言中立的 ✓ —— lmk = let me know 对任何目标语言都有用）
            String ex = expand.get(hitKey(expand, token));
            if (ex != null && !ex.isBlank()) {
                hints.add(token + " = " + ex);
            }
        }
        // 路径 3：多词短语命中（如 Strains of Ascension / Goblets of Giants / White Whistle / Blaze Reap）
        String lowerBody = body.toLowerCase(Locale.ROOT);
        Set<String> matchedPhrases = new LinkedHashSet<>();
        for (Map.Entry<String, String> pe : valueTable.entrySet()) {
            String pk = pe.getKey();
            if ((pk.indexOf(' ') >= 0 || pk.indexOf('-') >= 0)
                    && pe.getValue() != null && !pe.getValue().isBlank()
                    && containsWholePhrase(lowerBody, pk.toLowerCase(Locale.ROOT))) {
                hints.add(pk + " = " + pe.getValue());
                matchedPhrases.add(pk.toLowerCase(Locale.ROOT));
            }
        }
        for (Map.Entry<String, String> pe : expand.entrySet()) {
            String pk = pe.getKey();
            String lowPk = pk.toLowerCase(Locale.ROOT);
            if ((pk.indexOf(' ') >= 0 || pk.indexOf('-') >= 0)
                    && !matchedPhrases.contains(lowPk)
                    && pe.getValue() != null && !pe.getValue().isBlank()
                    && containsWholePhrase(lowerBody, lowPk)) {
                hints.add(pk + " = " + pe.getValue());
            }
        }
        return new Match(null, hints, false);
    }

    private static boolean containsWholePhrase(String text, String phrase) {
        int idx = text.indexOf(phrase);
        while (idx >= 0) {
            boolean leftOk = idx == 0 || !Character.isLetterOrDigit(text.charAt(idx - 1));
            int end = idx + phrase.length();
            boolean rightOk = end >= text.length() || !Character.isLetterOrDigit(text.charAt(end));
            if (leftOk && rightOk) {
                return true;
            }
            idx = text.indexOf(phrase, idx + 1);
        }
        return false;
    }

    /**
     * <b>反向提示：你说的话 → 英文缩写</b>（双向表的另一半）。
     *
     * <p>出站翻译（你打中文/越南语、实际发出去的却是英文）时用这个，
     * 让模型知道「谢谢」在外服聊天里通常写成 {@code ty}，而不是正式的 "thank you"。
     *
     * <p>★ 中文侧有<b>多个说法</b>时（{@code "gg": "打得好/恭喜/祝贺"}），这里<b>全都认</b> ——
     * 用户打「祝贺」也要能提示出 {@code gg}。
     *
     * <p>★ <b>2026-10-13 修了两个洞</b>：
     * <ol>
     *   <li><b>匹配方向只有一个</b> ✗ —— 原来只判 {@code 你打的字.contains(表里的值)}。
     *       表里 {@code wb → 欢迎回来}，而用户只打「<b>欢迎</b>」（比表词短）→ 判不上 ✗
     *       （用户实测：「没有把欢迎变成 wb」）。
     *       现在<b>双向</b>：既认"句子里出现表词"，也认"你打的正是表词的一部分" ✓。
     *       反向匹配要求输入 <b>≥2 个字符</b> —— 一个字太含糊（「好」会命中「打得好」✗）。</li>
     *   <li><b>只扫中文表</b> ✗ —— 越南语版把译文放在 {@code byLanguage} 里，
     *       于是越南人打 {@code cảm ơn} 拿不到 {@code ty} 提示。
     *       现在<b>所有语言表都扫</b> ✓。</li>
     * </ol>
     */
    public static List<String> reverseHints(String text) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return out;
        }
        String t = text.toLowerCase(Locale.ROOT);
        // 中文表
        for (Map.Entry<String, String> e : terms.entrySet()) {
            for (String zh : aliases(e.getValue())) {
                addReverseHint(out, t, zh, e.getKey());
            }
        }
        // ★ 各语言表（越南语等）—— 越南语用户打「cảm ơn」也要能提示出 ty
        for (Map<String, String> lang : byLanguage.values()) {
            for (Map.Entry<String, String> e : lang.entrySet()) {
                addReverseHint(out, t, e.getValue(), e.getKey());
            }
        }
        return out;
    }

    /** 加一条反向提示（双向匹配；短输入只走"输入 ⊂ 表词"那一侧）。 */
    private static void addReverseHint(List<String> out, String lowerInput, String value, String abbr) {
        if (value == null || value.isBlank() || abbr == null || abbr.isBlank()) {
            return;
        }
        String v = value.toLowerCase(Locale.ROOT);
        boolean forward = lowerInput.contains(v);
        // 反向：你打的正是表词的一部分（「欢迎」⊂「欢迎回来」）——
        // 要求输入 ≥2 字符，免得「好」命中「打得好」这种过宽的提示 ✗
        boolean backward = lowerInput.length() >= 2 && v.contains(lowerInput);
        if (!forward && !backward) {
            return;
        }
        String hint = value + " -> " + abbr;
        if (!out.contains(hint)) {
            out.add(hint);
        }
    }

    private static boolean hits(Set<String> table, String raw) {
        for (String c : candidates(raw)) {
            if (table.contains(c)) {
                return true;
            }
        }
        return false;
    }

    /** 命中的那个候选 key，没命中返回一个必定取不到的值。 */
    private static String hitKey(Map<String, String> table, String raw) {
        for (String c : candidates(raw)) {
            if (table.containsKey(c)) {
                return c;
            }
        }
        return "\u0000\u0000none\u0000\u0000";
    }

    /**
     * 生成候选 key：原文 → 连续字符截到最多 2 个 → 截到最多 1 个。
     *
     * <p>“逐级截断”而不是直接压成 1 个：{@code gggg} 直接压成 1 个会变 {@code g}，
     * 永远命中不了 {@code gg}。先截到 2 个就能命中。
     * <pre>
     *   gggg   -> [gggg, gg, g]      命中 gg
     *   tyyyyy -> [tyyyyy, tyy, ty]  命中 ty
     *   2333   -> [2333, 233, 23]    命中 233
     * </pre>
     */
    static List<String> candidates(String raw) {
        String base = raw.trim().toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>(3);
        out.add(base);
        String c2 = collapse(base, 2);
        if (!out.contains(c2)) {
            out.add(c2);
        }
        String c1 = collapse(base, 1);
        if (!out.contains(c1)) {
            out.add(c1);
        }
        return out;
    }

    /** 把长度超过 {@code maxRun} 的连续相同字符截到 {@code maxRun} 个。 */
    static String collapse(String s, int maxRun) {
        StringBuilder sb = new StringBuilder(s.length());
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            int j = i;
            while (j < s.length() && s.charAt(j) == c) {
                j++;
            }
            int total = Math.min(j - i, maxRun);
            for (int k = 0; k < total; k++) {
                sb.append(c);
            }
            i = j;
        }
        return sb.toString();
    }

    // ---------------- 读写 ----------------

    private static void readNew(JsonObject root) {
        Map<String, String> t = new LinkedHashMap<>();
        Set<String> k = new LinkedHashSet<>();
        JsonObject g = root.getAsJsonObject("glossary");
        if (g != null) {
            for (String key : g.keySet()) {
                JsonElement v = g.get(key);
                if (v != null && !v.isJsonNull()) {
                    t.put(key, v.getAsString());
                }
            }
        }
        JsonArray a = root.getAsJsonArray("keepOriginal");
        if (a != null) {
            for (JsonElement e : a) {
                if (e != null && !e.isJsonNull()) {
                    k.add(e.getAsString());
                }
            }
        }
        // 英→英 展开表（老配置没有这一段 → 保持空，后面 mergeSeeds 会补种子）
        Map<String, String> ex = null;
        JsonObject eo = root.getAsJsonObject("expand");
        if (eo != null) {
            ex = new LinkedHashMap<>();
            for (String key : eo.keySet()) {
                JsonElement v = eo.get(key);
                if (v != null && !v.isJsonNull()) {
                    ex.put(key, v.getAsString());
                }
            }
        }
        // 按目标语言分组的对照表（老配置没这段 → 保持空，mergeSeeds 会补越南语种子）
        Map<String, Map<String, String>> bl = null;
        JsonObject bo = root.getAsJsonObject("byLanguage");
        if (bo != null) {
            bl = new LinkedHashMap<>();
            for (String lang : bo.keySet()) {
                JsonElement le = bo.get(lang);
                if (le == null || !le.isJsonObject()) {
                    continue;
                }
                Map<String, String> one = new LinkedHashMap<>();
                for (String key : le.getAsJsonObject().keySet()) {
                    JsonElement v = le.getAsJsonObject().get(key);
                    if (v != null && !v.isJsonNull()) {
                        one.put(key, v.getAsString());
                    }
                }
                bl.put(lang, one);
            }
        }
        apply(t, k, ex, bl);
    }

    /** 旧格式：平铺的 map，值为空串表示“不翻译”。读完会自动迁移成两张表。 */
    private static void readLegacy(String json) {
        Map<String, String> flat = GSON.fromJson(json,
                new TypeToken<LinkedHashMap<String, String>>() { }.getType());
        Map<String, String> t = new LinkedHashMap<>();
        Set<String> k = new LinkedHashSet<>();
        if (flat != null) {
            for (Map.Entry<String, String> e : flat.entrySet()) {
                if (e.getValue() == null || e.getValue().isEmpty()) {
                    k.add(e.getKey());
                } else {
                    t.put(e.getKey(), e.getValue());
                }
            }
        }
        apply(t, k);
        ChatPatches.LOGGER.info("[chatpatch] 术语表为旧格式，已迁移为「术语表 + 不翻译表」");
    }

    private static void save(Path f) throws Exception {
        JsonObject root = new JsonObject();
        JsonObject g = new JsonObject();
        for (Map.Entry<String, String> e : terms.entrySet()) {
            g.addProperty(e.getKey(), e.getValue());
        }
        root.add("glossary", g);

        // 英→英 展开表
        JsonObject eo = new JsonObject();
        for (Map.Entry<String, String> e : expand.entrySet()) {
            eo.addProperty(e.getKey(), e.getValue());
        }
        root.add("expand", eo);

        JsonArray a = new JsonArray();
        for (String s : keep) {
            a.add(s);
        }
        root.add("keepOriginal", a);

        // 按目标语言分组的对照表
        JsonObject bl = new JsonObject();
        for (Map.Entry<String, Map<String, String>> lang : byLanguage.entrySet()) {
            JsonObject one = new JsonObject();
            for (Map.Entry<String, String> e : lang.getValue().entrySet()) {
                one.addProperty(e.getKey(), e.getValue());
            }
            bl.add(lang.getKey(), one);
        }
        root.add("byLanguage", bl);

        Files.writeString(f, GSON.toJson(root), StandardCharsets.UTF_8);
    }

    /**
     * 把"只有单一说法"的内置值升级成双向表的多说法写法。
     *
     * <p><b>为什么需要</b>：{@link #mergeSeeds} <b>只补缺失的键、从不覆盖已有的</b> ——
     * 这是对的（用户改过的东西永远是他的）。但副作用是：
     * 老配置里那句 {@code "gg": "打得好"} 永远升不上去，
     * 于是"打「祝贺」出 gg"这个新能力在<b>老用户那儿根本不生效</b>。
     *
     * <p>所以这里<b>只升级"值仍然是旧默认"的那些</b>：
     * 用户只要动过这个值（哪怕改成「好耶」），就一律不碰。
     */
    /** 按目标语言分组的对照表。 */
    public static Map<String, Map<String, String>> byLanguage() {
        return byLanguage;
    }

    /**
     * <b>按目标语言分组的对照表</b>：语言名 → （缩写 → 该语言的译文）。
     *
     * <p><b>为什么需要它</b>：{@code glossary} 段存的值<b>全是中文</b>
     * （{@code wb → 欢迎回来}）。目标语言设成越南语时，那条整句快译就会吐中文 ✗ ——
     * 用户实测反馈：「越南语版本好像还是把英语翻译成中文而不是越南语」。
     * 修掉"不该用中文值"之后（见 {@code TranslationManager.canUseGlossaryHit}），
     * 还得有个地方放<b>越南语的对照表</b>，否则每个常用词都要走一次 API。
     *
     * <pre>{@code
     * "byLanguage": {
     *   "越南语": { "wb": "Chào mừng trở lại", "ty": "cảm ơn", "gg": "chúc mừng" }
     * }
     * }</pre>
     *
     * <p>语言名按<b>模糊匹配</b>（配置里写「越南语」「Vietnamese」「vi」都认）——
     * 用户写的是给人看的语言名，不该逼他记代码。
     *
     * <p>{@code "en": {"bruh": "bruh"}} 这种同形词也可以放，用途见 {@code TranslationManager}。
     */
    private static Map<String, Map<String, String>> byLanguage = new LinkedHashMap<>();

    /** 语言名匹配：优先走语言注册表 {@link Language#find(String)}，再回退别名比较。 */
    static boolean sameLanguage(String tableLang, String wanted) {
        if (tableLang == null || wanted == null) {
            return false;
        }
        LanguageRegistry.Lang la = Language.find(tableLang.trim());
        LanguageRegistry.Lang lb = Language.find(wanted.trim());
        if (la != null && lb != null) {
            return la.id.equals(lb.id);
        }
        String a = tableLang.trim().toLowerCase(Locale.ROOT);
        String b = wanted.trim().toLowerCase(Locale.ROOT);
        if (a.isEmpty() || b.isEmpty()) {
            return false;
        }
        if (a.equals(b)) {
            return true;
        }
        if ((a.startsWith("越南") || a.contains("vietnam") || a.equals("vi") || a.startsWith("vi-"))
                && (b.startsWith("越南") || b.contains("vietnam") || b.equals("vi") || b.startsWith("vi-"))) {
            return true;
        }
        if ((a.startsWith("英") || a.contains("english") || a.equals("en") || a.startsWith("en-"))
                && (b.startsWith("英") || b.contains("english") || b.equals("en") || b.startsWith("en-"))) {
            return true;
        }
        return false;
    }

    /** 指定目标语言的对照表；没有就返回空表（调用方据此走 API）。 */
    public static Map<String, String> termsFor(String targetLanguage) {
        if (targetLanguage == null || targetLanguage.isBlank()) {
            return Map.of();
        }
        for (Map.Entry<String, Map<String, String>> e : byLanguage.entrySet()) {
            if (sameLanguage(e.getKey(), targetLanguage)) {
                return e.getValue();
            }
        }
        return Map.of();
    }

    /**
     * <b>整句命中（指定目标语言那一份表）</b>—— 匹配规则和 {@link #lookup} 一样
     * （大小写不敏感 + 容忍拖长音：{@code tyyyy} ≡ {@code ty}）。
     *
     * @return 译文；没命中返回 null（调用方走 API）
     */
    public static String wholeLineFor(String text, String targetLanguage) {
        Map<String, String> table = termsFor(targetLanguage);
        if (table == null || table.isEmpty() || text == null || text.isBlank()) {
            return null;
        }
        // 大写 UK = 英国，不参与 "you okay" 的整句快译
        if (hasUpperUk(text)) {
            return null;
        }
        return table.get(hitKey(table, obro1961.chatpatches.util.FancyFontNormalizer.normalize(text).trim()));
    }

    /** 原文里有没有独立的大写 UK（英国）；小写 uk 不算。 */
    private static boolean hasUpperUk(String text) {
        if (text == null) {
            return false;
        }
        String s = text.trim();
        return s.equals("UK") || s.matches(".*\\bUK\\b.*");
    }
}
