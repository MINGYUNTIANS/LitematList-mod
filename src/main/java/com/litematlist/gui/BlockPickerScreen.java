package com.litematlist.gui;

import com.litematlist.util.I18n;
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
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#else
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.components.EditBox;
//#if MC == 11701
//$$ import net.minecraft.core.Registry;
//$$ import net.minecraft.network.chat.TextComponent;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.components.events.GuiEventListener;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC >= 11904
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 方块选择器 —— 参照投影的方块选择界面。
 * 可滚动图标网格 + 搜索框 + ESC 退出。
 */
public class BlockPickerScreen extends GuiBase {

    private final GuiBase parent;
    private final Consumer<Item> callback;
    private final List<Item> allBlocks;
    private final Set<Item> allowedItems;
    private List<Item> filteredBlocks;
    private int scrollOffset = 0;
    private int columns;
    private int visibleRows;
    private static final int CELL_SIZE = 22;
    private static final int GRID_TOP = 50;
    private static final int GRID_LEFT = 12;
    private EditBox searchField;
    private String searchText = "";
    private int hoveredIdx = -1;

    public BlockPickerScreen(GuiBase parent, Consumer<Item> callback) {
        this(parent, callback, null);
    }

    public BlockPickerScreen(GuiBase parent, Consumer<Item> callback, Set<Item> allowedItems) {
        super();
        this.parent = parent;
        this.callback = callback;
        this.allowedItems = allowedItems;
        this.allBlocks = buildBlockList(allowedItems);
        this.filteredBlocks = new ArrayList<>(allBlocks);
        this.title = I18n.tr("litematlist.title.block_picker");
    }

    private static List<Item> buildBlockList(Set<Item> allowedItems) {
        List<Item> list = new ArrayList<>();
//#if MC >= 11904
        for (Item item : BuiltInRegistries.ITEM) {
//#else
        //$$ for (Item item : Registry.ITEM) {
//#endif
            if (item != Items.AIR) {
                if (allowedItems == null || allowedItems.contains(item)) {
                    list.add(item);
                }
            }
        }
//#if MC < 260102
        // 按创造模式物品栏顺序排序（注册顺序）
//#endif
//#if MC >= 11904 && MC < 260102
        list.sort(Comparator.comparingInt(item -> BuiltInRegistries.ITEM.getId(item)));
//#elseif MC == 11701
        //$$ list.sort(Comparator.comparingInt(item -> Registry.ITEM.getId(item)));
//#else
        //$$ list.sort(Comparator.comparing(item -> item.getName(new ItemStack(item)).getString()));
//#endif
        return list;
    }

    @Override
    public void initGui() {
        super.initGui();

//#if MC >= 11904
        this.searchField = new EditBox(this.font, 12, 24, this.width - 24, 20, Component.empty());
//#else
        //$$ this.searchField = new EditBox(this.font, 12, 24, this.width - 24, 20, TextComponent.EMPTY);
//#endif
        this.searchField.setMaxLength(50);
        this.searchField.setValue(searchText);
        this.searchField.setResponder(this::onSearchChanged);
//#if MC < 260102
        this.addWidget(this.searchField);
//#else
        //$$ this.addRenderableWidget(this.searchField);
//#endif

        this.columns = Math.max(1, (this.width - 24) / CELL_SIZE);
        int gridHeight = this.height - GRID_TOP - 44;
        this.visibleRows = Math.max(1, gridHeight / CELL_SIZE);

        int buttonY = this.height - 38;
        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 - 60, buttonY, 120, 20, "取消");
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif
    }

    private void onSearchChanged(String text) {
        this.searchText = text;
        if (text.isEmpty()) {
            this.filteredBlocks = new ArrayList<>(allBlocks);
        } else {
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            // 搜索过滤（中文名/拼音全拼/拼音首字母/英文ID）
//#endif
            this.filteredBlocks =
                    allBlocks.stream()
                            .filter(
                                    item ->
                                            PinyinSearch.matches(
                                                    text,
//#if MC < 12104
                                                    //$$ item.getDescription().getString(),
//#endif
//#if MC >= 12104 && MC < 260102
                                                    item.getName().getString(),
//#elseif MC == 11701
                                                    //$$ Registry.ITEM.getKey(item).toString()))
//#elseif MC >= 260102
                                                    //$$ item.getName(new ItemStack(item)).getString(),
//#endif
//#if MC >= 11904
                                                    BuiltInRegistries.ITEM.getKey(item).toString()))
//#endif
                            .collect(Collectors.toList());
        }
        this.scrollOffset = 0;
    }

    @Override
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//$$
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ this.title,
                //$$ this.width / 2 - this.font.width(this.title) / 2,
                //$$ 8,
                //$$ 0xFFFFFFFF);
//$$
        //$$ this.searchField.render(matrices, mouseX, mouseY, partialTicks);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);

        drawContext.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);

        this.searchField.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC >= 260102 && MC < 260400
    //$$ public void extractRenderState(
            //$$ GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 260400
    //$$ public void extractRenderState(GuiGraphicsExtractor gfx) {
        //$$ int mouseX = gfx.mouseX();
        //$$ int mouseY = gfx.mouseY();
        //$$ float partialTicks = gfx.partialTicks();
//#endif
//#if MC >= 260102
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ this.extractBackground(gfx);
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
//$$
        //$$ ctx.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);
//$$
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ this.searchField.extractWidgetRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ this.searchField.extractWidgetRenderState(gfx);
//#endif

        if (this.searchField.isFocused() && this.searchField.getValue().isEmpty()) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, "搜索方块...", 16, 29, 0x80FFFFFF);
//#elseif MC < 12001
            //$$ this.font.drawShadow(matrices, "搜索方块...", 16, 29, 0x80FFFFFF);
//#else
            //$$ ctx.drawString(this.font, "搜索方块...", 16, 29, 0x80FFFFFF);
//#endif
        }

        int gridHeight = visibleRows * CELL_SIZE;
//#if MC >= 12001 && MC < 260102
        drawContext.fill(
//#elseif MC < 12001
        //$$ GuiComponent.fill(
                //$$ matrices,
//#else
        //$$ ctx.fill(
//#endif
                GRID_LEFT - 2,
                GRID_TOP - 2,
                GRID_LEFT + columns * CELL_SIZE + 2,
                GRID_TOP + gridHeight + 2,
                0x40000000);

        int totalCells = columns * visibleRows;
        int maxIdx = Math.min(filteredBlocks.size(), scrollOffset + totalCells);

        hoveredIdx = -1;

        for (int i = scrollOffset; i < maxIdx; i++) {
            int localIdx = i - scrollOffset;
            int col = localIdx % columns;
            int row = localIdx / columns;
            int cx = GRID_LEFT + col * CELL_SIZE;
            int cy = GRID_TOP + row * CELL_SIZE;

            Item item = filteredBlocks.get(i);

            if (mouseX >= cx
                    && mouseX < cx + CELL_SIZE
                    && mouseY >= cy
                    && mouseY < cy + CELL_SIZE) {
                hoveredIdx = i;
//#if MC < 12001
                //$$ GuiComponent.fill(matrices, cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, 0x60FFFFFF);
            //$$ }
//$$
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.fill(cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, 0x60FFFFFF);
            }

            drawContext.renderItem(new ItemStack(item), cx + 3, cy + 3);
//#elseif MC == 11701
                    //$$ .renderAndDecorateFakeItem(new ItemStack(item), cx + 3, cy + 3);
//#elseif MC == 11904
                    //$$ .renderAndDecorateFakeItem(matrices, new ItemStack(item), cx + 3, cy + 3);
//#else
                //$$ ctx.fill(cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, 0x60FFFFFF);
            //$$ }
//$$
            //$$ ctx.renderItem(new ItemStack(item), cx + 3, cy + 3);
//#endif
        }

        if (filteredBlocks.size() > totalCells) {
            String scrollInfo = "共 " + filteredBlocks.size() + " 个方块";
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ scrollInfo,
                    //$$ this.width / 2 - this.font.width(scrollInfo) / 2,
                    //$$ GRID_TOP + gridHeight + 5,
                    //$$ 0xFFFFFFFF);
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font, scrollInfo, this.width / 2, GRID_TOP + gridHeight + 5, 0xFFFFFFFF);
//#endif
        }

        if (hoveredIdx >= 0 && hoveredIdx < filteredBlocks.size()) {
            Item item = filteredBlocks.get(hoveredIdx);
//#if MC < 12001
            //$$ this.renderTooltip(matrices, item.getDescription(), mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12104
            //$$ drawContext.renderTooltip(this.font, item.getDescription(), mouseX, mouseY);
//#endif
//#if MC < 12104
        //$$ }
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(this.font, item.getName(), mouseX, mouseY);
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
//$$
        //$$ if (mouseButton == 0) {
//#elseif MC == 12104
            //$$ drawContext.renderTooltip(this.font, item.getName(), mouseX, mouseY);
//#endif
//#if MC >= 12104 && MC < 260102
        }
    }

    @Override
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;

        if (click.button() == 0 && !isDrag) {
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//$$
        //$$ if (button == 0) {
//#elseif MC >= 260102
            //$$ String tip = item.getName(new ItemStack(item)).getString();
            //$$ int tipW = this.font.width(tip) + 8;
            //$$ int tipX = mouseX + 12;
            //$$ int tipY = mouseY - 20;
            //$$ if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
            //$$ if (tipY < 4) tipY = mouseY + 16;
            //$$ ctx.fill(tipX, tipY, tipX + tipW, tipY + 16, 0xCC000000);
            //$$ ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + 15, 0xCC333333);
            //$$ ctx.drawString(this.font, tip, tipX + 4, tipY + 4, 0xFFFFFFFF);
        //$$ }
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ // 显式聚焦搜索框，避免原版焦点状态不同步导致光标不显示
        //$$ if (this.searchField != null
                //$$ && event.x() >= this.searchField.getX()
                //$$ && event.x() <= this.searchField.getX() + this.searchField.getWidth()
                //$$ && event.y() >= this.searchField.getY()
                //$$ && event.y() <= this.searchField.getY() + this.searchField.getHeight()) {
            //$$ this.setFocused((GuiEventListener) this.searchField);
            //$$ this.searchField.setFocused(true);
        //$$ }
        //$$ if (super.onMouseClicked(event, isDrag)) return true;
//$$
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0 && !isDrag) {
//#elseif MC >= 260300
        //$$ if (event.button() == 1 && !isDrag) { // 26.3 SDL：左键=1
//#endif
            if (hoveredIdx >= 0 && hoveredIdx < filteredBlocks.size()) {
                callback.accept(filteredBlocks.get(hoveredIdx));
//#if MC < 260102
                Minecraft.getInstance().setScreen(parent);
//#else
                //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
                return true;
            }
        }
        return false;
    }

    @Override
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#else
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#endif
        int totalCells = columns * visibleRows;
        if (mouseY >= GRID_TOP && mouseY <= GRID_TOP + visibleRows * CELL_SIZE) {
//#if MC >= 12101
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount * columns);
//#else
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount * columns);
//#endif
            int maxOffset = Math.max(0, filteredBlocks.size() - totalCells);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            if (scrollOffset % columns != 0) {
                scrollOffset = (scrollOffset / columns) * columns;
            }
            return true;
        }
//#if MC >= 12101
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#else
        //$$ return super.mouseScrolled(mouseX, mouseY, amount);
//#endif
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent keyInput) {

        if (keyInput.key() == 256) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//$$
        //$$ if (keyCode == 256) {
//#endif
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
//$$
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）
//#endif
//#if MC >= 260102
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
        if (this.searchField.isFocused()) {
//#if MC >= 12110 && MC < 260102
            return this.searchField.keyPressed(keyInput);
        }
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean charTyped(CharacterEvent charInput) {
//#elseif MC < 12110
            //$$ return this.searchField.keyPressed(keyCode, scanCode, modifiers);
        //$$ }
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean charTyped(char chr, int modifiers) {
//#else
            //$$ return this.searchField.keyPressed(event);
        //$$ }
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean charTyped(CharacterEvent event) {
//#endif
        if (this.searchField.isFocused()) {
//#if MC >= 12110 && MC < 260102
            return this.searchField.charTyped(charInput);
        }
        return super.charTyped(charInput);
//#elseif MC < 12110
            //$$ return this.searchField.charTyped(chr, modifiers);
        //$$ }
        //$$ return super.charTyped(chr, modifiers);
//#else
            //$$ return this.searchField.charTyped(event);
        //$$ }
        //$$ return super.charTyped(event);
//#endif
    }
}
