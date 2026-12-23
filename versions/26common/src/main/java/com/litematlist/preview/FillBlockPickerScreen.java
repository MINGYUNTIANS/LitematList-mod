//#if MC == 260102
package com.litematlist.preview;

import com.litematlist.PinyinSearch;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 26.x 填充工具：全屏方块选择界面（带搜索栏）。
 * 包含空气、水、岩浆等没有物品形式的方块。
 */
public class FillBlockPickerScreen extends GuiBase {

    private static final int ICON_SIZE = 18;
    private static final int GAP = 2;
    private static final int CELL = ICON_SIZE + GAP;
    private static final int ITEMS_PER_ROW = 18;
    private static final int GRID_TOP = 50;
    private static final int GRID_LEFT = 20;
    private static final int SEARCH_ICON_SIZE = 14;
    private static final int SEARCH_X = 20;
    private static final int SEARCH_Y = 22;
    private static final int SEARCH_W = 100;
    private static final int SEARCH_H = 16;

    private final Screen parent;
    private final Consumer<BlockState> onPick;
    private final boolean skipStateConfig;
    private final List<BlockState> allBlocks = new ArrayList<>();
    private final List<BlockState> filteredBlocks = new ArrayList<>();
    private EditBox searchField;
    private String searchText = "";
    private int scrollOffset;

    public FillBlockPickerScreen(Screen parent, Consumer<BlockState> onPick) {
        this(parent, onPick, false);
    }

    public FillBlockPickerScreen(Screen parent, Consumer<BlockState> onPick, boolean skipStateConfig) {
        super();
        this.parent = parent;
        this.onPick = onPick;
        this.skipStateConfig = skipStateConfig;
        for (Block block : BuiltInRegistries.BLOCK) {
            this.allBlocks.add(block.defaultBlockState());
        }
        Map<Item, Integer> creativeOrder = buildCreativeOrder();
        this.allBlocks.sort(Comparator
                .comparingInt((BlockState state) -> {
                    Item item = state.getBlock().asItem();
                    // 无物品形式的方块（花盆里的花、水、岩浆等）排在最前，和 1.21.8 的表现保持一致
                    return item == Items.AIR ? Integer.MIN_VALUE
                            : creativeOrder.getOrDefault(item, Integer.MAX_VALUE);
                })
                .thenComparing(state -> BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()));
        this.filterBlocks("");
    }

    /** 创造模式物品栏顺序：物品 → 排序位置 */
    private static Map<Item, Integer> buildCreativeOrder() {
        Map<Item, Integer> order = new HashMap<>();
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return order;
        }
        try {
            CreativeModeTab.ItemDisplayParameters params = new CreativeModeTab.ItemDisplayParameters(
                    client.level.enabledFeatures(),
                    client.player != null && client.player.canUseGameMasterBlocks(),
                    client.level.registryAccess());
            int groupIndex = 0;
            for (CreativeModeTab group : CreativeModeTabs.allTabs()) {
                try {
                    group.buildContents(params);
                    int itemIndex = 0;
                    for (ItemStack stack : group.getDisplayItems()) {
                        if (!order.containsKey(stack.getItem())) {
                            order.put(stack.getItem(), groupIndex * 10000 + itemIndex);
                        }
                        itemIndex++;
                    }
                } catch (Throwable ignored) {
                }
                groupIndex++;
            }
        } catch (Throwable ignored) {
        }
        return order;
    }

    @Override
    public void initGui() {
        super.initGui();
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
        this.searchField = new EditBox(this.font, fieldX + 4, SEARCH_Y + 2, 94, 12, Component.empty());
        this.searchField.setMaxLength(100);
        this.searchField.setBordered(false);
        this.searchField.setValue(this.searchText);
        this.searchField.setResponder(this::onSearchChanged);
        this.addRenderableWidget(this.searchField);

        String backLabel = tr("litematlist.preview.fill.back");
        int backWidth = this.font.width(backLabel) + 20;
        ButtonGeneric backBtn = new ButtonGeneric(20, this.height - 30, backWidth, 20, backLabel);
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreen(this.parent));
    }

    private void onSearchChanged(String text) {
        this.searchText = text;
        this.scrollOffset = 0;
        this.filterBlocks(text);
    }

    private void filterBlocks(String text) {
        this.filteredBlocks.clear();
        for (BlockState state : this.allBlocks) {
            Block block = state.getBlock();
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (PinyinSearch.matches(text, block.getName().getString(), id.toString())) {
                this.filteredBlocks.add(state);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        PreviewOverlay26 overlay = new PreviewOverlay26(ctx);

        // 搜索图标 + 黑底白框搜索栏
        overlay.texture("textures/gui/search.png", SEARCH_X, SEARCH_Y, SEARCH_ICON_SIZE, SEARCH_ICON_SIZE);
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
        overlay.fill(fieldX - 1, SEARCH_Y - 1, fieldX + SEARCH_W + 1, SEARCH_Y + SEARCH_H + 1, 0xFFFFFFFF);
        overlay.fill(fieldX, SEARCH_Y, fieldX + SEARCH_W, SEARCH_Y + SEARCH_H, 0xFF000000);
        if (this.searchField != null) {
            String text = this.searchField.getValue();
            if (text.isEmpty()) {
                overlay.text(tr("litematlist.search.placeholder"), fieldX + 4, SEARCH_Y + 2, 0x80FFFFFF, false);
            } else {
                overlay.text(text, fieldX + 4, SEARCH_Y + 2, 0xFFFFFFFF, false);
            }
            if (this.searchField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cursor = this.searchField.getCursorPosition();
                String before = text.substring(0, Math.min(cursor, text.length()));
                int cursorX = fieldX + 4 + overlay.textWidth(before);
                overlay.fill(cursorX, SEARCH_Y + 1, cursorX + 1, SEARCH_Y + SEARCH_H - 1, 0xFFFFFFFF);
            }
        }

        int maxRows = Math.max(1, (this.height - GRID_TOP - 40) / CELL);
        int startIndex = this.scrollOffset * ITEMS_PER_ROW;
        BlockState hovered = null;
        for (int index = startIndex; index < this.filteredBlocks.size(); index++) {
            int local = index - startIndex;
            int row = local / ITEMS_PER_ROW;
            if (row >= maxRows) {
                break;
            }
            int column = local % ITEMS_PER_ROW;
            int x = GRID_LEFT + column * CELL;
            int y = GRID_TOP + row * CELL;
            BlockState state = this.filteredBlocks.get(index);
            boolean hover = mouseX >= x && mouseX < x + ICON_SIZE && mouseY >= y && mouseY < y + ICON_SIZE;
            overlay.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, hover ? 0x60FFFFFF : 0x40000000);
            ItemStack stack = new ItemStack(state.getBlock().asItem());
            if (!stack.isEmpty()) {
                overlay.item(stack, x + 1, y + 1);
            } else {
                drawBlockSwatch(overlay, state, x + 1, y + 1);
            }
            if (hover) {
                hovered = state;
            }
        }

        if (hovered != null) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(hovered.getBlock());
            String tooltip = hovered.getBlock().getName().getString() + " (" + id + ")";
            drawTooltip(overlay, tooltip, mouseX, mouseY);
        }
    }

    private static void drawTooltip(PreviewOverlay26 overlay, String text, int mouseX, int mouseY) {
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int width = overlay.textWidth(text) + 8;
        int x = Math.min(mouseX + 8, screenWidth - width - 2);
        int y = mouseY + 12;
        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
    }

    // ==================== 输入 ====================

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        if (super.onMouseClicked(event, isDrag)) {
            return true;
        }
        if (event.button() != 0 || mouseX < GRID_LEFT || mouseY < GRID_TOP) {
            return false;
        }
        int column = (mouseX - GRID_LEFT) / CELL;
        int row = (mouseY - GRID_TOP) / CELL;
        if (column < 0 || column >= ITEMS_PER_ROW) {
            return false;
        }
        int index = (this.scrollOffset + row) * ITEMS_PER_ROW + column;
        if (index < 0 || index >= this.filteredBlocks.size()) {
            return false;
        }
        BlockState state = this.filteredBlocks.get(index);
        if (this.skipStateConfig || state.getProperties().isEmpty()) {
            this.onPick.accept(state);
        } else {
            Minecraft.getInstance().setScreen(new FillBlockStateConfigScreen(this, state, this.onPick));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxRows = Math.max(1, (this.height - GRID_TOP - 40) / CELL);
        int totalRows = (this.filteredBlocks.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
        int maxScroll = Math.max(0, totalRows - maxRows);
        this.scrollOffset = Math.max(0, Math.min(maxScroll,
                this.scrollOffset - (int) Math.signum(verticalAmount)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            Minecraft.getInstance().setScreen(this.parent);
            return true;
        }
        return super.keyPressed(event);
    }

    private static void drawBlockSwatch(PreviewOverlay26 overlay, BlockState state, int x, int y) {
        int color = 0xFF000000 | state.getBlock().defaultMapColor().col;
        if ((color & 0xFFFFFF) == 0) {
            overlay.fill(x, y, x + 8, y + 8, 0xFFC0C0C0);
            overlay.fill(x + 8, y + 8, x + 16, y + 16, 0xFFC0C0C0);
            overlay.fill(x + 8, y, x + 16, y + 8, 0xFF808080);
            overlay.fill(x, y + 8, x + 8, y + 16, 0xFF808080);
        } else {
            overlay.fill(x, y, x + 16, y + 16, color);
        }
        overlay.fill(x, y, x + 16, y + 1, 0x80000000);
        overlay.fill(x, y + 15, x + 16, y + 16, 0x80000000);
        overlay.fill(x, y, x + 1, y + 16, 0x80000000);
        overlay.fill(x + 15, y, x + 16, y + 16, 0x80000000);
    }

    private static String tr(String key) {
        return com.litematlist.I18n.tr(key);
    }
}
//#elseif MC == 260200
package com.litematlist.preview;

import com.litematlist.PinyinSearch;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 26.x 填充工具：全屏方块选择界面（带搜索栏）。
 * 包含空气、水、岩浆等没有物品形式的方块。
 */
public class FillBlockPickerScreen extends GuiBase {

    private static final int ICON_SIZE = 18;
    private static final int GAP = 2;
    private static final int CELL = ICON_SIZE + GAP;
    private static final int ITEMS_PER_ROW = 18;
    private static final int GRID_TOP = 50;
    private static final int GRID_LEFT = 20;
    private static final int SEARCH_ICON_SIZE = 14;
    private static final int SEARCH_X = 20;
    private static final int SEARCH_Y = 22;
    private static final int SEARCH_W = 100;
    private static final int SEARCH_H = 16;

    private final Screen parent;
    private final Consumer<BlockState> onPick;
    private final boolean skipStateConfig;
    private final List<BlockState> allBlocks = new ArrayList<>();
    private final List<BlockState> filteredBlocks = new ArrayList<>();
    private EditBox searchField;
    private String searchText = "";
    private int scrollOffset;

    public FillBlockPickerScreen(Screen parent, Consumer<BlockState> onPick) {
        this(parent, onPick, false);
    }

    public FillBlockPickerScreen(Screen parent, Consumer<BlockState> onPick, boolean skipStateConfig) {
        super();
        this.parent = parent;
        this.onPick = onPick;
        this.skipStateConfig = skipStateConfig;
        for (Block block : BuiltInRegistries.BLOCK) {
            this.allBlocks.add(block.defaultBlockState());
        }
        Map<Item, Integer> creativeOrder = buildCreativeOrder();
        this.allBlocks.sort(Comparator
                .comparingInt((BlockState state) -> {
                    Item item = state.getBlock().asItem();
                    // 无物品形式的方块（花盆里的花、水、岩浆等）排在最前，和 1.21.8 的表现保持一致
                    return item == Items.AIR ? Integer.MIN_VALUE
                            : creativeOrder.getOrDefault(item, Integer.MAX_VALUE);
                })
                .thenComparing(state -> BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()));
        this.filterBlocks("");
    }

    /** 创造模式物品栏顺序：物品 → 排序位置 */
    private static Map<Item, Integer> buildCreativeOrder() {
        Map<Item, Integer> order = new HashMap<>();
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return order;
        }
        try {
            CreativeModeTab.ItemDisplayParameters params = new CreativeModeTab.ItemDisplayParameters(
                    client.level.enabledFeatures(),
                    client.player != null && client.player.canUseGameMasterBlocks(),
                    client.level.registryAccess());
            int groupIndex = 0;
            for (CreativeModeTab group : CreativeModeTabs.allTabs()) {
                try {
                    group.buildContents(params);
                    int itemIndex = 0;
                    for (ItemStack stack : group.getDisplayItems()) {
                        if (!order.containsKey(stack.getItem())) {
                            order.put(stack.getItem(), groupIndex * 10000 + itemIndex);
                        }
                        itemIndex++;
                    }
                } catch (Throwable ignored) {
                }
                groupIndex++;
            }
        } catch (Throwable ignored) {
        }
        return order;
    }

    @Override
    public void initGui() {
        super.initGui();
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
        this.searchField = new EditBox(this.font, fieldX + 4, SEARCH_Y + 2, 94, 12, Component.empty());
        this.searchField.setMaxLength(100);
        this.searchField.setBordered(false);
        this.searchField.setValue(this.searchText);
        this.searchField.setResponder(this::onSearchChanged);
        this.addRenderableWidget(this.searchField);

        String backLabel = tr("litematlist.preview.fill.back");
        int backWidth = this.font.width(backLabel) + 20;
        ButtonGeneric backBtn = new ButtonGeneric(20, this.height - 30, backWidth, 20, backLabel);
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(this.parent));
    }

    private void onSearchChanged(String text) {
        this.searchText = text;
        this.scrollOffset = 0;
        this.filterBlocks(text);
    }

    private void filterBlocks(String text) {
        this.filteredBlocks.clear();
        for (BlockState state : this.allBlocks) {
            Block block = state.getBlock();
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (PinyinSearch.matches(text, block.getName().getString(), id.toString())) {
                this.filteredBlocks.add(state);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        PreviewOverlay26 overlay = new PreviewOverlay26(ctx);

        // 搜索图标 + 黑底白框搜索栏
        overlay.texture("textures/gui/search.png", SEARCH_X, SEARCH_Y, SEARCH_ICON_SIZE, SEARCH_ICON_SIZE);
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
        overlay.fill(fieldX - 1, SEARCH_Y - 1, fieldX + SEARCH_W + 1, SEARCH_Y + SEARCH_H + 1, 0xFFFFFFFF);
        overlay.fill(fieldX, SEARCH_Y, fieldX + SEARCH_W, SEARCH_Y + SEARCH_H, 0xFF000000);
        if (this.searchField != null) {
            String text = this.searchField.getValue();
            if (text.isEmpty()) {
                overlay.text(tr("litematlist.search.placeholder"), fieldX + 4, SEARCH_Y + 2, 0x80FFFFFF, false);
            } else {
                overlay.text(text, fieldX + 4, SEARCH_Y + 2, 0xFFFFFFFF, false);
            }
            if (this.searchField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cursor = this.searchField.getCursorPosition();
                String before = text.substring(0, Math.min(cursor, text.length()));
                int cursorX = fieldX + 4 + overlay.textWidth(before);
                overlay.fill(cursorX, SEARCH_Y + 1, cursorX + 1, SEARCH_Y + SEARCH_H - 1, 0xFFFFFFFF);
            }
        }

        int maxRows = Math.max(1, (this.height - GRID_TOP - 40) / CELL);
        int startIndex = this.scrollOffset * ITEMS_PER_ROW;
        BlockState hovered = null;
        for (int index = startIndex; index < this.filteredBlocks.size(); index++) {
            int local = index - startIndex;
            int row = local / ITEMS_PER_ROW;
            if (row >= maxRows) {
                break;
            }
            int column = local % ITEMS_PER_ROW;
            int x = GRID_LEFT + column * CELL;
            int y = GRID_TOP + row * CELL;
            BlockState state = this.filteredBlocks.get(index);
            boolean hover = mouseX >= x && mouseX < x + ICON_SIZE && mouseY >= y && mouseY < y + ICON_SIZE;
            overlay.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, hover ? 0x60FFFFFF : 0x40000000);
            ItemStack stack = new ItemStack(state.getBlock().asItem());
            if (!stack.isEmpty()) {
                overlay.item(stack, x + 1, y + 1);
            } else {
                drawBlockSwatch(overlay, state, x + 1, y + 1);
            }
            if (hover) {
                hovered = state;
            }
        }

        if (hovered != null) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(hovered.getBlock());
            String tooltip = hovered.getBlock().getName().getString() + " (" + id + ")";
            drawTooltip(overlay, tooltip, mouseX, mouseY);
        }
    }

    private static void drawTooltip(PreviewOverlay26 overlay, String text, int mouseX, int mouseY) {
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int width = overlay.textWidth(text) + 8;
        int x = Math.min(mouseX + 8, screenWidth - width - 2);
        int y = mouseY + 12;
        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
    }

    // ==================== 输入 ====================

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        if (super.onMouseClicked(event, isDrag)) {
            return true;
        }
        if (event.button() != 0 || mouseX < GRID_LEFT || mouseY < GRID_TOP) {
            return false;
        }
        int column = (mouseX - GRID_LEFT) / CELL;
        int row = (mouseY - GRID_TOP) / CELL;
        if (column < 0 || column >= ITEMS_PER_ROW) {
            return false;
        }
        int index = (this.scrollOffset + row) * ITEMS_PER_ROW + column;
        if (index < 0 || index >= this.filteredBlocks.size()) {
            return false;
        }
        BlockState state = this.filteredBlocks.get(index);
        if (this.skipStateConfig || state.getProperties().isEmpty()) {
            this.onPick.accept(state);
        } else {
            Minecraft.getInstance().setScreenAndShow(new FillBlockStateConfigScreen(this, state, this.onPick));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxRows = Math.max(1, (this.height - GRID_TOP - 40) / CELL);
        int totalRows = (this.filteredBlocks.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
        int maxScroll = Math.max(0, totalRows - maxRows);
        this.scrollOffset = Math.max(0, Math.min(maxScroll,
                this.scrollOffset - (int) Math.signum(verticalAmount)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            Minecraft.getInstance().setScreenAndShow(this.parent);
            return true;
        }
        return super.keyPressed(event);
    }

    private static void drawBlockSwatch(PreviewOverlay26 overlay, BlockState state, int x, int y) {
        int color = 0xFF000000 | state.getBlock().defaultMapColor().col;
        if ((color & 0xFFFFFF) == 0) {
            overlay.fill(x, y, x + 8, y + 8, 0xFFC0C0C0);
            overlay.fill(x + 8, y + 8, x + 16, y + 16, 0xFFC0C0C0);
            overlay.fill(x + 8, y, x + 16, y + 8, 0xFF808080);
            overlay.fill(x, y + 8, x + 8, y + 16, 0xFF808080);
        } else {
            overlay.fill(x, y, x + 16, y + 16, color);
        }
        overlay.fill(x, y, x + 16, y + 1, 0x80000000);
        overlay.fill(x, y + 15, x + 16, y + 16, 0x80000000);
        overlay.fill(x, y, x + 1, y + 16, 0x80000000);
        overlay.fill(x + 15, y, x + 16, y + 16, 0x80000000);
    }

    private static String tr(String key) {
        return com.litematlist.I18n.tr(key);
    }
}
//#else
package com.litematlist.preview;

import com.litematlist.PinyinSearch;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.sdl.SDLMouse;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 26.x 填充工具：全屏方块选择界面（带搜索栏）。
 * 包含空气、水、岩浆等没有物品形式的方块。
 */
public class FillBlockPickerScreen extends GuiBase {

    private static final int ICON_SIZE = 18;
    private static final int GAP = 2;
    private static final int CELL = ICON_SIZE + GAP;
    private static final int ITEMS_PER_ROW = 18;
    private static final int GRID_TOP = 50;
    private static final int GRID_LEFT = 20;
    private static final int SEARCH_ICON_SIZE = 14;
    private static final int SEARCH_X = 20;
    private static final int SEARCH_Y = 22;
    private static final int SEARCH_W = 100;
    private static final int SEARCH_H = 16;

    private final Screen parent;
    private final Consumer<BlockState> onPick;
    private final boolean skipStateConfig;
    private final List<BlockState> allBlocks = new ArrayList<>();
    private final List<BlockState> filteredBlocks = new ArrayList<>();
    private EditBox searchField;
    private String searchText = "";
    private int scrollOffset;

    public FillBlockPickerScreen(Screen parent, Consumer<BlockState> onPick) {
        this(parent, onPick, false);
    }

    public FillBlockPickerScreen(Screen parent, Consumer<BlockState> onPick, boolean skipStateConfig) {
        super();
        this.parent = parent;
        this.onPick = onPick;
        this.skipStateConfig = skipStateConfig;
        for (Block block : BuiltInRegistries.BLOCK) {
            this.allBlocks.add(block.defaultBlockState());
        }
        Map<Item, Integer> creativeOrder = buildCreativeOrder();
        this.allBlocks.sort(Comparator
                .comparingInt((BlockState state) -> {
                    Item item = state.getBlock().asItem();
                    // 无物品形式的方块（花盆里的花、水、岩浆等）排在最前，和 1.21.8 的表现保持一致
                    return item == Items.AIR ? Integer.MIN_VALUE
                            : creativeOrder.getOrDefault(item, Integer.MAX_VALUE);
                })
                .thenComparing(state -> BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()));
        this.filterBlocks("");
    }

    /** 创造模式物品栏顺序：物品 → 排序位置 */
    private static Map<Item, Integer> buildCreativeOrder() {
        Map<Item, Integer> order = new HashMap<>();
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return order;
        }
        try {
            CreativeModeTab.ItemDisplayParameters params = new CreativeModeTab.ItemDisplayParameters(
                    client.level.enabledFeatures(),
                    client.player != null && client.player.canUseGameMasterBlocks(),
                    client.level.registryAccess());
            int groupIndex = 0;
            for (CreativeModeTab group : CreativeModeTabs.allTabs()) {
                try {
                    group.buildContents(params);
                    int itemIndex = 0;
                    for (ItemStack stack : group.getDisplayItems()) {
                        if (!order.containsKey(stack.getItem())) {
                            order.put(stack.getItem(), groupIndex * 10000 + itemIndex);
                        }
                        itemIndex++;
                    }
                } catch (Throwable ignored) {
                }
                groupIndex++;
            }
        } catch (Throwable ignored) {
        }
        return order;
    }

    @Override
    public void initGui() {
        super.initGui();
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
        this.searchField = new EditBox(this.font, fieldX + 4, SEARCH_Y + 2, 94, 12, Component.empty());
        this.searchField.setMaxLength(100);
        this.searchField.setBordered(false);
        this.searchField.setValue(this.searchText);
        this.searchField.setResponder(this::onSearchChanged);
        this.addRenderableWidget(this.searchField);

        String backLabel = tr("litematlist.preview.fill.back");
        int backWidth = this.font.width(backLabel) + 20;
        ButtonGeneric backBtn = new ButtonGeneric(20, this.height - 30, backWidth, 20, backLabel);
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().gui.setScreen(this.parent));
    }

    private void onSearchChanged(String text) {
        this.searchText = text;
        this.scrollOffset = 0;
        this.filterBlocks(text);
    }

    private void filterBlocks(String text) {
        this.filteredBlocks.clear();
        for (BlockState state : this.allBlocks) {
            Block block = state.getBlock();
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (PinyinSearch.matches(text, block.getName().getString(), id.toString())) {
                this.filteredBlocks.add(state);
            }
        }
    }

    @Override
//#if MC == 260400
    public void extractRenderState(GuiGraphicsExtractor gfx) {
        int mouseX = gfx.mouseX();
        int mouseY = gfx.mouseY();
        float partialTicks = gfx.partialTicks();
        this.extractBackground(gfx);
        super.extractRenderState(gfx);
//#else
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        PreviewOverlay26 overlay = new PreviewOverlay26(ctx);

        // 搜索图标 + 黑底白框搜索栏
        overlay.texture("textures/gui/search.png", SEARCH_X, SEARCH_Y, SEARCH_ICON_SIZE, SEARCH_ICON_SIZE);
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
        overlay.fill(fieldX - 1, SEARCH_Y - 1, fieldX + SEARCH_W + 1, SEARCH_Y + SEARCH_H + 1, 0xFFFFFFFF);
        overlay.fill(fieldX, SEARCH_Y, fieldX + SEARCH_W, SEARCH_Y + SEARCH_H, 0xFF000000);
        if (this.searchField != null) {
            String text = this.searchField.getValue();
            if (text.isEmpty()) {
                overlay.text(tr("litematlist.search.placeholder"), fieldX + 4, SEARCH_Y + 2, 0x80FFFFFF, false);
            } else {
                overlay.text(text, fieldX + 4, SEARCH_Y + 2, 0xFFFFFFFF, false);
            }
            if (this.searchField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cursor = this.searchField.getCursorPosition();
                String before = text.substring(0, Math.min(cursor, text.length()));
                int cursorX = fieldX + 4 + overlay.textWidth(before);
                overlay.fill(cursorX, SEARCH_Y + 1, cursorX + 1, SEARCH_Y + SEARCH_H - 1, 0xFFFFFFFF);
            }
        }

        int maxRows = Math.max(1, (this.height - GRID_TOP - 40) / CELL);
        int startIndex = this.scrollOffset * ITEMS_PER_ROW;
        BlockState hovered = null;
        for (int index = startIndex; index < this.filteredBlocks.size(); index++) {
            int local = index - startIndex;
            int row = local / ITEMS_PER_ROW;
            if (row >= maxRows) {
                break;
            }
            int column = local % ITEMS_PER_ROW;
            int x = GRID_LEFT + column * CELL;
            int y = GRID_TOP + row * CELL;
            BlockState state = this.filteredBlocks.get(index);
            boolean hover = mouseX >= x && mouseX < x + ICON_SIZE && mouseY >= y && mouseY < y + ICON_SIZE;
            overlay.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, hover ? 0x60FFFFFF : 0x40000000);
            ItemStack stack = new ItemStack(state.getBlock().asItem());
            if (!stack.isEmpty()) {
                overlay.item(stack, x + 1, y + 1);
            } else {
                drawBlockSwatch(overlay, state, x + 1, y + 1);
            }
            if (hover) {
                hovered = state;
            }
        }

        if (hovered != null) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(hovered.getBlock());
            String tooltip = hovered.getBlock().getName().getString() + " (" + id + ")";
            drawTooltip(overlay, tooltip, mouseX, mouseY);
        }
    }

    private static void drawTooltip(PreviewOverlay26 overlay, String text, int mouseX, int mouseY) {
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int width = overlay.textWidth(text) + 8;
        int x = Math.min(mouseX + 8, screenWidth - width - 2);
        int y = mouseY + 12;
        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
    }

    // ==================== 输入 ====================

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        if (super.onMouseClicked(event, isDrag)) {
            return true;
        }
        if (event.button() != SDLMouse.SDL_BUTTON_LEFT || mouseX < GRID_LEFT || mouseY < GRID_TOP) {
            return false;
        }
        int column = (mouseX - GRID_LEFT) / CELL;
        int row = (mouseY - GRID_TOP) / CELL;
        if (column < 0 || column >= ITEMS_PER_ROW) {
            return false;
        }
        int index = (this.scrollOffset + row) * ITEMS_PER_ROW + column;
        if (index < 0 || index >= this.filteredBlocks.size()) {
            return false;
        }
        BlockState state = this.filteredBlocks.get(index);
        if (this.skipStateConfig || state.getProperties().isEmpty()) {
            this.onPick.accept(state);
        } else {
            Minecraft.getInstance().gui.setScreen(new FillBlockStateConfigScreen(this, state, this.onPick));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxRows = Math.max(1, (this.height - GRID_TOP - 40) / CELL);
        int totalRows = (this.filteredBlocks.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
        int maxScroll = Math.max(0, totalRows - maxRows);
        this.scrollOffset = Math.max(0, Math.min(maxScroll,
                this.scrollOffset - (int) Math.signum(verticalAmount)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            Minecraft.getInstance().gui.setScreen(this.parent);
            return true;
        }
        return super.keyPressed(event);
    }

    private static void drawBlockSwatch(PreviewOverlay26 overlay, BlockState state, int x, int y) {
        int color = 0xFF000000 | state.getBlock().defaultMapColor().col;
        if ((color & 0xFFFFFF) == 0) {
            overlay.fill(x, y, x + 8, y + 8, 0xFFC0C0C0);
            overlay.fill(x + 8, y + 8, x + 16, y + 16, 0xFFC0C0C0);
            overlay.fill(x + 8, y, x + 16, y + 8, 0xFF808080);
            overlay.fill(x, y + 8, x + 8, y + 16, 0xFF808080);
        } else {
            overlay.fill(x, y, x + 16, y + 16, color);
        }
        overlay.fill(x, y, x + 16, y + 1, 0x80000000);
        overlay.fill(x, y + 15, x + 16, y + 16, 0x80000000);
        overlay.fill(x, y, x + 1, y + 16, 0x80000000);
        overlay.fill(x + 15, y, x + 16, y + 16, 0x80000000);
    }

    private static String tr(String key) {
        return com.litematlist.I18n.tr(key);
    }
}
//#endif
