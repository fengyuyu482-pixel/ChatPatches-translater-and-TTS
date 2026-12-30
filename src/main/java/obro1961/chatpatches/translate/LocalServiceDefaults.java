package obro1961.chatpatches.translate;

import java.util.List;
import obro1961.chatpatches.tts.ReadAloudConfig;

/** Local auto-detection is independent of configuration screen lifetime. */
public final class LocalServiceDefaults {
    private LocalServiceDefaults() {}
    /** 供后台轮询调用：探一次端口，探到就启用。 */
    public static synchronized void autoDetectNow() {
        try {
            autoDetectLocal(ConfigStore.translate(), ConfigStore.readAloud());
        } catch (Throwable ignored) {
        }
    }

    private static void autoDetectLocal(TranslateConfig t, ReadAloudConfig r) {
        enableIfUp(t.providers, "混元", "http://127.0.0.1:8090/v1", 8090);
        enableIfUp(t.providers, "本地", "http://127.0.0.1:11434/v1", 11434);
        enableIfUp(r.providers, "Kokoro", "http://127.0.0.1:8101", 8101);
        enableIfUp(r.providers, "GPT-SoVITS", "http://127.0.0.1:9880", 9880);
    }

    private static void enableIfUp(List<ApiProvider> list, String name, String url, int port) {
        if (list == null) {
            return;
        }
        for (ApiProvider p : list) {
            if (p == null || !name.equals(p.name)) {
                continue;
            }
            // An explicit choice takes priority over automatic detection.
            if (ConfigStore.isEnabledDecided(p)) return;
            if (!portOpen(port)) {
                return;   // 没跑 → 什么都不做（连地址也不补）
            }
            if (p.baseUrl == null || p.baseUrl.isBlank()) {
                p.baseUrl = url;
            }
            if (!p.enabled) {
                p.enabled = true;
                obro1961.chatpatches.ChatPatches.LOGGER.info("[chatpatch] 检测到 {} 在运行（端口 {}），已自动启用"
                        + "（你可以在菜单里关掉它，之后不会再被自动打开）", name, port);
            }
            return;
        }
    }

    private static boolean portOpen(int port) {
        try (java.net.Socket s = new java.net.Socket()) {
            s.connect(new java.net.InetSocketAddress("127.0.0.1", port), 200);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
