package com.litematlist.gui.stocking;

import com.litematlist.config.Configs;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.gui.RenameScreen;
import com.litematlist.stocking.ChestTrackerBridge;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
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
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif
import fi.dy.masa.malilib.util.InfoUtils;

import net.minecraft.client.Minecraft;
//#if MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#endif
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//#endif
//#if MC == 12104
//$$ import net.minecraft.client.renderer.RenderType;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC == 260400
//$$ import net.minecraft.client.gui.GuiPipeline;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.gui.render.TextureSetup;
//#endif
//#if MC >= 12110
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
import net.minecraft.network.chat.Component;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif

//#if MC >= 260102
//$$ import org.apache.commons.lang3.tuple.Pair;
//$$ import org.joml.Matrix3x2f;
//$$
//#endif
import java.util.List;

/**
 * 备货区域界面：每一条是一个投影选区解析出的备货区域。
 */
public class StockingAreaScreen extends GuiBase {

    private static final int ROW_HEIGHT = 22;
    private static final int LIST_TOP = 50;
    private static final int PIN_ICON_X = 10;
    private static final int PIN_ICON_SIZE = 16;
    private static final int PIN_ICON_Y_OFFSET = 3;

//#if MC < 12111
    private static final ResourceLocation PIN_EMPTY =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/pin/empty.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/pin/empty.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/pin/empty.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation PIN_FAVORITE =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/pin/favorite.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/pin/favorite.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/pin/favorite.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation PIN_HOVERED_EMPTY =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/pin/hovered_empty.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/pin/hovered_empty.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/pin/hovered_empty.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation PIN_HOVERED_FAVORITE =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/pin/hovered_favorite.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/pin/hovered_favorite.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/pin/hovered_favorite.png");
//#else
    //$$ private static final Identifier PIN_EMPTY =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/empty.png");
    //$$ private static final Identifier PIN_FAVORITE =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/favorite.png");
    //$$ private static final Identifier PIN_HOVERED_EMPTY =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_empty.png");
    //$$ private static final Identifier PIN_HOVERED_FAVORITE =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_favorite.png");
//#endif

    private final GuiBase parent;
    private int scrollOffset = 0;
    private int visibleRows;
    private String status = "";
    private long statusTime = 0L;

    private int syncBtnX, syncBtnY, syncBtnW, syncBtnH;
    private int bagBtnX, bagBtnY, bagBtnW, bagBtnH;

    private int draggedIndex = -1;
    private int dragStartY = 0;
    private boolean isDragging = false;

    public StockingAreaScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.stocking_area");
    }

    private void setStatus(String text) {
        this.status = text == null ? "" : text;
        this.statusTime = System.currentTimeMillis();
    }

    @Override
    public void initGui() {
        super.initGui();
        // 未安装箱子追踪时，进入界面即提示同步按钮不可用的原因
        if (!ChestTrackerBridge.isAvailable() && this.status.isEmpty()) {
            setStatus(I18n.tr("litematlist.tooltip.stocking_requires_chesttracker"));
        }
        this.visibleRows = Math.max(1, (this.height - 110) / ROW_HEIGHT);

        String syncLabel = I18n.tr("litematlist.button.sync_selection");
        int syncW = this.font.width(syncLabel) + 16;
        this.syncBtnX = 14;
        this.syncBtnY = 20;
        this.syncBtnW = syncW;
        this.syncBtnH = 20;
        ButtonGeneric syncBtn =
                new ButtonGeneric(this.syncBtnX, this.syncBtnY, syncW, 20, syncLabel);
        syncBtn.setRenderDefaultBackground(true);
        // 未安装箱子追踪时禁用同步选区（背包缓存不受影响）
        syncBtn.setEnabled(ChestTrackerBridge.isAvailable());
        this.addButton(
                syncBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            StockingManager.SyncResult result =
                                    StockingManager.syncCurrentSelection();
                            if (result.success()) {
                                setStatus(
                                        I18n.tr(
                                                "litematlist.message.stocking_sync_success",
                                                result.containerCount(),
                                                result.itemKinds()));

                            } else {
                                setStatus(I18n.tr(result.messageKey()));
                            }
                            initGui();
                        });

        // 「缓存目前背包数据」：把当前背包快照成一条备货区域
        String bagLabel = I18n.tr("litematlist.button.cache_backpack");
        int bagW = this.font.width(bagLabel) + 16;
        this.bagBtnX = this.syncBtnX + this.syncBtnW + 6;
        this.bagBtnY = this.syncBtnY;
        this.bagBtnW = bagW;
        this.bagBtnH = this.syncBtnH;
        ButtonGeneric bagBtn =
                new ButtonGeneric(this.bagBtnX, this.bagBtnY, bagW, this.bagBtnH, bagLabel);
        bagBtn.setRenderDefaultBackground(true);
        this.addButton(
                bagBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            StockingManager.SyncResult result =
                                    StockingManager.cachePlayerInventory();
                            if (result.success()) {
                                setStatus(
                                        I18n.tr(
                                                "litematlist.message.stocking_backpack_success",
                                                result.containerCount(),
                                                result.itemKinds()));

                            } else {
                                setStatus(I18n.tr(result.messageKey()));
                            }
                            initGui();
                        });

        ButtonGeneric backBtn =
                new ButtonGeneric(
                        this.width / 2 - 60,
                        this.height - 38,
                        120,
                        20,
                        I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif

        // 右上角「缓存配置」：设置箱子追踪的容器缓存有效时间
        String cacheLabel = I18n.tr("litematlist.button.cache_config");
        int cacheW = this.font.width(cacheLabel) + 16;
        int cacheX = this.width - cacheW - 14;
        ButtonGeneric cacheBtn = new ButtonGeneric(cacheX, 20, cacheW, 20, cacheLabel);
        cacheBtn.setRenderDefaultBackground(true);
        this.addButton(
                cacheBtn,
                (IButtonActionListener)
                        (b, mb) ->
                                Minecraft.getInstance()
//#if MC < 260102
                                        .setScreen(new ChestCacheConfigScreen(this)));
//#else
                                        //$$ .setScreenAndShow(new ChestCacheConfigScreen(this)));
//#endif

        addRowButtons();
    }

    private void addRowButtons() {
        List<StockingRegion> regions = StockingManager.REGIONS;
        int maxIdx = Math.min(regions.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            StockingRegion region = regions.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            String removeLabel = I18n.tr("litematlist.button.remove");
            int removeW = Math.max(50, this.font.width(removeLabel) + 12);
            int removeX = this.width - 12 - removeW;
            ButtonGeneric removeBtn =
                    new ButtonGeneric(removeX, rowY + 1, removeW, 20, removeLabel);
            removeBtn.setRenderDefaultBackground(true);
            this.addButton(
                    removeBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                StockingManager.remove(region);
                                initGui();
                            });

            String settingsLabel = I18n.tr("litematlist.button.settings");
            int settingsW = 46;
            int settingsX = removeX - 4 - settingsW;
            ButtonGeneric settingsBtn =
                    new ButtonGeneric(settingsX, rowY + 1, settingsW, 20, settingsLabel);
            settingsBtn.setRenderDefaultBackground(true);
            this.addButton(
                    settingsBtn,
                    (IButtonActionListener)
                            (b, mb) ->
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(new StockingConfigScreen(this, region)));
//#else
                                            //$$ .setScreenAndShow(
                                                    //$$ new StockingConfigScreen(this, region)));
//#endif

            String viewLabel = I18n.tr("litematlist.button.view_material_list");
            int viewW = this.font.width(viewLabel) + 12;
            int viewX = settingsX - 4 - viewW;
            ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewW, 20, viewLabel);
            viewBtn.setRenderDefaultBackground(true);
            this.addButton(
                    viewBtn,
                    (IButtonActionListener)
                            (b, mb) -> StockingManager.openMaterialList(this, region));

            String renameLabel = I18n.tr("litematlist.button.rename");
            int renameW = Math.max(50, this.font.width(renameLabel) + 12);
            int renameX = viewX - 4 - renameW;
            ButtonGeneric renameBtn =
                    new ButtonGeneric(renameX, rowY + 1, renameW, 20, renameLabel);
            renameBtn.setRenderDefaultBackground(true);
            this.addButton(
                    renameBtn,
                    (IButtonActionListener)
                            (b, mb) ->
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new RenameScreen(
                                                            this,
                                                            region.name,
                                                            newName -> {
                                                                region.name = newName;
                                                                StockingManager.save();
                                                                InfoUtils.showGuiOrInGameMessage(
                                                                        Message.MessageType.SUCCESS,
                                                                        I18n.tr(
                                                                                "litematlist.message.stocking_renamed",
                                                                                newName));
                                                            })));

            boolean bound = region.isBound();
            String bindLabel =
                    bound
                            ? I18n.tr("litematlist.button.cancel_stocking")
                            : I18n.tr("litematlist.button.add_to_list");
            int bindW = Math.max(90, this.font.width(bindLabel) + 12);
            int bindX = renameX - 4 - bindW;
            ButtonGeneric bindBtn = new ButtonGeneric(bindX, rowY + 1, bindW, 20, bindLabel);
            bindBtn.setRenderDefaultBackground(true);
            this.addButton(
                    bindBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                if (bound) {
                                    StockingManager.unbind(region);
                                    setStatus(
                                            I18n.tr(
                                                    "litematlist.message.stocking_unbound",
                                                    region.name));
                                    initGui();
                                } else {
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new StockingTargetSelectScreen(this, region));
                                }
                            });
        }
    }

    @Override
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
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

        List<StockingRegion> regions = StockingManager.REGIONS;
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
//#if MC >= 12001 && MC < 260102
        drawContext.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#else
        //$$ ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#endif

        int maxIdx = Math.min(regions.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            StockingRegion region = regions.get(i);
            boolean existingUploaded = region.id.equals(MaterialDataStore.existingUploadedRegionId);
            int color =
                    existingUploaded
                            ? 0xFF3E7D3E
                            : (region.isBound()
                                    ? 0x3033AA55
                                    : (((i - scrollOffset) % 2 == 0) ? 0x20FFFFFF : 0x10FFFFFF));
//#if MC >= 12001 && MC < 260102
            drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
//#elseif MC < 12001
            //$$ GuiComponent.fill(matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
//#else
            //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
//#endif
            if (!existingUploaded
                    && mouseX >= 10
                    && mouseX <= this.width - 10
                    && mouseY >= rowY
                    && mouseY < rowY + ROW_HEIGHT) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x30FFFFFF);
            }
        }

        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x30FFFFFF);
            //$$ }
        //$$ }
//$$
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#else
                //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x30FFFFFF);
            //$$ }
        //$$ }
//$$
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ super.extractRenderState(gfx);
//#endif

        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            StockingRegion region = regions.get(i);

            int removeW = Math.max(50, this.font.width(I18n.tr("litematlist.button.remove")) + 12);
            int removeX = this.width - 12 - removeW;
            int settingsX = removeX - 4 - 46;
            int viewW = this.font.width(I18n.tr("litematlist.button.view_material_list")) + 12;
            int viewX = settingsX - 4 - viewW;
            int renameW = Math.max(50, this.font.width(I18n.tr("litematlist.button.rename")) + 12);
            int renameX = viewX - 4 - renameW;
            String bindLabel =
                    region.isBound()
                            ? I18n.tr("litematlist.button.cancel_stocking")
                            : I18n.tr("litematlist.button.add_to_list");
            int bindW = Math.max(90, this.font.width(bindLabel) + 12);
            int bindX = renameX - 4 - bindW;

            // 置顶星星（仅在允许手动修改顺序时显示）
            int nameX = 14;
            if (Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
                nameX = 34;
                int pinX = PIN_ICON_X;
                int pinY = rowY + PIN_ICON_Y_OFFSET;
                boolean pinHovered =
                        mouseX >= pinX
                                && mouseX <= pinX + PIN_ICON_SIZE
                                && mouseY >= pinY
                                && mouseY <= pinY + PIN_ICON_SIZE;
//#if MC < 12111
                ResourceLocation texture;
//#else
                //$$ Identifier texture;
//#endif
                if (region.pinned) {
                    texture = pinHovered ? PIN_HOVERED_FAVORITE : PIN_FAVORITE;
                } else {
                    texture = pinHovered ? PIN_HOVERED_EMPTY : PIN_EMPTY;
                }
//#if MC >= 12001 && MC < 260102
                drawContext.blit(
//#elseif MC < 12001
                //$$ RenderSystem.setShaderTexture(0, texture);
                //$$ GuiComponent.blit(
                        //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                        RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                        //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                        texture,
//#endif
//#if MC < 260102
                        pinX,
                        pinY,
                        0.0f,
                        0.0f,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE);
//#else
                //$$ drawTextureIcon(ctx, texture, pinX, pinY, PIN_ICON_SIZE, PIN_ICON_SIZE);
//#endif
            }

            String suffix = region.isBound() ? "→" + StockingManager.targetDisplay(region) : "";
            int availableWidth = Math.max(20, bindX - nameX - 4);
            int suffixWidth = this.font.width(suffix);
            if (suffixWidth > availableWidth - 20) {
                suffix = this.font.plainSubstrByWidth(suffix, Math.max(10, availableWidth - 20));
                suffixWidth = this.font.width(suffix);
            }
            int nameWidth = Math.max(8, availableWidth - suffixWidth);
            String namePart = this.font.plainSubstrByWidth(region.name, nameWidth);
            if (this.font.width(region.name) > nameWidth) {
                namePart =
                        this.font.plainSubstrByWidth(
                                        region.name,
                                        Math.max(8, nameWidth - this.font.width("...")))
                                + "...";
            }
            String label = namePart + suffix;
            boolean existingUploadedRow =
                    region.id.equals(MaterialDataStore.existingUploadedRegionId);
            int textColor =
                    existingUploadedRow ? 0xFFFFFFFF : (region.isBound() ? 0xFFB8FFB8 : 0xFFFFFFFF);
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, label, nameX, rowY + 7, textColor);
//#elseif MC < 12001
            //$$ this.font.drawShadow(matrices, label, nameX, rowY + 7, textColor);
//#else
            //$$ ctx.drawString(this.font, label, nameX, rowY + 7, textColor);
//#endif

            if (mouseX >= nameX && mouseX < bindX && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
//#if MC >= 12108 && MC < 260102
                drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                //$$ this.renderTooltip(matrices, new TextComponent(region.name), mouseX, mouseY);
//#elseif MC == 11904
                //$$ this.renderTooltip(matrices, Component.literal(region.name), mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
                //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                        this.font, Component.literal(region.name), mouseX, mouseY);
//#elseif MC >= 260102
                //$$ ctx.renderTooltip(this.font, Component.literal(region.name), mouseX, mouseY);
//#endif
            }
        }

        // 同步按钮悬停提示（未安装箱子追踪时提示原因）
        if (mouseX >= this.syncBtnX
                && mouseX <= this.syncBtnX + this.syncBtnW
                && mouseY >= this.syncBtnY
                && mouseY <= this.syncBtnY + this.syncBtnH) {
            String syncTip =
                    ChestTrackerBridge.isAvailable()
                            ? I18n.tr("litematlist.tooltip.sync_stocking_selection")
                            : I18n.tr("litematlist.tooltip.stocking_requires_chesttracker");
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
                    this.font, Component.literal(syncTip), mouseX, mouseY);
//#elseif MC == 11701
            //$$ this.renderTooltip(matrices, new TextComponent(syncTip), mouseX, mouseY);
//#elseif MC == 11904
            //$$ this.renderTooltip(matrices, Component.literal(syncTip), mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(this.font, Component.literal(syncTip), mouseX, mouseY);
//#else
            //$$ ctx.renderTooltip(this.font, Component.literal(syncTip), mouseX, mouseY);
//#endif
        }

        if (mouseX >= this.bagBtnX
                && mouseX <= this.bagBtnX + this.bagBtnW
                && mouseY >= this.bagBtnY
                && mouseY <= this.bagBtnY + this.bagBtnH) {
//#if MC < 12001
            //$$ this.renderTooltip(
                    //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ new TextComponent(I18n.tr("litematlist.tooltip.cache_backpack")),
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(
//#elseif MC >= 260102
            //$$ ctx.renderTooltip(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
//#if MC >= 11904
                    Component.literal(I18n.tr("litematlist.tooltip.cache_backpack")),
//#endif
                    mouseX,
                    mouseY);
        }

        if (regions.isEmpty()) {
//#if MC < 260102
            String emptyText = I18n.tr("litematlist.message.stocking_empty");
//#endif
//#if MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ emptyText,
                    //$$ this.width / 2 - this.font.width(emptyText) / 2,
//#elseif MC >= 260102
            //$$ ctx.drawCenteredString(
                    //$$ this.font,
                    //$$ I18n.tr("litematlist.message.stocking_empty"),
                    //$$ this.width / 2,
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
                    this.font, emptyText, this.width / 2, LIST_TOP + 20, 0xFFAAAAAA);
//#else
                    //$$ LIST_TOP + 20,
                    //$$ 0xFFAAAAAA);
//#endif
        }

        if (!status.isEmpty() && System.currentTimeMillis() - statusTime < 8000L) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
                    this.font, status, this.width / 2, this.height - 54, 0xFFFFDD55);
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ status,
                    //$$ this.width / 2 - this.font.width(status) / 2,
                    //$$ this.height - 54,
                    //$$ 0xFFFFDD55);
//#endif
//#if MC < 260102
        }
    }

    @Override
//#endif
//#if MC < 12101
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
//#elseif MC >= 260102
            //$$ ctx.drawCenteredString(this.font, status, this.width / 2, this.height - 54, 0xFFFFDD55);
        //$$ }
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
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#endif
        List<StockingRegion> regions = StockingManager.REGIONS;
        if (!regions.isEmpty()
                && mouseX >= 8
                && mouseX <= this.width - 8
                && mouseY >= LIST_TOP - 2
                && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT + 2) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, regions.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
//#if MC >= 12101
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#else
        //$$ return super.mouseScrolled(mouseX, mouseY, verticalAmount);
//#endif
    }

    private int getRowAtY(int mouseY) {
        if (mouseY < LIST_TOP) return -1;
        int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
        return row < StockingManager.REGIONS.size() ? row : -1;
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean doubled) {
        if (super.onMouseClicked(click, doubled)) return true;
        int mouseXPos = (int) click.x();
        int mouseYPos = (int) click.y();
        int buttonNr = click.button();
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
        //$$ int mouseXPos = (int) mouseX;
        //$$ int mouseYPos = (int) mouseY;
        //$$ int buttonNr = mouseButton;
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
        //$$ int mouseXPos = mouseX;
        //$$ int mouseYPos = mouseY;
        //$$ int buttonNr = button;
//#endif
//#if MC < 260102

        if (buttonNr == 0 && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
            int row = getRowAtY(mouseYPos);
//#else
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean doubled) {
        //$$ if (super.onMouseClicked(event, doubled)) return true;
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
        //$$ int button = event.button();
//$$
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (button == 0 && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
//#elseif MC >= 260300
        //$$ if (button == 1
                //$$ && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) { // 26.3 SDL：左键=1
//#endif
//#if MC >= 260102
            //$$ int row = getRowAtY(mouseY);
//#endif
            if (row >= 0 && row < StockingManager.REGIONS.size()) {
//#if MC < 260102
                if (mouseXPos >= PIN_ICON_X && mouseXPos <= PIN_ICON_X + PIN_ICON_SIZE) {
//#else
                //$$ if (mouseX >= PIN_ICON_X && mouseX <= PIN_ICON_X + PIN_ICON_SIZE) {
//#endif
                    StockingManager.togglePin(StockingManager.REGIONS.get(row));
                    initGui();
                    return true;
                }
//#if MC < 260102
                if (mouseXPos >= 34 && mouseXPos < this.width - 260) {
//#else
                //$$ if (mouseX >= 34 && mouseX < this.width - 260) {
//#endif
                    draggedIndex = row;
//#if MC < 260102
                    dragStartY = mouseYPos;
//#else
                    //$$ dragStartY = mouseY;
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
//#if MC < 12101
            //$$ double mouseX, double mouseY, int mouseButton, double deltaX, double deltaY) {
//#elseif MC >= 12101 && MC < 12110
            //$$ double mouseX, double mouseY, int button, double deltaX, double deltaY) {
//#endif
//#if MC < 12110
        //$$ int mouseYPos = (int) mouseY;
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        int mouseYPos = (int) click.y();
        int buttonNr = click.button();
//#elseif MC < 12101
        //$$ int buttonNr = mouseButton;
//#elseif MC >= 12101 && MC < 12110
        //$$ int buttonNr = button;
//#endif
//#if MC < 260102
        if (draggedIndex >= 0 && buttonNr == 0) {
            int currentRow = getRowAtY(mouseYPos);
//#else
    //$$ public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        //$$ int mouseY = (int) event.y();
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (draggedIndex >= 0 && event.button() == 0) {
//#elseif MC >= 260300
        //$$ if (draggedIndex >= 0 && event.button() == 1) { // 26.3 SDL：左键=1
//#endif
//#if MC >= 260102
            //$$ int currentRow = getRowAtY(mouseY);
//#endif
            if (currentRow >= 0
                    && currentRow < StockingManager.REGIONS.size()
                    && currentRow != draggedIndex
//#if MC < 260102
                    && Math.abs(mouseYPos - dragStartY) > 5) {
//#else
                    //$$ && Math.abs(mouseY - dragStartY) > 5) {
//#endif
                StockingRegion dragged = StockingManager.REGIONS.get(draggedIndex);
                StockingRegion target = StockingManager.REGIONS.get(currentRow);
                if (dragged.pinned == target.pinned) {
                    StockingManager.moveRegion(draggedIndex, currentRow);
                    draggedIndex = currentRow;
//#if MC < 260102
                    dragStartY = mouseYPos;
//#else
                    //$$ dragStartY = mouseY;
//#endif
                    isDragging = true;
                    initGui();
                }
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
        if (draggedIndex >= 0) {
            draggedIndex = -1;
            isDragging = false;
            return true;
        }
//#if MC < 12101
        //$$ return super.mouseReleased(mouseX, mouseY, mouseButton);
//#elseif MC >= 12101 && MC < 12110
        //$$ return super.mouseReleased(mouseX, mouseY, button);
//#endif
//#if MC >= 12110 && MC < 260102
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyEvent keyInput) {
        if (keyInput.key() == 256) {
//#elseif MC < 12110
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) {
//#endif
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
        //$$ return super.mouseReleased(event);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
//#endif
//#if MC >= 260102
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
//#else
        //$$ return super.keyPressed(event);
//#endif
    }
}
