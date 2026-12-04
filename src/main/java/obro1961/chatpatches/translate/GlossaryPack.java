package obro1961.chatpatches.translate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import obro1961.chatpatches.ChatPatches;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 单个术语包（{@code config/chatpatches/glossary/*.json}）的解析与内置默认包生成。
 *
 * <p>同时支持两种格式：
 * <ol>
 *   <li><b>注册表本体格式（推荐）</b>：{@code entries} 数组，每条含 {@code aliases}（触发词）、
 *       {@code meaning}（源语展开/原义，全语言通用）、{@code names}（按语言规范名映射）、
 *       {@code keep}（原样不翻）。</li>
 *   <li><b>兼容简写格式</b>：{@code lang}（可选，默认简体中文）、{@code glossary}、
 *       {@code keepOriginal}、{@code expand}、{@code byLanguage}。</li>
 * </ol>
 * 所有语言键均通过 {@link Language#find(String)} 归一化到语言注册表。
 */
public final class GlossaryPack {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public record PackInfo(String fileName, boolean enabled, int entryCount) {}

    public record Entry(
            List<String> aliases,
            @Nullable String meaning,
            Map<String, String> names,
            boolean keep
    ) {}

    private GlossaryPack() {}

    /** 归一化语言名到注册表规范名；找不到时原样返回 trim 后的值。 */
    public static String canonicalLang(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return "简体中文";
        }
        LanguageRegistry.Lang lang = Language.find(raw.trim());
        if (lang == null) {
            return raw.trim();
        }
        return (lang.display != null && !lang.display.isBlank()) ? lang.display : lang.id;
    }

    /** 把单个 JSON 包合并进目标 4 张运行时表，返回本包有效条目数。 */
    public static int mergeInto(
            String json,
            Map<String, String> terms,
            Set<String> keep,
            Map<String, String> expand,
            Map<String, Map<String, String>> byLanguage
    ) {
        if (json == null || json.isBlank()) {
            return 0;
        }
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        int count = 0;

        if (root.has("entries") && root.get("entries").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("entries")) {
                if (!el.isJsonObject()) {
                    continue;
                }
                count += mergeEntry(el.getAsJsonObject(), terms, keep, expand, byLanguage);
            }
        }

        String packLang = root.has("lang") && root.get("lang").isJsonPrimitive()
                ? canonicalLang(root.get("lang").getAsString())
                : "简体中文";

        if (root.has("glossary") && root.get("glossary").isJsonObject()) {
            JsonObject g = root.getAsJsonObject("glossary");
            for (Map.Entry<String, JsonElement> e : g.entrySet()) {
                if (e.getValue().isJsonPrimitive()) {
                    putLangTerm(packLang, e.getKey(), e.getValue().getAsString(), terms, byLanguage);
                    count++;
                }
            }
        }

        if (root.has("keepOriginal") && root.get("keepOriginal").isJsonArray()) {
            for (JsonElement e : root.getAsJsonArray("keepOriginal")) {
                if (e.isJsonPrimitive()) {
                    String s = e.getAsString().trim();
                    if (!s.isEmpty()) {
                        keep.add(s);
                        count++;
                    }
                }
            }
        }

        if (root.has("expand") && root.get("expand").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("expand").entrySet()) {
                if (e.getValue().isJsonPrimitive()) {
                    String k = e.getKey().trim();
                    String v = e.getValue().getAsString().trim();
                    if (!k.isEmpty() && !v.isEmpty()) {
                        expand.put(k, v);
                        count++;
                    }
                }
            }
        }

        if (root.has("byLanguage") && root.get("byLanguage").isJsonObject()) {
            for (Map.Entry<String, JsonElement> langEntry : root.getAsJsonObject("byLanguage").entrySet()) {
                if (!langEntry.getValue().isJsonObject()) {
                    continue;
                }
                String normLang = canonicalLang(langEntry.getKey());
                for (Map.Entry<String, JsonElement> item : langEntry.getValue().getAsJsonObject().entrySet()) {
                    if (item.getValue().isJsonPrimitive()) {
                        putLangTerm(normLang, item.getKey(), item.getValue().getAsString(), terms, byLanguage);
                        count++;
                    }
                }
            }
        }

        return count;
    }

    private static int mergeEntry(
            JsonObject obj,
            Map<String, String> terms,
            Set<String> keep,
            Map<String, String> expand,
            Map<String, Map<String, String>> byLanguage
    ) {
        List<String> aliases = new ArrayList<>();
        if (obj.has("aliases") && obj.get("aliases").isJsonArray()) {
            for (JsonElement a : obj.getAsJsonArray("aliases")) {
                if (a.isJsonPrimitive()) {
                    String s = a.getAsString().trim();
                    if (!s.isEmpty()) {
                        aliases.add(s);
                    }
                }
            }
        } else if (obj.has("key") && obj.get("key").isJsonPrimitive()) {
            String s = obj.get("key").getAsString().trim();
            if (!s.isEmpty()) {
                aliases.add(s);
            }
        }
        if (aliases.isEmpty()) {
            return 0;
        }

        boolean isKeep = obj.has("keep") && obj.get("keep").isJsonPrimitive() && obj.get("keep").getAsBoolean();
        if (isKeep) {
            keep.addAll(aliases);
        }

        String meaning = obj.has("meaning") && obj.get("meaning").isJsonPrimitive()
                ? obj.get("meaning").getAsString().trim()
                : "";
        if (!meaning.isEmpty()) {
            for (String alias : aliases) {
                expand.put(alias, meaning);
            }
        }

        if (obj.has("names") && obj.get("names").isJsonObject()) {
            for (Map.Entry<String, JsonElement> ne : obj.getAsJsonObject("names").entrySet()) {
                if (!ne.getValue().isJsonPrimitive()) {
                    continue;
                }
                String normLang = canonicalLang(ne.getKey());
                String val = ne.getValue().getAsString();
                for (String alias : aliases) {
                    putLangTerm(normLang, alias, val, terms, byLanguage);
                }
            }
        }
        return 1;
    }

    private static void putLangTerm(
            String canonicalLang,
            String key,
            String value,
            Map<String, String> terms,
            Map<String, Map<String, String>> byLanguage
    ) {
        String k = key == null ? "" : key.trim();
        String v = value == null ? "" : value.trim();
        if (k.isEmpty() || v.isEmpty()) {
            return;
        }
        if ("简体中文".equals(canonicalLang)) {
            terms.put(k, v);
        } else {
            byLanguage.computeIfAbsent(canonicalLang, ignored -> new LinkedHashMap<>()).put(k, v);
        }
    }

    private static final String RESOURCE_DIR = "/assets/chatpatches/glossary/";

    /** 若术语文件夹内没有任何 .json，则从内置默认表（jar 资源）复制释放 common.json 与 mia.json。 */
    public static void ensureStarterPacks(Path dir) {
        try {
            Files.createDirectories(dir);
            try (var stream = Files.list(dir)) {
                boolean hasAny = stream.anyMatch(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".json"));
                if (hasAny) {
                    return;
                }
            }
            refreshOfficialPacks(dir);
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 初始化术语表文件夹失败: {}", e.toString());
        }
    }

    /** 仅更新官方内置术语包（common.json + mia.json），不影响用户自己的术语表文件。 */
    public static void refreshOfficialPacks(Path dir) {
        try {
            Files.createDirectories(dir);
            copyResourcePack("common.json", dir.resolve("common.json"));
            copyResourcePack("mia.json", dir.resolve("mia.json"));
            ChatPatches.LOGGER.info("[chatpatch] 已更新官方术语包: {}（common.json + mia.json）", dir.toAbsolutePath());
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 更新官方术语表失败: {}", e.toString());
        }
    }

    public static void mergeBuiltinResource(
            String fileName,
            Map<String, String> terms,
            Set<String> keep,
            Map<String, String> expand,
            Map<String, Map<String, String>> byLanguage) {
        try (var in = GlossaryPack.class.getResourceAsStream(RESOURCE_DIR + fileName)) {
            if (in == null) {
                return;
            }
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            mergeInto(json, terms, keep, expand, byLanguage);
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 读取内置默认表 {} 失败: {}", fileName, e.toString());
        }
    }

    private static void copyResourcePack(String fileName, Path dst) throws Exception {
        try (var in = GlossaryPack.class.getResourceAsStream(RESOURCE_DIR + fileName)) {
            if (in == null) {
                ChatPatches.LOGGER.warn("[chatpatch] 缺少内置默认术语表资源: {}", RESOURCE_DIR + fileName);
                return;
            }
            Files.write(dst, in.readAllBytes());
        }
    }
}