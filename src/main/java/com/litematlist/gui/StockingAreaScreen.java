package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import com.litematlist.config.Configs;
import com.litematlist.stocking.ChestTrackerBridge;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.util.InfoUtils;
import net.minecraft.client.MinecraftClient;
//#if MC == 12110 || MC == 12111
import net.minecraft.client.gui.Click;
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gl.RenderPipelines;
//#endif
//#if MC == 12104
//$$import net.minecraft.client.render.RenderLayer;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.input.KeyInput;
//#endif
//#if MC == 11701
//$$import net.minecraft.text.LiteralText;
//#endif
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.gui.DrawableHelper;
//#endif
//#if MC == 11701 || MC == 11904
//$$import com.mojang.blaze3d.systems.RenderSystem;
//#endif
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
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

//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private static final Identifier PIN_EMPTY = Identifier.of("litematlist", "textures/gui/pin/empty.png");
//#elseif MC == 11701
//$$    private static final Identifier PIN_EMPTY = new Identifier("litematlist", "textures/gui/pin/empty.png");
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private static final Identifier PIN_FAVORITE = Identifier.of("litematlist", "textures/gui/pin/favorite.png");
//#elseif MC == 11701
//$$    private static final Identifier PIN_FAVORITE = new Identifier("litematlist", "textures/gui/pin/favorite.png");
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private static final Identifier PIN_HOVERED_EMPTY = Identifier.of("litematlist", "textures/gui/pin/hovered_empty.png");
//#elseif MC == 11701
//$$    private static final Identifier PIN_HOVERED_EMPTY = new Identifier("litematlist", "textures/gui/pin/hovered_empty.png");
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private static final Identifier PIN_HOVERED_FAVORITE = Identifier.of("litematlist", "textures/gui/pin/hovered_favorite.png");
//#elseif MC == 11701
//$$    private static final Identifier PIN_HOVERED_FAVORITE = new Identifier("litematlist", "textures/gui/pin/hovered_favorite.png");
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
        int syncW = this.textRenderer.getWidth(syncLabel) + 16;
        this.syncBtnX = 14;
        this.syncBtnY = 20;
        this.syncBtnW = syncW;
        this.syncBtnH = 20;
        ButtonGeneric syncBtn = new ButtonGeneric(this.syncBtnX, this.syncBtnY, syncW, 20, syncLabel);
        syncBtn.setRenderDefaultBackground(true);
        // 未安装箱子追踪时禁用同步选区（背包缓存不受影响）
        syncBtn.setEnabled(ChestTrackerBridge.isAvailable());
        this.addButton(syncBtn, (IButtonActionListener) (b, mb) -> {
            StockingManager.SyncResult result = StockingManager.syncCurrentSelection();
            if (result.success()) {
                setStatus(I18n.tr("litematlist.message.stocking_sync_success",
                        result.containerCount(), result.itemKinds()));
                LitematListMod.LOGGER.info("[Stocking] 同步成功: {} 个容器, {} 种材料",
                        result.containerCount(), result.itemKinds());
            } else {
                setStatus(I18n.tr(result.messageKey()));
            }
            initGui();
        });

        // 「缓存目前背包数据」：把当前背包快照成一条备货区域
        String bagLabel = I18n.tr("litematlist.button.cache_backpack");
        int bagW = this.textRenderer.getWidth(bagLabel) + 16;
        this.bagBtnX = this.syncBtnX + this.syncBtnW + 6;
        this.bagBtnY = this.syncBtnY;
        this.bagBtnW = bagW;
        this.bagBtnH = this.syncBtnH;
        ButtonGeneric bagBtn = new ButtonGeneric(this.bagBtnX, this.bagBtnY, bagW, this.bagBtnH, bagLabel);
        bagBtn.setRenderDefaultBackground(true);
        this.addButton(bagBtn, (IButtonActionListener) (b, mb) -> {
            StockingManager.SyncResult result = StockingManager.cachePlayerInventory();
            if (result.success()) {
                setStatus(I18n.tr("litematlist.message.stocking_backpack_success",
                        result.containerCount(), result.itemKinds()));
                LitematListMod.LOGGER.info("[Stocking] 背包缓存成功: {} 个槽位, {} 种材料",
                        result.containerCount(), result.itemKinds());
            } else {
                setStatus(I18n.tr(result.messageKey()));
            }
            initGui();
        });

        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 - 60, this.height - 38, 120, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(parent));

        // 右上角「缓存配置」：设置箱子追踪的容器缓存有效时间
        String cacheLabel = I18n.tr("litematlist.button.cache_config");
        int cacheW = this.textRenderer.getWidth(cacheLabel) + 16;
        int cacheX = this.width - cacheW - 14;
        ButtonGeneric cacheBtn = new ButtonGeneric(cacheX, 20, cacheW, 20, cacheLabel);
        cacheBtn.setRenderDefaultBackground(true);
        this.addButton(cacheBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(new ChestCacheConfigScreen(this)));

        addRowButtons();
    }

    private void addRowButtons() {
        List<StockingRegion> regions = StockingManager.REGIONS;
        int maxIdx = Math.min(regions.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            StockingRegion region = regions.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            String removeLabel = I18n.tr("litematlist.button.remove");
            int removeW = Math.max(50, this.textRenderer.getWidth(removeLabel) + 12);
            int removeX = this.width - 12 - removeW;
            ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeW, 20, removeLabel);
            removeBtn.setRenderDefaultBackground(true);
            this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                StockingManager.remove(region);
                initGui();
            });

            String settingsLabel = I18n.tr("litematlist.button.settings");
            int settingsW = 46;
            int settingsX = removeX - 4 - settingsW;
            ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsW, 20, settingsLabel);
            settingsBtn.setRenderDefaultBackground(true);
            this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                    MinecraftClient.getInstance().setScreen(new StockingConfigScreen(this, region)));

            String viewLabel = I18n.tr("litematlist.button.view_material_list");
            int viewW = this.textRenderer.getWidth(viewLabel) + 12;
            int viewX = settingsX - 4 - viewW;
            ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewW, 20, viewLabel);
            viewBtn.setRenderDefaultBackground(true);
            this.addButton(viewBtn, (IButtonActionListener) (b, mb) ->
                    StockingManager.openMaterialList(this, region));

            String renameLabel = I18n.tr("litematlist.button.rename");
            int renameW = Math.max(50, this.textRenderer.getWidth(renameLabel) + 12);
            int renameX = viewX - 4 - renameW;
            ButtonGeneric renameBtn = new ButtonGeneric(renameX, rowY + 1, renameW, 20, renameLabel);
            renameBtn.setRenderDefaultBackground(true);
            this.addButton(renameBtn, (IButtonActionListener) (b, mb) ->
                    MinecraftClient.getInstance().setScreen(new RenameScreen(this, region.name, newName -> {
                        region.name = newName;
                        StockingManager.save();
                        InfoUtils.showGuiOrInGameMessage(Message.MessageType.SUCCESS,
                                I18n.tr("litematlist.message.stocking_renamed", newName));
                    })));

            boolean bound = region.isBound();
            String bindLabel = bound ? I18n.tr("litematlist.button.cancel_stocking")
                    : I18n.tr("litematlist.button.add_to_list");
            int bindW = Math.max(90, this.textRenderer.getWidth(bindLabel) + 12);
            int bindX = renameX - 4 - bindW;
            ButtonGeneric bindBtn = new ButtonGeneric(bindX, rowY + 1, bindW, 20, bindLabel);
            bindBtn.setRenderDefaultBackground(true);
            this.addButton(bindBtn, (IButtonActionListener) (b, mb) -> {
                if (bound) {
                    StockingManager.unbind(region);
                    setStatus(I18n.tr("litematlist.message.stocking_unbound", region.name));
                    initGui();
                } else {
                    MinecraftClient.getInstance().setScreen(new StockingTargetSelectScreen(this, region));
                }
            });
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

        List<StockingRegion> regions = StockingManager.REGIONS;
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#elseif MC == 11701 || MC == 11904
//$$        DrawableHelper.fill(matrices, 8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#endif

        int maxIdx = Math.min(regions.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            StockingRegion region = regions.get(i);
            boolean existingUploaded = region.id.equals(MaterialDataStore.existingUploadedRegionId);
            int color = existingUploaded ? 0xFF3E7D3E
                    : (region.isBound() ? 0x3033AA55 : (((i - scrollOffset) % 2 == 0) ? 0x20FFFFFF : 0x10FFFFFF));
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
//#elseif MC == 11701 || MC == 11904
//$$            DrawableHelper.fill(matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
//#endif
            if (!existingUploaded && mouseX >= 10 && mouseX <= this.width - 10
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x30FFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$                DrawableHelper.fill(matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x30FFFFFF);
//#endif
            }
        }

//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);
//#endif

        // 列表文字画在按钮之上
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            StockingRegion region = regions.get(i);

            int removeW = Math.max(50, this.textRenderer.getWidth(I18n.tr("litematlist.button.remove")) + 12);
            int removeX = this.width - 12 - removeW;
            int settingsX = removeX - 4 - 46;
            int viewW = this.textRenderer.getWidth(I18n.tr("litematlist.button.view_material_list")) + 12;
            int viewX = settingsX - 4 - viewW;
            int renameW = Math.max(50, this.textRenderer.getWidth(I18n.tr("litematlist.button.rename")) + 12);
            int renameX = viewX - 4 - renameW;
            String bindLabel = region.isBound() ? I18n.tr("litematlist.button.cancel_stocking")
                    : I18n.tr("litematlist.button.add_to_list");
            int bindW = Math.max(90, this.textRenderer.getWidth(bindLabel) + 12);
            int bindX = renameX - 4 - bindW;

            // 置顶星星（仅在允许手动修改顺序时显示）
            int nameX = 14;
            if (Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
                nameX = 34;
                int pinX = PIN_ICON_X;
                int pinY = rowY + PIN_ICON_Y_OFFSET;
                boolean pinHovered = mouseX >= pinX && mouseX <= pinX + PIN_ICON_SIZE
                        && mouseY >= pinY && mouseY <= pinY + PIN_ICON_SIZE;
                Identifier texture;
                if (region.pinned) {
                    texture = pinHovered ? PIN_HOVERED_FAVORITE : PIN_FAVORITE;
                } else {
                    texture = pinHovered ? PIN_HOVERED_EMPTY : PIN_EMPTY;
                }
//#if MC == 12108 || MC == 12110 || MC == 12111
                drawContext.drawTexture(RenderPipelines.GUI_TEXTURED, texture, pinX, pinY,
                        0.0f, 0.0f, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE);
//#elseif MC == 11701 || MC == 11904
//$$                RenderSystem.setShaderTexture(0, texture); DrawableHelper.drawTexture(matrices, pinX, pinY, 0.0f, 0.0f, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE);
//#elseif MC == 12001
//$$                drawContext.drawTexture(texture, pinX, pinY, 0.0f, 0.0f, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE);
//#elseif MC == 12101
//$$                drawContext.drawTexture( texture, pinX, pinY, 0.0f, 0.0f, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE);
//#elseif MC == 12104
//$$                drawContext.drawTexture(RenderLayer::getGuiTextured, texture, pinX, pinY, 0.0f, 0.0f, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE, PIN_ICON_SIZE);
//#endif
            }

            String suffix = region.isBound() ? "→" + StockingManager.targetDisplay(region) : "";
            int availableWidth = Math.max(20, bindX - nameX - 4);
            int suffixWidth = this.textRenderer.getWidth(suffix);
            if (suffixWidth > availableWidth - 20) {
                suffix = this.textRenderer.trimToWidth(suffix, Math.max(10, availableWidth - 20));
                suffixWidth = this.textRenderer.getWidth(suffix);
            }
            int nameWidth = Math.max(8, availableWidth - suffixWidth);
            String namePart = this.textRenderer.trimToWidth(region.name, nameWidth);
            if (this.textRenderer.getWidth(region.name) > nameWidth) {
                namePart = this.textRenderer.trimToWidth(region.name,
                        Math.max(8, nameWidth - this.textRenderer.getWidth("..."))) + "...";
            }
            String label = namePart + suffix;
            boolean existingUploadedRow = region.id.equals(MaterialDataStore.existingUploadedRegionId);
            int textColor = existingUploadedRow ? 0xFFFFFFFF
                    : (region.isBound() ? 0xFFB8FFB8 : 0xFFFFFFFF);
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawTextWithShadow(this.textRenderer, label, nameX, rowY + 7, textColor);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.drawWithShadow(matrices, label, nameX, rowY + 7, textColor);
//#endif

            // 悬停名称区域显示完整名称
            if (mouseX >= nameX && mouseX < bindX && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                drawContext.drawTooltip(this.textRenderer, Text.literal(region.name), mouseX, mouseY);
//#elseif MC == 11701
//$$                this.renderTooltip(matrices, new LiteralText(region.name), mouseX, mouseY);
//#elseif MC == 11904
//$$                this.renderTooltip(matrices, Text.literal(region.name), mouseX, mouseY);
//#endif
            }
        }

        // 同步按钮悬停提示（未安装箱子追踪时提示原因）
        if (mouseX >= this.syncBtnX && mouseX <= this.syncBtnX + this.syncBtnW
                && mouseY >= this.syncBtnY && mouseY <= this.syncBtnY + this.syncBtnH) {
            String syncTip = ChestTrackerBridge.isAvailable()
                    ? I18n.tr("litematlist.tooltip.sync_stocking_selection")
                    : I18n.tr("litematlist.tooltip.stocking_requires_chesttracker");
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawTooltip(this.textRenderer, Text.literal(syncTip), mouseX, mouseY);
//#elseif MC == 11701
//$$            this.renderTooltip(matrices, new LiteralText(syncTip), mouseX, mouseY);
//#elseif MC == 11904
//$$            this.renderTooltip(matrices, Text.literal(syncTip), mouseX, mouseY);
//#endif
        }

        // 背包缓存按钮悬停提示
        if (mouseX >= this.bagBtnX && mouseX <= this.bagBtnX + this.bagBtnW
                && mouseY >= this.bagBtnY && mouseY <= this.bagBtnY + this.bagBtnH) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawTooltip(this.textRenderer,
                    Text.literal(I18n.tr("litematlist.tooltip.cache_backpack")), mouseX, mouseY);
//#elseif MC == 11701
//$$            this.renderTooltip(matrices,
//$$                    new LiteralText(I18n.tr("litematlist.tooltip.cache_backpack")), mouseX, mouseY);
//#elseif MC == 11904
//$$            this.renderTooltip(matrices,
//$$                    Text.literal(I18n.tr("litematlist.tooltip.cache_backpack")), mouseX, mouseY);
//#endif
        }

        if (regions.isEmpty()) {
            String emptyText = I18n.tr("litematlist.message.stocking_empty");
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawCenteredTextWithShadow(this.textRenderer,
                    emptyText, this.width / 2, LIST_TOP + 20, 0xFFAAAAAA);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.drawWithShadow(matrices, emptyText,
//$$                    this.width / 2 - this.textRenderer.getWidth(emptyText) / 2, LIST_TOP + 20, 0xFFAAAAAA);
//#endif
        }

        if (!status.isEmpty() && System.currentTimeMillis() - statusTime < 8000L) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawCenteredTextWithShadow(this.textRenderer, status,
                    this.width / 2, this.height - 54, 0xFFFFDD55);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.drawWithShadow(matrices, status,
//$$                    this.width / 2 - this.textRenderer.getWidth(status) / 2, this.height - 54, 0xFFFFDD55);
//#endif
        }
    }

    @Override
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$    public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
//#endif
        List<StockingRegion> regions = StockingManager.REGIONS;
        if (!regions.isEmpty() && mouseX >= 8 && mouseX <= this.width - 8
                && mouseY >= LIST_TOP - 2 && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT + 2) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, regions.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$        return super.mouseScrolled(mouseX, mouseY, verticalAmount);
//#endif
    }

    private int getRowAtY(int mouseY) {
        if (mouseY < LIST_TOP) return -1;
        int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
        return row < StockingManager.REGIONS.size() ? row : -1;
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean onMouseClicked(Click click, boolean doubled) {
        if (super.onMouseClicked(click, doubled)) return true;
        int mouseXPos = (int) click.x();
        int mouseYPos = (int) click.y();
        int buttonNr = click.button();
//#elseif MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean onMouseClicked(int mouseX, int mouseY, int button) {
//$$        if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//$$        int mouseXPos = mouseX;
//$$        int mouseYPos = mouseY;
//$$        int buttonNr = button;
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
//$$        if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
//$$        int mouseXPos = (int) mouseX;
//$$        int mouseYPos = (int) mouseY;
//$$        int buttonNr = mouseButton;
//#endif

        if (buttonNr == 0 && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
            int row = getRowAtY(mouseYPos);
            if (row >= 0 && row < StockingManager.REGIONS.size()) {
                if (mouseXPos >= PIN_ICON_X && mouseXPos <= PIN_ICON_X + PIN_ICON_SIZE) {
                    StockingManager.togglePin(StockingManager.REGIONS.get(row));
                    initGui();
                    return true;
                }
                if (mouseXPos >= 34 && mouseXPos < this.width - 260) {
                    draggedIndex = row;
                    dragStartY = mouseYPos;
                    isDragging = false;
                    return true;
                }
            }
        }
        return false;
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        int mouseYPos = (int) click.y();
        int buttonNr = click.button();
//#elseif MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
//$$        int mouseYPos = (int) mouseY;
//$$        int buttonNr = button;
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$    public boolean mouseDragged(double mouseX, double mouseY, int mouseButton, double deltaX, double deltaY) {
//$$        int mouseYPos = (int) mouseY;
//$$        int buttonNr = mouseButton;
//#endif
        if (draggedIndex >= 0 && buttonNr == 0) {
            int currentRow = getRowAtY(mouseYPos);
            if (currentRow >= 0 && currentRow < StockingManager.REGIONS.size()
                    && currentRow != draggedIndex && Math.abs(mouseYPos - dragStartY) > 5) {
                StockingRegion dragged = StockingManager.REGIONS.get(draggedIndex);
                StockingRegion target = StockingManager.REGIONS.get(currentRow);
                if (dragged.pinned == target.pinned) {
                    StockingManager.moveRegion(draggedIndex, currentRow);
                    draggedIndex = currentRow;
                    dragStartY = mouseYPos;
                    isDragging = true;
                    initGui();
                }
            }
            return true;
        }
//#if MC == 12110 || MC == 12111
        return super.mouseDragged(click, deltaX, deltaY);
//#elseif MC == 12101 || MC == 12104 || MC == 12108
//$$        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$        return super.mouseDragged(mouseX, mouseY, mouseButton, deltaX, deltaY);
//#endif
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean mouseReleased(Click click) {
        if (draggedIndex >= 0) {
            draggedIndex = -1;
            isDragging = false;
            return true;
        }
        return super.mouseReleased(click);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$    public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
//$$        if (draggedIndex >= 0) {
//$$            draggedIndex = -1;
//$$            isDragging = false;
//$$            return true;
//$$        }
//$$        return super.mouseReleased(mouseX, mouseY, mouseButton);
//#elseif MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean mouseReleased(double mouseX, double mouseY, int button) {
//$$        if (draggedIndex >= 0) {
//$$            draggedIndex = -1;
//$$            isDragging = false;
//$$            return true;
//$$        }
//$$        return super.mouseReleased(mouseX, mouseY, button);
//#endif
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyInput keyInput) {
        if (keyInput.key() == 256) {
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
        return super.keyPressed(keyInput);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//$$        if (keyCode == 256) {
//$$            MinecraftClient.getInstance().setScreen(parent);
//$$            return true;
//$$        }
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
    }
}
