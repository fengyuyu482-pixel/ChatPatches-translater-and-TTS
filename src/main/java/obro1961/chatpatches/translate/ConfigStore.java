package obro1961.chatpatches.translate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import obro1961.chatpatches.ChatPatches;
import obro1961.chatpatches.tts.ReadAloudConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 配置的读写。
 *
 * <p>现在<b>全部放文件</b>：
 * <pre>
 * config/chatpatches/translate.json   翻译
 * config/chatpatches/readAloud.json   朗读
 * </pre>
 *
 * <p>为什么不塞进 Chat Patches 自己的 {@code chatpatches.json}：它的配置系统只支持
 * 布尔/整数/字符串/字符串列表，<b>塞不下"对象列表"</b>（每个服务商有 6-7 个字段）。
 * 以后要进界面，用 YACL 的分组做，再搬过去。
 */
public final class ConfigStore {

    /** 配置结构版本号：每次默认配置或字段结构变更时递增，旧版本配置将自动重建（保留 chatlogs 与用户术语表）。 */
    public static final int CONFIG_VERSION = 2;

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    /** 配置目录：config/chatpatches/ */
    private static Path dir;

    private static TranslateConfig translate;
    private static ReadAloudConfig readAloud;
    private static obro1961.chatpatches.chatlog.RecordConfig record;
    private static boolean versionChecked;

    private ConfigStore() {
    }

    /**
     * 启动早期检查配置版本：若低于 {@link #CONFIG_VERSION}，自动清理旧模组配置文件并更新官方术语包，
     * 完全保留 {@code chatlogs/} 与用户自定义术语表。
     */
    public static synchronized void ensureConfigVersion(Path configDir) {
        if (versionChecked) {
            return;
        }
        versionChecked = true;
        Path cpDir = configDir.resolve("chatpatches");
        Path versionFile = cpDir.resolve(".config-version");
        int diskVersion = 0;
        if (Files.isRegularFile(versionFile)) {
            try {
                diskVersion = Integer.parseInt(Files.readString(versionFile, StandardCharsets.UTF_8).trim());
            } catch (Exception ignored) {
                diskVersion = 0;
            }
        }
        if (diskVersion >= CONFIG_VERSION) {
            return;
        }
        try {
            Files.createDirectories(cpDir);
            List<Path> targets = List.of(
                    cpDir.resolve("1-translate.json"),
                    cpDir.resolve("2-readaloud.json"),
                    cpDir.resolve("3-display.json"),
                    cpDir.resolve("4-glossary.json"),
                    cpDir.resolve("5-record.json"),
                    cpDir.resolve("translate.json"),
                    cpDir.resolve("readAloud.json"),
                    cpDir.resolve("说明.txt"),
                    configDir.resolve("chatpatches.json")
            );
            for (Path p : targets) {
                Files.deleteIfExists(p);
            }
            GlossaryPack.refreshOfficialPacks(cpDir.resolve("glossary"));
            Files.writeString(versionFile, String.valueOf(CONFIG_VERSION), StandardCharsets.UTF_8);
            ChatPatches.LOGGER.info("[chatpatch] 检测到旧版配置（v{} -> v{}），已重建默认配置并更新官方术语包（chatlogs 与自定义术语表已保留）",
                    diskVersion, CONFIG_VERSION);
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 自动升级配置版本失败: {}", e.toString());
        }
    }

    /** 由 mod 初始化时调用一次。 */
    public static void init(Path configDir) {
        ensureConfigVersion(configDir);
        dir = configDir.resolve("chatpatches");
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            ChatPatches.LOGGER.warn("[chatpatch] 建配置目录失败: {}", e.toString());
        }
        migrate("1-translate.json", "translate.json");
        translate = load("1-translate.json", TranslateConfig.class, ConfigStore::defaultTranslate);
        // ★ 必须在 load 之后、任何 autoDetectLocal 之前：只有这里才知道
        //   "磁盘上原本有没有 enabled 这个键"（load 之后第一次 save 就会把它写上去）
        scanEnabledDecided("1-translate.json");
        migrateTranslate(translate);
        assignSlots(translate);   // ★ 分配稳定槽位号 + 把 activeProvider/outgoingProvider 从"名字"迁到槽位 ✓
        Language.setCustom(translate.languages);   // M6：用户自定义语言别名
        migrate("2-readaloud.json", "readAloud.json");
        readAloud = load("2-readaloud.json", ReadAloudConfig.class, ConfigStore::defaultReadAloud);
        scanEnabledDecided("2-readaloud.json");
        migrateReadAloudDefaults();
        assignSlots(readAloud);   // ★ 朗读侧也发号 ✓（翻译/朗读两边同一套身份规则 ✓）
        // ★ 5-record.json（D5 五份的最后一份）：之前一直缺，灌回条数写死在 ChatPatches 里。
        record = load("5-record.json", obro1961.chatpatches.chatlog.RecordConfig.class,
                obro1961.chatpatches.chatlog.RecordConfig::new);
        ensureReadme();
    }

    /**
     * 写一份 {@code 说明.txt}（只在新装/缺失时写，不覆盖用户改过的）。
     *
     * <p>D5/R10 要的就这一件事：<b>只靠文件名和这份对照表，就知道该改哪个文件</b>。
     * 以前五个文件散着，用户只能猜。
     */
    private static void ensureReadme() {
        Path p = dir.resolve("说明.txt");
        if (Files.isRegularFile(p)) {
            return;
        }
        String text = String.join(System.lineSeparator(),
                "想干什么                              改哪个文件",
                "------------------------------------  ------------------",
                "换翻译语言 / 填 API key              1-translate.json",
                "关掉朗读 / 换音色 / 音量              2-readaloud.json",
                "时间戳格式 / 名字颜色 / 聊天留多少条   3-display.json",
                "加缩写、术语、不翻译的词              4-glossary.json",
                "进服灌回多少条 / 分界线               5-record.json",
                "聊天记录存在哪                        chatlogs\\ 文件夹",
                "",
                "改完要重启游戏才生效（当前版本没有热加载命令；/chatstudy reload 尚未实现）。");
        try {
            Files.writeString(p, text, StandardCharsets.UTF_8);
            ChatPatches.LOGGER.info("[chatpatch] 生成配置说明：{}", p);
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 写说明.txt 失败: {}", e.toString());
        }
    }

    /**
     * <b>给每条服务商分配稳定槽位号，并把配置里的"名字引用"迁到"槽位号"</b>。
     *
     * <p>★ 用户要求「换成槽位」的落地处。三条后果一次解决（见 {@link ApiProvider#slot}）：
     * <ul>
     *   <li>名字空着也能用 ✓（身份是 slot ✓，不再看 name）</li>
     *   <li>改中文名随便改 ✓（{@code activeProvider} 存的是号 ✓）</li>
     *   <li>看门狗用 {@code title} 显示 ✓（不用认名字 ✓）</li>
     * </ul>
     *
     * <p><b>规则</b>：
     * <ol>
     *   <li>{@code slot <= 0} 的（新加的、老配置里的）→ 取"现有最大值 + 1" ✓</li>
     *   <li>某个号一旦分配，<b>删掉那条也不会把号给别人</b> ✓（留洞 ✓ 下次取 max+1 自然跳过）</li>
     *   <li>{@code activeProvider} / {@code outgoingProvider} 里如果是<b>名字</b> → 换成对应槽位号 ✓；
     *       已经是数字、或找不到 → 原样不动 ✓（让下游自己兜底）</li>
     * </ol>
     *
     * <p>只在真的改了东西时回写文件 ✓（不无脑写盘）
     */
    public static void assignSlots(TranslateConfig cfg) {
        if (cfg == null || cfg.providers == null) {
            return;
        }
        // ★ 发号基准 = max(现有最大号, 历史最高水位) ✗ —— 只取现有最大号会复用删掉的号 ✗
        //   （自测抓到的：7/8/9 删掉 9 → 现有最大变回 8 → 新加的又拿到 9 → 老配置"用 9 号"指错人 ✗）
        int max = Math.max(0, cfg.nextSlot);
        for (ApiProvider p : cfg.providers) {
            if (p != null && p.slot > max) {
                max = p.slot;
            }
        }
        boolean changed = false;
        for (ApiProvider p : cfg.providers) {
            if (p == null) {
                continue;
            }
            if (p.slot <= 0) {
                p.slot = ++max;
                changed = true;
                ChatPatches.LOGGER.info("[chatpatch] 分配槽位 #{} → {}",
                        p.slot, (p.title == null || p.title.isBlank()) ? p.name : p.title);
            }
        }
        // ★ 水位写回（只增不减 ✓）：删掉某条后，它的号也不会再发出去 ✓
        if (cfg.nextSlot != max) {
            cfg.nextSlot = max;
            changed = true;
        }
        String a = migrateProviderRef(cfg.providers, cfg.activeProvider);
        if (a != null) {
            ChatPatches.LOGGER.info("[chatpatch] activeProvider 迁移：{} → 槽位 {}", cfg.activeProvider, a);
            cfg.activeProvider = a;
            changed = true;
        }
        String o = migrateProviderRef(cfg.providers, cfg.outgoingProvider);
        if (o != null) {
            ChatPatches.LOGGER.info("[chatpatch] outgoingProvider 迁移：{} → 槽位 {}", cfg.outgoingProvider, o);
            cfg.outgoingProvider = o;
            changed = true;
        }
        if (changed) {
            saveTranslate();
        }
    }

    /**
     * 通用发号：给 {@code slot <= 0} 的补齐 ✓，返回新的历史水位 ✓。
     *
     * <p>翻译和朗读共用这一份 ✓（两边规则必须一样 ✗ 否则又是两套）
     */
    private static int assignSlotsTo(java.util.List<ApiProvider> list, int highWater) {
        int max = Math.max(0, highWater);
        if (list == null) {
            return max;
        }
        for (ApiProvider p : list) {
            if (p != null && p.slot > max) {
                max = p.slot;
            }
        }
        for (ApiProvider p : list) {
            if (p == null) {
                continue;
            }
            if (p.slot <= 0) {
                p.slot = ++max;
                ChatPatches.LOGGER.info("[chatpatch] 分配槽位 #{} → {}",
                        p.slot, (p.title == null || p.title.isBlank()) ? p.name : p.title);
            }
        }
        return max;
    }

    /** 朗读侧的槽位分配 + activeProvider 名字→号迁移 ✓ */
    public static void assignSlots(ReadAloudConfig cfg) {
        if (cfg == null || cfg.providers == null) {
            return;
        }
        int max = assignSlotsTo(cfg.providers, cfg.nextSlot);
        boolean changed = cfg.nextSlot != max;
        cfg.nextSlot = max;
        String a = migrateProviderRef(cfg.providers, cfg.activeProvider);
        if (a != null) {
            ChatPatches.LOGGER.info("[chatpatch] 朗读 activeProvider 迁移：{} → 槽位 {}", cfg.activeProvider, a);
            cfg.activeProvider = a;
            changed = true;
        }
        if (changed) {
            save("2-readaloud.json", cfg);
        }
    }

    /**
     * 把"名字引用"换成"槽位号引用"。
     *
     * @return 新的引用（槽位号字符串）；已经是数字 / 找不到 / 空 → {@code null}（表示不需要改）
     */
    public static String migrateProviderRef(java.util.List<ApiProvider> list, String ref) {
        if (ref == null || ref.isBlank() || ref.matches("\\d+")) {
            return null;   // 空 / 已经是槽位号 ✓
        }
        for (ApiProvider p : list) {
            if (p == null || p.slot <= 0) {
                continue;
            }
            if (ref.equals(p.name) || ref.equals(p.title)) {
                return String.valueOf(p.slot);
            }
        }
        return null;   // 认不出来 → 保持原样，让下游自己兜底 ✓
    }

    /**
     * D9 一次性默认值迁移：把老文件里的 {@code onlyWhenTranslated: true} 改成 {@code false}。
     *
     * <p><b>为什么需要</b>：D9 把<b>代码默认值</b>改成了 false，但老用户的
     * {@code readAloud.json} 里早就写着 {@code true} —— 那是<b>旧默认值被写成文件</b>的结果，
     * 不是用户的选择。按 C5「配置说了算」，文件里的值赢 → 默认值改了等于没改。
     * 实测日志：`自动朗读：开（... 只读翻译过的消息 = true ...）`。
     *
     * <p><b>怎么判"是旧文件"</b>：看文件里<b>有没有 {@code schemaVersion} 这个键</b>。
     * 不能用字段值判 —— Gson 缺键时会保留字段初始值（10-13 的坑），
     * 那样老文件会"看起来已经是新版"。
     *
     * <p>补上键之后就不会再跑：用户以后手改 true 也保留（C5）。
     */
    private static void migrateReadAloudDefaults() {
        Path p = dir.resolve("2-readaloud.json");
        if (!Files.isRegularFile(p)) {
            return;
        }
        try {
            String raw = Files.readString(p, StandardCharsets.UTF_8);
            if (raw.contains("\"schemaVersion\"")) {
                return;   // 新文件（已经迁移过）
            }
            // 老字段 onlyWhenTranslated 已删除：按它的值等价搬到新三段式
            boolean oldTrue = raw.matches("(?s).*\"onlyWhenTranslated\"\\s*:\\s*true.*");
            boolean changed = false;
            if (oldTrue) {
                readAloud.readOriginal = false;
                readAloud.readTranslation = true;
                changed = true;
            }
            readAloud.schemaVersion = 2;
            save("2-readaloud.json", readAloud);
            if (changed) {
                ChatPatches.LOGGER.info("[chatpatch] 朗读配置迁移：老 onlyWhenTranslated=true → 只读译文（readOriginal=false, readTranslation=true）"
                        + "；想改回读原文请在朗读页打开「读原文」");
            } else {
                ChatPatches.LOGGER.info("[chatpatch] 朗读配置补上 schemaVersion=2（D9 迁移标记）");
            }
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 朗读配置 D9 迁移失败（继续用当前值）: {}", e.toString());
        }
    }

    // 说明：配置【只在启动时读一次】。
    // 用户在文件里改完要生效 —— 重启游戏，或打 `/chatstudy reload`。
    // （曾经做过"存盘 1 秒自动生效"的热加载，用户明确要求改回重启生效：
    //   编辑过程中间态被读进去太意外，重启更可预期。）

    /**
     * 修掉老配置里那个<b>用不了的模型名</b>。
     *
     * <p>默认值曾经写成 {@code deepseek-flash} —— 那是个"思考型"模型：推理会把 token 烧光。
     * 实测同一台机器同一把 key：
     * <pre>
     *   deepseek-flash 不设上限 : 17984 / 22793 / 36494 ms，可见答案 6 个字却烧了 2872 / 3686 / 6416 token
     *   deepseek-flash 加上限   : 返回【空】
     *   deepseek-chat           : 577 ms，答案正确
     * </pre>
     * 于是每次调用都超时 → 吃光总预算 → 降级也没机会 → 表现就是"翻译总是不出来"。
     *
     * <p><b>只改官方 DeepSeek 的 {@code deepseek-flash}</b> —— 别的厂商/中转如果有同名模型，
     * 不动它。改动会写回配置文件并留一行日志。
     */
    /**
     * 目标语言要不要纠正。
     *
     * <p>规则：<b>当前值 == 硬编码默认（{@code TranslateConfig} 里的「简体中文」）
     * 且 本构建默认不是它</b> → 纠正成本构建默认。
     *
     * <p>换成人话：换上一个"默认越南语"的 jar 之后，那些还停留在出厂中文默认值的配置
     * 会被自动纠正 ✓；而用户自己设过语言的（英文/日语/越南语…）一律不碰 ✓；
     * **主版构建里这条永远不触发**（它的构建默认就是简体中文）✓
     *
     * <p>抽成 public static 是为了能单独测 —— 判错会把用户的语言设置改掉，
     * 而且"配置迁移"这类代码错一次可能几个月没人发现。
     *
     * @return 新的目标语言；不需要纠正返回 {@code null}
     */
    public static String migrateTargetLanguage(String current, String buildDefault, String hardcodedDefault) {
        if (current == null || current.isBlank() || buildDefault == null || buildDefault.isBlank()) {
            return null;
        }
        if (current.equals(buildDefault)) {
            return null;   // 已经就是本构建的默认
        }
        if (hardcodedDefault != null && current.equals(hardcodedDefault)) {
            return buildDefault;   // 停在出厂默认 → 按本构建的默认纠正
        }
        return null;       // 用户自己设过 → 不碰
    }

    /**
     * mymemory 的地址曾经<b>写死 {@code langpair=en|zh-CN}</b> ✗ —— 修掉它。
     *
     * <p>为什么必须迁移（而不是改默认值就完事）：默认值只对**新建的配置**生效 ✗，
     * 老配置里那行死值会一直在。而它的危害很隐蔽：
     * <pre>
     *   首选源（B站）正常 → 根本轮不到 mymemory → 看不出问题 ✓
     *   B站 一限流(503)   → 降级到 mymemory → 它永远翻中文 ✗
     * </pre>
     * 用户看到的是"越南语版把英语翻成了中文"，而根因在一个兜底源的 URL 里 ✗。
     *
     * <p>改成 {@code {langpair}} 之后它跟着 translate.json 的目标语言走 ✓。
     *
     * @return 修好的 endpoint；不需要修返回 {@code null}
     */
    public static String migrateMymemoryEndpoint(String endpoint) {
        if (endpoint == null || !endpoint.contains("mymemory")) {
            return null;
        }
        if (endpoint.contains("langpair={langpair}")) {
            return null;   // 已经是新写法
        }
        String fixed = endpoint
                .replace("langpair=en%7Czh-CN", "langpair={langpair}")
                .replace("langpair=en|zh-CN", "langpair={langpair}");
        return fixed.equals(endpoint) ? null : fixed;
    }

    public static void migrateTranslate(TranslateConfig cfg) {
        if (cfg == null || cfg.providers == null) {
            return;
        }

        // ❻ 语言字段：★★ 2026-10-14 **全部撤掉自动纠正** ✗✗
        //
        //    【为什么撤】用户实测：「还是越南语」——
        //    他在越南语 jar 的实例里把 targetLanguage 改成「简体中文」✗，
        //    下次启动被【自动迁移改回越南语】✗，日志里还写着
        //    「不想要就自己改 translate.json 的 targetLanguage」——**但改了没用** ✗✓
        //
        //    根因：自动纠正**分不出**「这是出厂默认值」还是「用户明确要中文」✗。
        //    它跟用户的两条明确要求直接冲突：
        //      「不搞自动检测语言了，改成严格按照配置文件吧，这样不容易出bug」
        //      「把配置的语言跟对照表锁死，以免出bug」
        //    ⇒ **配置至上** ✓：翻译成什么语言，由 translate.json 说了算，程序不许替用户改 ✗
        //
        //    代价（如实说）：换上越南语 jar 之后，一份【旧的出厂中文配置】不会再自动变越南语 ✗。
        //    替代方案更可预测 ✓：越南语分发包里**带一份写好「越南语」的 translate.json** ✓
        //    （zip 里就是这么做的 ✓），用户放进去即可，不存在"猜"的环节 ✓。
        //
        //    ★ 下面这三个字段【只在缺失时补默认】✓（新字段/字段被删的情况 ✓），
        //      绝不根据"它等于出厂值"去改用户已写下的内容 ✗。
        if (cfg.sourceLanguage == null || cfg.sourceLanguage.isBlank()) {
            cfg.sourceLanguage = defaultTranslate().sourceLanguage;
            ChatPatches.LOGGER.info("[chatpatch] 配置迁移：入站源语言缺失 → {}", cfg.sourceLanguage);
            saveTranslate();
        }
        if (cfg.targetLanguage == null || cfg.targetLanguage.isBlank()) {
            cfg.targetLanguage = defaultTranslate().targetLanguage;
            ChatPatches.LOGGER.info("[chatpatch] 配置迁移：目标语言缺失 → {}", cfg.targetLanguage);
            saveTranslate();
        }
        if (cfg.outgoingSourceLanguage == null || cfg.outgoingSourceLanguage.isBlank()) {
            cfg.outgoingSourceLanguage = defaultTranslate().outgoingSourceLanguage;
            ChatPatches.LOGGER.info("[chatpatch] 配置迁移：出站源语言缺失 → {}", cfg.outgoingSourceLanguage);
            saveTranslate();
        }

        // ❺ 单次超时：老默认 8000 → 新默认 4000
        //
        //    ★ 只在【正好等于旧默认 8000】时改 —— 用户自己调过的（网络差设了 15000 之类）一律不碰 ✓
        //    为什么改：B站免费源开始限流（大量 request timed out），而它健康时只要 300~1000ms ✗ ——
        //    给它 8 秒纯属浪费：每条消息先干等 8 秒才降级，用户看到的是"半天不出译文"，像坏了 ✗
        if (cfg.timeoutMs == 8000) {
            cfg.timeoutMs = new TranslateConfig().timeoutMs;
            ChatPatches.LOGGER.info("[chatpatch] 配置迁移：单次超时 8000 → {}ms"
                            + "（8000 是旧默认；免费源限流时等 8 秒才降级太久。自己调过的值不会被动）",
                    cfg.timeoutMs);
            saveTranslate();
        }

        // ❹ mymemory 的地址曾经写死中文 → 改成跟着目标语言走（越南语用户的关键修复）
        for (ApiProvider p : cfg.providers) {
            String fixed = p == null ? null : migrateMymemoryEndpoint(p.endpoint);
            if (fixed != null) {
                ChatPatches.LOGGER.info("[chatpatch] 配置迁移：{} 的地址里写死了 langpair=en|zh-CN ✗ —— "
                        + "它会让【非中文目标】的降级翻译永远出中文。已改成 {{langpair}} 占位符，"
                        + "现在跟着 targetLanguage 走", p.name);
                p.endpoint = fixed;
                saveTranslate();
            }
        }

        // ❸ 目标语言：把"从别的构建带过来的旧默认值"纠正成本构建的默认值。
        //
        //    ★ 为什么必须做：{@code defaultTranslate()} 只在【配置文件不存在】时才生效 ✗。
        //      用户以前启动过、配置里写着「简体中文」，那么换上越南语 jar 之后
        //      配置里的 简体中文 照样赢 → **界面还是中文**，看起来像 jar 没生效 ✗
        //      （用户实测：「我用的是工作区的那个，但是还是中文」）。
        //
        //    ★ 为什么这样写是安全的：
        //      - 只有【当前值正好等于硬编码默认（简体中文）】且【本构建默认不是它】时才动；
        //        用户自己设成英文/日语/越南语的，一律不碰 ✓
        // ❸ ★★ 2026-10-14 **撤掉**目标语言的自动纠正 ✗✗（原来在这儿调用 migrateTargetLanguage）
        //
        //    原来是这么想的：{@code defaultTranslate()} 只在【配置文件不存在】时生效 ✗，
        //    所以用户以前启动过、配置里写着「简体中文」，换上越南语 jar 之后照样是中文 ✗，
        //    看起来像 jar 没生效（用户实测：「我用的是工作区的那个，但是还是中文」）——
        //    于是做了"出厂默认值 → 本构建默认"的自动纠正。
        //
        //    【为什么现在必须撤】它**分不出**「出厂默认值」和「用户明确要中文」✗。
        //    实测现场（越南语实例）：
        //      · 用户把 targetLanguage 改成「简体中文」✗
        //      · 下次启动被自动改回「越南语」✗
        //      · 日志还写着「不想要就自己改 translate.json」——**改了没用** ✗✓
        //    这跟用户两条明确要求直接冲突：
        //      「不搞自动检测语言，严格按照配置文件」「把配置的语言跟对照表锁死」
        //    ⇒ **配置至上** ✓：翻成什么语言由 translate.json 说了算，程序不许替用户改 ✗
        //
        //    代价（如实说）：换上越南语 jar 后，一份【旧的出厂中文配置】不会再自动变越南语 ✗。
        //    替代方案更可预测 ✓：越南语分发包里**带一份写好「越南语」的 translate.json** ✓
        //    （zip 里就是这么做的 ✓）—— 加上面 ❻ 那段"缺失才补"的兜底 ✓，不存在猜的环节 ✓。
        //
        //    ★ migrateTargetLanguage() 函数本身保留 ✓（逻辑仍正确、有自测 ✓），
        //      只是**不再被调用** —— 它是"如果将来要做一次性迁移"的现成材料 ✓。
        //        

        // ① 补上"免费：B站 Index-Translate"这个源（老配置里没有）
        //
        //    为什么要自动补：这个源**免费、免注册、免 Key**，实测质量还比通用模型好（见 defaultTranslate）。
        //    老配置里没有它，用户就只能继续付费。
        //    只补一次：已经有一个指向 index-translate.bilibili.com 的源就不动。
        //
        //    ⚠️ 它会把聊天内容发到 B站服务器 —— 和用 deepseek 是同一类行为，
        //       不是新增的隐私面；不想要就把这个源 enabled 改成 false。
        boolean hasBili = false;
        for (ApiProvider p : cfg.providers) {
            if (p != null && p.baseUrl != null && p.baseUrl.contains("index-translate.bilibili.com")) {
                hasBili = true;
                break;
            }
        }
        if (!hasBili) {
            ApiProvider bili = new ApiProvider();
            bili.name = "bili";
            bili.title = "免费：B站 Index-Translate";
            bili.baseUrl = "https://index-translate.bilibili.com/v1";
            bili.model = "Index-Translate-35B-A3B";
            cfg.providers.add(0, bili);
            cfg.activeProvider = "bili";
            // ★ 出站是【另一个字段】—— 上次只改了 activeProvider，出站还挂在 mymemory 上，
            //   于是译文质量突然变得很烂（实测输出 `Hello ando` / `I speak English or Chinese n`
            //   这种被截断的东西）。两个字段都要设，这才是"换个源"的完整动作。
            if (cfg.outgoingProvider == null || cfg.outgoingProvider.isBlank()
                    || "mymemory".equalsIgnoreCase(cfg.outgoingProvider)) {
                cfg.outgoingProvider = "bili";
            }
            ChatPatches.LOGGER.info("[chatpatch] 配置迁移：加入免费源「B站 Index-Translate」并设为首选"
                    + "（入站 activeProvider + 出站 outgoingProvider 都改；免注册免 Key；"
                    + "不想要就把 translate.json 里 bili 的 enabled 改成 false）");
            saveTranslate();
        }
        // 已经加过 bili、但出站还指着 mymemory 的（上一版迁移漏掉的那半边）—— 补一次
        if (hasBili && "mymemory".equalsIgnoreCase(cfg.outgoingProvider)) {
            cfg.outgoingProvider = "bili";
            ChatPatches.LOGGER.info("[chatpatch] 配置迁移：出站翻译源 mymemory → bili"
                    + "（出站是独立字段，上一版迁移只改了入站）");
            saveTranslate();
        }
        // 老配置里没有的字段补默认值 —— 缺字段 Gson 会留 null，
        // 代码若把 null 当成"用户显式留空"，功能就会静默失效。
        if (cfg.channelCommands == null) {
            cfg.channelCommands = new java.util.ArrayList<>(TranslateConfig.defaultChannelCommands());
        }
        if (cfg.systemKeywords == null) {
            cfg.systemKeywords = new java.util.ArrayList<>(TranslateConfig.defaultSystemKeywords());
        }
        boolean changed = false;
        for (ApiProvider p : cfg.providers) {
            if (p == null || !"deepseek-flash".equalsIgnoreCase(p.model)) {
                continue;
            }
            if (p.baseUrl == null || !p.baseUrl.contains("api.deepseek.com")) {
                continue;   // 不是官方端点，可能是用户特意选的，不碰
            }
            p.model = "deepseek-chat";
            changed = true;
            ChatPatches.LOGGER.info("[chatpatch] 配置迁移：{} 的模型 deepseek-flash → deepseek-chat"
                    + "（deepseek-flash 是思考型模型，推理会烧光 token、做不了聊天翻译）", p.name);
        }
        if (changed) {
            saveTranslate();
        }
        ensureFreeProviders(cfg);
    }

    /** 自动补齐 Google GTX 与 Microsoft Edge 免费源（仅在老配置缺失时补一次）。 */
    private static void ensureFreeProviders(TranslateConfig cfg) {
        if (cfg == null || cfg.providers == null) {
            return;
        }
        boolean hasGoogle = false;
        boolean hasEdge = false;
        for (ApiProvider p : cfg.providers) {
            if (p == null) continue;
            String key = ((p.name == null ? "" : p.name) + " " + (p.endpoint == null ? "" : p.endpoint) + " " + (p.baseUrl == null ? "" : p.baseUrl)).toLowerCase(java.util.Locale.ROOT);
            if (key.contains("google")) hasGoogle = true;
            if (key.contains("edge")) hasEdge = true;
        }
        boolean added = false;
        if (!hasGoogle) {
            ApiProvider google = new ApiProvider();
            google.name = "google";
            google.title = "免费：Google 翻译";
            google.endpoint = "https://translate.googleapis.com/translate_a/single?client=gtx&sl={source}&tl={target}&dt=t&q={text}";
            google.slot = ++cfg.nextSlot;
            google.enabled = true;
            cfg.providers.add(google);
            added = true;
        }
        if (!hasEdge) {
            ApiProvider edge = new ApiProvider();
            edge.name = "edge";
            edge.title = "免费：Microsoft Edge";
            edge.type = "edge";
            edge.baseUrl = "https://api-edge.cognitive.microsofttranslator.com";
            edge.slot = ++cfg.nextSlot;
            edge.enabled = true;
            cfg.providers.add(edge);
            added = true;
        }
        if (added) {
            saveTranslate();
            ChatPatches.LOGGER.info("[chatpatch] 已补齐免费翻译源（Google / Edge）");
        }
    }

    /** 给翻译层用。 */
    /**
     * 一次性迁移：把代码内置的旧服务商搬进界面管理的条目（2026-10-27）。
     *
     * <p>背景：早期内置 {@code deepseek} / {@code local} 等条目，后加的界面只编辑
     * {@code 在线} / {@code 本地} / {@code 免费槽位1}。结果"能用的条目界面上看不见"。
     * 这里把旧条目就地改名并转移字段，之后界面就是唯一入口。
     */
    private static void migrateLegacyProviders(TranslateConfig cfg) {
        if (cfg == null || cfg.providers == null) {
            return;
        }
        boolean changed = false;
        changed |= renameIfMissing(cfg, "deepseek", "在线");
        changed |= renameIfMissing(cfg, "local", "本地");
        if (changed) {
            saveTranslate();
            ChatPatches.LOGGER.info("[chatpatch] 服务商已迁移到界面条目：{}",
                    cfg.providers.stream().map(p -> p.name).toList());
        }
    }

    /** 旧名字存在、新名字不存在 → 直接改名保留字段。 */
    private static boolean renameIfMissing(TranslateConfig cfg, String oldName, String newName) {
        ApiProvider oldP = null;
        boolean hasNew = false;
        for (ApiProvider p : cfg.providers) {
            if (p == null) {
                continue;
            }
            if (oldName.equals(p.name)) {
                oldP = p;
            }
            if (newName.equals(p.name)) {
                hasNew = true;
            }
        }
        if (oldP == null || hasNew) {
            return false;
        }
        oldP.name = newName;
        oldP.title = newName;
        // ★ 2026-11-01：身份改成槽位号后，**activeProvider 里存的是数字** ✓
        //   ⇒ 改名时**不能再**去动 activeProvider ✗（那会把数字写成名字，直接失配 ✗）
        //   只有老配置里还是"名字"的情况才跟着改 ✓（一次性兼容 ✓）
        if (!oldName.matches("\\d+") && oldName.equals(cfg.activeProvider)) {
            cfg.activeProvider = newName;
        }
        return true;
    }
    public static TranslateConfig translate() {
        if (translate == null) {
            translate = defaultTranslate();
        }
        migrateLegacyProviders(translate);
        return translate;
    }

    /** 给朗读层用。 */
    public static ReadAloudConfig readAloud() {
        if (readAloud == null) {
            readAloud = defaultReadAloud();
        }
        return readAloud;
    }

    /**
     * 给记录层用（{@code 5-record.json}：灌回条数 / 历史分界 / 删除策略 / debug）。
     *
     * <p>没加载过就给默认值 —— 不写盘（写盘发生在 {@code init} 或界面保存时），
     * 免得自测里凭空造出一个用户的配置文件。
     */
    public static obro1961.chatpatches.chatlog.RecordConfig record() {
        if (record == null) {
            record = new obro1961.chatpatches.chatlog.RecordConfig();
        }
        return record;
    }

    /** 保存记录层配置。 */
    public static void saveRecord() {
        save("5-record.json", record());
    }
    /** 保存翻译配置。 */
    public static void saveTranslate() {
        save("1-translate.json", translate());
    }

    /** 保存朗读配置。 */
    public static void saveReadAloud() {
        save("2-readaloud.json", readAloud());
    }

    /** 配置目录（术语表等也放这里）。 */
    public static Path dir() {
        return dir;
    }

    /** 按 name 找服务商（翻译用）；找不到返回 null。 */
    /**
     * 按引用找服务商：<b>先当槽位号找</b> ✓，再退回当名字找（兼容老调用）✓。
     *
     * <p>★ 2026-11-01：身份改槽位号后，调用方传进来的 {@code id} 是 "3" 这种数字 ✗，
     * 只按名字找会全部返回 null ✗ → 翻译链里"语言能力过滤"那一关会把所有源都跳过 ✗。
     * 所以这里两样都认 ✓（行为对老调用不变 ✓）
     */
    public static ApiProvider find(String ref) {
        if (ref == null) {
            return null;
        }
        String key = ref.trim();
        // ① 槽位号
        if (key.matches("\\d+")) {
            int slot = Integer.parseInt(key);
            for (ApiProvider p : translate().providers) {
                if (p != null && p.slot == slot) {
                    return p;
                }
            }
        }
        // ② 老路子：按名字（兼容）
        for (ApiProvider p : translate().providers) {
            if (p != null && key.equals(p.name)) {
                return p;
            }
        }
        return null;
    }

    /** 按 name 找<b>能朗读</b>的服务商；找不到返回 null。 */
    public static ApiProvider findSpeak(String ref) {
        if (ref == null) {
            return null;
        }
        String key = ref.trim();
        // ★ 2026-11-01：朗读侧也改成槽位号了 ✓ —— 两种都认（老配置里还是名字 ✓）
        for (ApiProvider p : readAloud().providers) {
            if (p == null || !p.canSpeak()) {
                continue;
            }
            if (key.matches("\\d+") ? p.slot == Integer.parseInt(key) : key.equals(p.name)) {
                return p;
            }
        }
        return null;
    }

    /** 朗读引擎的优先级顺序：当前选中的排第一，其余按列表顺序跟在后面（自动降级）。 */
    public static List<ApiProvider> speakOrder() {
        List<ApiProvider> list = order(readAloud().providers, readAloud().activeProvider);
        // 本地 HTTP 引擎（有地址）优先于系统语音：用户配了 GPT-SoVITS 就是要用它
        list.sort((a, b) -> Integer.compare(speakRank(a), speakRank(b)));
        return list;
    }

    /** 0 = 在线（公网地址）；1 = 本地 HTTP；2 = 系统语音（兜底）；3 = 其它。 */
    private static int speakRank(ApiProvider p) {
        if (p == null) {
            return 3;
        }
        if ("local".equalsIgnoreCase(p.type) || "system".equalsIgnoreCase(p.type)) {
            return 2; // 系统语音永远兜底
        }
        String u = p.baseUrl == null ? "" : p.baseUrl.toLowerCase(java.util.Locale.ROOT);
        if (u.isBlank()) {
            return "piper".equalsIgnoreCase(p.type) ? 1 : 3;
        }
        if (u.contains("127.0.0.1") || u.contains("localhost")) {
            return 1; // 本地 HTTP（本地朗读 / GPT-SoVITS / Kokoro / Piper 等）
        }
        return 0; // 在线
    }

    /** 翻译源的优先级顺序。 */
    public static List<ApiProvider> translateOrder() {
        return order(translate().providers, translate().activeProvider);
    }

    private static List<ApiProvider> order(List<ApiProvider> all, String active) {
        List<ApiProvider> out = new ArrayList<>();
        if (all == null) {
            return out;
        }
        ApiProvider first = null;
        for (ApiProvider p : all) {
            if (p == null || !p.enabled) {
                continue;
            }
            // ★ 2026-11-01：active 现在是【槽位号】("3") ✗ —— 只比名字永远匹配不上 ✗
            //   两种都认 ✓：数字比 slot ✓，老配置里的名字比 name ✓
            boolean isActive;
            if (active == null || active.isBlank()) {
                isActive = false;
            } else if (active.matches("\\d+")) {
                isActive = p.slot == Integer.parseInt(active);
            } else {
                isActive = active.equals(p.name);
            }
            if (isActive) {
                first = p;
            } else {
                out.add(p);
            }
        }
        if (first != null) {
            out.add(0, first);
        }
        return out;
    }

    // ---- 内部 ----

    /**
     * 配置改名接管：新名不存在、旧名存在时，把旧文件复制成新名（内容一个字不动）。
     * 旧文件保留不删——用户回退旧版本也还能用。
     */
    private static void migrate(String file, String legacy) {
        Path p = dir.resolve(file);
        Path old = dir.resolve(legacy);
        if (Files.isRegularFile(p) || !Files.isRegularFile(old)) {
            return;
        }
        try {
            Files.copy(old, p);
            ChatPatches.LOGGER.info("[chatpatch] 配置改名：{} → {}（旧文件保留）", legacy, file);
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 生成 {} 失败（继续读旧文件）: {}", file, e.toString());
        }
    }
    /**
     * 读一份配置。<b>读失败（文件损坏/格式不对）时只在本进程用默认值，绝不写盘覆盖。</b>
     *
     * <p>★ 这一点是踩出来的（2026-11-23 复盘丢 key 事故）：原来这里解析失败就
     * {@code save(file, defaults)} 把默认配置写回磁盘，<b>用户的文件被就地冲掉</b>。
     * 而 {@code apiKey} 这类东西没有任何副本 —— 一次坏 JSON、一次手抖少个逗号，
     * 就能让配好的 key 永久消失，且当时只留下一行 warn，事后无从追查。
     *
     * <p>现在改成：
     * <ol>
     *   <li>原文件<b>先备份</b>成 {@code <名字>.broken-<时间戳>}（用户的原文仍在磁盘上，可人工抢救）</li>
     *   <li>本进程用默认值继续跑（功能不至于瘫）</li>
     *   <li><b>不覆盖</b>原文件 —— 用户把 JSON 改好重启即可，改好之前他的内容一个字节没动</li>
     * </ol>
     *
     * <p>只有"文件本来就不存在"（全新安装）才写一份默认配置。
     */
    private static <T> T load(String file, Class<T> type, java.util.function.Supplier<T> defaults) {
        Path p = dir.resolve(file);
        if (Files.isRegularFile(p)) {
            try {
                T v = GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), type);
                if (v != null) {
                    return v;
                }
                ChatPatches.LOGGER.warn("[chatpatch] 配置 {} 内容为空（null），本次用默认值", file);
            } catch (Exception e) {
                backupBroken(p);
                ChatPatches.LOGGER.warn("[chatpatch] 读配置 {} 失败，本次先用默认值，"
                        + "【没有覆盖你的文件】（把 JSON 改好再重启即可）: {}", file, e.toString());
                return defaults.get();
            }
            return defaults.get();
        }
        // 全新安装：文件不存在 → 写一份默认配置
        T v = defaults.get();
        save(file, v);
        return v;
    }

    /** 把解析失败的原文件另存一份，供人工抢救（绝不删、绝不覆盖原文件）。 */
    private static void backupBroken(Path p) {
        try {
            String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(new java.util.Date());
            Path bak = p.resolveSibling(p.getFileName() + ".broken-" + stamp);
            Files.copy(p, bak);
            ChatPatches.LOGGER.warn("[chatpatch] 已备份损坏的配置到 {}（原文件保持不动）", bak);
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 备份损坏配置失败（继续）: {}", e.toString());
        }
    }

    // ==================== 「用户关掉的不要自动打开」支持 ====================
    //
    // ★ 为什么需要（2026-11-23 修）：菜单打开时会探测本机端口并 autoDetectLocal，
    //   原来它无条件把 enabled 改成 true —— 于是"我关了混元，下次开菜单又自己打开了"。
    //   判据只能是【磁盘上有没有 enabled 这个键】：
    //     · 没有 → 全新条目 / 老配置，属于"还没表态" → 允许自动启用 ✓
    //     · 有   → 用户表过态（哪怕值是 false）→ 一律不许改 ✓
    //   这里只记录"哪些 [文件, 槽位] 是有这个键的"，不改任何配置内容。

    /** 磁盘上明确写过 enabled 的条目，键 = "文件名#槽位"。 */
    private static final java.util.Set<String> ENABLED_DECIDED = new java.util.HashSet<>();

    private static String decidedKey(String file, ApiProvider p) {
        int slot = p == null ? 0 : p.slot;
        if (slot > 0) {
            return file + "#" + slot;
        }
        // 没槽位的老条目退化成按名字（跟 matchSlot 同一套兜底）
        return file + "#name:" + (p == null || p.name == null ? "" : p.name);
    }

    /** 这个条目在磁盘上是否已经明确写过 {@code enabled}（= 用户表过态）。 */
    public static boolean isEnabledDecided(ApiProvider p) {
        if (p == null) {
            return false;
        }
        return ENABLED_DECIDED.contains(decidedKey("1-translate.json", p))
                || ENABLED_DECIDED.contains(decidedKey("2-readaloud.json", p));
    }

    /** 标记为"已表态"，本次运行内不再自动改它的开关。 */
    public static void markEnabledDecided(ApiProvider p) {
        if (p == null) {
            return;
        }
        ENABLED_DECIDED.add(decidedKey("1-translate.json", p));
        ENABLED_DECIDED.add(decidedKey("2-readaloud.json", p));
    }

    /**
     * 从磁盘文件里读出"哪些条目写了 enabled 键"，填进 {@link #ENABLED_DECIDED}。
     *
     * <p>在 {@code load()} 读完之后调用一次。解析失败就当作"全都没表态"
     * （宁可多自动启用一次，也不要因为读不出来就卡住新装用户的功能）。
     */
    private static void scanEnabledDecided(String file) {
        Path p = dir.resolve(file);
        if (!Files.isRegularFile(p)) {
            return;
        }
        try {
            com.google.gson.JsonObject root = com.google.gson.JsonParser
                    .parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            com.google.gson.JsonArray list = providersOf(root);
            if (list == null) {
                return;
            }
            for (com.google.gson.JsonElement e : list) {
                if (!e.isJsonObject()) {
                    continue;
                }
                com.google.gson.JsonObject o = e.getAsJsonObject();
                if (o.get("enabled") == null) {
                    continue;   // 没有这个键 → 还没表态
                }
                int slot = slotOf(o);
                String key = slot > 0
                        ? file + "#" + slot
                        : file + "#name:" + str(o, "name");
                ENABLED_DECIDED.add(key);
            }
        } catch (Exception e) {
            ChatPatches.LOGGER.warn("[chatpatch] 读 {} 的 enabled 键失败（当作未表态）: {}", file, e.toString());
        }
    }
    /** 会被「空值不落盘」规则保护的字段名。 */
    private static final java.util.Set<String> KEEP_ON_DISK_KEYS = java.util.Set.of(
            "apiKey", "authPrefix");

    private static void save(String file, Object value) {
        if (dir == null || value == null) {
            return;
        }
        try {
            String text = GSON.toJson(value);
            text = keepSecretOnDisk(file, text);
            Files.writeString(dir.resolve(file), text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            ChatPatches.LOGGER.warn("[chatpatch] 写配置 {} 失败: {}", file, e.toString());
        }
    }

    /**
     * <b>空密钥不落盘</b> —— 保住用户磁盘上已有的 {@code apiKey}。
     *
     * <p><b>为什么必须做</b>（2026-11-23 实测丢过一次真 key）：
     * {@code apiKey} 是明文交给插件保存的，而界面里那个输入框绑的是内存字段
     * （见 {@code ChatStudyYaclScreen} 的「在线翻译 → API Key」）。只要用户在界面
     * 里<strong>碰过一次空白输入框并保存</strong>，或者某次迁移/saveTranslate
     * 在字段为空时整文件重写，<b>磁盘上那把还能用的 key 就被 "" 覆盖，静默消失</b>，
     * 而且日志一个字都不会报 —— 用户只会看到"密钥莫名其妙没了"。
     * 实测现场：{@code 1-translate.json} 里「在线」的 35 位 key 在 11-01 前后
     * 从 {@code sk-...} 变成空串，那天起翻译一路降级到免费源。
     *
     * <p><b>规则</b>（只对加密/凭据类字段、且<b>空值</b>生效）：
     * <ul>
     *   <li>磁盘上该槽位<b>有值</b>、内存里<b>是空</b> → <b>保留磁盘值</b>（不让空值把真 key 冲掉）</li>
     *   <li>内存里有值 → 照常写入（含用户改 key）</li>
     *   <li>磁盘上本来也空 → 写空（保持原样）</li>
     * </ul>
     *
     * <p><b>代价（如实说）</b>：界面上<b>清不掉</b>已保存的 key —— 要清得直接编辑
     * JSON 或换一个槽位。这是刻意的取舍：误删一次是"翻译静默失效、极难察觉"，
     * 而清不掉只是"多一步手工"，前者严重得多。
     *
     * <p>只碰 {@code providers} 里对象的这两个字段；其它字段、其它文件一律不动。
     *
     * @return 可能被修补过的 JSON 文本；任何异常都返回原文（宁可写空也不能写坏文件）
     */
    private static String keepSecretOnDisk(String file, String text) {
        Path p = dir.resolve(file);
        if (!Files.isRegularFile(p)) {
            return text;   // 首次生成，没有可保护的值
        }
        try {
            com.google.gson.JsonObject old = com.google.gson.JsonParser
                    .parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            com.google.gson.JsonObject now = com.google.gson.JsonParser.parseString(text).getAsJsonObject();
            com.google.gson.JsonArray oldList = providersOf(old);
            com.google.gson.JsonArray nowList = providersOf(now);
            if (oldList == null || nowList == null) {
                return text;
            }
            boolean patched = false;
            for (com.google.gson.JsonElement ne : nowList) {
                if (!ne.isJsonObject()) {
                    continue;
                }
                com.google.gson.JsonObject n = ne.getAsJsonObject();
                com.google.gson.JsonObject o = matchSlot(oldList, n);
                if (o == null) {
                    continue;
                }
                for (String key : KEEP_ON_DISK_KEYS) {
                    String oldVal = str(o, key);
                    if (oldVal.isEmpty() || !str(n, key).isEmpty()) {
                        continue;   // 磁盘本来就空 / 内存里有值 → 不干预
                    }
                    n.addProperty(key, oldVal);
                    patched = true;
                    ChatPatches.LOGGER.warn("[chatpatch] {} 里的空 {} 没有落盘，"
                            + "保留了原值（槽位 #{}「{}」）—— 空值不能把已保存的凭据冲掉",
                            file, key, slotOf(n), (str(n, "title").isEmpty() ? str(n, "name") : str(n, "title")));
                }
            }
            return patched ? GSON.toJson(now) : text;
        } catch (Exception e) {
            return text;
        }
    }

    private static com.google.gson.JsonArray providersOf(com.google.gson.JsonObject o) {
        com.google.gson.JsonElement e = o.get("providers");
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : null;
    }

    /** 按 slot 找同一条；老文件没有 slot（槽位是 11-01 才加的）→ 退化成按 name 找。 */
    private static com.google.gson.JsonObject matchSlot(com.google.gson.JsonArray list, com.google.gson.JsonObject target) {
        int slot = slotOf(target);
        String name = str(target, "name");
        for (com.google.gson.JsonElement e : list) {
            if (!e.isJsonObject()) {
                continue;
            }
            com.google.gson.JsonObject o = e.getAsJsonObject();
            if (slot > 0 && slotOf(o) == slot) {
                return o;
            }
        }
        if (!name.isEmpty()) {
            for (com.google.gson.JsonElement e : list) {
                if (e.isJsonObject() && name.equals(str(e.getAsJsonObject(), "name"))) {
                    return e.getAsJsonObject();
                }
            }
        }
        return null;
    }

    private static int slotOf(com.google.gson.JsonObject o) {
        try {
            com.google.gson.JsonElement e = o.get("slot");
            return e == null || e.isJsonNull() ? 0 : e.getAsInt();
        } catch (Exception e) {
            return 0;
        }
    }

    private static String str(com.google.gson.JsonObject o, String key) {
        try {
            com.google.gson.JsonElement e = o.get(key);
            return e == null || e.isJsonNull() ? "" : e.getAsString();
        } catch (Exception e) {
            return "";
        }
    }

    /** 全新安装时的默认翻译配置。顺序：在线 → 本地 → 混元 → 自定义免费 → 免费。 */
    public static TranslateConfig defaultTranslate() {
        TranslateConfig cfg = new TranslateConfig();

        // 1. 在线翻译（默认留空且关闭，不预填任何特定厂商）
        ApiProvider online = new ApiProvider();
        online.name = "在线";
        online.title = "在线翻译";
        online.type = "api";
        online.baseUrl = "";
        online.model = "";
        online.apiKey = "";
        online.enabled = false;
        cfg.providers.add(online);

        // 2. 本地翻译（Ollama / LM Studio 等，默认关闭）
        ApiProvider local = new ApiProvider();
        local.name = "本地";
        local.title = "本地翻译";
        local.type = "local";
        local.baseUrl = "http://127.0.0.1:11434/v1";
        local.model = "qwen2.5:7b";
        local.enabled = false;
        cfg.providers.add(local);

        // 3. 混元专属（Hy-MT2，默认关闭）
        ApiProvider hunyuan = new ApiProvider();
        hunyuan.name = "混元";
        hunyuan.title = "混元专属（Hy-MT2）";
        hunyuan.type = "local";
        hunyuan.baseUrl = "http://127.0.0.1:8090/v1";
        hunyuan.model = "Hy-MT2-1.8B";
        hunyuan.enabled = false;
        cfg.providers.add(hunyuan);

        // 4. 自定义免费槽位 1（默认留空且关闭）
        ApiProvider free1 = new ApiProvider();
        free1.name = "免费槽位1";
        free1.title = "免费槽位1";
        free1.type = "api";
        free1.baseUrl = "";
        free1.enabled = false;
        cfg.providers.add(free1);

        // 5~8. 内置免费兜底源（默认开启，装好即用）
        ApiProvider bili = new ApiProvider();
        bili.name = "bili";
        bili.title = "免费：B站 Index-Translate";
        bili.baseUrl = "https://index-translate.bilibili.com/v1";
        bili.model = "Index-Translate-35B-A3B";
        cfg.providers.add(bili);

        ApiProvider google = new ApiProvider();
        google.name = "google";
        google.title = "免费：Google 翻译";
        google.endpoint = "https://translate.googleapis.com/translate_a/single?client=gtx&sl={source}&tl={target}&dt=t&q={text}";
        cfg.providers.add(google);

        ApiProvider edge = new ApiProvider();
        edge.name = "edge";
        edge.title = "免费：Microsoft Edge";
        edge.type = "edge";
        edge.baseUrl = "https://api-edge.cognitive.microsofttranslator.com";
        cfg.providers.add(edge);

        ApiProvider mymemory = new ApiProvider();
        mymemory.name = "mymemory";
        mymemory.title = "免费：MyMemory";
        mymemory.endpoint = "https://api.mymemory.translated.net/get?q={text}&langpair={langpair}";
        cfg.providers.add(mymemory);

        online.slot = 1;
        local.slot = 2;
        hunyuan.slot = 3;
        free1.slot = 4;
        bili.slot = 5;
        google.slot = 6;
        edge.slot = 7;
        mymemory.slot = 8;
        cfg.nextSlot = 8;
        cfg.activeProvider = "";
        cfg.outgoingProvider = "";
        return cfg;
    }

    /** 首次运行时写出的默认朗读配置：在线朗读 → 本地朗读 → GPT-SoVITS → Kokoro → Piper → 系统语音（兜底）。 */
    private static ReadAloudConfig defaultReadAloud() {
        ReadAloudConfig cfg = new ReadAloudConfig();

        // 1. 在线朗读（OpenAI 兼容，默认留空且关闭）
        ApiProvider onlineTts = new ApiProvider();
        onlineTts.name = "在线朗读";
        onlineTts.title = "在线朗读（OpenAI 兼容）";
        onlineTts.type = "openai";
        onlineTts.baseUrl = "";
        onlineTts.ttsModel = "";
        onlineTts.voice = "";
        onlineTts.format = "wav";
        onlineTts.enabled = false;
        cfg.providers.add(onlineTts);

        // 2. 本地朗读（普通 OpenAI 兼容本地服务，默认关闭）
        ApiProvider localTts = new ApiProvider();
        localTts.name = "本地朗读";
        localTts.title = "本地朗读（OpenAI 兼容）";
        localTts.type = "openai";
        localTts.baseUrl = "";
        localTts.ttsModel = "";
        localTts.voice = "";
        localTts.format = "wav";
        localTts.enabled = false;
        cfg.providers.add(localTts);

        // 3. GPT-SoVITS（默认关闭）
        ApiProvider sovits = new ApiProvider();
        sovits.name = "GPT-SoVITS";
        sovits.title = "GPT-SoVITS";
        sovits.type = "sovits";
        sovits.baseUrl = "http://127.0.0.1:9880";
        sovits.voice = "";
        sovits.enabled = false;
        cfg.providers.add(sovits);

        // 4. Kokoro（默认关闭）
        ApiProvider kokoro = new ApiProvider();
        kokoro.name = "Kokoro";
        kokoro.title = "Kokoro";
        kokoro.type = "kokoro";
        kokoro.baseUrl = "http://127.0.0.1:8101";
        kokoro.enabled = false;
        cfg.providers.add(kokoro);

        // 5. Piper（默认关闭）
        ApiProvider piper = new ApiProvider();
        piper.name = "Piper";
        piper.title = "Piper";
        piper.type = "piper";
        piper.baseUrl = "http://127.0.0.1:8100";
        piper.enabled = false;
        cfg.providers.add(piper);

        // 6. 系统语音（断网可用、永不花钱的最终兜底）
        ApiProvider sys = new ApiProvider();
        sys.name = "系统语音";
        sys.title = "本地：系统语音";
        sys.type = "local";
        sys.voice = "";
        sys.enabled = true;
        cfg.providers.add(sys);

        onlineTts.slot = 1;
        localTts.slot = 2;
        sovits.slot = 3;
        kokoro.slot = 4;
        piper.slot = 5;
        sys.slot = 6;
        cfg.nextSlot = 6;

        cfg.activeProvider = "";
        return cfg;
    }

    /** 便于测试：直接塞一份配置进来。 */
    public static void setTranslateForTest(TranslateConfig cfg) {
        translate = cfg;
    }

    /** 便于测试：直接塞一份朗读配置进来。 */
    public static void setReadAloudForTest(ReadAloudConfig cfg) {
        readAloud = cfg;
    }

    public static List<ApiProvider> providers() {
        return translate().providers;
    }
}
