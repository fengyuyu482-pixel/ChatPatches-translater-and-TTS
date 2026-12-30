package obro1961.chatpatches.gui;

import obro1961.chatpatches.translate.*;
import java.util.Objects;
import java.util.UUID;

/** An isolated form. No slot or connection is reserved until Save subscription. */
final class SubscriptionEditor {
    final Subscriptions.Entry before;
    final ApiProvider chat, speech;
    boolean dirty, replaced;

    SubscriptionEditor(Subscriptions.Entry item) {
        before = item;
        chat = item.chat() == null ? Subscriptions.create(false) : SettingsDraft.copy(item.chat(), ApiProvider.class);
        speech = item.speech() == null ? Subscriptions.create(true) : SettingsDraft.copy(item.speech(), ApiProvider.class);
        if (item.chat() == null && item.speech() != null) Subscriptions.connect(speech, chat);
    }

    boolean moved() {
        return before.owner() != null && !Objects.equals(before.owner().baseUrl, chat.baseUrl);
    }

    void key(String value) {
        replaced = !value.isBlank();
        chat.apiKey = replaced ? value.trim() : before.owner() == null ? "" : before.owner().apiKey;
    }

    private boolean enabled(ApiProvider draft, ApiProvider live) {
        return draft.enabled || live != null && live.enabled;
    }

    String error() {
        if (!ApiEndpoint.valid(chat.baseUrl)) return "s.badUrl";
        if (moved() && !replaced && !SettingsDraft.blank(chat.apiKey)) return "s.replaceKey";
        boolean usingChat = enabled(chat, ConfigStore.find(Integer.toString(chat.slot)));
        boolean usingSpeech = enabled(speech, ConfigStore.findSpeak(Integer.toString(speech.slot)));
        if ((usingChat && SettingsDraft.blank(chat.model)) || (usingSpeech && SettingsDraft.blank(speech.ttsModel))) return "s.noModelName";
        if ((usingChat || usingSpeech) && SettingsDraft.blank(chat.apiKey)
                && !ApiEndpoint.local(chat.baseUrl) && !"none".equals(chat.authMode)) return "s.noKey";
        return null;
    }

    private static void assign(ApiProvider p, int next) {
        if (p.slot > 0) return;
        p.slot = next + 1;
        p.name = "subscription-" + p.slot;
    }

    Subscriptions.Entry finish(SettingsDraft d) {
        boolean voice = before.speech() != null || !SettingsDraft.blank(speech.ttsModel)
                || (speech.extraBody != null && speech.extraBody.containsKey("voice_name"));
        boolean translate = before.chat() != null || !SettingsDraft.blank(chat.model) || chat.thinkingMode != null || !voice;
        if (SettingsDraft.blank(chat.title)) chat.title = ApiEndpoint.host(chat.baseUrl);
        if (moved() && chat.thinkingMode == null && ThinkingMode.of(chat) != ThinkingMode.CUSTOM) chat.thinkingMode = ThinkingMode.AUTO;
        if (translate) assign(chat, d.t.nextSlot);
        if (voice) {
            assign(speech, d.r.nextSlot);
            Subscriptions.connect(chat, speech);
        }
        // A new revision prevents mixed configurations from binding an old voice to a changed destination.
        chat.connectionId = speech.connectionId = translate && voice ? UUID.randomUUID().toString() : null;
        return new Subscriptions.Entry(translate ? chat : null, voice ? speech : null);
    }
}
