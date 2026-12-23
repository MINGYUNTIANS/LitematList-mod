package com.litematlist.preview;

import com.litematlist.PinyinSearch;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#elseif MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.gui.Click;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.input.KeyInput;
//#endif
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
//#if MC == 11701
//$$import net.minecraft.util.registry.Registry;
//#else
import net.minecraft.registry.Registries;
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.registry.RegistryKeys;
//#endif
//#if MC == 11701
//$$import net.minecraft.text.LiteralText;
//#else
import net.minecraft.text.Text;
//#endif
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 填充工具：全屏方块选择界面（带搜索栏，样式参考原材料配置的添加物品界面）。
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
    private TextFieldWidget searchField;
    private String searchText = "";
    private int scrollOffset;

    public FillBlockPickerScreen(Screen parent, Consumer<BlockState> onPick) {
        this(parent, onPick, false);
    }

    /** skipStateConfig=true 时不打开方块属性配置界面，直接以默认方块状态回调（供材料列表添加物品使用） */
    public FillBlockPickerScreen(Screen parent, Consumer<BlockState> onPick, boolean skipStateConfig) {
        super();
        this.parent = parent;
        this.onPick = onPick;
        this.skipStateConfig = skipStateConfig;
        // 包含空气、水、岩浆等没有物品形式的方块
//#if MC == 11701
//$$        for (Block block : Registry.BLOCK) {
//$$            this.allBlocks.add(block.getDefaultState());
//$$        }
//#else
        for (Block block : Registries.BLOCK) {
            this.allBlocks.add(block.getDefaultState());
        }
//#endif
        Map<Item, Integer> creativeOrder = buildCreativeOrder();
        this.allBlocks.sort(Comparator
                .comparingInt((BlockState state) -> {
                    Item item = state.getBlock().asItem();
                    // 无物品形式的方块（花盆里的花、水、岩浆等）排在最前，和 1.21.8 的表现保持一致
                    return item == Items.AIR ? Integer.MIN_VALUE
                            : creativeOrder.getOrDefault(item, Integer.MAX_VALUE);
                })
                .thenComparingInt(state -> {
//#if MC == 11701
//$$                    return Registry.ITEM.getRawId(state.getBlock().asItem());
//#else
                    return Registries.ITEM.getRawId(state.getBlock().asItem());
//#endif
                }));
        this.filterBlocks("");
    }

    /** 创造模式物品栏顺序：物品 → 排序位置 */
    private static Map<Item, Integer> buildCreativeOrder() {
        Map<Item, Integer> order = new HashMap<>();
        MinecraftClient client = MinecraftClient.getInstance();
        try {
//#if MC == 12111
//$$        if (client.world != null && client.player != null) {
//$$            // 1.21.11 的物品栏内容需要先刷新，否则 getDisplayStacks() 为空
//$$            try {
//$$                net.minecraft.item.ItemGroups.updateDisplayContext(
//$$                        client.world.getEnabledFeatures(),
//$$                        client.player.isCreativeLevelTwoOp(),
//$$                        client.world.getRegistryManager());
//$$            } catch (Throwable ignored) {
//$$            }
//$$            int groupIndex = 0;
//$$            for (net.minecraft.item.ItemGroup group : net.minecraft.item.ItemGroups.getGroups()) {
//$$                try {
//$$                    int itemIndex = 0;
//$$                    for (ItemStack stack : group.getDisplayStacks()) {
//$$                        if (!order.containsKey(stack.getItem())) {
//$$                            order.put(stack.getItem(), groupIndex * 10000 + itemIndex);
//$$                        }
//$$                        itemIndex++;
//$$                    }
//$$                } catch (Throwable ignored) {
//$$                }
//$$                groupIndex++;
//$$            }
//$$        }
//#elseif MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110
        if (client.world != null) {
            var registry = client.world.getRegistryManager().getOptional(RegistryKeys.ITEM_GROUP);
            if (registry.isPresent()) {
                int groupIndex = 0;
                for (var group : registry.get()) {
                    try {
                        int itemIndex = 0;
                        for (ItemStack stack : group.getDisplayStacks()) {
                            if (!order.containsKey(stack.getItem())) {
                                order.put(stack.getItem(), groupIndex * 10000 + itemIndex);
                            }
                            itemIndex++;
                        }
                    } catch (Throwable ignored) {
                        // 未构建物品栏内容的组直接跳过
                    }
                    groupIndex++;
                }
            }
        }
//#elseif MC == 11904
//$$        int groupIndex = 0;
//$$        for (net.minecraft.item.ItemGroup group : net.minecraft.item.ItemGroups.getGroups()) {
//$$            try {
//$$                int itemIndex = 0;
//$$                for (ItemStack stack : group.getDisplayStacks()) {
//$$                    if (!order.containsKey(stack.getItem())) {
//$$                        order.put(stack.getItem(), groupIndex * 10000 + itemIndex);
//$$                    }
//$$                    itemIndex++;
//$$                }
//$$            } catch (Throwable ignored) {
//$$            }
//$$            groupIndex++;
//$$        }
//#elseif MC == 11701
//$$        int groupIndex = 0;
//$$        for (net.minecraft.item.ItemGroup group : net.minecraft.item.ItemGroup.GROUPS) {
//$$            try {
//$$                net.minecraft.util.collection.DefaultedList<ItemStack> stacks = net.minecraft.util.collection.DefaultedList.of();
//$$                group.appendStacks(stacks);
//$$                int itemIndex = 0;
//$$                for (ItemStack stack : stacks) {
//$$                    if (!order.containsKey(stack.getItem())) {
//$$                        order.put(stack.getItem(), groupIndex * 10000 + itemIndex);
//$$                    }
//$$                    itemIndex++;
//$$                }
//$$            } catch (Throwable ignored) {
//$$            }
//$$            groupIndex++;
//$$        }
//#endif
        } catch (Throwable ignored) {
            // 创造模式物品栏不可用时保持空映射，排序退回注册表顺序
        }
        return order;
    }

    @Override
    public void initGui() {
        super.initGui();
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
//#if MC == 11701
//$$        this.searchField = new TextFieldWidget(this.textRenderer, fieldX + 4, SEARCH_Y + 2, 94, 12,
//$$                new LiteralText(""));
//#else
        this.searchField = new TextFieldWidget(this.textRenderer, fieldX + 4, SEARCH_Y + 2, 94, 12,
                Text.literal(""));
//#endif
        this.searchField.setMaxLength(100);
        this.searchField.setDrawsBackground(false);
        this.searchField.setText(this.searchText);
        this.searchField.setChangedListener(this::onSearchChanged);
        this.addSelectableChild(this.searchField);

        String backLabel = tr("litematlist.preview.fill.back");
        int backWidth = this.textRenderer.getWidth(backLabel) + 20;
        ButtonGeneric backBtn = new ButtonGeneric(20, this.height - 30, backWidth, 20, backLabel);
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(this.parent));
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
//#if MC == 11701
//$$            Identifier id = Registry.BLOCK.getId(block);
//#else
            Identifier id = Registries.BLOCK.getId(block);
//#endif
            if (PinyinSearch.matches(text, block.getName().getString(), id.toString())) {
                this.filteredBlocks.add(state);
            }
        }
    }

    @Override
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    public void render(DrawContext drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 11701 || MC == 11904
//$$    public void render(MatrixStack matrices, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        this.renderBackground(matrices);
//#elseif MC == 12001
//$$        this.renderBackground(drawContext);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        super.render(drawContext, mouseX, mouseY, partialTicks);
        PreviewOverlay overlay = new PreviewOverlay(drawContext);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);
//$$        PreviewOverlay overlay = new PreviewOverlay(matrices);
//#endif

        // 搜索图标 + 黑底白框搜索栏（与添加物品界面一致）
        overlay.texture("textures/gui/search.png", SEARCH_X, SEARCH_Y, SEARCH_ICON_SIZE, SEARCH_ICON_SIZE);
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
        overlay.fill(fieldX - 1, SEARCH_Y - 1, fieldX + SEARCH_W + 1, SEARCH_Y + SEARCH_H + 1, 0xFFFFFFFF);
        overlay.fill(fieldX, SEARCH_Y, fieldX + SEARCH_W, SEARCH_Y + SEARCH_H, 0xFF000000);
        if (this.searchField != null) {
            String text = this.searchField.getText();
            if (text.isEmpty()) {
                overlay.text(tr("litematlist.search.placeholder"), fieldX + 4, SEARCH_Y + 2, 0x80FFFFFF, false);
            } else {
                overlay.text(text, fieldX + 4, SEARCH_Y + 2, 0xFFFFFFFF, false);
            }
            if (this.searchField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cursor = this.searchField.getCursor();
                String before = text.substring(0, Math.min(cursor, text.length()));
                int cursorX = fieldX + 4 + overlay.textWidth(before);
                overlay.fill(cursorX, SEARCH_Y + 1, cursorX + 1, SEARCH_Y + SEARCH_H - 1, 0xFFFFFFFF);
            }
        }

        // 方块图标网格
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
//#if MC == 11701
//$$            Identifier id = Registry.BLOCK.getId(hovered.getBlock());
//#else
            Identifier id = Registries.BLOCK.getId(hovered.getBlock());
//#endif
            String tooltip = hovered.getBlock().getName().getString() + " (" + id + ")";
            drawTooltip(overlay, tooltip, mouseX, mouseY);
        }
    }

    private static void drawTooltip(PreviewOverlay overlay, String text, int mouseX, int mouseY) {
        int screenWidth = MinecraftClient.getInstance().getWindow().getScaledWidth();
        int width = overlay.textWidth(text) + 8;
        int x = Math.min(mouseX + 8, screenWidth - width - 2);
        int y = mouseY + 12;
        // 旧版本物品图标以更高 z 绘制，提示需再抬高一层，避免被方块图标盖住
        overlay.pushAboveItems();
        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
        overlay.popAboveItems();
    }

    // ==================== 输入 ====================

//#if MC == 12110 || MC == 12111
    @Override
    public boolean onMouseClicked(Click click, boolean doubleClick) {
        return handleClick((int) click.x(), (int) click.y(), click.button(), click, doubleClick);
    }
//#elseif MC == 12101 || MC == 12104 || MC == 12108
//$$    @Override
//$$    public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
//$$        return handleClick(mouseX, mouseY, mouseButton, null, false);
//$$    }
//#else
//$$    @Override
//$$    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
//$$        return handleClick((int) mouseX, (int) mouseY, mouseButton, null, false);
//$$    }
//#endif

    private boolean handleClick(int mouseX, int mouseY, int button, Object click, boolean doubleClick) {
//#if MC == 12110 || MC == 12111
        if (super.onMouseClicked((Click) click, doubleClick)) {
            return true;
        }
//#elseif MC == 12101 || MC == 12104 || MC == 12108
//$$        if (super.onMouseClicked(mouseX, mouseY, button)) {
//$$            return true;
//$$        }
//#else
//$$        if (super.mouseClicked(mouseX, mouseY, button)) {
//$$            return true;
//$$        }
//#endif
        if (button != 0 || mouseX < GRID_LEFT || mouseY < GRID_TOP) {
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
            MinecraftClient.getInstance().setScreen(new FillBlockStateConfigScreen(this, state, this.onPick));
        }
        return true;
    }

    @Override
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#endif
        int maxRows = Math.max(1, (this.height - GRID_TOP - 40) / CELL);
        int totalRows = (this.filteredBlocks.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
        int maxScroll = Math.max(0, totalRows - maxRows);
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.scrollOffset = Math.max(0, Math.min(maxScroll,
                this.scrollOffset - (int) Math.signum(verticalAmount)));
//#else
//$$        this.scrollOffset = Math.max(0, Math.min(maxScroll,
//$$                this.scrollOffset - (int) Math.signum(amount)));
//#endif
        return true;
    }

//#if MC == 12110 || MC == 12111
    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == 256) {
            MinecraftClient.getInstance().setScreen(this.parent);
            return true;
        }
        return super.keyPressed(input);
    }
//#else
//$$    @Override
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//$$        if (keyCode == 256) {
//$$            MinecraftClient.getInstance().setScreen(this.parent);
//$$            return true;
//$$        }
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//$$    }
//#endif

    /** 无物品形式的方块（空气/水/岩浆等）用地图颜色色块代替物品图标 */
    private static void drawBlockSwatch(PreviewOverlay overlay, BlockState state, int x, int y) {
        int color = 0xFF000000 | state.getBlock().getDefaultMapColor().color;
        if ((color & 0xFFFFFF) == 0) {
            // 空气等透明方块：棋盘格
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
        return net.minecraft.client.resource.language.I18n.translate(key);
    }
}
