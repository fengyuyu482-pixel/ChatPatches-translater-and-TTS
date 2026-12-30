package obro1961.chatpatches.translate;

import java.net.URI;
import java.net.http.HttpRequest;
import java.util.Locale;

/** Path resolution and authentication shared by compatible chat, speech and model requests. */
public final class ApiEndpoint {
    private ApiEndpoint() {}

    public static String host(String address) {
        if (address == null) return "";
        try {
            String host = URI.create(address.trim()).getHost();
            return host == null ? "" : host.toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException ignored) { return ""; }
    }

    public static boolean local(String address) {
        return switch (host(address)) {
            case "localhost", "127.0.0.1", "[::1]" -> true;
            default -> false;
        };
    }

    public static boolean valid(String address) {
        if (host(address).isEmpty()) return false;
        URI u = URI.create(address.trim());
        return ("http".equalsIgnoreCase(u.getScheme()) || "https".equalsIgnoreCase(u.getScheme()))
                && u.getRawUserInfo() == null && u.getRawFragment() == null && u.getPort() != 0 && u.getPort() <= 65535;
    }

    public static URI chat(String address) { return resolve(address, "/chat/completions"); }
    public static URI models(String address) { return resolve(address, "/models"); }
    public static URI speechModels(String address) { return models(speech(address).toString()); }
    public static URI speech(String address) { return resolve(address, "/audio/speech"); }

    private static URI resolve(String address, String resource) {
        if (!valid(address)) throw new IllegalArgumentException("Invalid HTTP(S) API URL");
        URI u = URI.create(address.trim());
        String path = u.getRawPath().replaceFirst("/+$", "");
        boolean full = false;
        for (String suffix : new String[]{"/chat/completions", "/completions", "/audio/speech", "/models"}) {
            if (path.endsWith(suffix)) {
                if (resource.equals("/chat/completions") && suffix.equals("/completions")) resource = suffix;
                path = path.substring(0, path.length() - suffix.length());
                full = true;
                break;
            }
        }
        if (!full && resource.equals("/audio/speech") && path.isEmpty()) path = "/v1";
        String query = u.getRawQuery() == null ? "" : "?" + u.getRawQuery();
        return URI.create(u.getScheme() + "://" + u.getRawAuthority() + path + resource + query);
    }

    public static HttpRequest.Builder request(ApiProvider p, URI uri) {
        if (!valid(p.baseUrl) || !uri.getRawAuthority().equals(URI.create(p.baseUrl.trim()).getRawAuthority())
                || !uri.getScheme().equalsIgnoreCase(URI.create(p.baseUrl.trim()).getScheme())) {
            throw new IllegalArgumentException("Unexpected API destination");
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri);
        if ("none".equals(p.authMode) || p.apiKey == null || p.apiKey.isBlank()) return builder;
        String name = p.authHeader == null || p.authHeader.isBlank() ? "Authorization" : p.authHeader.trim();
        String prefix = p.authPrefix == null ? "Bearer " : p.authPrefix;
        try { return builder.header(name, prefix + p.apiKey.trim()); }
        catch (IllegalArgumentException ignored) { throw new IllegalArgumentException("Invalid authentication header"); }
    }
}
