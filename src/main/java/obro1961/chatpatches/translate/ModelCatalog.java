package obro1961.chatpatches.translate;

import com.google.gson.JsonParser;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.TreeSet;

/** Query only the configured service. A failed list request never triggers a generation call. */
public final class ModelCatalog {
    private ModelCatalog() {}
    public record Result(List<String> models, String error) {
        private static Result failed(String reason) { return new Result(List.of(), reason); }
    }

    public static Result fetch(ApiProvider p) { return fetch(p, false); }

    public static Result fetch(ApiProvider p, boolean speech) {
        try {
            int timeout = Math.clamp(ConfigStore.translate().timeoutMs, 1000, 15000);
            var request = ApiEndpoint.request(p, speech ? ApiEndpoint.speechModels(p.baseUrl) : ApiEndpoint.models(p.baseUrl))
                    .timeout(Duration.ofMillis(timeout)).GET().build();
            var response = SmartHttp.api(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8), timeout);
            if (response.statusCode() != 200) return Result.failed("HTTP " + response.statusCode());
            var json = JsonParser.parseString(response.body()).getAsJsonObject();
            var data = json.getAsJsonArray("data");
            if (data == null) return Result.failed("/models");
            var ids = new TreeSet<String>();
            for (var entry : data) {
                if (!entry.isJsonObject()) continue;
                var id = entry.getAsJsonObject().get("id");
                if (id == null || !id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString()) continue;
                String value = id.getAsString().trim();
                if (!value.isBlank() && value.length() <= 256 && value.chars().noneMatch(Character::isISOControl)) ids.add(value);
            }
            return ids.isEmpty() ? Result.failed("/models") : new Result(List.copyOf(ids), null);
        } catch (InterruptedException cancelled) {
            Thread.currentThread().interrupt();
            return Result.failed("/models");
        } catch (Exception ignored) {
            return Result.failed("/models");
        }
    }
}
