package obro1961.chatpatches.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import obro1961.chatpatches.translate.Language;
import obro1961.chatpatches.translate.LanguageRegistry;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 语言选择界面 —— 原版 {@code LanguageSelectScreen} 风格的整块可滚动列表。
 *
 * <p>布局对齐原版（取消在左、完成在右，支持搜索、双击确认、打开自动定位到当前语言），
 * 且严格按精确 locale 匹配高亮，避免同语系（如简中/繁中/文言）同时被勾选。
 */
public class LanguagePickerScreen extends Screen {

    private static final int LIST_TOP = 38;
    private static final int FOOTER_H = 44;
    private static final int ROW_H = 18;
    private static final int SEARCH_W = 220;
    private static final int SEARCH_H = 16;
    private static final MinecraftLanguageCatalog.Entry AUTO =
            new MinecraftLanguageCatalog.Entry("自动检测", "自动检测", "Auto Detect");

    private final Screen parent;
    private final String initial;
    private final boolean allowAuto;
    private final Consumer<String> onPick;
    private final List<MinecraftLanguageCatalog.Entry> options = new ArrayList<>();

    private String selected;
    private String query = "";
    private LanguageList list;
    private EditBox search;

    public LanguagePickerScreen(Screen parent, String current, boolean allowAuto, Consumer<String> onPick) {
        super(Component.translatable("options.language.title"));
        this.parent = parent;
        this.initial = current == null ? "" : current;
        this.selected = this.initial;
        this.allowAuto = allowAuto;
        this.onPick = onPick;
        if (allowAuto) {
            options.add(AUTO);
        }
        for (var entry : MinecraftLanguageCatalog.entries()) {
            if (LanguageRegistry.fromLocale(entry.code()) != null && !LanguageRegistry.isUnsupportedLocale(entry.code())) {
                options.add(entry);
            }
        }
    }

    @Override
    protected void init() {
        int searchY = 18;
        search = new EditBox(this.font, (this.width - SEARCH_W) / 2, searchY, SEARCH_W, SEARCH_H,
                Component.translatable("chatstudy.ui.s.search"));
        search.setHint(Component.translatable("chatstudy.ui.s.search"));
        search.setMaxLength(64);
        search.setValue(query);
        search.setResponder(this::onSearch);
        addRenderableWidget(search);

        int listHeight = Math.max(ROW_H, this.height - LIST_TOP - FOOTER_H);
        list = new LanguageList(this.minecraft, this.width, listHeight, LIST_TOP, ROW_H);
        addRenderableWidget(list);
        list.updateSizeAndPosition(this.width, listHeight, 0, LIST_TOP);
        list.filter(query, true);

        int y2 = this.height - 28;
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> {
            onPick.accept(initial);
            back();
        }).bounds(this.width / 2 - 154, y2, 150, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> confirmAndClose())
                .bounds(this.width / 2 + 4, y2, 150, 20).build());
    }

    private void confirmAndClose() {
        onPick.accept(selected);
        back();
    }

    private void onSearch(String value) {
        query = value == null ? "" : value;
        if (list != null) {
            list.filter(query, false);
        }
    }

    private void back() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, this.title, this.width / 2, 6, 0xFFFFFFFF);
        if (allowAuto) {
            g.drawCenteredString(this.font, Component.translatable("chatstudy.ui.langPicker.supportsAuto")
                    .withStyle(net.minecraft.ChatFormatting.GRAY), this.width / 2, this.height - 40, 0xFFAAAAAA);
        }
    }

    @Override
    public void onClose() {
        onPick.accept(initial);
        back();
    }

    @Nullable
    public Screen parent() {
        return parent;
    }

    private static boolean exactMatch(MinecraftLanguageCatalog.Entry entry, String raw) {
        if (raw == null || raw.isBlank()) {
            return false;
        }
        String locale = obro1961.chatpatches.translate.LanguageRegistry.preferredLocale(raw);
        if (locale != null) return locale.equalsIgnoreCase(entry.code());
        return raw.equalsIgnoreCase(entry.code())
                || raw.equals(entry.label())
                || raw.equalsIgnoreCase(entry.nativeName());
    }

    private boolean hasExactOption(String raw) {
        for (MinecraftLanguageCatalog.Entry e : options) {
            if (exactMatch(e, raw)) {
                return true;
            }
        }
        return false;
    }

    private boolean isEntrySelected(MinecraftLanguageCatalog.Entry entry, boolean exactOnly) {
        if (exactMatch(entry, selected)) {
            return true;
        }
        if (exactOnly || selected == null || selected.isBlank()) {
            return false;
        }
        obro1961.chatpatches.translate.LanguageRegistry.Lang l = Language.find(selected);
        if (l != null && l.mcPrimaryLocale != null && !l.mcPrimaryLocale.isBlank()) {
            return entry.code().equalsIgnoreCase(l.mcPrimaryLocale);
        }
        return false;
    }

    /** 原版式滚动列表：整行宽、条目标题居中、打开自动滚动到选中项。 */
    private final class LanguageList extends ObjectSelectionList<LanguageList.Entry> {

        LanguageList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);
        }

        @Override
        public int getRowWidth() {
            return super.getRowWidth() + 50;
        }

        void filter(String rawQuery, boolean scrollToSelected) {
            String q = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT).replace('-', '_');
            boolean exactOnly = hasExactOption(selected);
            clearEntries();
            setScrollAmount(0.0D);
            Entry selectedEntry = null;
            for (MinecraftLanguageCatalog.Entry option : options) {
                if (!q.isEmpty()) {
                    var lang = LanguageRegistry.fromLocale(option.code());
                    String names = option.label() + " " + option.code() + " " + option.nativeName();
                    if (lang != null) names += " " + lang.nameZh + " " + lang.promptName + " " + lang.id;
                    if (!names.toLowerCase(Locale.ROOT).replace('-', '_').contains(q)) continue;
                }
                Entry entry = new Entry(option);
                addEntry(entry);
                if (selectedEntry == null && isEntrySelected(option, exactOnly)) {
                    selectedEntry = entry;
                }
            }
            if (selectedEntry != null) {
                setSelected(selectedEntry);
                if (scrollToSelected) {
                    centerScrollOn(selectedEntry);
                }
            }
        }

        private final class Entry extends ObjectSelectionList.Entry<Entry> {

            private final MinecraftLanguageCatalog.Entry option;

            Entry(MinecraftLanguageCatalog.Entry option) {
                this.option = option;
            }

            @Override
            public void renderContent(GuiGraphics g, int mouseX, int mouseY, boolean hovered, float delta) {
                boolean exactOnly = hasExactOption(selected);
                boolean checked = isEntrySelected(option, exactOnly);
                String label = checked ? ("§a✔ §f" + option.label()) : option.label();
                g.drawCenteredString(LanguagePickerScreen.this.font,
                        Component.literal(label),
                        LanguagePickerScreen.this.width / 2,
                        getContentYMiddle() - LanguagePickerScreen.this.font.lineHeight / 2,
                        0xFFFFFFFF);
            }

            @Override
            public Component getNarration() {
                return Component.translatable("narrator.select", Component.literal(option.label()));
            }

            @Override
            public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
                if (event.button() == 0) {
                    selected = option.code();
                    setSelected(this);
                    if (doubleClick) {
                        confirmAndClose();
                    }
                    return true;
                }
                return super.mouseClicked(event, doubleClick);
            }
        }
    }
}
