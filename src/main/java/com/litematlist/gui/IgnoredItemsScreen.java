package com.litematlist.gui;

import com.litematlist.config.Configs;
import com.litematlist.hud.MaterialListHudRenderer;
import com.litematlist.util.I18n;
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
//#if MC == 260400
//$$ import net.minecraft.client.gui.GuiPipeline;
//#endif
import net.minecraft.client.gui.components.EditBox;
//#if MC == 11701
//$$ import net.minecraft.core.Registry;
//$$ import net.minecraft.network.chat.TextComponent;
//#elseif MC == 12104
//$$ import net.minecraft.client.renderer.RenderType;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.render.TextureSetup;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC >= 12108 && MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.renderer.state.gui.BlitRenderState;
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
//$$ import org.joml.Matrix3x2f;
//#endif

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

//#if MC >= 12101
/**
 * 已忽略物品列表界面。
 * 支持搜索筛选、按名称/总计排序、拖拽重排。
 */
//#endif
public class IgnoredItemsScreen extends GuiBase {

    private final GuiBase parent;
    private final String schematicName;
    private final Path filePath;
    private final String pathKey;
    private final Set<Item> ignoredSet;
    private final Map<Item, Integer> ignoredTotals;
    private final List<Item> ignoredList;
    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 22;
    private static final int LIST_TOP = 48;
    private int visibleRows;
    private int hoveredRow = -1;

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
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#endif
    private boolean searchActive = false;
    private String searchText = "";
    private EditBox searchField;

    private enum SortMode {
        NONE(""),
//#if MC >= 12101
        TOTAL_DESC("▼"),
        TOTAL_ASC("▲"),
        NAME_ASC("▲"),
        NAME_DESC("▼");
//#else
        //$$ TOTAL_DESC("\u25BC"),
        //$$ TOTAL_ASC("\u25B2"),
        //$$ NAME_ASC("\u25B2"),
        //$$ NAME_DESC("\u25BC");
//#endif
        final String arrow;

        SortMode(String a) {
            this.arrow = a;
        }
    }

    private SortMode sortMode = SortMode.NONE;

    private int draggedRow = -1;
    private int dragStartY = 0;
    private boolean isDragging = false;

    public IgnoredItemsScreen(
            GuiBase parent,
            String schematicName,
            Path filePath,
            String pathKey,
            Set<Item> ignoredSet,
            Map<Item, Integer> ignoredTotals) {
        super();
        this.parent = parent;
        this.schematicName = schematicName;
        this.filePath = filePath;
        this.pathKey = pathKey;
        this.ignoredSet = ignoredSet;
        this.ignoredTotals = ignoredTotals != null ? ignoredTotals : new HashMap<>();
        this.ignoredList = new ArrayList<>(ignoredSet);

        ignoredList.sort(
                Comparator.comparingInt((Item i) -> ignoredTotals.getOrDefault(i, 0)).reversed());
        this.title = I18n.tr("litematlist.title.ignored_items", schematicName);
    }

    private List<Item> getDisplayList() {
        List<Item> list = new ArrayList<>(ignoredList);
        if (searchActive && !searchText.isEmpty()) {
            list.removeIf(
                    item ->
//#if MC >= 12104 && MC < 260102
                            !item.getName()
//#elseif MC < 12104
                            //$$ !item.getDescription()
//#else
                            //$$ !item.getName(new ItemStack(item))
//#endif
                                    .getString()
                                    .toLowerCase()
                                    .contains(searchText.toLowerCase()));
        }
        return list;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.visibleRows = (this.height - 100) / ROW_HEIGHT;

        int buttonY = this.height - 38;

        ButtonGeneric backButton =
                new ButtonGeneric(
                        this.width / 2 - 60, buttonY, 120, 20, I18n.tr("litematlist.button.back"));
        backButton.setRenderDefaultBackground(true);
        this.addButton(
                backButton,
                (IButtonActionListener)
//#if MC < 260102
                        (button, mouseButton) -> Minecraft.getInstance().setScreen(parent));
//#else
                        //$$ (button, mouseButton) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif

        ButtonGeneric clearAllBtn =
                new ButtonGeneric(
                        this.width / 2 + 70,
                        buttonY,
                        100,
                        20,
                        I18n.tr("litematlist.button.clear_all_ignored"));
        clearAllBtn.setRenderDefaultBackground(true);
        this.addButton(
                clearAllBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            ignoredSet.clear();
                            ignoredList.clear();
//#if MC >= 12101

//#else
                            //$$ // Also clear persisted data
//#endif
                            Set<String> persisted =
                                    MaterialDataStore.rawMaterialIgnored.get(pathKey);
                            if (persisted != null) {
                                persisted.clear();
                            }

                            Set<String> srcIgnored =
                                    MaterialDataStore.rawMaterialSourceIgnored.get(pathKey);
                            if (srcIgnored != null) {
                                srcIgnored.clear();
                            }
                            MaterialDataStore.savePersistence();
                            // 立刻通知 HUD：清除全部忽略后所有材料恢复显示（与单行取消忽略同路径）。
                            // 必须用 forceRefreshHud 绕过 200ms 冷却，否则紧跟在其它刷新之后时会被吞掉。
                            MaterialListHudRenderer.forceRefreshHud();
//#if MC >= 12101
                            // 清除缓存的原材料分析数据，下次打开时重新分析
//#else
                            //$$ // Clear cached raw material analysis data, re-analyze next time
//#endif
                            MaterialDataStore.rawMaterials.remove(pathKey);
                            MaterialDataStore.rawMaterialRedundancy.remove(pathKey);
//#if MC >= 12101

//#else
                            //$$ // Notify raw material list to refresh
//#endif
                            if (parent instanceof RawMaterialScreen rawScreen) {
                                rawScreen.rebuildRows();
                            }
                            initGui();
                        });

        if (searchField == null) {
//#if MC >= 11904
            this.searchField = new EditBox(this.font, 28, 32, 80, 14, Component.empty());
//#else
            //$$ this.searchField = new EditBox(this.font, 28, 32, 80, 14, TextComponent.EMPTY);
//#endif
            this.searchField.setMaxLength(50);
            this.searchField.setBordered(false);
            this.searchField.setValue(searchText);
//#if MC < 260102
            this.addWidget(this.searchField);
//#else
            //$$ this.addRenderableWidget(this.searchField);
//#endif
        } else {
            this.searchField.setX(28);
//#if MC >= 11904
            this.searchField.setY(32);
//#else
            //$$ this.searchField.y = 32;
//#endif
            this.searchField.setValue(searchText);
//#if MC < 260102
            this.addWidget(this.searchField);
//#else
            //$$ this.addRenderableWidget(this.searchField);
//#endif
        }

        createRowButtons();
    }

    private void createRowButtons() {
        List<Item> display = getDisplayList();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);

        for (int i = scrollOffset; i < maxIdx; i++) {
            Item item = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            int btnX = this.width - 120;
            ButtonGeneric restoreBtn =
                    new ButtonGeneric(
                            btnX, rowY + 1, 100, 20, I18n.tr("litematlist.button.cancel_ignore"));
            restoreBtn.setRenderDefaultBackground(true);
            final Item targetItem = item;
            this.addButton(
                    restoreBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                ignoredSet.remove(targetItem);
                                ignoredList.remove(targetItem);

//#if MC >= 11904
                                String itemId =
                                        BuiltInRegistries.ITEM.getKey(targetItem).toString();
//#else
                                //$$ String itemId = Registry.ITEM.getKey(targetItem).toString();
//#endif
                                Set<String> persisted =
                                        MaterialDataStore.rawMaterialIgnored.get(pathKey);
                                if (persisted != null) {
                                    persisted.remove(itemId);
                                }
//#if MC >= 12101
                                // 同时清除该物品的源级忽略（仅清除该物品相关的）
//#else
                                //$$ // Also clear source-level ignore for this item
//#endif
                                Set<String> srcIgnored =
                                        MaterialDataStore.rawMaterialSourceIgnored.get(pathKey);
                                if (srcIgnored != null) {
                                    List<MaterialDataStore.RawMaterialEntry> rawEntries =
                                            MaterialDataStore.rawMaterials.get(pathKey);
                                    if (rawEntries != null) {
                                        for (MaterialDataStore.RawMaterialEntry entry :
                                                rawEntries) {
                                            if (entry.itemId().equals(itemId)) {
                                                srcIgnored.removeAll(entry.sources());
                                            }
                                        }
                                    }
                                }
                                MaterialListHudRenderer.refreshHud();
                                MaterialDataStore.savePersistence();
                                // 清除缓存的原材料分析数据，下次打开时重新分析
                                MaterialDataStore.rawMaterials.remove(pathKey);
                                MaterialDataStore.rawMaterialRedundancy.remove(pathKey);
//#if MC >= 12101

//#else
                                //$$ // Notify raw material list to refresh
//#endif
                                if (parent instanceof RawMaterialScreen rawScreen) {
                                    rawScreen.rebuildRows();
                                }
                                initGui();
                            });
        }
    }

    private String formatCountTooltip(int total) {
        int shulker = total / 1728;
        int remainder = total % 1728;
        int stacks = remainder / 64;
        int items = remainder % 64;
        double shulkerFloat = (double) total / 1728.0;
        return String.format(
                "%d = %d×1728 + %d×64 + %d  |  %d×64+%d  |  %.2f 潜影盒",
                total, shulker, stacks, items, shulker * 27 + stacks, items, shulkerFloat);
    }

    @Override
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//$$
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ this.title,
                //$$ this.width / 2 - this.font.width(this.title) / 2,
                //$$ 12,
                //$$ 0xFFFFFFFF);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102

        drawContext.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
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
//#elseif MC == 260400
        //$$ this.extractBackground(gfx);
//#endif
//#if MC >= 260102
//$$
        //$$ ctx.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
//#endif

        String countText = I18n.tr("litematlist.ignored.count", ignoredList.size());
//#if MC >= 12001 && MC < 260102
        drawContext.drawCenteredString(this.font, countText, this.width / 2, 24, 0xFFAAAAAA);
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ countText,
                //$$ this.width / 2 - this.font.width(countText) / 2,
                //$$ 24,
                //$$ 0xFFAAAAAA);
//#else
        //$$ ctx.drawCenteredString(this.font, countText, this.width / 2, 24, 0xFFAAAAAA);
//#endif

        if (ignoredList.isEmpty()) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
                    I18n.tr("litematlist.ignored.empty"),
//#if MC >= 12001
                    this.width / 2,
//#else
                    //$$ this.width / 2 - this.font.width(I18n.tr("litematlist.ignored.empty")) / 2,
//#endif
                    this.height / 2 - 10,
                    0xFFFFFFFF);
//#if MC >= 12001 && MC < 260102
            super.render(drawContext, mouseX, mouseY, partialTicks);
            return;
        }

        drawContext.fill(8, 30, this.width - 8, 46, 0x60000000);
//#elseif MC < 12001
            //$$ super.render(matrices, mouseX, mouseY, partialTicks);
            //$$ return;
        //$$ }
//$$
        //$$ GuiComponent.fill(matrices, 8, 30, this.width - 8, 46, 0x60000000);
//#elseif MC >= 260102 && MC < 260400
            //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#else
            //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
            //$$ return;
        //$$ }
//$$
        //$$ ctx.fill(8, 30, this.width - 8, 46, 0x60000000);
//#endif

        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
//#if MC >= 12001 && MC < 260102
        drawContext.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#else
        //$$ ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#endif

        List<Item> display = getDisplayList();
        hoveredRow = -1;
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            Item item = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            if (mouseX >= 10
                    && mouseX <= this.width - 10
                    && mouseY >= rowY
                    && mouseY < rowY + ROW_HEIGHT) {
                hoveredRow = i;
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#elseif MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#else
                //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#endif
            } else if ((i - scrollOffset) % 2 == 0) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x10FFFFFF);
            }
        }

        super.render(drawContext, mouseX, mouseY, partialTicks);

//#elseif MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x10FFFFFF);
            //$$ }
        //$$ }
//$$
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//$$
        //$$ RenderSystem.setShaderTexture(0, SEARCH_ICON);
        //$$ GuiComponent.blit(matrices, 10, 33, 0.0f, 0.0f, 14, 14, 14, 14);
//#endif
//#if MC >= 12108 && MC < 260102
        drawContext.blit(
                RenderPipelines.GUI_TEXTURED, SEARCH_ICON, 10, 33, 0.0f, 0.0f, 14, 14, 14, 14);
//#elseif MC >= 12001 && MC < 12104
        //$$ drawContext.blit(SEARCH_ICON, 10, 33, 0.0f, 0.0f, 14, 14, 14, 14);
//#elseif MC == 12104
        //$$ drawContext.blit(RenderType::guiTextured, SEARCH_ICON, 10, 33, 0.0f, 0.0f, 14, 14, 14, 14);
//#elseif MC >= 260102
                //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x10FFFFFF);
            //$$ }
        //$$ }
//$$
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
//$$
        //$$ drawTextureIcon(ctx, SEARCH_ICON, 10, 33, 14, 14);
//#endif
        if (searchActive && searchField != null) {
//#if MC >= 12001 && MC < 260102
            drawContext.fill(28, 31, 28 + 82, 46, 0xFF000000);
            drawContext.fill(29, 32, 29 + 80, 45, 0xFF222222);
//#elseif MC < 12001
            //$$ GuiComponent.fill(matrices, 28, 31, 28 + 82, 46, 0xFF000000);
            //$$ GuiComponent.fill(matrices, 29, 32, 29 + 80, 45, 0xFF222222);
//#else
            //$$ ctx.fill(28, 31, 28 + 82, 46, 0xFF000000);
            //$$ ctx.fill(29, 32, 29 + 80, 45, 0xFF222222);
//#endif
            String st = searchField.getValue();
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, st, 31, 34, 0xFFFFFFFF, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, st, 31, 34, 0xFFFFFFFF);
//#else
            //$$ ctx.drawString(this.font, st, 31, 34, 0xFFFFFFFF);
//#endif
            if (searchField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cp = searchField.getCursorPosition();
                String bc = st.substring(0, Math.min(cp, st.length()));
                int cx = 31 + this.font.width(bc);
//#if MC >= 12001 && MC < 260102
                drawContext.fill(cx, 33, cx + 1, 43, 0xFFFFFFFF);
//#elseif MC < 12001
                //$$ GuiComponent.fill(matrices, cx, 33, cx + 1, 43, 0xFFFFFFFF);
//#else
                //$$ ctx.fill(cx, 33, cx + 1, 43, 0xFFFFFFFF);
//#endif
            }
        }

        String nameHeader =
                I18n.tr("litematlist.header.item")
                        + (sortMode == SortMode.NAME_ASC || sortMode == SortMode.NAME_DESC
                                ? sortMode.arrow
                                : "");
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(this.font, nameHeader, searchActive ? 115 : 35, 33, 0xFFAAAAAA);
        drawContext.drawString(
//#elseif MC < 12001
        //$$ this.font.drawShadow(matrices, nameHeader, searchActive ? 115 : 35, 33, 0xFFAAAAAA);
        //$$ this.font.drawShadow(
                //$$ matrices,
//#else
        //$$ ctx.drawString(this.font, nameHeader, searchActive ? 115 : 35, 33, 0xFFAAAAAA);
        //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                this.font,
//#endif
                I18n.tr("litematlist.header.total")
                        + (sortMode == SortMode.TOTAL_DESC || sortMode == SortMode.TOTAL_ASC
                                ? sortMode.arrow
                                : ""),
                200,
                33,
                0xFFAAAAAA);

        for (int i = scrollOffset; i < maxIdx; i++) {
            Item item = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            int total = ignoredTotals.getOrDefault(item, 0);

//#if MC == 11701
            //$$ MaterialDetailScreen.drawVanillaItemIcon(
                    //$$ new ItemStack(item), searchActive ? 60 : 15, rowY + 2);
//#elseif MC == 11904
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
                    //$$ .renderAndDecorateFakeItem(
                            //$$ matrices, new ItemStack(item), searchActive ? 60 : 15, rowY + 2);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.renderItem(new ItemStack(item), searchActive ? 60 : 15, rowY + 2);
            drawContext.drawString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
//#else
            //$$ ctx.renderItem(new ItemStack(item), searchActive ? 60 : 15, rowY + 2);
            //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
//#if MC >= 12104 && MC < 260102
                    item.getName().getString(),
//#elseif MC < 12104
                    //$$ item.getDescription().getString(),
//#else
                    //$$ item.getName(new ItemStack(item)).getString(),
//#endif
                    searchActive ? 78 : 35,
                    rowY + 5,
                    0xFFFFFFFF);
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, String.valueOf(total), 200, rowY + 5, 0xFFFFFFFF);
//#elseif MC < 12001
            //$$ this.font.drawShadow(matrices, String.valueOf(total), 200, rowY + 5, 0xFFFFFFFF);
//#else
            //$$ ctx.drawString(this.font, String.valueOf(total), 200, rowY + 5, 0xFFFFFFFF);
//#endif
        }

        if (hoveredRow >= 0 && hoveredRow < display.size()) {
            Item item = display.get(hoveredRow);
            int total = ignoredTotals.getOrDefault(item, 0);
//#if MC < 12001
            //$$ this.renderTooltip(
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ matrices, new TextComponent(formatCountTooltip(total)), mouseX, mouseY);
//#elseif MC == 11904
                    //$$ matrices, Component.literal(formatCountTooltip(total)), mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                    this.font, Component.literal(formatCountTooltip(total)), mouseX, mouseY);
//#elseif MC >= 260102
            //$$ int tipW = this.font.width(formatCountTooltip(total)) + 8;
            //$$ int tipX = mouseX + 12;
            //$$ int tipY = mouseY - 20;
            //$$ if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
            //$$ if (tipY < 4) tipY = mouseY + 16;
            //$$ ctx.fill(tipX, tipY, tipX + tipW, tipY + 16, 0xCC000000);
            //$$ ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + 15, 0xCC333333);
            //$$ ctx.drawString(this.font, formatCountTooltip(total), tipX + 4, tipY + 4, 0xFFFFFFFF);
//#endif
        }

        if (display.size() > visibleRows) {
            int scrollInfoY = LIST_TOP + visibleRows * ROW_HEIGHT + 5;
            String scrollInfo =
                    (scrollOffset + 1)
                            + "-"
                            + Math.min(scrollOffset + visibleRows, display.size())
                            + " / "
                            + display.size();
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
                    this.font, scrollInfo, this.width / 2, scrollInfoY, 0xFFFFFFFF);
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ scrollInfo,
                    //$$ this.width / 2 - this.font.width(scrollInfo) / 2,
                    //$$ scrollInfoY,
                    //$$ 0xFFFFFFFF);
//#else
            //$$ ctx.drawCenteredString(this.font, scrollInfo, this.width / 2, scrollInfoY, 0xFFFFFFFF);
//#endif
        }
    }

    private int getRowAtY(int mouseY) {
        if (mouseY < LIST_TOP) return -1;
        int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
        return row;
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;

        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
        int button = click.button();
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
        //$$ int button = mouseButton;
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//#else
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ if (super.onMouseClicked(event, isDrag)) return true;
//$$
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
        //$$ int button = event.button();
//#endif

//#if MC < 260300
        if (button == 0) {
//#else
        //$$ if (button == 1) { // 26.3 SDL：左键=1
//#endif

            if (mouseX >= 10 && mouseX <= 24 && mouseY >= 30 && mouseY <= 46) {
                searchActive = !searchActive;
//#if MC >= 11904
                if (searchActive && searchField != null) searchField.setFocused(true);
//#else
                //$$ if (searchActive && searchField != null) this.setFocused(searchField);
//#endif
                if (!searchActive) {
                    searchText = "";
                    if (searchField != null) searchField.setValue("");
                }
                scrollOffset = 0;
                initGui();
                return true;
            }

            int nameHeaderX = searchActive ? 115 : 35;
            if (mouseY >= 30
                    && mouseY <= 46
                    && mouseX >= nameHeaderX - 5
                    && mouseX <= nameHeaderX + 60) {
                SortMode newMode =
                        (sortMode == SortMode.NAME_ASC)
                                ? SortMode.NAME_DESC
                                : (sortMode == SortMode.NAME_DESC)
                                        ? SortMode.NONE
                                        : SortMode.NAME_ASC;
                sortMode = newMode;
                if (newMode != SortMode.NONE) {
                    Comparator<Item> cmp =
                            (newMode == SortMode.NAME_ASC)
                                    ? Comparator.comparing(
//#if MC >= 12104 && MC < 260102
                                            (Item i) -> i.getName().getString(),
//#elseif MC < 12104
                                            //$$ (Item i) -> i.getDescription().getString(),
//#else
                                            //$$ (Item i) -> i.getName(new ItemStack(i)).getString(),
//#endif
                                            String.CASE_INSENSITIVE_ORDER)
                                    : Comparator.comparing(
//#if MC >= 12104 && MC < 260102
                                                    (Item i) -> i.getName().getString(),
//#elseif MC < 12104
                                                    //$$ (Item i) -> i.getDescription().getString(),
//#else
                                                    //$$ (Item i) ->
                                                            //$$ i.getName(new ItemStack(i)).getString(),
//#endif
                                                    String.CASE_INSENSITIVE_ORDER)
                                            .reversed();
                    ignoredList.sort(cmp);
                }
                scrollOffset = 0;
                initGui();
                return true;
            }

            if (mouseY >= 30 && mouseY <= 46 && mouseX >= 190 && mouseX <= 250) {
                SortMode newMode =
                        (sortMode == SortMode.TOTAL_DESC)
                                ? SortMode.TOTAL_ASC
                                : (sortMode == SortMode.TOTAL_ASC)
                                        ? SortMode.NONE
                                        : SortMode.TOTAL_DESC;
                sortMode = newMode;
                if (newMode != SortMode.NONE) {
                    Comparator<Item> cmp =
                            (newMode == SortMode.TOTAL_DESC)
                                    ? Comparator.comparingInt(
                                                    (Item i) -> ignoredTotals.getOrDefault(i, 0))
                                            .reversed()
                                    : Comparator.comparingInt(
                                            i -> ignoredTotals.getOrDefault(i, 0));
                    ignoredList.sort(cmp);
                }
                scrollOffset = 0;
                initGui();
                return true;
            }

            if (Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
//#if MC >= 12110
                int row = getRowAtY(mouseY);
//#else
                //$$ int row = getRowAtY((int) mouseY);
//#endif
                List<Item> display = getDisplayList();
                if (row >= 0 && row < display.size() && mouseX >= 10 && mouseX < this.width - 130) {
                    draggedRow = row;
//#if MC >= 12110
                    dragStartY = mouseY;
//#else
                    //$$ dragStartY = (int) mouseY;
//#endif
                    isDragging = false;
                    return true;
                }
            }
        }
        return false;
    }

    @Override
//#if MC < 12110
    //$$ public boolean mouseDragged(
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        int mouseY = (int) click.y();
        int button = click.button();
//#elseif MC < 12101
            //$$ double mouseX, double mouseY, int mouseButton, double deltaX, double deltaY) {
        //$$ mouseY = (int) mouseY;
        //$$ int button = mouseButton;
//#elseif MC >= 12101 && MC < 12110
            //$$ double mouseX, double mouseY, int button, double deltaX, double deltaY) {
//#else
    //$$ public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        //$$ int mouseY = (int) event.y();
        //$$ int button = event.button();
//#endif

        if (draggedRow >= 0
//#if MC < 260300
                && button == 0
//#else
                //$$ && button == 1
//#endif
                && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
            List<Item> display = getDisplayList();
//#if MC >= 12110
            int currentRow = getRowAtY(mouseY);
//#else
            //$$ int currentRow = getRowAtY((int) mouseY);
//#endif
            if (currentRow >= 0
                    && currentRow < display.size()
                    && currentRow != draggedRow
                    && Math.abs(mouseY - dragStartY) > 5) {
                isDragging = true;
                Item draggedItem = display.get(draggedRow);
                int actualIdx = ignoredList.indexOf(draggedItem);
                Item targetItem = display.get(currentRow);
                int targetIdx = ignoredList.indexOf(targetItem);
                if (actualIdx >= 0 && targetIdx >= 0) {
                    Collections.swap(ignoredList, actualIdx, targetIdx);
                    sortMode = SortMode.NONE;
                    initGui();
                }
                draggedRow = currentRow;
//#if MC >= 12110
                dragStartY = mouseY;
//#else
                //$$ dragStartY = (int) mouseY;
//#endif
            }
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
//#elseif MC < 12101
        //$$ return super.mouseDragged(mouseX, mouseY, mouseButton, deltaX, deltaY);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
//#elseif MC >= 12101 && MC < 12110
        //$$ return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(double mouseX, double mouseY, int button) {
//#else
        //$$ return super.mouseDragged(event, deltaX, deltaY);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(MouseButtonEvent event) {
//#endif
        if (draggedRow >= 0) {
            draggedRow = -1;
            isDragging = false;
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.mouseReleased(click);
//#elseif MC < 12101
        //$$ return super.mouseReleased(mouseX, mouseY, mouseButton);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#elseif MC >= 12101 && MC < 12110
        //$$ return super.mouseReleased(mouseX, mouseY, button);
//#else
        //$$ return super.mouseReleased(event);
//#endif
//#if MC >= 12101
    }

    @Override
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#endif
        if (mouseY >= LIST_TOP && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT) {
            List<Item> display = getDisplayList();
//#if MC >= 12101
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
//#else
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount);
//#endif
            int maxOffset = Math.max(0, display.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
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
        //$$ if (keyCode == 256) {
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）
//#endif
            if (searchActive) {
                searchActive = false;
                searchText = "";
                if (searchField != null) searchField.setValue("");
                initGui();
                return true;
            }
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
        if (searchActive && searchField != null && searchField.isFocused()) {
//#if MC >= 12110 && MC < 260102
            if (searchField.keyPressed(keyInput)) {
//#elseif MC < 12110
            //$$ if (searchField.keyPressed(keyCode, scanCode, modifiers)) {
//#else
            //$$ if (searchField.keyPressed(event)) {
//#endif
                searchText = searchField.getValue();
                initGui();
                return true;
            }
        }
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean charTyped(CharacterEvent charInput) {
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean charTyped(char chr, int modifiers) {
//#else
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean charTyped(CharacterEvent event) {
//#endif
        if (searchActive && searchField != null && searchField.isFocused()) {
//#if MC >= 12110 && MC < 260102
            if (searchField.charTyped(charInput)) {
//#elseif MC < 12110
            //$$ if (searchField.charTyped(chr, modifiers)) {
//#else
            //$$ if (searchField.charTyped(event)) {
//#endif
                searchText = searchField.getValue();
                initGui();
                return true;
            }
        }
//#if MC >= 12110 && MC < 260102
        return super.charTyped(charInput);
//#elseif MC < 12110
        //$$ return super.charTyped(chr, modifiers);
//#else
        //$$ return super.charTyped(event);
    //$$ }
//$$
    //$$ private void drawTextureIcon(GuiContext ctx, Identifier textureId, int x, int y, int w, int h) {
        //$$ Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
        //$$ if (pair == null) return;
        //$$ TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        //$$ BlitRenderState blit =
                //$$ new BlitRenderState(
//#endif
//#if MC >= 260102 && MC < 260400
                        //$$ RenderPipelines.GUI_TEXTURED,
//#elseif MC == 260400
                        //$$ GuiPipeline.TEXTURED,
//#endif
//#if MC >= 260102
                        //$$ texSetup,
                        //$$ new Matrix3x2f(),
                        //$$ x,
                        //$$ y,
                        //$$ x + w,
                        //$$ y + h,
                        //$$ 0.0f,
                        //$$ 1.0f,
                        //$$ 0.0f,
                        //$$ 1.0f,
                        //$$ 0xFFFFFFFF,
                        //$$ null);
        //$$ ctx.addSimpleElementToCurrentLayer(blit);
//#endif
    }
}
