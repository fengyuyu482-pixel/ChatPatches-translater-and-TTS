package obro1961.chatpatches.tts;

import obro1961.chatpatches.translate.ApiProvider;
import obro1961.chatpatches.translate.DialogLanguages;
import java.util.LinkedHashMap;
import java.util.List;

/** Session-only LRU, bounded by both the configured entry count and decoded audio size. */
public final class SpeechCache {
    private static final int MAX_BYTES = 24 * 1024 * 1024;
    private final LinkedHashMap<Key, byte[]> entries = new LinkedHashMap<>(64, .75f, true);
    private int bytes;
    private long generation;

    public record Key(long generation, int slot, String type, String url, String model, String voice,
                      double speed, String format, String options, String text, String hint, List<String> languages) {}

    public synchronized Key key(ApiProvider p, String text, String hint) {
        var languages = DialogLanguages.current();
        return new Key(generation, p.slot, p.type, p.baseUrl, p.ttsModel, p.voice, p.speed, p.format,
                String.valueOf(p.extraBody), text, hint, languages == null ? List.of() : List.copyOf(languages));
    }

    public synchronized byte[] get(Key key, int limit) {
        return limit <= 0 ? null : entries.get(key);
    }

    public synchronized void put(Key key, byte[] value, int limit) {
        if (key.generation != generation || limit <= 0 || value.length == 0 || value.length > MAX_BYTES) return;
        byte[] old = entries.put(key, value);
        bytes += value.length - (old == null ? 0 : old.length);
        while (entries.size() > Math.min(256, limit) || bytes > MAX_BYTES) bytes -= entries.pollFirstEntry().getValue().length;
    }

    public synchronized void clear() {
        generation++;
        entries.clear();
        bytes = 0;
    }
}
