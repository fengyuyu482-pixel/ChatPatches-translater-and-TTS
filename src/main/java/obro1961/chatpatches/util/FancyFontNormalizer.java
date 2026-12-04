package obro1961.chatpatches.util;

import org.jetbrains.annotations.Nullable;

import java.text.Normalizer;
import java.util.Map;

/**
 * Unicode 花体字 / 数学粗斜体 / 全角字母 / 小型大写字母归一化工具。
 *
 * <p>把 {@code 𝓐𝔂𝓪}、{@code 𝒘𝒃}、{@code ＴＰＳ}、{@code ᴀʏᴀ} 还原为标准 ASCII 字母数字，
 * 供 {@code Glossary} 术语匹配与 {@code SenderResolver} Tab 显示名反查使用。
 */
public final class FancyFontNormalizer {
	private static final Map<Integer, Character> SPECIAL_MAP = Map.ofEntries(
		// 数学字母表里的分散码点（BMP 保留区）
		Map.entry(0x2102, 'C'), Map.entry(0x210A, 'g'), Map.entry(0x210B, 'H'),
		Map.entry(0x210C, 'H'), Map.entry(0x210D, 'H'), Map.entry(0x210E, 'h'),
		Map.entry(0x210F, 'h'), Map.entry(0x2110, 'I'), Map.entry(0x2111, 'I'),
		Map.entry(0x2112, 'L'), Map.entry(0x2113, 'l'), Map.entry(0x2115, 'N'),
		Map.entry(0x2119, 'P'), Map.entry(0x211A, 'Q'), Map.entry(0x211B, 'R'),
		Map.entry(0x211C, 'R'), Map.entry(0x211D, 'R'), Map.entry(0x2124, 'Z'),
		Map.entry(0x2128, 'Z'), Map.entry(0x212C, 'B'), Map.entry(0x212D, 'C'),
		Map.entry(0x212F, 'e'), Map.entry(0x2130, 'E'), Map.entry(0x2131, 'F'),
		Map.entry(0x2133, 'M'), Map.entry(0x2134, 'o'),
		// MC 常见小型大写（Small Caps）
		Map.entry(0x1D00, 'A'), Map.entry(0x0299, 'B'), Map.entry(0x1D04, 'C'),
		Map.entry(0x1D05, 'D'), Map.entry(0x1D07, 'E'), Map.entry(0xA730, 'F'),
		Map.entry(0x0262, 'G'), Map.entry(0x029C, 'H'), Map.entry(0x026A, 'I'),
		Map.entry(0x1D0A, 'J'), Map.entry(0x1D0B, 'K'), Map.entry(0x029F, 'L'),
		Map.entry(0x1D0D, 'M'), Map.entry(0x0274, 'N'), Map.entry(0x1D0F, 'O'),
		Map.entry(0x1D18, 'P'), Map.entry(0xA7AF, 'Q'), Map.entry(0x0280, 'R'),
		Map.entry(0xA731, 'S'), Map.entry(0x1D1B, 'T'), Map.entry(0x1D1C, 'U'),
		Map.entry(0x1D20, 'V'), Map.entry(0x1D21, 'W'), Map.entry(0x028F, 'Y'),
		Map.entry(0x1D22, 'Z')
	);

	private FancyFontNormalizer() {}

	public static String normalize(@Nullable String input) {
		if (input == null || input.isEmpty()) {
			return input == null ? "" : "";
		}
		StringBuilder sb = new StringBuilder(input.length());
		boolean changed = false;
		for (int i = 0; i < input.length(); ) {
			int cp = input.codePointAt(i);
			i += Character.charCount(cp);

			Character mapped = mapCodePoint(cp);
			if (mapped != null) {
				sb.append(mapped);
				changed = true;
			} else {
				sb.appendCodePoint(cp);
			}
		}
		String raw = changed ? sb.toString() : input;
		return Normalizer.normalize(raw, Normalizer.Form.NFKC);
	}

	private static @Nullable Character mapCodePoint(int cp) {
		Character special = SPECIAL_MAP.get(cp);
		if (special != null) {
			return special;
		}
		// Mathematical Bold / Italic / Script / Fraktur / Double-Struck / Sans / Monospace (U+1D400..U+1D6A3)
		if (cp >= 0x1D400 && cp <= 0x1D6A3) {
			int offset = (cp - 0x1D400) % 52;
			return offset < 26 ? (char) ('A' + offset) : (char) ('a' + (offset - 26));
		}
		// Mathematical Digits (U+1D7CE..U+1D7FF)
		if (cp >= 0x1D7CE && cp <= 0x1D7FF) {
			int offset = (cp - 0x1D7CE) % 10;
			return (char) ('0' + offset);
		}
		return null;
	}
}
