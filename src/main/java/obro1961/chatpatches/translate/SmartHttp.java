package obro1961.chatpatches.translate;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 智能直连 / 系统代理粘性传输器：
 * <ul>
 *   <li>本地或国内接口（bilibili / deepseek / 阿里云 / 火山 / 智谱 / 月之暗面）默认优先直连；</li>
 *   <li>海外接口（Google / Microsoft Edge / MyMemory / OpenAI / Gemini）默认优先系统代理；</li>
 *   <li>单次连接级 {@link IOException} 失败时自动切换另一条通道并记住胜出策略（粘性记忆）。</li>
 * </ul>
 */
public final class SmartHttp {
    private static final int CONNECT_TIMEOUT_MS = Math.max(1000, ConfigStore.translate().timeoutMs);

    private static final HttpClient DIRECT_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(CONNECT_TIMEOUT_MS))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .proxy(HttpClient.Builder.NO_PROXY)
            .build();

    private static final HttpClient PROXY_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(CONNECT_TIMEOUT_MS))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .proxy(ProxySelector.getDefault())
            .build();

    // Authenticated calls must never forward credentials across redirects or replay a paid POST on timeout.
    private static final HttpClient API_DIRECT = apiClient(HttpClient.Builder.NO_PROXY);
    private static final HttpClient API_PROXY = apiClient(ProxySelector.getDefault());

    private static HttpClient apiClient(ProxySelector selector) {
        return HttpClient.newBuilder().connectTimeout(Duration.ofMillis(CONNECT_TIMEOUT_MS))
                .followRedirects(HttpClient.Redirect.NEVER).proxy(selector).build();
    }

    public static <T> HttpResponse<T> api(HttpRequest request, HttpResponse.BodyHandler<T> handler, long timeoutMs) throws Exception {
        String host = hostOf(request.uri());
        boolean direct = HOST_PREFERS_DIRECT.computeIfAbsent(host, SmartHttp::defaultDirectForHost);
        long start = System.nanoTime();
        try {
            return sendOnce(direct ? API_DIRECT : API_PROXY, request, handler, timeoutMs);
        } catch (java.net.ConnectException | java.net.http.HttpConnectTimeoutException failure) {
            long remaining = timeoutMs - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            if (isLoopbackHost(host) || remaining <= 0) throw failure;
            HttpResponse<T> result = sendOnce(direct ? API_PROXY : API_DIRECT, request, handler, remaining);
            HOST_PREFERS_DIRECT.put(host, !direct);
            return result;
        }
    }

    /** host -> true 表示直连优先，false 表示系统代理优先。 */
    private static final ConcurrentHashMap<String, Boolean> HOST_PREFERS_DIRECT = new ConcurrentHashMap<>();

    private SmartHttp() {}

    public static HttpClient defaultClient() {
        return PROXY_CLIENT;
    }

    public static <T> HttpResponse<T> sendSmart(
            HttpRequest request,
            HttpResponse.BodyHandler<T> handler,
            long timeoutMs
    ) throws Exception {
        String host = hostOf(request.uri());
        boolean preferDirect = HOST_PREFERS_DIRECT.computeIfAbsent(host, SmartHttp::defaultDirectForHost);
        HttpClient primary = preferDirect ? DIRECT_CLIENT : PROXY_CLIENT;
        HttpClient fallback = preferDirect ? PROXY_CLIENT : DIRECT_CLIENT;

        try {
            return sendOnce(primary, request, handler, timeoutMs);
        } catch (IOException ioEx) {
            if (isLoopbackHost(host)) {
                throw ioEx;
            }
            HttpResponse<T> resp = sendOnce(fallback, request, handler, timeoutMs);
            HOST_PREFERS_DIRECT.put(host, !preferDirect);
            return resp;
        }
    }

    public static <T> HttpResponse<T> sendOnce(
            HttpClient client,
            HttpRequest request,
            HttpResponse.BodyHandler<T> handler,
            long timeoutMs
    ) throws Exception {
        CompletableFuture<HttpResponse<T>> cf = client.sendAsync(request, handler);
        try {
            return cf.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            cf.cancel(true);
            Thread.currentThread().interrupt();
            throw e;
        } catch (TimeoutException e) {
            cf.cancel(true);
            throw e;
        } catch (ExecutionException e) {
            cf.cancel(true);
            Throwable cause = e.getCause() == null ? e : e.getCause();
            if (cause instanceof Exception ex) {
                throw ex;
            }
            throw new RuntimeException(cause);
        }
    }

    private static String hostOf(URI uri) {
        if (uri == null || uri.getHost() == null) {
            return "";
        }
        return uri.getHost().toLowerCase(Locale.ROOT);
    }

    private static boolean isLoopbackHost(String host) {
        return host.equals("localhost") || host.equals("127.0.0.1") || host.equals("[::1]") || host.endsWith(".local");
    }

    private static boolean defaultDirectForHost(String host) {
        if (isLoopbackHost(host)) {
            return true;
        }
        return host.endsWith("bilibili.com")
                || host.endsWith("deepseek.com")
                || host.endsWith("aliyuncs.com")
                || host.endsWith("volces.com")
                || host.endsWith("bigmodel.cn")
                || host.endsWith("moonshot.cn")
                || host.endsWith(".cn");
    }
}
