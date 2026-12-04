package obro1961.chatpatches.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Util;
import net.minecraft.world.item.Items;
import obro1961.chatpatches.pipeline.ChatStudyPipeline;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static net.minecraft.network.chat.CommonComponents.EMPTY;

/**
 * 统一的说话人身份解析器：按「UUID -> ClickEvent 指令 -> 文本解析 -> 全服在线/Tab 反查」
 * 一次性解析出真实玩家账号名与头像，避免被花体字、称号或订阅昵称干扰。
 */
public final class SenderResolver {
	public record ResolvedSender(@Nullable UUID uuid, @Nullable String realName, @NotNull Object avatarIcon) {}

	private record SenderHint(@Nullable String uuid, @Nullable String speaker) {}

	private static final int HINT_CACHE_MAX = 512;
	private static final Map<String, SenderHint> RECENT_HINTS = Collections.synchronizedMap(
		new LinkedHashMap<>(256, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<String, SenderHint> eldest) {
				return size() > HINT_CACHE_MAX;
			}
		}
	);

	private static final Pattern CLICK_PLAYER_CMD = Pattern.compile(
		"^/?(?:mia\\s+profile|profile|player|stats|msg|tell|w|whisper|pm|dm)\\s+@?([A-Za-z0-9_]{2,16})(?:\\s|$)",
		Pattern.CASE_INSENSITIVE
	);

	private SenderResolver() {}

	/** 在收消息时记录结构化 UUID / 说话人提示，供后续右键菜单按首行文本回溯。 */
	public static void recordHint(@Nullable String raw, @Nullable String uuid, @Nullable String speaker) {
		boolean hasUuid = uuid != null && !uuid.isBlank();
		boolean hasSpeaker = speaker != null && !speaker.isBlank();
		if (!hasUuid && !hasSpeaker) {
			return;
		}
		String key = firstLineKey(raw);
		if (!key.isEmpty()) {
			RECENT_HINTS.put(key, new SenderHint(hasUuid ? uuid : null, hasSpeaker ? speaker : null));
		}
	}

	/**
	 * 综合解析一条聊天消息的真实发送者。
	 *
	 * @param text         当前聊天行组件（可能已附带时间戳与译文行）
	 * @param directSender 外层已提取的 {@link GameProfile}（可为空或 {@link ChatUtil#NIL_SENDER}）
	 */
	public static ResolvedSender resolve(@Nullable Component text, @Nullable GameProfile directSender) {
		if (text == null) {
			return new ResolvedSender(null, null, Items.NAME_TAG);
		}

		GameProfile profile = (directSender != null && !ChatUtil.NIL_SENDER.equals(directSender))
			? directSender
			: findShowEntity(text);

		UUID senderId = null;
		String candidateName = null;
		if (profile != null && !ChatUtil.NIL_SENDER.equals(profile)) {
			senderId = profile./*? if >=1.21.9 {*/id/*?} else {*//*getId*//*?}*/();
			candidateName = profile./*? if >=1.21.9 {*/name/*?} else {*//*getName*//*?}*/();
		}

		if (senderId == null || Util.NIL_UUID.equals(senderId)) {
			SenderHint hint = lookupHint(text.getString());
			if (hint != null) {
				if (hint.uuid() != null) {
					try {
						senderId = UUID.fromString(hint.uuid());
					} catch (IllegalArgumentException ignored) {}
				}
				if (isBlank(candidateName) && !isBlank(hint.speaker())) {
					candidateName = hint.speaker().trim();
				}
			}
		}

		ClientPacketListener conn = Minecraft.getInstance().getConnection();
		if (senderId != null && !Util.NIL_UUID.equals(senderId) && conn != null
				&& conn.getPlayerInfo(senderId) instanceof PlayerInfo info) {
			String realName = VersionUtil.profileName(info.getProfile());
			Object skin = info./*? if >=1.20.2 {*/getSkin/*?} else {*//*getSkinLocation*//*?}*/();
			return new ResolvedSender(senderId, isBlank(realName) ? candidateName : realName, skin);
		}

		String clickName = extractClickPlayerName(text);
		if (!isBlank(clickName)) {
			candidateName = clickName;
		} else if (isBlank(candidateName)) {
			String rawBody = firstLineKey(text.getString());
			var parsed = ChatStudyPipeline.parse(null, rawBody);
			candidateName = parsed.speaker() == null ? null : parsed.speaker().trim();
		}

		if (!isBlank(candidateName) && conn != null) {
			PlayerInfo matched = resolveOnlinePlayer(conn, candidateName);
			if (matched != null) {
				UUID id = matched.getProfile()./*? if >=1.21.9 {*/id/*?} else {*//*getId*//*?}*/();
				String realName = VersionUtil.profileName(matched.getProfile());
				Object skin = matched./*? if >=1.20.2 {*/getSkin/*?} else {*//*getSkinLocation*//*?}*/();
				return new ResolvedSender(id, isBlank(realName) ? candidateName : realName, skin);
			}
		}

		return new ResolvedSender(senderId, isBlank(candidateName) ? null : candidateName.trim(), Items.NAME_TAG);
	}

	private static @Nullable GameProfile findShowEntity(@Nullable Component node) {
		if (node == null) {
			return null;
		}
		Style style = node.getStyle();
		/*? if >=1.21.5 {*/
		if (style.getHoverEvent() instanceof HoverEvent.ShowEntity(HoverEvent.EntityTooltipInfo info)) {
		/*?} else {*/
		/*if (style.getHoverEvent() != null && (Object)style.getHoverEvent().getValue(HoverEvent.Action.SHOW_ENTITY) instanceof HoverEvent.EntityTooltipInfo info) {*/
		/*?}*/
			String name = /*? if <=1.20.2 {*//*Optional.ofNullable*//*?}*/(info.name).orElse(EMPTY).getString();
			UUID id = info./*? if >=1.21.5 {*/uuid/*?} else {*//*id*//*?}*/;
			if (!name.isEmpty() || !Util.NIL_UUID.equals(id)) {
				return new GameProfile(id, name);
			}
		}
		if (node.getContents() instanceof TranslatableContents tc) {
			for (Object arg : tc.getArgs()) {
				if (arg instanceof Component child) {
					GameProfile hit = findShowEntity(child);
					if (hit != null) {
						return hit;
					}
				}
			}
		}
		for (Component sibling : node.getSiblings()) {
			GameProfile hit = findShowEntity(sibling);
			if (hit != null) {
				return hit;
			}
		}
		return null;
	}

	private static @Nullable String extractClickPlayerName(@Nullable Component node) {
		if (node == null) {
			return null;
		}
		Style style = node.getStyle();
		String cmd = null;
		/*? if >=1.21.5 {*/
		if (style.getClickEvent() instanceof ClickEvent.RunCommand(String c)) {
			cmd = c;
		} else if (style.getClickEvent() instanceof ClickEvent.SuggestCommand(String c)) {
			cmd = c;
		}
		/*?} else {*/
		/*if (style.getClickEvent() != null && (style.getClickEvent().getAction() == ClickEvent.Action.RUN_COMMAND || style.getClickEvent().getAction() == ClickEvent.Action.SUGGEST_COMMAND)) {
			cmd = style.getClickEvent().getValue();
		}*/
		/*?}*/
		if (!isBlank(cmd)) {
			Matcher m = CLICK_PLAYER_CMD.matcher(cmd.trim());
			if (m.find()) {
				return m.group(1);
			}
		}
		if (node.getContents() instanceof TranslatableContents tc) {
			for (Object arg : tc.getArgs()) {
				if (arg instanceof Component child) {
					String hit = extractClickPlayerName(child);
					if (hit != null) {
						return hit;
					}
				}
			}
		}
		for (Component sibling : node.getSiblings()) {
			String hit = extractClickPlayerName(sibling);
			if (hit != null) {
				return hit;
			}
		}
		return null;
	}

	private static @Nullable PlayerInfo resolveOnlinePlayer(ClientPacketListener conn, String name) {
		String trimmed = name.trim();
		var online = conn.getOnlinePlayers();
		for (PlayerInfo info : online) {
			String realName = VersionUtil.profileName(info.getProfile());
			if (realName != null && realName.equalsIgnoreCase(trimmed)) {
				return info;
			}
		}
		String normTarget = ChatStudyPipeline.plain(FancyFontNormalizer.normalize(trimmed)).trim();
		if (normTarget.isEmpty()) {
			return null;
		}
		PlayerInfo uniquePartial = null;
		int partialCount = 0;
		for (PlayerInfo info : online) {
			Component tab = info.getTabListDisplayName();
			if (tab == null) {
				continue;
			}
			String tabPlain = ChatStudyPipeline.plain(FancyFontNormalizer.normalize(tab.getString())).trim();
			if (tabPlain.isEmpty()) {
				continue;
			}
			if (tabPlain.equalsIgnoreCase(normTarget)) {
				return info;
			}
			if (normTarget.length() >= 2
					&& tabPlain.toLowerCase(Locale.ROOT).contains(normTarget.toLowerCase(Locale.ROOT))) {
				uniquePartial = info;
				partialCount++;
			}
		}
		return partialCount == 1 ? uniquePartial : null;
	}

	private static @Nullable SenderHint lookupHint(@Nullable String raw) {
		String key = firstLineKey(raw);
		return key.isEmpty() ? null : RECENT_HINTS.get(key);
	}

	private static String firstLineKey(@Nullable String raw) {
		if (raw == null || raw.isBlank()) {
			return "";
		}
		String s = ChatStudyPipeline.plain(ChatStudyPipeline.stripTimestamp(raw));
		int cut = s.indexOf('\n');
		if (cut >= 0) {
			s = s.substring(0, cut);
		}
		return s.trim();
	}

	private static boolean isBlank(@Nullable String s) {
		return s == null || s.isBlank();
	}
}
