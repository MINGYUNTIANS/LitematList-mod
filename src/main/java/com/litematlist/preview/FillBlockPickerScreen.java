package com.litematlist.preview;

//#if MC >= 260102
//$$ import com.litematlist.util.I18n;
//#endif
import com.litematlist.util.PinyinSearch;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC < 260102
import net.minecraft.client.resources.language.I18n;
//#endif
//#if MC >= 11904
import net.minecraft.core.registries.BuiltInRegistries;
//#else
//$$ import net.minecraft.core.NonNullList;
//$$ import net.minecraft.core.Registry;
//$$ import net.minecraft.network.chat.TextComponent;
//#endif
//#if MC >= 12001 && MC < 12111
import net.minecraft.core.registries.Registries;
//#endif
//#if MC >= 11904
import net.minecraft.network.chat.Component;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
//$$ import net.minecraft.world.item.CreativeModeTab;
//#endif
//#if MC == 11904 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
//$$ import net.minecraft.world.item.CreativeModeTabs;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

//#if MC >= 260300
//$$ import org.lwjgl.sdl.SDLMouse;
//$$
//#endif
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

//#if MC < 260102
/**
 * 填充工具：全屏方块选择界面（带搜索栏，样式参考原材料配置的添加物品界面）。
 * 包含空气、水、岩浆等没有物品形式的方块。
 */
//#else
//$$ /**
 //$$ * 26.x 填充工具：全屏方块选择界面（带搜索栏）。
 //$$ * 包含空气、水、岩浆等没有物品形式的方块。
 //$$ */
//#endif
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

//#if MC < 260102
    /** skipStateConfig=true 时不打开方块属性配置界面，直接以默认方块状态回调（供材料列表添加物品使用） */
//#endif
    public FillBlockPickerScreen(
            Screen parent, Consumer<BlockState> onPick, boolean skipStateConfig) {
        super();
        this.parent = parent;
        this.onPick = onPick;
        this.skipStateConfig = skipStateConfig;
//#if MC < 260102
        // 包含空气、水、岩浆等没有物品形式的方块
//#endif
//#if MC >= 11904
        for (Block block : BuiltInRegistries.BLOCK) {
//#else
        //$$ for (Block block : Registry.BLOCK) {
//#endif
            this.allBlocks.add(block.defaultBlockState());
        }
        Map<Item, Integer> creativeOrder = buildCreativeOrder();
        this.allBlocks.sort(
                Comparator.comparingInt(
                                (BlockState state) -> {
                                    Item item = state.getBlock().asItem();
                                    // 无物品形式的方块（花盆里的花、水、岩浆等）排在最前，和 1.21.8 的表现保持一致
                                    return item == Items.AIR
                                            ? Integer.MIN_VALUE
                                            : creativeOrder.getOrDefault(item, Integer.MAX_VALUE);
                                })
//#if MC < 260102
                        .thenComparingInt(
                                state -> {
//#endif
//#if MC >= 11904 && MC < 260102
                                    return BuiltInRegistries.ITEM.getId(state.getBlock().asItem());
//#elseif MC == 11701
                                    //$$ return Registry.ITEM.getId(state.getBlock().asItem());
//#endif
//#if MC < 260102
                                }));
//#else
                        //$$ .thenComparing(
                                //$$ state ->
                                        //$$ BuiltInRegistries.BLOCK
                                                //$$ .getKey(state.getBlock())
                                                //$$ .toString()));
//#endif
        this.filterBlocks("");
    }

    private static Map<Item, Integer> buildCreativeOrder() {
        Map<Item, Integer> order = new HashMap<>();
        Minecraft client = Minecraft.getInstance();
//#if MC >= 260102
        //$$ if (client.level == null) {
            //$$ return order;
        //$$ }
//#endif
        try {
//#if MC >= 260102
            //$$ CreativeModeTab.ItemDisplayParameters params =
                    //$$ new CreativeModeTab.ItemDisplayParameters(
                            //$$ client.level.enabledFeatures(),
                            //$$ client.player != null && client.player.canUseGameMasterBlocks(),
                            //$$ client.level.registryAccess());
//#endif
//#if MC == 11701 || MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ int groupIndex = 0;
//#endif
//#if MC == 11701
            //$$ for (CreativeModeTab group : CreativeModeTab.TABS) {
//#elseif MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ for (CreativeModeTab group : CreativeModeTabs.allTabs()) {
//#elseif MC == 12111
            //$$ if (client.level != null && client.player != null) {
                //$$ // 1.21.11 的物品栏内容需要先刷新，否则 getDisplayStacks() 为空
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                //$$ try {
//#endif
//#if MC == 11701
                    //$$ NonNullList<ItemStack> stacks = NonNullList.create();
                    //$$ group.fillItemList(stacks);
//#elseif MC >= 260102
                    //$$ group.buildContents(params);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                    //$$ int itemIndex = 0;
//#endif
//#if MC == 11701
                    //$$ for (ItemStack stack : stacks) {
//#elseif MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                    //$$ for (ItemStack stack : group.getDisplayItems()) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                        //$$ if (!order.containsKey(stack.getItem())) {
                            //$$ order.put(stack.getItem(), groupIndex * 10000 + itemIndex);
                        //$$ }
                        //$$ itemIndex++;
                    //$$ }
//#elseif MC == 12111
                    //$$ CreativeModeTabs.tryRebuildTabContents(
                            //$$ client.level.enabledFeatures(),
                            //$$ client.player.canUseGameMasterBlocks(),
                            //$$ client.level.registryAccess());
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                //$$ } catch (Throwable ignored) {
                //$$ }
//#endif
//#if MC >= 12001 && MC < 12111
            if (client.level != null) {
//#elseif MC == 11701 || MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                //$$ groupIndex++;
//#endif
//#if MC >= 12104 && MC < 12111
                var registry = client.level.registryAccess().lookup(Registries.CREATIVE_MODE_TAB);
//#elseif MC >= 12001 && MC < 12104
                //$$ var registry = client.level.registryAccess().registry(Registries.CREATIVE_MODE_TAB);
//#endif
//#if MC >= 12001 && MC < 12111
                if (registry.isPresent()) {
                    int groupIndex = 0;
                    for (var group : registry.get()) {
                        try {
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
//#elseif MC == 12111
                //$$ int groupIndex = 0;
                //$$ for (CreativeModeTab group : CreativeModeTabs.allTabs()) {
                    //$$ try {
                        //$$ int itemIndex = 0;
                        //$$ for (ItemStack stack : group.getDisplayItems()) {
                            //$$ if (!order.containsKey(stack.getItem())) {
                                //$$ order.put(stack.getItem(), groupIndex * 10000 + itemIndex);
                            //$$ }
                            //$$ itemIndex++;
                        //$$ }
                    //$$ } catch (Throwable ignored) {
                    //$$ }
                    //$$ groupIndex++;
//#endif
//#if MC >= 12001 && MC < 260102
                }
//#endif
            }
        } catch (Throwable ignored) {
//#if MC < 260102
            // 创造模式物品栏不可用时保持空映射，排序退回注册表顺序
//#endif
        }
        return order;
    }

    @Override
    public void initGui() {
        super.initGui();
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
        this.searchField =
//#if MC >= 11904 && MC < 260102
                new EditBox(this.font, fieldX + 4, SEARCH_Y + 2, 94, 12, Component.literal(""));
//#elseif MC == 11701
                //$$ new EditBox(this.font, fieldX + 4, SEARCH_Y + 2, 94, 12, new TextComponent(""));
//#else
                //$$ new EditBox(this.font, fieldX + 4, SEARCH_Y + 2, 94, 12, Component.empty());
//#endif
        this.searchField.setMaxLength(100);
        this.searchField.setBordered(false);
        this.searchField.setValue(this.searchText);
        this.searchField.setResponder(this::onSearchChanged);
//#if MC < 260102
        this.addWidget(this.searchField);
//#else
        //$$ this.addRenderableWidget(this.searchField);
//#endif

        String backLabel = tr("litematlist.preview.fill.back");
        int backWidth = this.font.width(backLabel) + 20;
        ButtonGeneric backBtn = new ButtonGeneric(20, this.height - 30, backWidth, 20, backLabel);
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
//#if MC < 260200
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(this.parent));
//#else
                //$$ (IButtonActionListener)
//#endif
//#if MC == 260200
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(this.parent));
//#elseif MC >= 260300
                        //$$ (b, mb) -> Minecraft.getInstance().gui.setScreen(this.parent));
//#endif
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
//#if MC >= 11904 && MC < 12111
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
//#elseif MC == 11701
            //$$ ResourceLocation id = Registry.BLOCK.getKey(block);
//#else
            //$$ Identifier id = BuiltInRegistries.BLOCK.getKey(block);
//#endif
            if (PinyinSearch.matches(text, block.getName().getString(), id.toString())) {
                this.filteredBlocks.add(state);
            }
        }
    }

    @Override
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
        //$$ PreviewOverlay overlay = new PreviewOverlay(matrices);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);
        PreviewOverlay overlay = new PreviewOverlay(drawContext);
//#endif
//#if MC < 260102

        // 搜索图标 + 黑底白框搜索栏（与添加物品界面一致）
//#elseif MC >= 260102 && MC < 260400
    //$$ public void extractRenderState(
            //$$ GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        //$$ this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#else
    //$$ public void extractRenderState(GuiGraphicsExtractor gfx) {
        //$$ int mouseX = gfx.mouseX();
        //$$ int mouseY = gfx.mouseY();
        //$$ float partialTicks = gfx.partialTicks();
        //$$ this.extractBackground(gfx);
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        //$$ PreviewOverlay overlay = new PreviewOverlay(ctx);
//$$
//#endif
        overlay.texture(
                "textures/gui/search.png", SEARCH_X, SEARCH_Y, SEARCH_ICON_SIZE, SEARCH_ICON_SIZE);
        int fieldX = SEARCH_X + SEARCH_ICON_SIZE + 2;
        overlay.fill(
                fieldX - 1,
                SEARCH_Y - 1,
                fieldX + SEARCH_W + 1,
                SEARCH_Y + SEARCH_H + 1,
                0xFFFFFFFF);
        overlay.fill(fieldX, SEARCH_Y, fieldX + SEARCH_W, SEARCH_Y + SEARCH_H, 0xFF000000);
        if (this.searchField != null) {
            String text = this.searchField.getValue();
            if (text.isEmpty()) {
                overlay.text(
                        tr("litematlist.search.placeholder"),
                        fieldX + 4,
                        SEARCH_Y + 2,
                        0x80FFFFFF,
                        false);
            } else {
                overlay.text(text, fieldX + 4, SEARCH_Y + 2, 0xFFFFFFFF, false);
            }
            if (this.searchField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cursor = this.searchField.getCursorPosition();
                String before = text.substring(0, Math.min(cursor, text.length()));
                int cursorX = fieldX + 4 + overlay.textWidth(before);
                overlay.fill(
                        cursorX, SEARCH_Y + 1, cursorX + 1, SEARCH_Y + SEARCH_H - 1, 0xFFFFFFFF);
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
            boolean hover =
                    mouseX >= x && mouseX < x + ICON_SIZE && mouseY >= y && mouseY < y + ICON_SIZE;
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
//#if MC >= 11904 && MC < 12111
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(hovered.getBlock());
//#elseif MC == 11701
            //$$ ResourceLocation id = Registry.BLOCK.getKey(hovered.getBlock());
//#else
            //$$ Identifier id = BuiltInRegistries.BLOCK.getKey(hovered.getBlock());
//#endif
            String tooltip = hovered.getBlock().getName().getString() + " (" + id + ")";
            drawTooltip(overlay, tooltip, mouseX, mouseY);
        }
    }

    private static void drawTooltip(PreviewOverlay overlay, String text, int mouseX, int mouseY) {
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int width = overlay.textWidth(text) + 8;
        int x = Math.min(mouseX + 8, screenWidth - width - 2);
        int y = mouseY + 12;
//#if MC < 260102
        // 旧版本物品图标以更高 z 绘制，提示需再抬高一层，避免被方块图标盖住
        overlay.pushAboveItems();
//#endif
        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
//#if MC < 260102
        overlay.popAboveItems();
    }

    @Override
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        return handleClick((int) click.x(), (int) click.y(), click.button(), click, doubleClick);
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ return handleClick((int) mouseX, (int) mouseY, mouseButton, null, false);
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
        //$$ return handleClick(mouseX, mouseY, mouseButton, null, false);
//#endif
//#if MC < 260102
    }

    private boolean handleClick(
            int mouseX, int mouseY, int button, Object click, boolean doubleClick) {
//#endif
//#if MC >= 12110 && MC < 260102
        if (super.onMouseClicked((MouseButtonEvent) click, doubleClick)) {
//#elseif MC < 12101
        //$$ if (super.mouseClicked(mouseX, mouseY, button)) {
//#elseif MC >= 12101 && MC < 12110
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) {
//#else
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
        //$$ if (super.onMouseClicked(event, isDrag)) {
//#endif
            return true;
        }
//#if MC < 260102
        if (button != 0 || mouseX < GRID_LEFT || mouseY < GRID_TOP) {
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.button() != 0 || mouseX < GRID_LEFT || mouseY < GRID_TOP) {
//#else
        //$$ if (event.button() != SDLMouse.SDL_BUTTON_LEFT || mouseX < GRID_LEFT || mouseY < GRID_TOP) {
//#endif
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
            Minecraft.getInstance()
//#if MC >= 260300
                    //$$ .gui
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
                    .setScreen(new FillBlockStateConfigScreen(this, state, this.onPick));
//#else
                    //$$ .setScreenAndShow(new FillBlockStateConfigScreen(this, state, this.onPick));
//#endif
        }
        return true;
    }

    @Override
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#else
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#endif
        int maxRows = Math.max(1, (this.height - GRID_TOP - 40) / CELL);
        int totalRows = (this.filteredBlocks.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
        int maxScroll = Math.max(0, totalRows - maxRows);
        this.scrollOffset =
//#if MC >= 12101
                Math.max(
                        0,
                        Math.min(maxScroll, this.scrollOffset - (int) Math.signum(verticalAmount)));
//#else
                //$$ Math.max(0, Math.min(maxScroll, this.scrollOffset - (int) Math.signum(amount)));
//#endif
        return true;
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == 256) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) {
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
        //$$ if (event.key() == PreviewKeyCodes.ESCAPE) {
//#endif
//#if MC < 260200
            Minecraft.getInstance().setScreen(this.parent);
//#elseif MC == 260200
            //$$ Minecraft.getInstance().setScreenAndShow(this.parent);
//#else
            //$$ Minecraft.getInstance().gui.setScreen(this.parent);
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(input);
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
//#if MC < 260102
    }

    /** 无物品形式的方块（空气/水/岩浆等）用地图颜色色块代替物品图标 */
//#else
        //$$ return super.keyPressed(event);
    //$$ }
//$$
//#endif
    private static void drawBlockSwatch(PreviewOverlay overlay, BlockState state, int x, int y) {
//#if MC >= 12001
        int color = 0xFF000000 | state.getBlock().defaultMapColor().col;
//#else
        //$$ int color = 0xFF000000 | state.getBlock().defaultMaterialColor().col;
//#endif
        if ((color & 0xFFFFFF) == 0) {
//#if MC < 260102

//#endif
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
//#if MC < 260102
        return I18n.get(key);
//#else
        //$$ return I18n.tr(key);
//#endif
    }
}
