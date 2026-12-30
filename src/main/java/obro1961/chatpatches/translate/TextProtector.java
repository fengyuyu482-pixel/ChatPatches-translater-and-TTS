package obro1961.chatpatches.translate;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <b>占位符保护</b> —— 把不该被翻译的东西换成 {@code ⟦0⟧} 这样的标记，翻完再换回来。
 *
 * <h2>为什么必须做这件事</h2>
 * <p>光在提示词里写「Keep player names unchanged」<b>不管用</b>：
 * 模型经常忽略，尤其术语多的时候；同一句这一次遵守、下次不遵守。
 * 而把这些东西<b>从字符串里拿走</b>，模型就<b>根本不知道原词是什么</b> —— 想违反也违反不了。
 *
 * <h2>保护什么</h2>
 * <table border=1>
 *   <caption>保护类型</caption>
 *   <tr><th>类型</th><th>例子</th><th>不保护的后果</th></tr>
 *   <tr><td>@提到</td><td>{@code @Bob_123}</td><td>翻成「在鲍勃」，失去 @ 功能</td></tr>
 *   <tr><td>命令</td><td>{@code /tp /home}</td><td>翻成「传送」，指令发不出去</td></tr>
 *   <tr><td>坐标</td><td>{@code 100 64 -200}</td><td>数字被翻乱，传送错位置</td></tr>
 *   <tr><td>数字</td><td>{@code 64} {@code 3.14}</td><td>数量/价格错乱</td></tr>
 *   <tr><td>链接</td><td>{@code https://...}</td><td>URL 被拆碎，点不开</td></tr>
 *   <tr><td>代码</td><td>{@code `code`} 或三反引号块</td><td>代码被翻译，失去意义</td></tr>
 *   <tr><td>自定义表情</td><td>{@code :kekw:}</td><td>表情名被翻，显示不出图标</td></tr>
 *   <tr><td>物品 ID</td><td>{@code minecraft:diamond_sword}</td><td>ID 被翻，命令失效</td></tr>
 * </table>
 *
 * <h2>标记形式为什么用 {@code ⟦0⟧}</h2>
 * <p>试过几种：{@code {{0}}} 在某些模型的 JSON 输出里会退化；{@code <0>} 会和 HTML 混淆。
 * {@code ⟦⟧}（U+27E6/U+27E7，数学双括号）是罕见的配对符号 ——
 * 模型不会自作主张删掉它，也不会把它当成标记语言。
 *
 * <h2>回填失败怎么办</h2>
 * <p>翻完必须<b>逐个找回</b>所有标记；少一个就说明模型吃掉了东西。
 * 这时 {@link #restore} 返回 {@code null}，调用方应<b>丢弃这条译文</b>（重试或发原文）——
 * 宁可这一条不翻，也不能把 {@code ⟦0⟧} 或残缺的句子发到公屏。
 */
public final class TextProtector {

    /** 标记的两端符号。 */
    private static final String OPEN = "\u27E6";
    private static final String CLOSE = "\u27E7";

    /** 一张保护表：原文片段 → 标记。 */
    public record Masked(String masked, List<String> tokens) {
        /** 有没有真的动了手。 */
        public boolean changed() {
            return !tokens.isEmpty();
        }
    }

    private TextProtector() {
    }

    /**
     * 保护规则，<b>顺序很重要</b>：
     * 长模式必须排在短模式前面，否则 {@code @Bob_123} 会被 {@code @Bob} 先吃掉一半，
     * {@code https://a.com`x`} 会被代码规则先切走。
     */
    private static final Pattern NUMBER = Pattern.compile("\\b\\d+(?:[.,]\\d+)*\\b");
    private static final Pattern MARKER = Pattern.compile(OPEN + "([0-9]+)" + CLOSE);
    private static final Pattern[] PATTERNS = {
            // ① 代码块（三反引号 + 单反引号）—— 最长，先来
            Pattern.compile("```[\\s\\S]*?```|`[^`\\n]+`"),
            // ② 链接
            Pattern.compile("https?://\\S+"),
            // 命令名以外的普通词仍需翻译。坐标、提及和在线玩家分别由后续规则保护。
            Pattern.compile("(?<![\\w/])/[a-zA-Z][\\w:.-]*"),
            // ④ @提到：MC 用户名 3-16 位，允许下划线
            Pattern.compile("@[A-Za-z0-9_]{2,16}"),
            // ⑤ 资源 ID：minecraft:diamond_sword / namespace:path
            Pattern.compile("\\b[a-z0-9_.-]+:[a-z0-9_./-]+\\b"),
            // ⑥ 自定义表情 :kekw:
            Pattern.compile(":[a-zA-Z0-9_+-]{2,32}:"),
            // ⑦ 坐标：三个数字，中间空格（100 64 -200 / ~ ~1 ~）
            Pattern.compile("[~-]?\\d{1,6}\\s+[~-]?\\d{1,3}\\s+[~-]?\\d{1,6}"),
            // ⑧ Unicode 表情 / 符号图标（避开 U+27E6/U+27E7 占位符双括号）
            Pattern.compile("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}]+"),
            MARKER,
            // ⑨ 数字（整数/小数/千分位）
            NUMBER,
    };

    /** 当前服务器在线玩家名（按长度降序，避免短名抢匹配长名）。 */
    private static volatile List<String> onlinePlayers = List.of();

    public static void setOnlinePlayers(java.util.Collection<String> names) {
        if (names == null || names.isEmpty()) {
            onlinePlayers = List.of();
            return;
        }
        List<String> sorted = new ArrayList<>();
        for (String n : names) {
            if (n != null && n.length() >= 3 && n.length() <= 24) {
                sorted.add(n);
            }
        }
        sorted.sort((a, b) -> Integer.compare(b.length(), a.length()));
        onlinePlayers = List.copyOf(sorted);
    }

    /**
     * 把会被翻译破坏的片段换成标记。
     *
     * @return 遮罩后的文本 + 标记表；没有任何命中时 {@code tokens} 为空、文本原样返回
     */
    public static Masked mask(String text) {
        if (text == null || text.isBlank()) {
            return new Masked(text, List.of());
        }
        // Match the original only. Numbers inside newly generated markers must never be masked again.
        var ranges = new java.util.TreeMap<Integer, Integer>();
        for (Pattern pattern : PATTERNS) collect(text, pattern, ranges);
        for (String name : onlinePlayers) {
            if (text.contains(name)) {
                collect(text, Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(name) + "(?![A-Za-z0-9_])"), ranges);
            }
        }
        if (ranges.isEmpty()) return new Masked(text, List.of());
        var tokens = new ArrayList<String>(ranges.size());
        var result = new StringBuilder();
        int last = 0;
        for (var range : ranges.entrySet()) {
            int from = range.getKey(), to = range.getValue();
            result.append(text, last, from).append(OPEN).append(tokens.size()).append(CLOSE);
            tokens.add(text.substring(from, to));
            last = to;
        }
        return new Masked(result.append(text, last, text.length()).toString(), List.copyOf(tokens));
    }

    private static void collect(String text, Pattern rule, java.util.TreeMap<Integer, Integer> ranges) {
        Matcher m = rule.matcher(text);
        while (m.find()) {
            var previous = ranges.lowerEntry(m.end());
            if (previous == null || previous.getValue() <= m.start()) ranges.put(m.start(), m.end());
        }
    }

    /**
     * 把标记换回原片段。
     *
     * @return 还原后的文本；<b>有任何一个标记找不回来就返回 {@code null}</b>
     *         （调用方应丢弃这条译文 —— 说明模型吃掉了内容）
     */
    public static String restore(String translated, List<String> tokens) {
        if (translated == null) {
            return null;
        }
        if (tokens == null || tokens.isEmpty()) return hasLeftoverMarkers(translated) ? null : translated;
        boolean[] used = new boolean[tokens.size()];
        int last = 0, count = 0;
        Matcher m = MARKER.matcher(translated);
        var out = new StringBuilder();
        while (m.find()) {
            int index;
            try {
                index = Integer.parseInt(m.group(1));
            } catch (NumberFormatException invalid) {
                return null;
            }
            if (index >= used.length || used[index] || !Integer.toString(index).equals(m.group(1))) return null;
            if (hasLeftoverMarkers(translated.substring(last, m.start()))) return null;
            used[index] = true;
            count++;
            out.append(translated, last, m.start()).append(tokens.get(index));
            last = m.end();
        }
        if (count != used.length || hasLeftoverMarkers(translated.substring(last))) return null;
        return out.append(translated, last, translated.length()).toString();
    }

    /**
     * 检查有没有"模型自己编出来的"多余标记 —— 用于校验阶段。
     *
     * <p>{@link #restore} 已经会拦这种情况；这个方法是给 {@code TranslationVerifier}
     * 单独做检查用的（不依赖 restore 的副作用）。
     */
    public static boolean hasLeftoverMarkers(String text) {
        return text != null && (text.contains(OPEN) || text.contains(CLOSE));
    }

    /** 统计原文里的数字个数 —— 校验阶段比对用。 */
    public static int countNumbers(String text) {
        if (text == null) {
            return 0;
        }
        Matcher m = NUMBER.matcher(text);
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }
}
