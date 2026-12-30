package obro1961.chatpatches.translate;

import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import obro1961.chatpatches.gui.GearLayout;
import obro1961.chatpatches.tts.*;
import obro1961.chatpatches.chatstudy.LocalTts;
import obro1961.chatpatches.pipeline.ChatStudyPipeline;
import obro1961.chatpatches.chatlog.LogEntry;

/** Runs against the packaged classes without real services, user data or sound output. */
public final class Regression {
    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }

    public static void main(String[] args) throws Exception {
        check(LanguageRegistry.load() > 0, "registry");
        checkRegistry();
        checkLayout();
        checkTokens();
        checkServiceSettings();
        checkSavedConnections();
        checkTranslation();
        checkSubscriptions();
        checkSpeech();
        System.out.println("PASS all offline checks");
    }

    static void checkRegistry() throws Exception {
        var ids=new HashSet<String>();
        for(var l:LanguageRegistry.all()) {
            check(ids.add(l.id) && Language.find(l.id)==l && Language.find(l.mcPrimaryLocale)==l,"language "+l.id);
            check(Language.find(DialogLanguages.codeOf(l.id))==l,"speech code "+l.id);
            check(Objects.equals(l.mymemoryCode(),LanguageRegistry.forProvider("mymemory",l.id)),"MyMemory "+l.id);
        }
        try(var stream=LanguageRegistry.class.getResourceAsStream(LanguageRegistry.RESOURCE)) {
            var json=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var locales=json.getAsJsonObject("localeToId"); var excluded=json.getAsJsonArray("unsupportedLocales");
            check(ids.size()==85 && locales.size()==124 && excluded.size()==19,"registry sizes");
            locales.entrySet().forEach(e->check(Language.find(e.getKey())==LanguageRegistry.byId(e.getValue().getAsString()),e.getKey()));
            excluded.forEach(e->check(LanguageRegistry.isUnsupportedLocale(e.getAsString()) && Language.find(e.getAsString())==null,e.getAsString()));
        }
        for(String input : List.of("zh-CN","zh_Hans","cmn","中文","简体中文","Mandarin Chinese")) {
            check("zh-CN".equals(LanguageRegistry.forProvider("google",input)),input);
            check("zh-Hans".equals(EdgeTranslateProvider.edgeLangCode(input)),input);
            check("zh".equals(LanguageRegistry.forProvider("sovits",input)),input);
            check("zh_CN".equals(LanguageRegistry.forProvider("piper",input)),input);
            check("zh-CN".equals(LanguageRegistry.forProvider("system",input)),input);
            check("z".equals(LanguageRegistry.forProvider("kokoro",input)),input);
        }
        Language.setCustom(List.of("台灣話別名=zh_tw"));
        for(String key:List.of("zh-Hant","zh_tw","繁體中文","Traditional Chinese","台灣話別名")) {
            check("zh-TW".equals(LanguageRegistry.forProvider("google",key)),key);
            check("zh-Hant".equals(EdgeTranslateProvider.edgeLangCode(key)),key);
            check(OpenAiCompatibleProvider.systemPrompt("英语",key,List.of(),null).contains("into Traditional Chinese"),key);
        }
        Language.setCustom(List.of());
        check(Language.find("台灣話別名")==null,"clear aliases");
        String google="https://translate.googleapis.com/?sl={source}&tl={target}";
        check(SimpleGetProvider.buildUrlStatic(google,"hello","英语","简体中文").endsWith("sl=en&tl=zh-CN"),"Google");
        check(SimpleGetProvider.buildUrlStatic(google,"hello","auto","en_us").endsWith("sl=auto&tl=en"),"Google auto");
        check("en-GB%7Czh-CN".equals(SimpleGetProvider.buildUrlStatic("{langpair}","hello","英语","简体中文")),"MyMemory");
        check(!Language.find("日语").supports("hunyuan") && LanguageRegistry.forProvider("sovits","de")==null,"limited providers");
        String models="zh_CN-huayan-medium,en_US-lessac-medium,en_GB-alba-medium";
        check(ServiceVoices.pick("",models,"en-US","piper").contains("lessac"),"Piper region");
        check(ServiceVoices.pick("",models,"英语","piper").contains("alba"),"Piper primary");
        check(ServiceVoices.pick("",models,"en-AU","piper").contains("lessac"),"Piper fallback");
        String voices="af_heart,bf_emma,zf_xiaobei,jf_alpha";
        check("bf_emma".equals(ServiceVoices.pick("",voices,"en-GB","kokoro")),"Kokoro GB");
        check("zf_xiaobei".equals(ServiceVoices.pick("",voices,"简体中文","kokoro")),"Kokoro Chinese");
        check("british".equals(ServiceVoices.pick("","英语=general;en_gb=british;default=other","en-GB","openai_tts")),"mapping");
        check("other".equals(VoiceSpec.pick("zh=one;default=other","ja")),"fallback");
        check("fixed".equals(ServiceVoices.pick("","fixed","ja","openai_tts")),"explicit voice");
        System.out.println("PASS 85 languages, 124 locales, 19 exclusions, aliases, translation and TTS formats");
    }

    static void checkServiceSettings() throws Exception {
        var translation = ConfigStore.defaultTranslate();
        var speech = ConfigStore.defaultReadAloud();
        ConfigStore.setTranslateForTest(translation);
        ConfigStore.setReadAloudForTest(speech);
        var writer = translation.providers.getFirst();
        var reader = speech.providers.getFirst();
        check(writer.slot == reader.slot, "shared slot number fixture");
        ConfigStore.markEnabledDecided(writer);
        check(ConfigStore.isEnabledDecided(writer) && !ConfigStore.isEnabledDecided(reader), "independent switches");

        var dir = ConfigStore.class.getDeclaredField("dir");
        dir.setAccessible(true);
        var previous = dir.get(null);
        var temp = java.nio.file.Files.createTempDirectory("chatpatches-test-");
        var file = temp.resolve("1-translate.json");
        try {
            dir.set(null, temp);
            writer.apiKey = "synthetic-test-value";
            writer.baseUrl = "https://example.invalid/v1";
            ConfigStore.saveTranslate();
            writer.apiKey = "";
            ConfigStore.saveTranslate();
            check(java.nio.file.Files.readString(file).contains("synthetic-test-value"), "blank keeps same slot");
            writer.slot = 42;
            ConfigStore.saveTranslate();
            check(!java.nio.file.Files.readString(file).contains("synthetic-test-value"), "no inheritance by name");
            writer.apiKey = "synthetic-test-value";
            ConfigStore.saveTranslate();
            writer.apiKey = "";
            writer.baseUrl = "https://other.invalid/v1";
            ConfigStore.saveTranslate();
            check(!java.nio.file.Files.readString(file).contains("synthetic-test-value"), "different URL");
        } finally {
            dir.set(null, previous);
            java.nio.file.Files.deleteIfExists(file);
            java.nio.file.Files.deleteIfExists(temp);
        }
        System.out.println("PASS separate translation and speech slots, same-destination credential retention");
    }

    static void checkSavedConnections() throws Exception {
        var dir = ConfigStore.class.getDeclaredField("dir");
        dir.setAccessible(true);
        var previous = dir.get(null);
        var temp = java.nio.file.Files.createTempDirectory("chatpatches-connections-");
        var file = temp.resolve("1-translate.json");
        var audio = temp.resolve("2-readaloud.json");
        var gson = new com.google.gson.Gson();
        try {
            dir.set(null, temp);
            var t = new TranslateConfig();
            var r = new ReadAloudConfig();
            var a = Subscriptions.create(false);
            var b = Subscriptions.create(true);
            var other = Subscriptions.create(false);
            a.slot = 7; other.slot = 8; b.slot = 8;
            a.title = b.title = other.title = "Same name";
            a.baseUrl = b.baseUrl = other.baseUrl = "https://example.invalid/v1/chat/completions";
            a.apiKey = "synthetic-shared";
            other.apiKey = "synthetic-other";
            a.model = "fast"; a.thinkingMode = ThinkingMode.DISABLED;
            b.ttsModel = "speaker"; b.extraBody = Map.of("voice_name", "alloy");
            t.providers.add(other);
            var pair = new Subscriptions.Entry(a,b);
            var empty = new Subscriptions.Entry(null,null);
            Subscriptions.update(t,r,empty,pair);
            check(Subscriptions.entries(t,r).size()==3 && !a.enabled && !b.enabled,"independent by default");
            a.connectionId = b.connectionId = UUID.randomUUID().toString();
            a.enabled = b.enabled = true;
            t.activeProvider = "7"; t.outgoingProvider = "8"; r.activeProvider = "8";
            ConfigStore.applySettings(t,r);
            ConfigStore.saveReadAloud();
            ConfigStore.saveTranslate();
            String raw = java.nio.file.Files.readString(file);
            String speech = java.nio.file.Files.readString(audio);
            check(raw.contains(a.apiKey) && !speech.contains("apiKey") && !speech.contains("baseUrl")
                    && !speech.contains(a.apiKey) && !speech.contains(other.apiKey),"single persisted credential");
            var reload = gson.fromJson(raw,TranslateConfig.class);
            var voices = gson.fromJson(speech,ReadAloudConfig.class);
            var v = voices.providers.getFirst();
            Subscriptions.resolve(reload,voices);
            check(v.apiKey.equals(a.apiKey) && v.canSpeak() && v.thinkingMode==null && v.model.isEmpty()
                    && v.ttsModel.equals("speaker") && "alloy".equals(v.extraBody.get("voice_name")),"paired reload");
            check(ApiEndpoint.speech(v.baseUrl).getPath().equals("/v1/audio/speech"),"shared full chat URL");
            reload.providers.getFirst().connectionId = a.connectionId;
            Subscriptions.resolve(reload,voices);
            check(v.apiKey.isBlank() && v.baseUrl.isBlank() && !v.enabled,"ambiguous connection blocked");
            reload.providers.clear(); v.apiKey="stale"; v.enabled=true;
            Subscriptions.resolve(reload,voices);
            check(!v.enabled && v.apiKey.isBlank(),"missing link disabled");
            Subscriptions.update(t,r,pair,empty);
            check(r.providers.isEmpty() && t.providers.size()==1 && t.activeProvider.isEmpty()
                    && r.activeProvider.isEmpty() && t.outgoingProvider.equals("8") && r.nextSlot==8,"paired removal");
            java.nio.file.Files.delete(audio);
            java.nio.file.Files.createDirectory(audio);
            try {
                ConfigStore.applySettings(reload,voices);
                throw new AssertionError("paired write expected to fail");
            } catch (java.io.UncheckedIOException expected) {
                check(java.nio.file.Files.readString(file).equals(raw) && ConfigStore.translate()==t,"rollback after speech write failure");
            }
        } finally {
            dir.set(null,previous);
            java.nio.file.Files.deleteIfExists(file);
            java.nio.file.Files.deleteIfExists(audio);
            java.nio.file.Files.deleteIfExists(temp);
        }
        System.out.println("PASS shared connections, single credential, reload, conflicting IDs, deletion and rollback");
    }

    static void checkLayout() {
        int count = 0;
        for (int width : new int[]{320, 342, 427, 512, 640, 854, 960, 1024, 1280, 1920, 2560, 3840})
        for (int height : new int[]{240, 270, 360, 480, 540, 720, 1080, 1440, 2160})
        for (int chat : new int[]{10, 40, 80, 160, 320, 960})
        for (int offset : new int[]{Integer.MIN_VALUE, -240, -1, 0, 1, 240, Integer.MAX_VALUE})
        for (int state=0; state<4; state++) {
            int x = GearLayout.x(width,chat,offset,state>0,state>1,state>2);
            int y = GearLayout.y(height,offset);
            check(x>=2 && x+20<=width-2 && y>=2 && y+20<=height-16,"screen bounds");
            if (state>0) check(x>=20,"search button");
            if (state>1) check(x>=24+width/4 && x>=(int)(width*.31)+2,"search field");
            if (state>2) check(x>=150,"settings menu");
            count++;
        }
        check(GearLayout.x(640,320,0,true,true,false)==324,"chat anchor");
        System.out.println("PASS gear layout: "+count);
    }

    static void checkTokens() {
        TextProtector.setOnlinePlayers(List.of("Steve", "Steve123"));
        for (String s : List.of("hi @Alex", "come to 100 64 -200", "see https://example.org", "nice 🙂",
                "try /spawn then wait here", "minecraft:iron_ingot", "Steve123: @Alex 3.14 :wave:",
                "Steve and Steve123", "0 1 2 3 4 5 6 7 8 9 10 11", "64", "no change", "⟦2⟧")) {
            var m=TextProtector.mask(s);
            check(!m.masked().contains("⟦⟦") && s.equals(TextProtector.restore(m.masked(),m.tokens())),s);
        }
        check(TextProtector.mask("try /spawn then wait here").masked().equals("try ⟦0⟧ then wait here"),"command tail");
        var names = List.of("@Alex", "Steve");
        check("Steve @Alex".equals(TextProtector.restore("⟦1⟧ ⟦0⟧",names)),"reorder");
        for(String bad : List.of("⟦0⟧", "⟦0⟧ ⟦1⟧ ⟦1⟧", "⟦1⟧ ⟦2⟧", "⟦⟦0⟧⟧ ⟦1⟧", "⟦99999999999999⟧"))
            check(TextProtector.restore(bad,names)==null,"invalid token");
        check(TextProtector.countNumbers("10 and 3.14 🙂")==2,"number rule");
        TextProtector.setOnlinePlayers(List.of());
        System.out.println("PASS placeholder round trips, missing, duplicate and malformed tokens");
    }

    @SuppressWarnings("unchecked")
    static void checkTranslation() throws Exception {
        TranslateConfig c = new TranslateConfig();
        c.hedgeStaggerMs=200; c.hedgeHardMs=2000; c.timeoutMs=1250; c.connectCheckEnabled=false;
        c.sourceLanguage="英语"; c.targetLanguage="简体中文";
        ConfigStore.setTranslateForTest(c);
        var field=TranslationManager.class.getDeclaredField("PROVIDERS"); field.setAccessible(true);
        var services=new LinkedHashMap<String,TranslateProvider>();
        AtomicInteger slowCount=new AtomicInteger();
        CountDownLatch interrupted=new CountDownLatch(5);
        for (String id : List.of("1","2")) {
            ApiProvider ap=new ApiProvider(); ap.slot=Integer.parseInt(id); ap.name=id.equals("1")?"bili":"google";
            c.providers.add(ap);
            services.put(id,(TranslateProvider)Proxy.newProxyInstance(Regression.class.getClassLoader(),new Class[]{TranslateProvider.class},(p,method,args)->{
                if (method.getName().equals("ready")) return true;
                if (!method.getName().equals("translate")) return id;
                check((long)args[6] <= 1250,"attempt timeout");
                String message=(String)args[0];
                if (id.equals("1")) {
                    slowCount.incrementAndGet();
                    if(message.startsWith("fault")) throw new java.io.IOException("test failure");
                    if(message.startsWith("limit")) throw new IllegalStateException("HTTP 429");
                    try { Thread.sleep(1500); } catch(InterruptedException e){interrupted.countDown();throw e;}
                }
                return "译文"+message;
            }));
        }
        field.set(null,services);
        for (String msg : List.of("first @Alex","second","third","fourth","fifth"))
            check(("译文"+msg).equals(TranslationManager.translate(msg,List.of())),"race winner "+msg);
        check(interrupted.await(2,TimeUnit.SECONDS) && !TranslationManager.isCircuitOpen("1"),"cancelled loser");
        check("译文first @Bob".equals(TranslationManager.translate("first @Bob",List.of())) && slowCount.get()==5,"safe cache reuse");
        for(String msg:List.of("fault-one","fault-two","fault-three")) TranslationManager.translate(msg,List.of());
        check(TranslationManager.isCircuitOpen("1"),"real circuit breaker");
        TranslationManager.resetCooldown();
        TranslationManager.translate("limit",List.of());
        check(TranslationManager.isCoolingDown("1") && !TranslationManager.isCircuitOpen("1"),"429");
        System.out.println("PASS concurrent success, cancellation, cached substitution, faults and 429");
    }

    static void checkSubscriptions() throws Exception {
        var cfg = new TranslateConfig();
        cfg.connectCheckEnabled = false;
        cfg.timeoutMs = 8000;
        var old = new ApiProvider();
        old.slot = 5;
        old.name = "deepseek";
        old.title = "Google 免费 本地 混元";
        old.model = "deepseek-flash";
        old.baseUrl = "https://api.deepseek.com/v1";
        old.extraBody = Map.of("thinking", Map.of("type", "disabled"));
        cfg.providers.add(old);
        ConfigStore.setTranslateForTest(cfg);
        ConfigStore.migrateTranslate(cfg);
        check(cfg.providers.size() == 1 && cfg.timeoutMs == 8000 && old.model.equals("deepseek-flash"), "no forced migration");
        check(old.route == TranslationRoute.ONLINE && LanguageSupport.supports(old, "日语"), "name-independent capabilities");
        check(ThinkingMode.of(old) == ThinkingMode.DISABLED, "legacy thinking");
        check(Language.find("日语").supports("local") && !Language.find("日语").supports("hunyuan"), "generic local model");
        check(ApiEndpoint.speechModels("http://localhost:8888").getPath().equals("/v1/models"), "local speech catalog");
        check(ApiEndpoint.speech("https://example.invalid/api/v2?x=y").toString().endsWith("/api/v2/audio/speech?x=y"), "custom TTS prefix");
        var body = new com.google.gson.JsonObject();
        ThinkingMode.AUTO.apply(body, old.baseUrl);
        check(body.getAsJsonObject("thinking").get("type").getAsString().equals("disabled"), "official auto");
        ThinkingMode.AUTO.apply(body, "https://api.deepseek.com.example.invalid/v1");
        check(body.size() == 0, "unknown vendor gets standard payload");
        ThinkingMode.EFFORT_NONE.apply(body, old.baseUrl);
        check(body.size() == 1 && body.get("reasoning_effort").getAsString().equals("none"), "no mixed parameters");
        check(!ApiEndpoint.local("https://gateway.invalid/localhost") && !ApiEndpoint.valid("ftp://example.invalid"), "URL validation");
        var backup = new ApiProvider();
        backup.slot = 5;
        backup.subscription = true;
        backup.route = TranslationRoute.ONLINE;
        backup.title = old.title;
        var free = new ApiProvider();
        free.name = "bili";
        free.title = "OpenAI";
        free.slot = 1;
        cfg.providers.addAll(List.of(backup, free));
        cfg.nextSlot = 9;
        ConfigStore.assignSlots(cfg);
        check(backup.slot == 10 && old.slot == 5, "repair duplicate IDs");
        cfg.activeProvider = "10";
        cfg.outgoingProvider = "5";
        check(TranslationRoute.ordered(cfg, false).equals(List.of(backup, old, free)), "inbound preference");
        check(TranslationRoute.ordered(cfg, true).equals(List.of(old, backup, free)), "outbound preference");
        cfg.freeApiEnabled = false;
        check(!ConfigStore.translateOrder().contains(free), "free gate");
        var voices = ConfigStore.defaultReadAloud();
        voices.activeProvider = "6";
        voices.providers.getFirst().enabled = true;
        voices.providers.getFirst().baseUrl = "https://example.invalid/v1";
        ConfigStore.setReadAloudForTest(voices);
        check(ConfigStore.speakOrder().getFirst().slot == 6, "explicit voice selection");
        check(OpenAiCompatibleProvider.parseChatCompletions("{\"choices\":[{\"message\":{\"content\":[{\"type\":\"reasoning\",\"text\":\"hidden\"},{\"type\":\"text\",\"text\":\"译文\"}]}}]}").equals("译文"), "text parts only");
        String reason = "{\"choices\":[{\"message\":{\"content\":\"\",\"reasoning_content\":\"internal\"}}]}";
        try { OpenAiCompatibleProvider.parseChatCompletions(reason); throw new AssertionError("reason surfaced"); }
        catch (IllegalStateException expected) { check(!expected.getMessage().contains("internal"), "no reasoning in errors"); }

        var log = new CopyOnWriteArrayList<String>();
        var requests = new CopyOnWriteArrayList<String>();
        var server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", e -> {
            String path = e.getRequestURI().toString();
            String auth = e.getRequestHeaders().getFirst("X-Test-Api");
            log.add(e.getRequestMethod() + " " + path + " " + ("mock".equals(auth) ? "custom" : "other"));
            requests.add(new String(e.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            int status = 200;
            String result = "{\"choices\":[{\"message\":{\"content\":\"早上好\"}}]}";
            if (path.startsWith("/limit/")) { status = 429; result = "max_tokens"; }
            else if (path.startsWith("/redirect/")) { status = 307; e.getResponseHeaders().add("Location", "/v1/models"); }
            else if (path.startsWith("/missing/")) { status = 404; result = "absent"; }
            else if (path.startsWith("/slow/")) { try { Thread.sleep(425); } catch (InterruptedException ignored) {} }
            else if (path.contains("/models")) result = "{\"data\":[{\"id\":\"custom-chat\"},{\"id\":\"custom-chat\"}]}";
            else if (path.contains("/audio/speech")) result = "{\"error\":\"not audio\"}";
            else if (path.startsWith("/reason/")) result = reason;
            byte[] data = result.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            e.getResponseHeaders().set("Content-Type", "application/json");
            e.sendResponseHeaders(status, data.length);
            try (var stream = e.getResponseBody()) { stream.write(data); }
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            backup.baseUrl = base + "/v1/chat/completions?api-version=test%2B1";
            backup.apiKey = "mock";
            backup.authHeader = "X-Test-Api";
            backup.authPrefix = "";
            backup.model = "custom-chat";
            var chat = new OpenAiCompatibleProvider("test", backup);
            check(chat.probe().ok() && log.equals(List.of("GET /v1/models?api-version=test%2B1 custom")), "GET only, full path, raw query");
            backup.model = "unknown";
            check(!chat.probe().ok() && log.size() == 2, "wrong model not accepted");
            backup.model = "custom-chat";
            check(chat.translate("hello", "英语", "简体中文", List.of(), List.of(), null, 2000).equals("早上好"), "custom translation");
            check(log.getLast().equals("POST /v1/chat/completions?api-version=test%2B1 custom"), "query intact");
            check(!requests.getLast().contains("thinking") && requests.getLast().contains("Mandarin Chinese"), "generic registry, no vendor fields");
            backup.thinkingMode = ThinkingMode.ENABLE_THINKING_FALSE;
            chat.translate("test", "英语", "简体中文", List.of(), List.of(), null, 2000);
            check(requests.getLast().contains("\"enable_thinking\":false"), "per-subscription disable");
            log.clear();
            for (String name : List.of("missing", "redirect")) {
                backup.baseUrl = base + "/" + name;
                check(!chat.probe().ok(), "unsupported /models");
            }
            check(log.size() == 2 && log.stream().allMatch(x -> x.startsWith("GET")), "no post or redirect");
            backup.baseUrl = base + "/v1";
            backup.ttsModel = "example";
            check(!new OpenAiTtsProvider(backup).probe().ok() && log.getLast().equals("POST /v1/audio/speech custom"), "TTS auth and invalid audio");
            cfg.sourceLanguage = "英语";
            cfg.targetLanguage = "简体中文";
            cfg.hedgeStaggerMs = 200;
            cfg.timeoutMs = 2000;
            old.baseUrl = base + "/v1";
            TranslationManager.resetCooldown();
            for (String name : List.of("slow", "reason", "limit")) {
                log.clear();
                backup.baseUrl = base + "/" + name;
                TranslationManager.rebuild();
                check("早上好".equals(TranslationManager.translate("good morning everyone", List.of())), "chain " + name);
                check(log.size() == (name.equals("slow") ? 1 : 2), "paid sequencing and single retry " + name);
                check(log.getFirst().contains("/" + name + "/"), "preferred first");
            }
            check(TranslationManager.isCoolingDown("10") && !TranslationManager.isCoolingDown("5"), "429 scoped to one subscription");
        } finally { server.stop(0); TranslationManager.resetCooldown(); }
        System.out.println("PASS subscription migration, model list, auth, thinking, serial paid calls, fallback, TTS and 429");
    }

    static void checkSpeech() throws Exception {
        var cfg = new ReadAloudConfig(); cfg.enabled=true; cfg.timeoutMs=17000;
        ConfigStore.setReadAloudForTest(cfg);
        check(ReadAloudConfig.synthesisTimeoutMs()==17000,"independent timeouts");
        AudioPlayer player = new AudioPlayer("offline-check");
        try {
            var old=player.ticket(false,8); var manual=player.ticket(true,8);
            check(manual.deadline()==0 && player.ticket(false,0).deadline()==0,"manual and unlimited");
            check(!player.accepts(new AudioPlayer.Ticket(old.generation(),System.nanoTime()-1,false)),"expired");
            player.stopAll();
            check(!player.accepts(old) && !player.accepts(manual) && player.accepts(player.ticket(false,8)),"stop invalidates all old jobs");
            var pending = new ArrayDeque<Runnable>();
            var spoken = new ArrayList<String>();
            var shown = new ArrayList<String>();
            var pipe = new ChatStudyPipeline<String>(new ChatStudyPipeline.Sink<String>() {
                public int persist(LogEntry e){return 1;}
                public void attachTranslation(String handle,String tr,int seq){shown.add(tr);}
                public AudioPlayer.Ticket speechTicket(){return player.ticket(false,8);}
                public void speak(String who,String text,String lang,AudioPlayer.Ticket ticket){if(player.accepts(ticket))spoken.add(text);}
                public boolean isSelf(String s){return "Me".equals(s);}
                public void notice(String s){throw new AssertionError(s);}
            },new ChatStudyPipeline.Translator(){
                public String inbound(String s){return "测试译文";}
                public String outbound(String s,String target){return s;}
            },pending::add);
            var c=ConfigStore.translate(); cfg.readTranslation=true; cfg.speakOwnMessages=false;
            pipe.setConfig(c,cfg);
            check(pipe.planSpeech("system",null,"Server notice")==null,"system disabled");
            cfg.speakSystemMessages=true;
            check(pipe.planSpeech("system",null,"Server notice")!=null,"system enabled");
            check(pipe.planSpeech("chat","Me","Me: hello")==null,"self disabled");
            pipe.onIncoming("message","chat","12:00","Alex","Alex: hello world");
            check(spoken.size()==1 && pending.size()==1,"incoming");
            player.stopAll(); pipe.resetSpeech(); pending.remove().run();
            check(shown.size()==1 && spoken.size()==1,"late translation shown but not read");
        } finally { player.shutdown(); }
        ApiProvider p=new ApiProvider(); p.type="local";
        var cache=new SpeechCache(); var first=cache.key(p,"hello","en");
        byte[] pcm={1,2}; cache.put(first,pcm,1);
        check(cache.get(first,1)==pcm && cache.get(first,0)==null,"cache toggle");
        p.voice="other";var second=cache.key(p,"hello","en");
        check(cache.get(second,1)==null,"voice separation");cache.put(second,pcm,1);
        check(cache.get(first,1)==null,"LRU"); cache.clear();cache.put(first,pcm,1);
        check(cache.get(first,1)==null,"stale cache write");
        if(System.getProperty("os.name").startsWith("Windows")) {
            byte[] wav=LocalTts.synthesize("hello", "", "英语");
            if(LocalTts.listVoices().contains("en-US") && LocalTts.listVoices().contains("zh-CN")) {
                check(!LocalTts.resolveVoice("","test","英语").equals(LocalTts.resolveVoice("","test","简体中文")),"system voices");
                check(AudioUtil.toPcm24k(LocalTts.synthesize("你好", "", "简体中文")).length>0,"Chinese Windows TTS");
            }
            var raw=SpeechPipeline.speak("hello 你好", EngineCaps.of(p),(s,lang)->new byte[]{1,2},"en",true);
            check(raw.pcm().length==4+AudioUtil.silence(60).length,"raw PCM segments");
            check(AudioUtil.toPcm24k(wav).length>0,"Windows TTS");
            var caps = EngineCaps.of(p);
            var mixed=SpeechPipeline.speak("hello 你好",caps,(s,lang)->wav);
            check(DialogLanguages.current().equals(Set.of("zh","en")),"voice language codes");
            check("ja".equals(DialogLanguages.codeOf("ja_jp")) && "en".equals(DialogLanguages.codeOf("en"))
                    && "vec".equals(DialogLanguages.codeOf("vec_it")) && DialogLanguages.codeOf("auto")==null,"locale fallback");
            check(mixed.pcm().length==2*AudioUtil.toPcm24k(wav).length+AudioUtil.silence(60).length,"mixed audio");
            var partial=SpeechPipeline.speak("hello 你好",caps,(s,lang)->s.trim().equals("hello")?wav:null);
            check(partial.pcm()==null,"no partial audio");
        }
        System.out.println("PASS speech settings, expiry, delayed callback, cache, synthesis and segment fallback");
    }
}
