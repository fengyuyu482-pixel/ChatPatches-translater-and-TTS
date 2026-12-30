package obro1961.chatpatches.chatstudy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import obro1961.chatpatches.translate.ConfigStore;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 出站聊天「回车预览 -> 再回车确认发送」控制器。
 *
 * <p>借用原版 {@code CommandSuggestions} 的半透明黑底白字条样式渲染在聊天输入框上方，
 * 支持长译文自动多行折行与搜索栏避让；当设置为关闭或输入为 {@code /} 命令时自动透传。
 */
public final class OutgoingPreview {
    private static final AtomicInteger GENERATION = new AtomicInteger(0);

    private static volatile String originalText = null;
    private static volatile String commandPrefix = null;
    private static volatile String originalBody = null;
    private static volatile String previewText = null;
    private static volatile boolean loading = false;

    private OutgoingPreview() {}

    public static void reset() {
        GENERATION.incrementAndGet();
        originalText = null;
        commandPrefix = null;
        originalBody = null;
        previewText = null;
        loading = false;
    }

    /** 只要输入框内容发生变化（删改字符），立即作废旧预览。 */
    public static void syncInput(String currentInput) {
        if (originalText != null && !originalText.equals(currentInput)) {
            reset();
        }
    }

    /** Esc 优先取消预览（不关闭聊天框）；若当前无预览则返回 false 交给原版处理。 */
    public static boolean onEscapePressed() {
        if (loading || previewText != null) {
            reset();
            return true;
        }
        return false;
    }

    public static boolean onEnterPressed(String currentInput, Runnable clearAndClose) {
        var cfg = ConfigStore.translate();
        if (cfg == null || !cfg.enabled || !cfg.translateOutgoing || !cfg.outgoingPreview) {
            return false;
        }
        if (currentInput == null || currentInput.isBlank()) {
            return false;
        }

        String prefix = null;
        String body = currentInput;
        if (currentInput.startsWith("/")) {
            String[] parts = obro1961.chatpatches.pipeline.ChatStudyPipeline.splitOutgoingCommand(
                    currentInput, cfg.channelCommands, cfg.whisperCommands);
            if (parts == null) {
                return false;
            }
            prefix = parts[0];
            body = parts[1];
        }

        if (!ChatStudyBridge.needsOutgoingTranslation(body)) {
            return false;
        }

        if (previewText != null && currentInput.equals(originalText)) {
            String origInput = originalText;
            String origBody = originalBody;
            String cmd = commandPrefix;
            String out = previewText;
            reset();
            if (cmd != null) {
                ChatStudyBridge.sendPretranslatedCommand(cmd, origInput, origBody, out);
            } else {
                ChatStudyBridge.sendPretranslated(origInput, out);
            }
            clearAndClose.run();
            return true;
        }

        if (loading && currentInput.equals(originalText)) {
            return true;
        }

        final int gen = GENERATION.incrementAndGet();
        final String targetBody = body;
        originalText = currentInput;
        commandPrefix = prefix;
        originalBody = body;
        previewText = null;
        loading = true;

        ChatStudyBridge.previewOutgoingAsync(targetBody, translated -> {
            Minecraft.getInstance().execute(() -> {
                if (GENERATION.get() != gen) {
                    return;
                }
                loading = false;
                if (translated == null || translated.isBlank() || translated.equals(targetBody)) {
                    reset();
                } else {
                    previewText = translated;
                }
            });
        });
        return true;
    }

    /** 兼容旧调用点。 */
    public static void renderBar(GuiGraphics graphics, Font font, int screenWidth, int screenHeight) {
        renderBar(graphics, font, screenWidth, screenHeight, false, screenHeight);
    }

    /** 按原版半透明黑底白字条样式渲染在聊天输入框上方（长译文自动多行，搜索栏打开时自动上移避让）。 */
    public static void renderBar(GuiGraphics graphics, Font font, int screenWidth, int screenHeight, boolean searchOpen, int gearY) {
        if (!loading && previewText == null) {
            return;
        }
        String scope = commandPrefix == null ? "" : " §8(/" + commandPrefix + ")";
        String label = loading
                ? "§e译文预览" + scope + ": §7翻译中... §8(Esc 取消)"
                : "§a译文预览" + scope + ": §f" + previewText + "  §7[Enter 发送 / Esc 取消]";

        int maxW = Math.min(Math.max(120, screenWidth - 16), 520);
        List<FormattedCharSequence> wrapped = font.split(Component.literal(label), maxW - 12);
        if (wrapped.isEmpty()) {
            return;
        }
        int lineCount = Math.min(wrapped.size(), 4);
        int contentW = 0;
        for (int i = 0; i < lineCount; i++) {
            contentW = Math.max(contentW, font.width(wrapped.get(i)));
        }
        int boxW = Math.min(maxW, contentW + 12);
        int boxH = lineCount * 10 + 6;
        int x = 4;
        int bottomOffset = searchOpen ? 44 : 18;
        int y = Math.max(4, screenHeight - bottomOffset - boxH);
        if (y < gearY + obro1961.chatpatches.gui.GearLayout.SIZE && y + boxH > gearY) {
            y = gearY >= boxH + 6 ? gearY - boxH - 2 : gearY + obro1961.chatpatches.gui.GearLayout.SIZE + 2;
        }

        // 原版黑底 + 1px 柔和描边
        graphics.fill(x, y, x + boxW, y + boxH, 0xDC0E0E12);
        graphics.fill(x, y, x + boxW, y + 1, 0x55FFFFFF);
        graphics.fill(x, y + boxH - 1, x + boxW, y + boxH, 0x55FFFFFF);
        graphics.fill(x, y, x + 1, y + boxH, 0x55FFFFFF);
        graphics.fill(x + boxW - 1, y, x + boxW, y + boxH, 0x55FFFFFF);

        for (int i = 0; i < lineCount; i++) {
            graphics.drawString(font, wrapped.get(i), x + 6, y + 4 + i * 10, 0xFFFFFFFF, true);
        }
    }
}
