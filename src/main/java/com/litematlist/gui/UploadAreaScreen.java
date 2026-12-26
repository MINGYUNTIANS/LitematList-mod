package com.litematlist.gui;

import com.litematlist.integration.MaterialListInjector;
import com.litematlist.preview.SchematicPreviewHelper;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
//#if MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#endif
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
//#endif
//#if MC >= 11904
import net.minecraft.network.chat.Component;
//#endif

import java.util.List;

/**
 * 上传区域界面 —— 显示已上传到上传区域和 PlayerControl++ 的材料列表。
 * 双列表：上方红色框为 tweakermore，下方浅蓝色框为 PlayerControl++。
 */
public class UploadAreaScreen extends GuiBase {

    private final GuiBase parent;
    private String toastText;
    private long toastTime;
//#if MC == 12110
    private static final int BOX_PADDING = 8;
//#else
    //$$ private static final int BOX_PADDING = 12;
//#endif
//#if MC < 260102
    private static final int ROW_HEIGHT = 34;
    private static final int BOX_TOP_TWEAKERMORE = 34;
    private static final int BOX_TOP_EXISTING = 92;
    private static final int BOX_TOP_PCP = 150;
//#else
    //$$ private static final int BOX_TOP_TWEAKERMORE = 45;
    //$$ private static final int BOX_TOP_EXISTING = 130;
    //$$ private static final int BOX_TOP_PCP = 215;
    //$$ private static final int ROW_HEIGHT = 40;
//#endif
    private static final int BTN_H = 20;
//#if MC < 260102
    private static final int BOX_GAP = 10;
//#endif

    private int tmBoxLeft, tmBoxRight, tmBoxWidth, tmRowY;
    private boolean tmPreviewBtnDisabled;
    private int tmPreviewBtnX, tmPreviewBtnY, tmPreviewBtnW, tmPreviewBtnH;
    private int pcpBoxLeft, pcpBoxRight, pcpBoxWidth, pcpRowY;
    private MaterialListScreen.LoadedEntry pcpEntry;

    private int existingBoxLeft, existingBoxRight, existingBoxWidth, existingRowY;
    private StockingRegion existingRegion;

    public UploadAreaScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.upload_area");
    }

    /** 未安装 PlayerControl++ 时隐藏对应上传区域与按钮 */
    private static boolean isPcpLoaded() {
        return FabricLoader.getInstance().isModLoaded("playercontrolpp");
    }

    /** 屏幕内提示：最后绘制，保证始终在 GUI 最上层 */
    private void showToast(String text) {
        this.toastText = text;
        this.toastTime = System.currentTimeMillis();
    }

    @Override
    public void initGui() {
        super.initGui();

        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();

        pcpEntry = isPcpLoaded() ? MaterialListScreen.getPlayerControlEntry() : null;

        existingRegion = StockingManager.getUploadedRegion();
        if (existingRegion == null && MaterialDataStore.existingUploadedRegionId != null) {
            MaterialDataStore.existingUploadedRegionId = null;
        }

        int btnGap = 6;
        int previewW = 0;
        if (uploaded != null && !uploaded.isProject && uploaded.filePath() != null) {
            previewW = this.font.width(I18n.tr("litematlist.button.preview_schematic")) + 16;
        }
        int viewW = this.font.width(I18n.tr("litematlist.button.view_material_list")) + 16;
        int reuploadW = this.font.width(I18n.tr("litematlist.button.reupload")) + 16;
        int withdrawW = this.font.width(I18n.tr("litematlist.button.withdraw")) + 16;

        int totalBtnW = 0;
        int btnCount = 0;
        if (previewW > 0) {
            totalBtnW += previewW;
            btnCount++;
        }
        totalBtnW += reuploadW;
        btnCount++;
        totalBtnW += viewW;
        btnCount++;
        totalBtnW += withdrawW;
        btnCount++;
        if (btnCount > 1) totalBtnW += (btnCount - 1) * btnGap;

        int nameAreaW = 200;
        int boxContentW = nameAreaW + 20 + totalBtnW;
        this.tmBoxWidth = Math.max(boxContentW + BOX_PADDING * 2, 420);
        this.tmBoxLeft = (this.width - tmBoxWidth) / 2;
        this.tmBoxRight = tmBoxLeft + tmBoxWidth;
        this.tmRowY = BOX_TOP_TWEAKERMORE + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (uploaded != null) {
            int btnRight = tmBoxRight - BOX_PADDING;

            ButtonGeneric withdrawBtn =
                    new ButtonGeneric(
                            btnRight - withdrawW,
                            tmRowY,
                            withdrawW,
                            BTN_H,
                            I18n.tr("litematlist.button.withdraw"));
            withdrawBtn.setRenderDefaultBackground(true);
            this.addButton(
                    withdrawBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                // 撤出只清空上传区域，不改动 HUD 开关状态（开关随持久化保存）
                                MaterialDataStore.savePersistence();
                                MaterialListScreen.clearUploadedEntry();
                                initGui();
                            });
            btnRight -= withdrawW + btnGap;

            ButtonGeneric viewBtn =
                    new ButtonGeneric(
                            btnRight - viewW,
                            tmRowY,
                            viewW,
                            BTN_H,
                            I18n.tr("litematlist.button.view_material_list"));
            viewBtn.setRenderDefaultBackground(true);
            this.addButton(
                    viewBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                if (uploaded.isProject) {
                                    List<MaterialListScreen.LoadedEntry> children =
                                            MaterialListScreen.getProjectEntries(uploaded.name());
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new ProjectSummaryScreen(
                                                            this, uploaded.name(), children));
                                } else {
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new MaterialDetailScreen(
                                                            this,
                                                            uploaded.name(),
                                                            uploaded.filePath(),
                                                            true));
                                }
                            });
            btnRight -= viewW + btnGap;

            ButtonGeneric reuploadBtn =
                    new ButtonGeneric(
                            btnRight - reuploadW,
                            tmRowY,
                            reuploadW,
                            BTN_H,
                            I18n.tr("litematlist.button.reupload"));
            reuploadBtn.setRenderDefaultBackground(true);
            this.addButton(
                    reuploadBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                MaterialListInjector.injectIfNeeded();
                                showToast(
                                        I18n.tr(
                                                "litematlist.message.reupload_success",
                                                uploaded.name()));
                            });
            btnRight -= reuploadW + btnGap;

//#if MC >= 260102
            //$$ // 预览原理图按钮（仅非项目文件夹且有原理图文件时可用）
//#endif
            if (previewW > 0) {
//#if MC >= 260102
                //$$ boolean available = SchematicPreviewHelper.isAvailable();
                //$$ tmPreviewBtnDisabled = !available;
                //$$ tmPreviewBtnX = btnRight - previewW;
                //$$ tmPreviewBtnY = tmRowY;
                //$$ tmPreviewBtnW = previewW;
                //$$ tmPreviewBtnH = BTN_H;
//#endif
                ButtonGeneric previewBtn =
                        new ButtonGeneric(
//#if MC < 260102
                                btnRight - previewW,
                                tmRowY,
                                previewW,
                                BTN_H,
//#else
                                //$$ tmPreviewBtnX,
                                //$$ tmPreviewBtnY,
                                //$$ tmPreviewBtnW,
                                //$$ tmPreviewBtnH,
//#endif
                                I18n.tr("litematlist.button.preview_schematic"));
                previewBtn.setRenderDefaultBackground(true);
//#if MC < 260102
                if (!SchematicPreviewHelper.isAvailable()) previewBtn.setEnabled(false);
//#else
                //$$ if (!available) {
                    //$$ previewBtn.setEnabled(false);
                //$$ }
//#endif
                this.addButton(
                        previewBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    SchematicPreviewHelper.openFullscreenPreview(
                                            this, uploaded.filePath(), uploaded.fromLitematica());
                                });
//#if MC < 260102
                this.tmPreviewBtnDisabled = !SchematicPreviewHelper.isAvailable();
                this.tmPreviewBtnX = btnRight - previewW;
                this.tmPreviewBtnY = tmRowY;
                this.tmPreviewBtnW = previewW;
                this.tmPreviewBtnH = BTN_H;
//#endif
            }
        }

        this.existingBoxWidth = this.tmBoxWidth;
        this.existingBoxLeft = this.tmBoxLeft;
        this.existingBoxRight = this.tmBoxLeft + this.existingBoxWidth;
        this.existingRowY = BOX_TOP_EXISTING + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (existingRegion != null) {
            int btnRight = existingBoxRight - BOX_PADDING;

            ButtonGeneric exWithdrawBtn =
                    new ButtonGeneric(
                            btnRight - withdrawW,
                            existingRowY,
                            withdrawW,
                            BTN_H,
                            I18n.tr("litematlist.button.withdraw"));
            exWithdrawBtn.setRenderDefaultBackground(true);
            this.addButton(
                    exWithdrawBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                StockingManager.withdrawExisting();
                                existingRegion = null;
                                initGui();
                            });
            btnRight -= withdrawW + btnGap;

            ButtonGeneric exViewBtn =
                    new ButtonGeneric(
                            btnRight - viewW,
                            existingRowY,
                            viewW,
                            BTN_H,
                            I18n.tr("litematlist.button.view_material_list"));
            exViewBtn.setRenderDefaultBackground(true);
            this.addButton(
                    exViewBtn,
                    (IButtonActionListener)
                            (b, mb) -> StockingManager.openMaterialList(this, existingRegion));
            btnRight -= viewW + btnGap;

            ButtonGeneric exReuploadBtn =
                    new ButtonGeneric(
                            btnRight - reuploadW,
                            existingRowY,
                            reuploadW,
                            BTN_H,
                            I18n.tr("litematlist.button.reupload"));
            exReuploadBtn.setRenderDefaultBackground(true);
            this.addButton(
                    exReuploadBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                StockingManager.refreshExistingUpload(existingRegion);
                                showToast(
                                        I18n.tr(
                                                "litematlist.message.existing_upload_success",
                                                existingRegion.name));
                            });
        }

        this.pcpBoxWidth = this.tmBoxWidth;
        this.pcpBoxLeft = this.tmBoxLeft;
        this.pcpBoxRight = this.tmBoxLeft + pcpBoxWidth;
        this.pcpRowY = BOX_TOP_PCP + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (pcpEntry != null) {
            int btnRight = pcpBoxRight - BOX_PADDING;

            ButtonGeneric pcpWithdrawBtn =
                    new ButtonGeneric(
                            btnRight - withdrawW,
                            pcpRowY,
                            withdrawW,
                            BTN_H,
                            I18n.tr("litematlist.button.withdraw"));
            pcpWithdrawBtn.setRenderDefaultBackground(true);
            this.addButton(
                    pcpWithdrawBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                MaterialDataStore.playerControlPlusUploaded = null;
                                MaterialDataStore.playerControlPlusMaterialList = null;
                                MaterialDataStore.savePersistence();
                                initGui();
                            });
            btnRight -= withdrawW + btnGap;

            ButtonGeneric pcpViewBtn =
                    new ButtonGeneric(
                            btnRight - viewW,
                            pcpRowY,
                            viewW,
                            BTN_H,
                            I18n.tr("litematlist.button.view_raw_material_list"));
            pcpViewBtn.setRenderDefaultBackground(true);
            this.addButton(
                    pcpViewBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                Minecraft.getInstance()
//#if MC < 260102
                                        .setScreen(
//#else
                                        //$$ .setScreenAndShow(
//#endif
                                                new RawMaterialScreen(
                                                        this,
                                                        pcpEntry.name(),
                                                        pcpEntry.filePath()));
                            });
            btnRight -= viewW + btnGap;

            ButtonGeneric pcpReuploadBtn =
                    new ButtonGeneric(
                            btnRight - reuploadW,
                            pcpRowY,
                            reuploadW,
                            BTN_H,
                            I18n.tr("litematlist.button.reupload"));
            pcpReuploadBtn.setRenderDefaultBackground(true);
            this.addButton(
                    pcpReuploadBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                boolean ok = MaterialConfigScreen.injectPlayerControlPlus(pcpEntry);
                                if (ok) {
                                    showToast(
                                            I18n.tr(
                                                    "litematlist.message.reupload_success",
                                                    pcpEntry.name()));
                                } else {
                                    showToast(I18n.tr("litematlist.message.pcp_upload_failed"));
                                }
                            });
        }

        int withdrawAllW = this.font.width(I18n.tr("litematlist.button.withdraw_all")) + 16;
        int withdrawAllX = this.width - withdrawAllW - 12;
//#if MC < 260102
        int pcpBoxBottom = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        int lastBoxBottom = pcpBoxBottom;
//#else
        //$$ int pcpBoxBottomAll = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        //$$ int lastBoxBottom = pcpBoxBottomAll;
//#endif
        if (!isPcpLoaded() || pcpEntry == null) {
            lastBoxBottom =
                    existingRegion != null
                            ? BOX_TOP_EXISTING + BOX_PADDING * 2 + ROW_HEIGHT
                            : BOX_TOP_TWEAKERMORE + BOX_PADDING * 2 + ROW_HEIGHT;
        }
        int withdrawAllY = (BOX_TOP_TWEAKERMORE + lastBoxBottom) / 2 - BTN_H / 2;
        ButtonGeneric withdrawAllBtn =
                new ButtonGeneric(
                        withdrawAllX,
                        withdrawAllY,
                        withdrawAllW,
                        BTN_H,
                        I18n.tr("litematlist.button.withdraw_all"));
        withdrawAllBtn.setRenderDefaultBackground(true);
        if (uploaded == null && pcpEntry == null && existingRegion == null)
            withdrawAllBtn.setEnabled(false);
        this.addButton(
                withdrawAllBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            // 清空 tweakermore 上传（不改动 HUD 开关状态，开关随持久化保存）
                            MaterialListScreen.clearUploadedEntry();
                            MaterialDataStore.playerControlPlusUploaded = null;
                            MaterialDataStore.playerControlPlusMaterialList = null;

                            StockingManager.withdrawExisting();
                            MaterialDataStore.savePersistence();
                            initGui();
                        });

        int buttonY = this.height - 38;
        ButtonGeneric backBtn =
                new ButtonGeneric(
                        this.width / 2 - 60, buttonY, 120, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
    }

    @Override
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent keyInput) {
        if (keyInput.key() == 256) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) {
//#endif
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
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
//#if MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
    }

    @Override
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#elseif MC >= 260102
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 260102 && MC < 260400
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

        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();

        int tmBoxBottom = BOX_TOP_TWEAKERMORE + BOX_PADDING * 2 + ROW_HEIGHT;
        if (uploaded != null) {
//#if MC >= 12001 && MC < 260102
            drawContext.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0x50FF0000);
            drawContext.fill(
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices, tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0x50FF0000);
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#else
            //$$ ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0x50FF0000);
            //$$ ctx.fill(
//#endif
                    tmBoxLeft,
                    BOX_TOP_TWEAKERMORE,
                    tmBoxRight,
                    BOX_TOP_TWEAKERMORE + 1,
                    0xFF888888);
//#if MC >= 12001 && MC < 260102
            drawContext.fill(tmBoxLeft, tmBoxBottom - 1, tmBoxRight, tmBoxBottom, 0xFF888888);
            drawContext.fill(
                    tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxLeft + 1, tmBoxBottom, 0xFF888888);
            drawContext.fill(
                    tmBoxRight - 1, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0xFF888888);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices, tmBoxLeft, tmBoxBottom - 1, tmBoxRight, tmBoxBottom, 0xFF888888);
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ tmBoxLeft,
                    //$$ BOX_TOP_TWEAKERMORE,
                    //$$ tmBoxLeft + 1,
                    //$$ tmBoxBottom,
                    //$$ 0xFF888888);
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ tmBoxRight - 1,
                    //$$ BOX_TOP_TWEAKERMORE,
                    //$$ tmBoxRight,
                    //$$ tmBoxBottom,
                    //$$ 0xFF888888);
//#endif
//#if MC < 260102
        }

        int pcpBoxBottom = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        if (isPcpLoaded() && pcpEntry != null) {
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0x400044FF);
            drawContext.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, BOX_TOP_PCP + 1, 0xFF888888);
            drawContext.fill(pcpBoxLeft, pcpBoxBottom - 1, pcpBoxRight, pcpBoxBottom, 0xFF888888);
            drawContext.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxLeft + 1, pcpBoxBottom, 0xFF888888);
            drawContext.fill(pcpBoxRight - 1, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0xFF888888);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices, pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0x400044FF);
            //$$ GuiComponent.fill(
                    //$$ matrices, pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, BOX_TOP_PCP + 1, 0xFF888888);
            //$$ GuiComponent.fill(
                    //$$ matrices, pcpBoxLeft, pcpBoxBottom - 1, pcpBoxRight, pcpBoxBottom, 0xFF888888);
            //$$ GuiComponent.fill(
                    //$$ matrices, pcpBoxLeft, BOX_TOP_PCP, pcpBoxLeft + 1, pcpBoxBottom, 0xFF888888);
            //$$ GuiComponent.fill(
                    //$$ matrices, pcpBoxRight - 1, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0xFF888888);
//#else
            //$$ ctx.fill(tmBoxLeft, tmBoxBottom - 1, tmBoxRight, tmBoxBottom, 0xFF888888);
            //$$ ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxLeft + 1, tmBoxBottom, 0xFF888888);
            //$$ ctx.fill(tmBoxRight - 1, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0xFF888888);
//#endif
        }

        int exBoxBottom = BOX_TOP_EXISTING + BOX_PADDING * 2 + ROW_HEIGHT;
        if (existingRegion != null) {
//#if MC >= 12001 && MC < 260102
            drawContext.fill(
                    existingBoxLeft, BOX_TOP_EXISTING, existingBoxRight, exBoxBottom, 0x40B6FCB6);
            drawContext.fill(
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ existingBoxLeft,
                    //$$ BOX_TOP_EXISTING,
                    //$$ existingBoxRight,
                    //$$ exBoxBottom,
                    //$$ 0x40B6FCB6);
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#else
            //$$ ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxRight, exBoxBottom, 0x40B6FCB6);
            //$$ ctx.fill(
//#endif
                    existingBoxLeft,
                    BOX_TOP_EXISTING,
                    existingBoxRight,
                    BOX_TOP_EXISTING + 1,
                    0xFFB6FCB6);
//#if MC >= 12001 && MC < 260102
            drawContext.fill(
                    existingBoxLeft, exBoxBottom - 1, existingBoxRight, exBoxBottom, 0xFFB6FCB6);
            drawContext.fill(
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ existingBoxLeft,
                    //$$ exBoxBottom - 1,
                    //$$ existingBoxRight,
                    //$$ exBoxBottom,
                    //$$ 0xFFB6FCB6);
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#else
            //$$ ctx.fill(existingBoxLeft, exBoxBottom - 1, existingBoxRight, exBoxBottom, 0xFFB6FCB6);
            //$$ ctx.fill(
//#endif
                    existingBoxLeft,
                    BOX_TOP_EXISTING,
                    existingBoxLeft + 1,
                    exBoxBottom,
                    0xFFB6FCB6);
//#if MC >= 12001 && MC < 260102
            drawContext.fill(
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#else
            //$$ ctx.fill(
//#endif
                    existingBoxRight - 1,
                    BOX_TOP_EXISTING,
                    existingBoxRight,
                    exBoxBottom,
                    0xFFB6FCB6);
        }

//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#else
        //$$ int pcpBoxBottom = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        //$$ if (isPcpLoaded() && pcpEntry != null) {
            //$$ ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0x400044FF);
            //$$ ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, BOX_TOP_PCP + 1, 0xFF888888);
            //$$ ctx.fill(pcpBoxLeft, pcpBoxBottom - 1, pcpBoxRight, pcpBoxBottom, 0xFF888888);
            //$$ ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxLeft + 1, pcpBoxBottom, 0xFF888888);
            //$$ ctx.fill(pcpBoxRight - 1, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0xFF888888);
        //$$ }
//$$
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ super.extractRenderState(gfx);
//#endif

        String tmLabel = I18n.tr("litematlist.label.upload_to_tweakermore");
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(
                this.font, tmLabel, tmBoxLeft + 4, BOX_TOP_TWEAKERMORE + 2, 0xFFFFAAAA, false);
//#elseif MC < 12001
        //$$ this.font.draw(matrices, tmLabel, tmBoxLeft + 4, BOX_TOP_TWEAKERMORE + 2, 0xFFFFAAAA);
//#else
        //$$ ctx.drawString(this.font, tmLabel, tmBoxLeft + 4, BOX_TOP_TWEAKERMORE + 2, 0xFFFFAAAA);
//#endif

        if (uploaded == null) {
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
                    I18n.tr("litematlist.upload_area.empty"),
//#if MC >= 12001
                    this.width / 2,
//#else
                    //$$ this.width / 2 - this.font.width(I18n.tr("litematlist.upload_area.empty")) / 2,
//#endif
                    BOX_TOP_TWEAKERMORE + BOX_PADDING + ROW_HEIGHT / 2,
                    0xFFFFFFFF);
        } else {
            String displayName = uploaded.name();
            int nameMaxW = tmBoxWidth - BOX_PADDING * 2 - 200;
            if (this.font.width(displayName) > nameMaxW) {
                displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
            }
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
                    this.font, displayName, tmBoxLeft + BOX_PADDING, tmRowY + 5, 0xFFFFFFFF, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, displayName, tmBoxLeft + BOX_PADDING, tmRowY + 5, 0xFFFFFFFF);
//#endif
//#if MC < 260102
        }

        // PCP 标签（未安装时隐藏；撤出后仍保留标题，仅隐藏方框和按钮）
        if (isPcpLoaded()) {
            String pcpLabel = I18n.tr("litematlist.label.upload_to_pcp");
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
                    this.font, pcpLabel, pcpBoxLeft + 4, BOX_TOP_PCP + 2, 0xFFAAAACC, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, pcpLabel, pcpBoxLeft + 4, BOX_TOP_PCP + 2, 0xFFAAAACC);
//#endif
//#if MC < 260102

            if (pcpEntry != null) {
                String displayName = pcpEntry.name();
                int nameMaxW = pcpBoxWidth - BOX_PADDING * 2 - 200;
                if (this.font.width(displayName) > nameMaxW) {
                    displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
                }
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(
                        this.font,
                        displayName,
                        pcpBoxLeft + BOX_PADDING,
                        pcpRowY + 5,
                        0xFFFFFFFF,
                        false);
            } else {
                drawContext.drawCenteredString(
                        this.font,
                        I18n.tr("litematlist.upload_area.empty"),
                        this.width / 2,
//#elseif MC < 12001
                //$$ this.font.draw(
                        //$$ matrices, displayName, pcpBoxLeft + BOX_PADDING, pcpRowY + 5, 0xFFFFFFFF);
            //$$ } else {
                //$$ String emptyText = I18n.tr("litematlist.upload_area.empty");
                //$$ this.font.drawShadow(
                        //$$ matrices,
                        //$$ emptyText,
                        //$$ this.width / 2 - this.font.width(emptyText) / 2,
//#endif
//#if MC < 260102
                        BOX_TOP_PCP + 18,
                        0xFFFFFFFF);
            }
//#else
            //$$ ctx.drawString(this.font, displayName, tmBoxLeft + BOX_PADDING, tmRowY + 5, 0xFFFFFFFF);
//#endif
        }

        // 「已有的材料」标题始终显示；方框和内容仅在已上传时显示
        String exLabel = I18n.tr("litematlist.label.upload_to_existing");
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(
                this.font, exLabel, existingBoxLeft + 4, BOX_TOP_EXISTING + 2, 0xFFB6FCB6, false);
//#elseif MC < 12001
        //$$ this.font.draw(matrices, exLabel, existingBoxLeft + 4, BOX_TOP_EXISTING + 2, 0xFFB6FCB6);
//#else
        //$$ ctx.drawString(this.font, exLabel, existingBoxLeft + 4, BOX_TOP_EXISTING + 2, 0xFFB6FCB6);
//#endif

        if (existingRegion != null) {
            String displayName = existingRegion.name;
            int nameMaxW = existingBoxWidth - BOX_PADDING * 2 - 200;
            if (this.font.width(displayName) > nameMaxW) {
                displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
            }
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
//#elseif MC < 12001
            //$$ this.font.draw(
                    //$$ matrices,
//#else
            //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
                    displayName,
                    existingBoxLeft + BOX_PADDING,
                    existingRowY + 5,
//#if MC == 11701 || MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                    //$$ 0xFFFFFFFF);
        //$$ } else {
//#endif
//#if MC >= 12001 && MC < 260102
                    0xFFFFFFFF,
                    false);
        } else {
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ String emptyText = I18n.tr("litematlist.upload_area.empty");
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ emptyText,
                    //$$ this.width / 2 - this.font.width(emptyText) / 2,
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font,
                    I18n.tr("litematlist.upload_area.empty"),
                    this.width / 2,
//#endif
                    BOX_TOP_EXISTING + 18,
                    0xFFFFFFFF);
        }

//#if MC >= 260102
        //$$ // PCP 标签（未安装时隐藏；撤出后仍保留标题，仅隐藏方框和按钮）
        //$$ if (isPcpLoaded()) {
            //$$ String pcpLabel = I18n.tr("litematlist.label.upload_to_pcp");
            //$$ ctx.drawString(this.font, pcpLabel, pcpBoxLeft + 4, BOX_TOP_PCP + 2, 0xFFAAAACC);
//$$
            //$$ if (pcpEntry == null) {
                //$$ ctx.drawCenteredString(
                        //$$ this.font,
                        //$$ I18n.tr("litematlist.upload_area.empty"),
                        //$$ this.width / 2,
                        //$$ BOX_TOP_PCP + BOX_PADDING + ROW_HEIGHT / 2,
                        //$$ 0xFFFFFFFF);
            //$$ } else {
                //$$ String displayName = pcpEntry.name();
                //$$ int nameMaxW = pcpBoxWidth - BOX_PADDING * 2 - 200;
                //$$ if (this.font.width(displayName) > nameMaxW) {
                    //$$ displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
                //$$ }
                //$$ ctx.drawString(
                        //$$ this.font, displayName, pcpBoxLeft + BOX_PADDING, pcpRowY + 5, 0xFFFFFFFF);
            //$$ }
        //$$ }
//$$
//#endif
        if (this.toastText != null && System.currentTimeMillis() - this.toastTime < 3000L) {
            int toastW = this.font.width(this.toastText) + 20;
            int toastX = (this.width - toastW) / 2;
            int toastY = this.height - 70;
//#if MC >= 12001 && MC < 260102
            drawContext.fill(toastX, toastY, toastX + toastW, toastY + 18, 0xE0202020);
            drawContext.fill(toastX, toastY, toastX + toastW, toastY + 1, 0xFF3E7D3E);
            drawContext.fill(toastX, toastY + 17, toastX + toastW, toastY + 18, 0xFF3E7D3E);
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ GuiComponent.fill(matrices, toastX, toastY, toastX + toastW, toastY + 18, 0xE0202020);
            //$$ GuiComponent.fill(matrices, toastX, toastY, toastX + toastW, toastY + 1, 0xFF3E7D3E);
            //$$ GuiComponent.fill(
                    //$$ matrices, toastX, toastY + 17, toastX + toastW, toastY + 18, 0xFF3E7D3E);
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ this.toastText,
                    //$$ this.width / 2 - this.font.width(this.toastText) / 2,
                    //$$ toastY + 5,
                    //$$ 0xFFB8FFB8);
//#else
            //$$ ctx.fill(toastX, toastY, toastX + toastW, toastY + 18, 0xE0202020);
            //$$ ctx.fill(toastX, toastY, toastX + toastW, toastY + 1, 0xFF3E7D3E);
            //$$ ctx.fill(toastX, toastY + 17, toastX + toastW, toastY + 18, 0xFF3E7D3E);
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font, this.toastText, this.width / 2, toastY + 5, 0xFFB8FFB8);
//#endif
        }

        // 「上传的材料列表」标题悬停提示
        int tmTitleW = this.font.width(tmLabel);
        if (mouseX >= tmBoxLeft + 4
                && mouseX <= tmBoxLeft + 4 + tmTitleW
                && mouseY >= BOX_TOP_TWEAKERMORE
                && mouseY <= BOX_TOP_TWEAKERMORE + 12) {
//#if MC < 12001
            //$$ this.renderTooltip(
                    //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ new TextComponent(I18n.tr("litematlist.tooltip.uploaded_list_tweakermore")),
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(
//#elseif MC >= 260102
            //$$ ctx.renderTooltip(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
//#if MC >= 11904
                    Component.literal(I18n.tr("litematlist.tooltip.uploaded_list_tweakermore")),
//#endif
                    mouseX,
                    mouseY);
        }
    }
}
