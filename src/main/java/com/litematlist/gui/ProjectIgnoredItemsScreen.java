package com.litematlist.gui;

import com.litematlist.config.Configs;
import com.litematlist.gui.ProjectSummaryScreen.MergedRow;
import com.litematlist.gui.ProjectSummaryScreen.SourceEntry;
import com.litematlist.hud.MaterialListHudRenderer;
import com.litematlist.material.MaterialAmounts;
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
//#if MC >= 12106 && MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.renderer.state.gui.BlitRenderState;
//#endif
//#if MC != 11701
import net.minecraft.network.chat.Component;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.world.item.ItemStack;
//#if MC >= 260102
//$$
//$$ import org.apache.commons.lang3.tuple.Pair;
//$$ import org.joml.Matrix3x2f;
//#endif

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

//#if MC >= 12101
/**
 * 项目总材料列表的已忽略物品界面。
 * 支持多来源合并展开，取消忽略时同步到所有子列表。
 */
//#endif
public class ProjectIgnoredItemsScreen extends GuiBase {

    private final GuiBase parent;
    private final List<MergedRow> projectRows;
    private final List<IgnoredRow> rows = new ArrayList<>();
    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 22;
    private static final int LIST_TOP = 48;
    private int visibleRows;
    private int hoveredRow = -1;
//#if MC >= 12101 && MC < 260102
    private int hoveredSubCount = -1; // 悬停子项的数量，用于tooltip
//#else
    //$$ private int hoveredSubCount = -1;
//#endif
//#if MC < 260102

//#endif
//#if MC < 12111
    private static final ResourceLocation SEARCH_ICON =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/search.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/search.png");
//#elseif MC >= 260102
//$$
//#endif
//#if MC >= 12111
    //$$ private static final Identifier SEARCH_ICON =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#endif
    private boolean searchActive = false;
    private String searchText = "";
    private EditBox searchField;

    private enum SortMode {
        NONE(""),
        TOTAL_DESC("▼"),
        TOTAL_ASC("▲"),
        NAME_ASC("▲"),
        NAME_DESC("▼");
        final String arrow;

        SortMode(String a) {
            this.arrow = a;
        }
    }

    private SortMode sortMode = SortMode.NONE;

    private int draggedRow = -1;
    private int dragStartY = 0;
    private boolean isDragging = false;

//#if MC < 12111
    private static final ResourceLocation EXPAND_NORMAL =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/expand/expand_normal.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/expand/expand_normal.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/expand/expand_normal.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation EXPAND_HOVERED =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/expand/expand_hovered.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/expand/expand_hovered.png");
//#else
    //$$ private static final Identifier EXPAND_NORMAL =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/expand/expand_normal.png");
    //$$ private static final Identifier EXPAND_HOVERED =
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC >= 12101
                    "litematlist", "textures/gui/expand/expand_hovered.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation COLLAPSE_NORMAL =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/expand/collapse_normal.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/expand/collapse_normal.png");
//#else
    //$$ private static final Identifier COLLAPSE_NORMAL =
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC >= 12101
                    "litematlist", "textures/gui/expand/collapse_normal.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation COLLAPSE_HOVERED =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/expand/collapse_hovered.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/expand/collapse_hovered.png");
//#else
    //$$ private static final Identifier COLLAPSE_HOVERED =
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC >= 12101
                    "litematlist", "textures/gui/expand/collapse_hovered.png");
//#endif
    private static final int EXPAND_ICON_SIZE = 16;

    private static final class IgnoredRow {
        final ItemStack itemStack;
        final String name;
        final int totalCount;
        final List<SourceEntry> sources;
        boolean expanded;

        IgnoredRow(MergedRow row, List<SourceEntry> sources) {
            this.itemStack = row.itemStack.copy();
            this.itemStack.setCount(1);
            this.name = row.name;
            this.sources = sources;
            this.totalCount =
                    sources.stream().mapToInt(s -> s.count).reduce(0, MaterialAmounts::add);
        }

        int getRowHeight() {
            return ROW_HEIGHT + (expanded ? sources.size() * ROW_HEIGHT : 0);
        }
    }

    public ProjectIgnoredItemsScreen(
            GuiBase parent,
            String projectName,
            Set<String> ignoredKeys,
            Map<String, Integer> ignoredTotals,
            List<MaterialListScreen.LoadedEntry> projectEntries) {
        this(
                parent,
                projectName,
                new ProjectSummaryScreen(parent, projectName, projectEntries).mergedRows());
    }

    ProjectIgnoredItemsScreen(GuiBase parent, String projectName, List<MergedRow> projectRows) {
        this.parent = parent;
        this.projectRows = projectRows;
        this.title = I18n.tr("litematlist.title.ignored_items", projectName);
        buildRows();
    }

    private void buildRows() {
        rows.clear();
        for (MergedRow row : projectRows) {
            List<SourceEntry> ignored = row.sources.stream().filter(row::isSourceIgnored).toList();
            if (!ignored.isEmpty()) rows.add(new IgnoredRow(row, ignored));
        }
        rows.sort(Comparator.comparingInt((IgnoredRow row) -> row.totalCount).reversed());
    }

    private void restore(List<SourceEntry> sources) {
        for (SourceEntry source : sources) source.setIgnored(false);
        MaterialDataStore.savePersistence();
        MaterialListHudRenderer.forceRefreshHud();
        buildRows();
        initGui();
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
                            restore(rows.stream().flatMap(row -> row.sources.stream()).toList());
                        });

        int searchIconX = 10;
        if (searchField == null) {
            this.searchField =
//#if MC != 11701
                    new EditBox(this.font, searchIconX + 18, 32, 80, 14, Component.empty());
//#else
                    //$$ new EditBox(this.font, searchIconX + 18, 32, 80, 14, TextComponent.EMPTY);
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
            this.searchField.setX(searchIconX + 18);
//#if MC != 11701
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

    private List<IgnoredRow> getSortedRows() {
        List<IgnoredRow> sorted = new ArrayList<>(rows);
//#if MC < 260102

//#endif
        if (searchActive && !searchText.isEmpty()) {
            sorted.removeIf(r -> !r.name.toLowerCase().contains(searchText.toLowerCase()));
        }
        return sorted;
    }

    private void createRowButtons() {
        List<IgnoredRow> display = getSortedRows();
        scrollOffset =
                Math.max(0, Math.min(scrollOffset, Math.max(0, display.size() - visibleRows)));
        int cumulativeY = LIST_TOP;
        int count = 0;

        for (int i = scrollOffset; i < display.size(); i++) {
            IgnoredRow row = display.get(i);
            int rowY = cumulativeY;

            if (row.sources.size() > 1) {
//#if MC >= 12101 && MC < 260102
                // 多来源：展开时显示子项的取消忽略按钮
//#elseif MC < 12101
//$$
//#endif
                if (row.expanded) {
                    for (int j = 0; j < row.sources.size(); j++) {
                        SourceEntry src = row.sources.get(j);
                        int subY = rowY + ROW_HEIGHT + j * ROW_HEIGHT;
                        int btnX = this.width - 80;
                        ButtonGeneric restoreBtn =
                                new ButtonGeneric(
                                        btnX,
                                        subY + 1,
                                        60,
                                        20,
                                        I18n.tr("litematlist.button.cancel_ignore"));
                        restoreBtn.setRenderDefaultBackground(true);
                        final SourceEntry s = src;
                        this.addButton(
                                restoreBtn, (IButtonActionListener) (b, mb) -> restore(List.of(s)));
                    }
                }
            } else {
                int btnX = this.width - 120;
                ButtonGeneric restoreBtn =
                        new ButtonGeneric(
                                btnX,
                                rowY + 1,
                                100,
                                20,
                                I18n.tr("litematlist.button.cancel_ignore"));
                restoreBtn.setRenderDefaultBackground(true);
                this.addButton(restoreBtn, (IButtonActionListener) (b, mb) -> restore(row.sources));
            }

            cumulativeY += row.getRowHeight();
            count++;
            if (count >= visibleRows) break;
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
        //$$ ctx.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
//#endif

        String countText = I18n.tr("litematlist.ignored.count", rows.size());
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

        if (rows.isEmpty()) {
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
        List<IgnoredRow> display = getSortedRows();
        int listRight = this.width - 8;
        int cumulativeY = LIST_TOP;
        int count = 0;
        for (int i = scrollOffset; i < display.size() && count < visibleRows; i++) {
            cumulativeY += display.get(i).getRowHeight();
            count++;
        }
        int listBottom = cumulativeY;
//#if MC >= 12001 && MC < 260102
        drawContext.fill(8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#else
        //$$ ctx.fill(8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#endif

        hoveredRow = -1;
        hoveredSubCount = -1;
        cumulativeY = LIST_TOP;
        count = 0;

        for (int i = scrollOffset; i < display.size() && count < visibleRows; i++) {
            IgnoredRow row = display.get(i);
            int rowY = cumulativeY;
            int rowH = row.getRowHeight();

            if (mouseX >= 10
                    && mouseX <= listRight
                    && mouseY >= rowY
                    && mouseY < rowY + ROW_HEIGHT) {
                hoveredRow = i;
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#elseif MC < 12001
                //$$ GuiComponent.fill(matrices, 10, rowY, listRight, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#else
                //$$ ctx.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#endif
            } else if ((i - scrollOffset) % 2 == 0) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x10FFFFFF);
//#elseif MC < 12001
                //$$ GuiComponent.fill(matrices, 10, rowY, listRight, rowY + ROW_HEIGHT, 0x10FFFFFF);
//#else
                //$$ ctx.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x10FFFFFF);
//#endif
            }

            if (row.expanded) {
                for (int j = 0; j < row.sources.size(); j++) {
                    int subY = rowY + ROW_HEIGHT + j * ROW_HEIGHT;
                    if (mouseX >= 10
                            && mouseX <= listRight
                            && mouseY >= subY
                            && mouseY < subY + ROW_HEIGHT) {
//#if MC >= 12001 && MC < 260102
                        drawContext.fill(10, subY, listRight, subY + ROW_HEIGHT, 0x30FFFFFF);
//#elseif MC < 12001
                        //$$ GuiComponent.fill(
                                //$$ matrices, 10, subY, listRight, subY + ROW_HEIGHT, 0x30FFFFFF);
//#else
                        //$$ ctx.fill(10, subY, listRight, subY + ROW_HEIGHT, 0x30FFFFFF);
//#endif
                    }
                }
            }

            cumulativeY += rowH;
            count++;
        }

//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);

//#elseif MC < 12001
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//$$
        //$$ RenderSystem.setShaderTexture(0, SEARCH_ICON);
        //$$ GuiComponent.blit(matrices, 10, 33, 0.0f, 0.0f, 14, 14, 14, 14);
//#endif
//#if MC >= 12101 && MC < 260102
        // 搜索图标（左置，不遮挡物品文字）
//#endif
//#if MC >= 12106 && MC < 260102
        drawContext.blit(
                RenderPipelines.GUI_TEXTURED, SEARCH_ICON, 10, 33, 0.0f, 0.0f, 14, 14, 14, 14);
//#elseif MC >= 12001 && MC < 12104
        //$$ drawContext.blit(SEARCH_ICON, 10, 33, 0.0f, 0.0f, 14, 14, 14, 14);
//#elseif MC == 12104
        //$$ drawContext.blit(RenderType::guiTextured, SEARCH_ICON, 10, 33, 0.0f, 0.0f, 14, 14, 14, 14);
//#endif
//#if MC < 260102

//#elseif MC >= 260102 && MC < 260400
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#else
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

        cumulativeY = LIST_TOP;
        count = 0;
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);

        for (int i = scrollOffset; i < maxIdx; i++) {
            IgnoredRow row = display.get(i);
            int rowY = cumulativeY;

//#if MC == 11701
            //$$ MaterialDetailScreen.drawVanillaItemIcon(row.itemStack, 15, rowY + 2);
//#elseif MC == 11904
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
                    //$$ .renderAndDecorateFakeItem(matrices, row.itemStack, 15, rowY + 2);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.renderItem(row.itemStack, 15, rowY + 2);
            drawContext.drawString(this.font, row.name, 35, rowY + 5, 0xFFFFFFFF);
            drawContext.drawString(
                    this.font, String.valueOf(row.totalCount), 200, rowY + 5, 0xFFFFFFFF);
//#elseif MC < 12001
            //$$ this.font.drawShadow(matrices, row.name, 35, rowY + 5, 0xFFFFFFFF);
            //$$ this.font.drawShadow(
                    //$$ matrices, String.valueOf(row.totalCount), 200, rowY + 5, 0xFFFFFFFF);
//#endif
//#if MC < 260102

//#endif
//#if MC >= 12101 && MC < 260102
            // 展开/折叠图标（居中于普通非子项"取消忽略"按钮的中线）
//#elseif MC >= 260102
            //$$ ctx.renderItem(row.itemStack, 15, rowY + 2);
            //$$ ctx.drawString(this.font, row.name, 35, rowY + 5, 0xFFFFFFFF);
            //$$ ctx.drawString(this.font, String.valueOf(row.totalCount), 200, rowY + 5, 0xFFFFFFFF);
//$$
//#endif
            if (row.sources.size() > 1) {
//#if MC < 12101
//$$
//#endif
//#if MC >= 12101 && MC < 260102
                // 非子项按钮: btnX = this.width - 120, width = 100, 中线 = this.width - 70
                int expandX = this.width - 70 - EXPAND_ICON_SIZE / 2; // = this.width - 78
//#else
                //$$ int expandX = this.width - 70 - EXPAND_ICON_SIZE / 2;
//#endif
                boolean expHovered =
                        mouseX >= expandX
                                && mouseX <= expandX + EXPAND_ICON_SIZE
                                && mouseY >= rowY
                                && mouseY < rowY + ROW_HEIGHT;
//#if MC < 12111
                ResourceLocation expIcon =
//#else
                //$$ Identifier expIcon =
//#endif
                        row.expanded
                                ? (expHovered ? COLLAPSE_HOVERED : COLLAPSE_NORMAL)
                                : (expHovered ? EXPAND_HOVERED : EXPAND_NORMAL);
//#if MC >= 12001 && MC < 260102
                drawContext.blit(
//#elseif MC < 12001
                //$$ RenderSystem.setShaderTexture(0, expIcon);
                //$$ GuiComponent.blit(
                        //$$ matrices,
//#endif
//#if MC >= 12106 && MC < 260102
                        RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                        //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                        expIcon,
//#endif
//#if MC < 260102
                        expandX,
                        rowY + 2,
                        0.0f,
                        0.0f,
                        EXPAND_ICON_SIZE,
                        EXPAND_ICON_SIZE,
                        EXPAND_ICON_SIZE,
                        EXPAND_ICON_SIZE);
//#else
                //$$ drawTextureIcon(
                        //$$ ctx, expIcon, expandX, rowY + 2, EXPAND_ICON_SIZE, EXPAND_ICON_SIZE);
//#endif
            }

            if (row.expanded) {
                for (int j = 0; j < row.sources.size(); j++) {
                    SourceEntry src = row.sources.get(j);
                    int subY = rowY + ROW_HEIGHT + j * ROW_HEIGHT;
//#if MC >= 12001 && MC < 260102
                    drawContext.fill(
//#elseif MC < 12001
                    //$$ GuiComponent.fill(
                            //$$ matrices,
//#else
                    //$$ ctx.fill(
//#endif
                            10,
                            subY,
                            listRight,
                            subY + ROW_HEIGHT,
                            (j % 2 == 0) ? 0x18FFFFFF : 0x08FFFFFF);
                    ItemStack subIcon =
                            (src.exact && src.exactStack != null)
                                    ? src.exactStack
                                    : new ItemStack(src.item);
//#if MC >= 12001 && MC < 260102
                    drawContext.renderItem(subIcon, 30, subY + 2);
//#elseif MC == 11701
                    //$$ MaterialDetailScreen.drawVanillaItemIcon(subIcon, 30, subY + 2);
//#elseif MC == 11904
                    //$$ Minecraft.getInstance()
                            //$$ .getItemRenderer()
                            //$$ .renderAndDecorateFakeItem(matrices, subIcon, 30, subY + 2);
//#endif
//#if MC >= 12104 && MC < 260102
                    String subLabel = src.exact ? src.key : src.item.getName().getString();
//#elseif MC < 12104
                    //$$ String subLabel = src.exact ? src.key : src.item.getDescription().getString();
//#else
                    //$$ ctx.renderItem(subIcon, 30, subY + 2);
                    //$$ String subLabel =
                            //$$ src.exact
                                    //$$ ? src.key
                                    //$$ : src.item.getName(new ItemStack(src.item)).getString();
//#endif
                    String subText =
                            " - " + subLabel + " " + src.count + "  (" + src.listName + ")";
//#if MC >= 12001 && MC < 260102
                    drawContext.drawString(this.font, subText, 48, subY + 5, 0xCCCCCCCC);
//#elseif MC < 12001
                    //$$ this.font.drawShadow(matrices, subText, 48, subY + 5, 0xCCCCCCCC);
//#endif
//#if MC < 260102

//#else
                    //$$ ctx.drawString(this.font, subText, 48, subY + 5, 0xCCCCCCCC);
//#endif
                    if (mouseX >= 10
                            && mouseX <= listRight
                            && mouseY >= subY
                            && mouseY < subY + ROW_HEIGHT) {
                        hoveredSubCount = src.count;
                    }
                }
            }

            cumulativeY += row.getRowHeight();
            count++;
            if (count >= visibleRows) break;
        }

        if (hoveredRow >= 0 && hoveredRow < display.size()) {
            IgnoredRow row = display.get(hoveredRow);
//#if MC < 12001
            //$$ this.renderTooltip(
                    //$$ matrices,
//#endif
//#if MC >= 12106 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ new TextComponent(formatCountTooltip(row.totalCount)),
//#elseif MC >= 12001 && MC < 12106
            //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                    this.font,
//#endif
//#if MC >= 11904 && MC < 260102
                    Component.literal(formatCountTooltip(row.totalCount)),
//#endif
//#if MC < 260102
                    mouseX,
                    mouseY);
//#else
            //$$ String tip1 = formatCountTooltip(row.totalCount);
            //$$ int tipW1 = this.font.width(tip1) + 8;
            //$$ int tipX1 = mouseX + 12;
            //$$ int tipY1 = mouseY - 20;
            //$$ if (tipX1 + tipW1 > this.width) tipX1 = this.width - tipW1 - 4;
            //$$ if (tipY1 < 4) tipY1 = mouseY + 16;
            //$$ ctx.fill(tipX1, tipY1, tipX1 + tipW1, tipY1 + 16, 0xCC000000);
            //$$ ctx.fill(tipX1 + 1, tipY1 + 1, tipX1 + tipW1 - 1, tipY1 + 15, 0xCC333333);
            //$$ ctx.drawString(this.font, tip1, tipX1 + 4, tipY1 + 4, 0xFFFFFFFF);
//#endif
        }

        if (hoveredSubCount >= 0) {
//#if MC < 12001
            //$$ this.renderTooltip(
                    //$$ matrices,
//#endif
//#if MC >= 12106 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ new TextComponent(formatCountTooltip(hoveredSubCount)),
//#elseif MC >= 12001 && MC < 12106
            //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                    this.font,
//#endif
//#if MC >= 11904 && MC < 260102
                    Component.literal(formatCountTooltip(hoveredSubCount)),
//#endif
//#if MC < 260102
                    mouseX,
                    mouseY);
//#else
            //$$ String tip2 = formatCountTooltip(hoveredSubCount);
            //$$ int tipW2 = this.font.width(tip2) + 8;
            //$$ int tipX2 = mouseX + 12;
            //$$ int tipY2 = mouseY - 20;
            //$$ if (tipX2 + tipW2 > this.width) tipX2 = this.width - tipW2 - 4;
            //$$ if (tipY2 < 4) tipY2 = mouseY + 16;
            //$$ ctx.fill(tipX2, tipY2, tipX2 + tipW2, tipY2 + 16, 0xCC000000);
            //$$ ctx.fill(tipX2 + 1, tipY2 + 1, tipX2 + tipW2 - 1, tipY2 + 15, 0xCC333333);
            //$$ ctx.drawString(this.font, tip2, tipX2 + 4, tipY2 + 4, 0xFFFFFFFF);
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
//#endif
//#if MC < 260102
        }
    }

    @Override
//#endif
//#if MC == 12110 || MC == 12111
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
        //$$ if (mouseButton == 0) {
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//$$
        //$$ if (button == 0) {
//#else
            //$$ ctx.drawCenteredString(this.font, scrollInfo, this.width / 2, scrollInfoY, 0xFFFFFFFF);
        //$$ }
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ if (super.onMouseClicked(event, isDrag)) return true;
//#endif
//#if MC >= 12110
        if (isDrag) return false;
//#endif
//#if MC == 12110 || MC == 12111
        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
        if (click.button() == 0) {
//#elseif MC >= 260102
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0) {
//#elseif MC >= 260300
        //$$ if (event.button() == 1) { // 26.3 SDL：左键=1
//#endif
            List<IgnoredRow> display = getSortedRows();
            int cumulativeY = LIST_TOP;
            int count = 0;
//#if MC >= 12101 && MC < 260102
            int expandX = this.width - 70 - EXPAND_ICON_SIZE / 2; // = this.width - 78
//#elseif MC >= 260102
            //$$ int expandX = this.width - 70 - EXPAND_ICON_SIZE / 2;
//#endif

            if (mouseX >= 10 && mouseX <= 24 && mouseY >= 30 && mouseY <= 46) {
                searchActive = !searchActive;
//#if MC != 11701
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
                    Comparator<IgnoredRow> cmp =
                            (newMode == SortMode.NAME_ASC)
                                    ? Comparator.comparing(
                                            (IgnoredRow r) -> r.name, String.CASE_INSENSITIVE_ORDER)
                                    : Comparator.comparing(
                                                    (IgnoredRow r) -> r.name,
                                                    String.CASE_INSENSITIVE_ORDER)
                                            .reversed();
                    rows.sort(cmp);
                }
                scrollOffset = 0;
                initGui();
                return true;
            }

            int totalHeaderX = 200;
            if (mouseY >= 30
                    && mouseY <= 46
                    && mouseX >= totalHeaderX - 10
                    && mouseX <= totalHeaderX + 50) {
                SortMode newMode =
                        (sortMode == SortMode.TOTAL_DESC)
                                ? SortMode.TOTAL_ASC
                                : (sortMode == SortMode.TOTAL_ASC)
                                        ? SortMode.NONE
                                        : SortMode.TOTAL_DESC;
                sortMode = newMode;
                if (newMode != SortMode.NONE) {
                    Comparator<IgnoredRow> cmp =
                            (newMode == SortMode.TOTAL_DESC)
                                    ? Comparator.comparingInt((IgnoredRow r) -> r.totalCount)
                                            .reversed()
                                    : Comparator.comparingInt(r -> r.totalCount);
                    rows.sort(cmp);
                }
                scrollOffset = 0;
                initGui();
                return true;
            }

            for (int i = scrollOffset; i < display.size() && count < visibleRows; i++) {
                IgnoredRow row = display.get(i);
                int rowY = cumulativeY;
//#if MC < 12101
                //$$ int expandX = this.width - 70 - EXPAND_ICON_SIZE / 2;
//#endif
                if (row.sources.size() > 1
                        && mouseX >= expandX
                        && mouseX <= expandX + EXPAND_ICON_SIZE
                        && mouseY >= rowY
                        && mouseY < rowY + ROW_HEIGHT) {
                    row.expanded = !row.expanded;
                    initGui();
                    return true;
                }
                cumulativeY += row.getRowHeight();
                count++;
            }
//#if MC < 260102

//#endif
            if (Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
                List<IgnoredRow> dragDisplay = getSortedRows();
//#if MC >= 12101
                int row = getRowAtY(mouseY, dragDisplay);
//#else
                //$$ int row = getRowAtY((int) mouseY, dragDisplay);
//#endif
                if (row >= 0
                        && row < dragDisplay.size()
                        && mouseX >= 10
                        && mouseX < this.width - 80) {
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

    private int getRowAtY(int mouseY, List<IgnoredRow> display) {
        if (mouseY < LIST_TOP) return -1;
        int cumulativeY = LIST_TOP;
        int count = 0;
        for (int i = scrollOffset; i < display.size() && count < visibleRows; i++) {
            int rowH = display.get(i).getRowHeight();
            if (mouseY >= cumulativeY && mouseY < cumulativeY + rowH) return i;
            cumulativeY += rowH;
            count++;
        }
        return -1;
    }

    @Override
//#if MC < 12110
    //$$ public boolean mouseDragged(
//#endif
//#if MC == 12110 || MC == 12111
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        int mouseY = (int) click.y();
        int button = click.button();
//#elseif MC < 12101
            //$$ double mouseX, double mouseY, int mouseButton, double deltaX, double deltaY) {
        //$$ mouseY = (int) mouseY;
        //$$ int button = mouseButton;
//#elseif MC >= 12101 && MC < 12110
            //$$ double mouseX, double mouseY, int button, double deltaX, double deltaY) {
//$$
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
            List<IgnoredRow> display = getSortedRows();
//#if MC >= 12110
            int currentRow = getRowAtY(mouseY, display);
//#else
            //$$ int currentRow = getRowAtY((int) mouseY, display);
//#endif
            if (currentRow >= 0
                    && currentRow < display.size()
                    && currentRow != draggedRow
                    && Math.abs(mouseY - dragStartY) > 5) {
                isDragging = true;
                IgnoredRow draggedItem = display.get(draggedRow);
                IgnoredRow targetItem = display.get(currentRow);
                int actualDraggedIdx = rows.indexOf(draggedItem);
                int actualTargetIdx = rows.indexOf(targetItem);
                if (actualDraggedIdx >= 0 && actualTargetIdx >= 0) {
                    Collections.swap(rows, actualDraggedIdx, actualTargetIdx);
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
//#if MC == 12110 || MC == 12111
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
//#if MC == 12110 || MC == 12111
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
//#if MC >= 12101
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
//#else
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount);
//#endif
            scrollOffset =
                    Math.min(scrollOffset, Math.max(0, getSortedRows().size() - visibleRows));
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
//#if MC == 12110 || MC == 12111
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
//#if MC == 12110 || MC == 12111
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
//#if MC == 12110 || MC == 12111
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
//#if MC == 12110 || MC == 12111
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
//#if MC == 12110 || MC == 12111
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
