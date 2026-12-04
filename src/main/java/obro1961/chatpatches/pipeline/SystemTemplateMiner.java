package obro1961.chatpatches.pipeline;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * <b>无发送人系统消息的轻量级模板收敛器</b>。
 *
 * <p>只统计【无发送人】的 system 消息：先对 NFKC 归一化后的文本做数字/坐标通配，
 * 再按总词数分桶、逐位比对；相同位置固定词占多数时合并不同词位为 {@code *}，
 * 累计命中达到 {@link #MIN_HITS} 次后收敛为确认模板，后续同类播报直接跳过翻译。
 */
public final class SystemTemplateMiner {

    private static final int MIN_HITS = 5;
    private static final int MAX_BUCKETS_PER_LEN = 32;
    private static final Pattern NUM_OR_COORD = Pattern.compile("^(?:[~-]?\\d+(?:[.,]\\d+)*)$");

    private static final class Bucket {
        final String[] pattern;
        int hits;

        Bucket(String[] pattern, int hits) {
            this.pattern = pattern;
            this.hits = hits;
        }
    }

    private static final Map<Integer, List<Bucket>> BUCKETS = new ConcurrentHashMap<>();

    private SystemTemplateMiner() {
    }

    /** 清空已收敛模板（测试或重载时用）。 */
    public static void clear() {
        BUCKETS.clear();
    }

    /**
     * 记录一条无发送人系统消息，并判断是否已命中收敛模板。
     *
     * @return {@code true} 表示已收敛为高频系统模板（可跳过翻译）
     */
    public static synchronized boolean observeAndMatch(String plainText) {
        String[] tokens = tokenize(plainText);
        if (tokens == null) {
            return false;
        }
        List<Bucket> list = BUCKETS.computeIfAbsent(tokens.length, k -> new ArrayList<>());
        for (Bucket b : list) {
            int fixed = 0;
            int matched = 0;
            for (int i = 0; i < tokens.length; i++) {
                if (!"*".equals(b.pattern[i])) {
                    fixed++;
                    if (b.pattern[i].equalsIgnoreCase(tokens[i])) {
                        matched++;
                    }
                }
            }
            if (fixed >= 2 && matched * 2 >= tokens.length) {
                for (int i = 0; i < tokens.length; i++) {
                    if (!"*".equals(b.pattern[i]) && !b.pattern[i].equalsIgnoreCase(tokens[i])) {
                        b.pattern[i] = "*";
                    }
                }
                b.hits++;
                return b.hits >= MIN_HITS;
            }
        }
        if (list.size() < MAX_BUCKETS_PER_LEN) {
            list.add(new Bucket(tokens, 1));
        }
        return false;
    }

    private static String[] tokenize(String plainText) {
        if (plainText == null || plainText.isBlank()) {
            return null;
        }
        String norm = ChatStudyPipeline.normalizeFancyText(plainText).trim();
        String[] raw = norm.split("\\s+");
        if (raw.length < 3 || raw.length > 40) {
            return null;
        }
        String[] out = new String[raw.length];
        for (int i = 0; i < raw.length; i++) {
            String t = raw[i];
            if (NUM_OR_COORD.matcher(t).matches()) {
                out[i] = "*";
            } else {
                out[i] = t;
            }
        }
        return out;
    }
}
