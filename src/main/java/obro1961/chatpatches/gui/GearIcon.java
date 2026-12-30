package obro1961.chatpatches.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The frame, icon, focus and click target share one widget. */
public final class GearIcon extends Button {
    private static final Identifier TEX =
            Identifier.fromNamespaceAndPath("chatpatches", "textures/gui/settings_gear.png");

    public GearIcon(OnPress press) {
        super(0, 0, GearLayout.SIZE, GearLayout.SIZE, Component.translatable("chatstudy.ui.settingsButton"), press, DEFAULT_NARRATION);
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderDefaultSprite(g);
        // 16×16 贴图按整数居中（不缩放，避免半像素糊/歪）
        int dx = getX() + (getWidth() - 16) / 2;
        int dy = getY() + (getHeight() - 16) / 2;
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, TEX,
                dx, dy, 0.0F, 0.0F, 16, 16, 16, 16);
    }
}
