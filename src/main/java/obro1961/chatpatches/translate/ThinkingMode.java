package obro1961.chatpatches.translate;

import com.google.gson.JsonObject;
import java.util.Map;

/** Thinking controls are incompatible extensions, never assume a gateway accepts one. */
public enum ThinkingMode {
    AUTO, DEFAULT, DISABLED, ENABLE_THINKING_FALSE, EFFORT_NONE, CUSTOM;

    public static ThinkingMode of(ApiProvider p) {
        if (p.thinkingMode != null) return p.thinkingMode;
        return legacy(p.extraBody);
    }

    public static boolean hasCustom(ApiProvider p) { return legacy(p.extraBody) == CUSTOM; }

    private static ThinkingMode legacy(Map<String,Object> extra) {
        if (extra != null) {
            int count = (extra.containsKey("thinking") ? 1 : 0) + (extra.containsKey("enable_thinking") ? 1 : 0)
                    + (extra.containsKey("reasoning_effort") ? 1 : 0);
            if (count > 1) return CUSTOM;
            if (Map.of("type", "disabled").equals(extra.get("thinking"))) return DISABLED;
            if (Boolean.FALSE.equals(extra.get("enable_thinking"))) return ENABLE_THINKING_FALSE;
            if ("none".equals(extra.get("reasoning_effort"))) return EFFORT_NONE;
            if (extra.containsKey("thinking") || extra.containsKey("enable_thinking") || extra.containsKey("reasoning_effort")) return CUSTOM;
        }
        return AUTO;
    }

    public void apply(JsonObject body, String address) {
        if (this == CUSTOM) return;
        body.remove("thinking");
        body.remove("enable_thinking");
        body.remove("reasoning_effort");
        ThinkingMode mode = this == AUTO && ApiEndpoint.host(address).equals("api.deepseek.com") ? DISABLED : this;
        switch (mode) {
            case DISABLED -> {
                JsonObject thinking = new JsonObject();
                thinking.addProperty("type", "disabled");
                body.add("thinking", thinking);
            }
            case ENABLE_THINKING_FALSE -> body.addProperty("enable_thinking", false);
            case EFFORT_NONE -> body.addProperty("reasoning_effort", "none");
            default -> { }
        }
    }
}
