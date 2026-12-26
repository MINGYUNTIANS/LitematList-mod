package com.litematlist.gui;

import com.litematlist.util.I18n;
import com.litematlist.util.PinyinSearch;
//#if MC < 12001
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#elseif MC >= 260102 && MC < 260300
//$$ import com.mojang.blaze3d.textures.GpuSampler;
//$$ import com.mojang.blaze3d.textures.GpuTextureView;
//#elseif MC >= 260300
//$$ import com.mojang.renderpearl.api.textures.GpuSampler;
//$$ import com.mojang.renderpearl.api.textures.GpuTextureView;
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
//#elseif MC == 12104
//$$ import net.minecraft.client.renderer.RenderType;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.components.events.GuiEventListener;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC >= 12108 && MC < 260102
import net.minecraft.client.renderer.RenderPipelines;
//#elseif MC >= 260200
//$$ import net.minecraft.core.Holder;
//#endif
//#if MC >= 11904
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//#if MC >= 260102
//$$
//$$ import org.apache.commons.lang3.tuple.Pair;
//#endif

import java.util.ArrayList;
//#if MC >= 12001
import java.util.Comparator;
//#endif
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

//#if MC >= 12001
/**
 * 多选物品选择器：用于白名单批量添加物品。
 * 左侧物品网格 + 右侧已选预览栏（带×删除按钮）。
 */
//#endif
public class MultiBlockPickerScreen extends GuiBase {

    private final GuiBase parent;
    private final Consumer<Set<Item>> callback;
    private final Set<Item> selectedItems = new LinkedHashSet<>();
    private final List<Item> filteredItems = new ArrayList<>();
    private EditBox searchField;
    private String searchText = "";
    private int scrollOffset = 0;
    private int visibleRows;
    private static final int ROW_HEIGHT = 20;
    private static final int LIST_TOP = 50;
    private static final int ITEMS_PER_ROW = 18;
    private static final int ICON_SIZE = 18;
    private static final int GAP = 2;

//#if MC >= 12101
    private static final int PREVIEW_LEFT_OFFSET = 200;
//#endif
//#if MC >= 12001
    private static final int PREVIEW_COLS = 5;
//#endif
//#if MC == 12001
//$$
//#endif
    private int previewScrollOffset = 0;

//#if MC < 12111
    private static final ResourceLocation SEARCH_ICON =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/search.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/search.png");
//#else
    //$$ private static final Identifier SEARCH_ICON =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/search.png");
//#endif
    private static final int SEARCH_ICON_SIZE = 14;

    public MultiBlockPickerScreen(GuiBase parent, Consumer<Set<Item>> callback) {
        super();
        this.parent = parent;
        this.callback = callback;
        this.title = I18n.tr("litematlist.title.multi_item_picker");
        filterItems("");
    }

    @Override
    public void initGui() {
        super.initGui();
        this.visibleRows = (this.height - 100) / ROW_HEIGHT;

        int searchX = 20;
        int searchY = 22;
        int fieldX = searchX + SEARCH_ICON_SIZE + 2;
//#if MC < 260200
        this.searchField = new EditBox(this.font, fieldX + 4, searchY + 2, 94, 12, null);
//#else
        //$$ this.searchField =
                //$$ new EditBox(
                        //$$ Minecraft.getInstance().font,
                        //$$ fieldX + 4,
                        //$$ searchY + 2,
                        //$$ 94,
                        //$$ 12,
                        //$$ Component.empty());
//#endif
        this.searchField.setMaxLength(100);
        this.searchField.setBordered(false);
        this.searchField.setValue(searchText);
        this.searchField.setResponder(this::onSearchChanged);
//#if MC < 260200
        this.addRenderableWidget(this.searchField);
//#endif

        int buttonY = this.height - 38;
        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        this.width / 2 - 100,
                        buttonY,
                        100,
                        20,
                        I18n.tr("litematlist.button.confirm_selected"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(
                confirmBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            callback.accept(new LinkedHashSet<>(selectedItems));
//#if MC < 260200
                            Minecraft.getInstance().setScreen(parent);
//#else
                            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
                        });

        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        this.width / 2 + 4, buttonY, 100, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
//#if MC < 260200
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif
    }

    private void onSearchChanged(String text) {
        searchText = text;
        scrollOffset = 0;
        filterItems(text);
    }

    private void filterItems(String text) {
        filteredItems.clear();
//#if MC == 12110

//#elseif MC == 11701
        //$$ for (ResourceLocation id : Registry.ITEM.keySet()) {
            //$$ Item item = Registry.ITEM.get(id);
//#endif
//#if MC >= 11904 && MC < 12111
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
//#endif
//#if MC >= 11904 && MC < 12104
            //$$ Item item = BuiltInRegistries.ITEM.get(id);
//#elseif MC >= 12111 && MC < 260200
//$$
        //$$ for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
//#endif
//#if MC >= 12104 && MC < 260200
            Item item = BuiltInRegistries.ITEM.getValue(id);
//#elseif MC >= 260200
//$$
        //$$ for (var key : BuiltInRegistries.ITEM.keySet()) {
            //$$ Item item = BuiltInRegistries.ITEM.get(key).map(Holder::value).orElse(null);
//#endif
            if (item == null) continue;
            // 四路匹配：中文名包含 / 英文物品ID包含 / 拼音全拼（xiangmumuban）/ 拼音首字母（xmmb）
//#if MC >= 12104 && MC < 260102
            if (PinyinSearch.matches(text, item.getName().getString(), id.toString())) {
//#elseif MC < 12104
            //$$ if (PinyinSearch.matches(text, item.getDescription().getString(), id.toString())) {
//#else
            //$$ if (PinyinSearch.matches(
//#endif
//#if MC == 260102
                    //$$ text, new ItemStack(item).getHoverName().getString(), id.toString())) {
//#elseif MC >= 260200
                    //$$ text, new ItemStack(item).getHoverName().getString(), key.toString())) {
//#endif
                filteredItems.add(item);
            }
        }
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
        // 按创造模式物品栏顺序排序（注册ID顺序）
//#elseif MC < 12001
    //$$ }
//$$
    //$$ @Override
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float delta) {
        //$$ super.render(matrices, mouseX, mouseY, delta);
//$$
//#else
        //$$ // 按创造模式物品栏顺序排序（数字ID=注册顺序）
//#endif
//#if MC >= 12001
        filteredItems.sort(Comparator.comparingInt(item -> BuiltInRegistries.ITEM.getId(item)));
    }

    @Override
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float delta) {
        super.render(drawContext, mouseX, mouseY, delta);
//#elseif MC >= 260102 && MC < 260400
    //$$ public void extractRenderState(
//#endif
//#if MC == 260102
            //$$ GuiGraphicsExtractor drawContext, int mouseX, int mouseY, float partialTicks) {
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(drawContext);
        //$$ ctx.nextStratum();
//$$
        //$$ super.extractRenderState(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC >= 260200 && MC < 260400
            //$$ GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
    //$$ public void extractRenderState(GuiGraphicsExtractor gfx) {
        //$$ int mouseX = gfx.mouseX();
        //$$ int mouseY = gfx.mouseY();
        //$$ float partialTicks = gfx.partialTicks();
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260200
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#endif
//#if MC >= 12001

        // 搜索框背景（纯黑 + 白色边框）+ 搜索图标
//#endif
        int searchX = 20;
        int searchY = 22;
        int searchW = 100;
        int searchH = 16;

//#if MC >= 12001 && MC < 260102
        drawContext.blit(
//#elseif MC < 12001
        //$$ RenderSystem.setShaderTexture(0, SEARCH_ICON);
        //$$ GuiComponent.blit(
                //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                SEARCH_ICON,
//#endif
//#if MC < 260102
                searchX,
                searchY,
                0.0f,
                0.0f,
                SEARCH_ICON_SIZE,
                SEARCH_ICON_SIZE,
                SEARCH_ICON_SIZE,
                SEARCH_ICON_SIZE);
//#else
        //$$ // 搜索图标（独立纹理渲染，blit参数为角点坐标）
        //$$ Pair<GpuTextureView, GpuSampler> searchPair = ctx.bindTexture(SEARCH_ICON);
        //$$ if (searchPair != null && searchPair.getLeft() != null) {
            //$$ ctx.blit(
                    //$$ searchPair.getLeft(),
                    //$$ searchPair.getRight(),
                    //$$ searchX,
                    //$$ searchY,
                    //$$ searchX + SEARCH_ICON_SIZE,
                    //$$ searchY + SEARCH_ICON_SIZE,
                    //$$ 0.0f,
                    //$$ 1.0f,
                    //$$ 0.0f,
                    //$$ 1.0f);
        //$$ }
//#endif

//#if MC >= 12001
        // 搜索框背景（纯黑 + 白色边框）
//#endif
        int fieldX = searchX + SEARCH_ICON_SIZE + 2;
//#if MC >= 12001 && MC < 260200
        drawContext.fill(
                fieldX - 1, searchY - 1, fieldX + searchW + 1, searchY + searchH + 1, 0xFFFFFFFF);
        drawContext.fill(fieldX, searchY, fieldX + searchW, searchY + searchH, 0xFF000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(
                //$$ matrices,
                //$$ fieldX - 1,
                //$$ searchY - 1,
                //$$ fieldX + searchW + 1,
                //$$ searchY + searchH + 1,
                //$$ 0xFFFFFFFF);
        //$$ GuiComponent.fill(
                //$$ matrices, fieldX, searchY, fieldX + searchW, searchY + searchH, 0xFF000000);
//#else
        //$$ ctx.fill(fieldX - 1, searchY - 1, fieldX + searchW + 1, searchY + searchH + 1, 0xFFFFFFFF);
        //$$ ctx.fill(fieldX, searchY, fieldX + searchW, searchY + searchH, 0xFF000000);
//#endif

        if (searchField != null) {
            String txt = searchField.getValue();
            if (txt.isEmpty()) {
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(
//#elseif MC < 12001
                //$$ this.font.draw(
                        //$$ matrices,
//#elseif MC >= 260200
                //$$ ctx.drawString(
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                        this.font,
//#elseif MC == 260102
                //$$ this.drawString(
                        //$$ ctx,
//#endif
                        I18n.tr("litematlist.search.placeholder"),
                        fieldX + 4,
                        searchY + 2,
//#if MC == 11701 || MC == 11904 || MC == 260102
                        //$$ 0x80FFFFFF);
            //$$ } else {
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                        0x80FFFFFF,
                        false);
            } else {
//#elseif MC < 12001
                //$$ this.font.draw(matrices, txt, fieldX + 4, searchY + 2, 0xFFFFFFFF);
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, txt, fieldX + 4, searchY + 2, 0xFFFFFFFF, false);
//#elseif MC == 260102
                //$$ this.drawString(ctx, txt, fieldX + 4, searchY + 2, 0xFFFFFFFF);
//#elseif MC >= 260200
                //$$ ctx.drawString(this.font, txt, fieldX + 4, searchY + 2, 0xFFFFFFFF, false);
//#endif
            }
            if (searchField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cp = searchField.getCursorPosition();
                String before = txt.substring(0, Math.min(cp, txt.length()));
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                int cx = fieldX + 4 + this.font.width(before);
//#endif
//#if MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, cx, searchY + 1, cx + 1, searchY + searchH - 1, 0xFFFFFFFF);
//#elseif MC == 260102
                //$$ int cx = fieldX + 4 + this.getStringWidth(before);
//#endif
//#if MC >= 12001 && MC < 260200
                drawContext.fill(cx, searchY + 1, cx + 1, searchY + searchH - 1, 0xFFFFFFFF);
//#elseif MC >= 260200
                //$$ ctx.fill(cx, searchY + 1, cx + 1, searchY + searchH - 1, 0xFFFFFFFF);
//#endif
            }
        }

        int startX = 20;
        int startY = LIST_TOP;
        int cellSize = ICON_SIZE + GAP;

        int startIdx = scrollOffset * ITEMS_PER_ROW;
        int col = 0, row = 0;
        int maxRow = (this.height - 100) / cellSize;

        for (int i = startIdx; i < filteredItems.size(); i++) {
            Item item = filteredItems.get(i);
            int x = startX + col * cellSize;
            int y = startY + row * cellSize;

            if (row >= maxRow) break;

            boolean isSelected = selectedItems.contains(item);
            int bgColor = isSelected ? 0x8000FF00 : 0x40000000;
//#if MC < 12001
            //$$ GuiComponent.fill(matrices, x, y, x + ICON_SIZE, y + ICON_SIZE, bgColor);
//$$
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
//#endif
//#if MC >= 12001 && MC < 260200
            drawContext.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, bgColor);

//#elseif MC == 11701
                    //$$ .renderAndDecorateFakeItem(new ItemStack(item), x + 1, y + 1);
//#elseif MC == 11904
                    //$$ .renderAndDecorateFakeItem(matrices, new ItemStack(item), x + 1, y + 1);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.renderItem(new ItemStack(item), x + 1, y + 1);
//#elseif MC == 260102
            //$$ drawContext.fakeItem(new ItemStack(item), x + 1, y + 1);
//#elseif MC >= 260200
            //$$ ctx.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, bgColor);
//$$
            //$$ ctx.renderItem(new ItemStack(item), x + 1, y + 1);
//#endif

            if (mouseX >= x && mouseX <= x + ICON_SIZE && mouseY >= y && mouseY <= y + ICON_SIZE) {
//#if MC < 12001
                //$$ GuiComponent.fill(matrices, x, y, x + ICON_SIZE, y + ICON_SIZE, 0x40FFFFFF);
//$$
//#endif
//#if MC >= 12001 && MC < 260200
                drawContext.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, 0x40FFFFFF);

//#elseif MC == 11701
                //$$ ResourceLocation itemId = Registry.ITEM.getKey(item);
//#endif
//#if MC >= 11904 && MC < 12111
                ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
//#elseif MC >= 260200
                //$$ ctx.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, 0x40FFFFFF);
//$$
//#endif
//#if MC >= 12111
                //$$ Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
//#endif
                String tooltip =
//#if MC >= 12104 && MC < 260102
                        item.getName().getString()
//#elseif MC < 12104
                        //$$ item.getDescription().getString()
//#else
                        //$$ new ItemStack(item).getHoverName().getString()
//#endif
                                + " ("
                                + (itemId != null ? itemId.toString() : "?")
                                + ")";
//#if MC >= 12108 && MC < 260102
                drawContext.setTooltipForNextFrame(
                        this.font, Component.literal(tooltip), mouseX, mouseY);
//#elseif MC == 11701
                //$$ this.renderTooltip(matrices, new TextComponent(tooltip), mouseX, mouseY);
//#elseif MC == 11904
                //$$ this.renderTooltip(matrices, Component.literal(tooltip), mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
                //$$ drawContext.renderTooltip(this.font, Component.literal(tooltip), mouseX, mouseY);
//#elseif MC == 260102
                //$$ ctx.getGuiGraphics()
                        //$$ .setTooltipForNextFrame(
                                //$$ this.font, Component.literal(tooltip), mouseX, mouseY);
//#else
                //$$ // tooltip rendering handled by drawString
//#endif
            }

            col++;
            if (col >= ITEMS_PER_ROW) {
                col = 0;
                row++;
            }
        }

        int previewLeft = 20 + ITEMS_PER_ROW * cellSize + 10;
        int previewWidth = this.width - previewLeft - 12;
        int previewCols = Math.min(10, Math.max(1, previewWidth / cellSize));

//#if MC >= 12001 && MC < 260102
        drawContext.drawString(
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
//#elseif MC >= 260200
        //$$ ctx.drawString(
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                this.font,
//#elseif MC == 260102
        //$$ this.drawStringWithShadow(
                //$$ ctx,
//#endif
                I18n.tr("litematlist.label.selected_count", selectedItems.size()),
                previewLeft,
                24,
                0xFFFFFFFF);

        List<Item> selectedList = new ArrayList<>(selectedItems);
        int previewStartIdx = previewScrollOffset * previewCols;
        int previewRow = 0;
        int previewCol = 0;
        int previewMaxRows = (this.height - 100) / cellSize;

        for (int i = previewStartIdx; i < selectedList.size(); i++) {
            Item item = selectedList.get(i);
            int px = previewLeft + previewCol * cellSize;
            int py = startY + previewRow * cellSize;

            if (previewRow >= previewMaxRows) break;

//#if MC < 12001
            //$$ GuiComponent.fill(matrices, px, py, px + ICON_SIZE, py + ICON_SIZE, 0x40000000);
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
//#endif
//#if MC >= 12001 && MC < 260200
            drawContext.fill(px, py, px + ICON_SIZE, py + ICON_SIZE, 0x40000000);
//#elseif MC == 11701
                    //$$ .renderAndDecorateFakeItem(new ItemStack(item), px + 1, py + 1);
//#elseif MC == 11904
                    //$$ .renderAndDecorateFakeItem(matrices, new ItemStack(item), px + 1, py + 1);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.renderItem(new ItemStack(item), px + 1, py + 1);
//#elseif MC == 260102
            //$$ drawContext.fakeItem(new ItemStack(item), px + 1, py + 1);
//#elseif MC >= 260200
            //$$ ctx.fill(px, py, px + ICON_SIZE, py + ICON_SIZE, 0x40000000);
            //$$ ctx.renderItem(new ItemStack(item), px + 1, py + 1);
//#endif

            int crossX = px + ICON_SIZE - 6;
            int crossY = py + 1;
            boolean crossHovered =
                    mouseX >= crossX
                            && mouseX <= crossX + 6
                            && mouseY >= crossY
                            && mouseY <= crossY + 6;
//#if MC >= 12001 && MC < 260200
            drawContext.fill(
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ crossX,
                    //$$ crossY,
                    //$$ crossX + 6,
                    //$$ crossY + 6,
                    //$$ crossHovered ? 0xFFFF0000 : 0x80FF0000);
            //$$ this.font.drawShadow(matrices, "×", crossX + 1, crossY - 1, 0xFFFFFFFF);
//#else
            //$$ ctx.fill(
//#endif
//#if MC >= 12001
                    crossX, crossY, crossX + 6, crossY + 6, crossHovered ? 0xFFFF0000 : 0x80FF0000);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, "×", crossX + 1, crossY - 1, 0xFFFFFFFF);
//#elseif MC == 260102
            //$$ this.drawStringWithShadow(ctx, "×", crossX + 1, crossY - 1, 0xFFFFFFFF);
//#elseif MC >= 260200
            //$$ ctx.drawString(this.font, "×", crossX + 1, crossY - 1, 0xFFFFFFFF);
//#endif

            previewCol++;
            if (previewCol >= previewCols) {
                previewCol = 0;
                previewRow++;
            }
        }
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;

        int mouseX = (int) click.x();
        int mouseY = (int) click.y();

        if (click.button() == 0) {
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
//$$
        //$$ mouseX = (int) mouseX;
        //$$ mouseY = (int) mouseY;
//$$
        //$$ if (mouseButton == 0) {
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//$$
        //$$ if (button == 0) {
//#else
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
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
//$$
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0) {
//#elseif MC >= 260300
        //$$ if (event.button() == 1) { // 26.3 SDL：左键=1
//#endif
            int cellSize = ICON_SIZE + GAP;
            int startY = LIST_TOP;
            int previewLeft = 20 + ITEMS_PER_ROW * cellSize + 10;

            if (mouseX >= previewLeft) {
//#if MC < 12001
//$$
//#endif
                int previewWidth = this.width - previewLeft - 12;
                int previewCols = Math.min(10, Math.max(1, previewWidth / cellSize));
                List<Item> selectedList = new ArrayList<>(selectedItems);
                int previewStartIdx = previewScrollOffset * previewCols;
                int previewRow = 0, previewCol = 0;
                int previewMaxRows = (this.height - 100) / cellSize;

                for (int i = previewStartIdx; i < selectedList.size(); i++) {
                    Item item = selectedList.get(i);
                    int px = previewLeft + previewCol * cellSize;
                    int py = startY + previewRow * cellSize;
                    if (previewRow >= previewMaxRows) break;

                    int crossX = px + ICON_SIZE - 6;
                    int crossY = py + 1;
                    if (mouseX >= crossX
                            && mouseX <= crossX + 6
                            && mouseY >= crossY
                            && mouseY <= crossY + 6) {
                        selectedItems.remove(item);
                        return true;
                    }

                    previewCol++;
                    if (previewCol >= previewCols) {
                        previewCol = 0;
                        previewRow++;
                    }
                }
                return false;
            }

            int startX = 20;
            int startIdx = scrollOffset * ITEMS_PER_ROW;
            int col = 0, row = 0;
            int maxRow = (this.height - 100) / cellSize;

            for (int i = startIdx; i < filteredItems.size(); i++) {
                int x = startX + col * cellSize;
                int y = startY + row * cellSize;

                if (row >= maxRow) break;

                if (mouseX >= x
                        && mouseX <= x + ICON_SIZE
                        && mouseY >= y
                        && mouseY <= y + ICON_SIZE) {
                    Item item = filteredItems.get(i);
                    if (selectedItems.contains(item)) {
                        selectedItems.remove(item);
                    } else {
                        selectedItems.add(item);
                    }
                    return true;
                }

                col++;
                if (col >= ITEMS_PER_ROW) {
                    col = 0;
                    row++;
                }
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
        int cellSize = ICON_SIZE + GAP;
        int previewLeft = 20 + ITEMS_PER_ROW * cellSize + 10;

        if (mouseY >= LIST_TOP && mouseY <= this.height - 50) {
            if (mouseX < previewLeft) {

                int totalRows = (int) Math.ceil((double) filteredItems.size() / ITEMS_PER_ROW);
                int maxScroll = Math.max(0, totalRows - (this.height - 100) / cellSize);
//#if MC >= 12101
                scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
//#else
                //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount);
//#endif
                scrollOffset = Math.min(scrollOffset, maxScroll);
            } else {
//#if MC >= 12001

//#endif
                int previewWidth = this.width - previewLeft - 12;
                int previewCols = Math.min(10, Math.max(1, previewWidth / cellSize));
                int totalRows = (int) Math.ceil((double) selectedItems.size() / previewCols);
                int maxScroll = Math.max(0, totalRows - (this.height - 100) / cellSize);
//#if MC >= 12101
                previewScrollOffset = Math.max(0, previewScrollOffset - (int) verticalAmount);
//#else
                //$$ previewScrollOffset = Math.max(0, previewScrollOffset - (int) amount);
//#endif
                previewScrollOffset = Math.min(previewScrollOffset, maxScroll);
            }
            return true;
        }
//#if MC >= 12101
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#else
        //$$ return super.mouseScrolled(mouseX, mouseY, amount);
//#endif
    }
}
