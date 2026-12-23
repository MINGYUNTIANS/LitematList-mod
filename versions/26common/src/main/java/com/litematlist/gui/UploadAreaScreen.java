//#if MC == 260102
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import com.litematlist.MaterialListInjector;
import com.litematlist.RawMaterialAnalyzer;
import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.SchematicPreviewHelper;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * 上传区域界面 —— 显示已上传到上传区域和 PlayerControl++ 的材料列表。
 * 双列表：上方红色框为 tweakermore，下方浅蓝色框为 PlayerControl++。
 */
public class UploadAreaScreen extends GuiBase {

    private final GuiBase parent;
    private String toastText;
    private long toastTime;
    private static final int BOX_PADDING = 12;
    private static final int BOX_TOP_TWEAKERMORE = 45;
    private static final int BOX_TOP_EXISTING = 130;
    private static final int BOX_TOP_PCP = 215;
    private static final int ROW_HEIGHT = 40;
    private static final int BTN_H = 20;

    // tweakermore 方框
    private int tmBoxLeft, tmBoxRight, tmBoxWidth, tmRowY;
    private boolean tmPreviewBtnDisabled;
    private int tmPreviewBtnX, tmPreviewBtnY, tmPreviewBtnW, tmPreviewBtnH;

    // PCP 方框
    private int pcpBoxLeft, pcpBoxRight, pcpBoxWidth, pcpRowY;
    private MaterialListScreen.LoadedEntry pcpEntry;

    // 「已有的材料」方框
    private int existingBoxLeft, existingBoxRight, existingBoxWidth, existingRowY;
    private com.litematlist.stocking.StockingRegion existingRegion;

    public UploadAreaScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.upload_area");
    }

    /** 未安装 PlayerControl++ 时隐藏对应上传区域与按钮 */
    private static boolean isPcpLoaded() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("playercontrolpp");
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

        // 查找 PCP 上传条目
        pcpEntry = null;
        if (isPcpLoaded() && MaterialDataStore.playerControlPlusUploaded != null) {
            for (MaterialListScreen.LoadedEntry e : MaterialListScreen.getLoadedEntries()) {
                String p = e.filePath() != null ? e.filePath().toString() : e.name();
                if (p.equals(MaterialDataStore.playerControlPlusUploaded)) {
                    pcpEntry = e;
                    break;
                }
            }
        }

        // 跨会话恢复：配方树不持久化，若上传标记存在但配方树为空则自动重新生成
        if (pcpEntry != null && MaterialDataStore.playerControlPlusMaterialList == null) {
            if (!MaterialConfigScreen.injectPlayerControlPlus(pcpEntry)) {
                pcpEntry = null;
            }
        }

        // 「已有的材料」上传区域
        existingRegion = com.litematlist.stocking.StockingManager.getUploadedRegion();
        if (existingRegion == null && MaterialDataStore.existingUploadedRegionId != null) {
            MaterialDataStore.existingUploadedRegionId = null;
        }

        // === tweakermore 方框 ===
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
        if (previewW > 0) { totalBtnW += previewW; btnCount++; }
        totalBtnW += reuploadW; btnCount++;
        totalBtnW += viewW; btnCount++;
        totalBtnW += withdrawW; btnCount++;
        if (btnCount > 1) totalBtnW += (btnCount - 1) * btnGap;

        int nameAreaW = 200;
        int boxContentW = nameAreaW + 20 + totalBtnW;
        this.tmBoxWidth = Math.max(boxContentW + BOX_PADDING * 2, 420);
        this.tmBoxLeft = (this.width - tmBoxWidth) / 2;
        this.tmBoxRight = tmBoxLeft + tmBoxWidth;
        this.tmRowY = BOX_TOP_TWEAKERMORE + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (uploaded != null) {
            int btnRight = tmBoxRight - BOX_PADDING;

            // 撤出按钮
            ButtonGeneric withdrawBtn = new ButtonGeneric(btnRight - withdrawW, tmRowY, withdrawW, BTN_H,
                    I18n.tr("litematlist.button.withdraw"));
            withdrawBtn.setRenderDefaultBackground(true);
            this.addButton(withdrawBtn, (IButtonActionListener) (b, mb) -> {
                // 撤出只清空上传区域，不改动 HUD 开关状态（开关随持久化保存）
                MaterialDataStore.savePersistence();
                MaterialListScreen.clearUploadedEntry();
                initGui();
            });
            btnRight -= withdrawW + btnGap;

            // 查看材料列表按钮
            ButtonGeneric viewBtn = new ButtonGeneric(btnRight - viewW, tmRowY, viewW, BTN_H,
                    I18n.tr("litematlist.button.view_material_list"));
            viewBtn.setRenderDefaultBackground(true);
            this.addButton(viewBtn, (IButtonActionListener) (b, mb) -> {
                if (uploaded.isProject) {
                    List<MaterialListScreen.LoadedEntry> children = MaterialListScreen.getProjectEntries(uploaded.name());
                    Minecraft.getInstance().setScreenAndShow(
                            new ProjectSummaryScreen(this, uploaded.name(), children));
                } else {
                    Minecraft.getInstance().setScreenAndShow(
                            new MaterialDetailScreen(this, uploaded.name(), uploaded.filePath(), true));
                }
            });
            btnRight -= viewW + btnGap;

            // 重新上传按钮
            ButtonGeneric reuploadBtn = new ButtonGeneric(btnRight - reuploadW, tmRowY, reuploadW, BTN_H,
                    I18n.tr("litematlist.button.reupload"));
            reuploadBtn.setRenderDefaultBackground(true);
            this.addButton(reuploadBtn, (IButtonActionListener) (b, mb) -> {
                MaterialListInjector.injectIfNeeded();
                showToast(I18n.tr("litematlist.message.reupload_success", uploaded.name()));
            });
            btnRight -= reuploadW + btnGap;

            // 预览原理图按钮（仅非项目文件夹且有原理图文件时可用）
            if (previewW > 0) {
                boolean available = SchematicPreviewHelper.isAvailable();
                tmPreviewBtnDisabled = !available;
                tmPreviewBtnX = btnRight - previewW;
                tmPreviewBtnY = tmRowY;
                tmPreviewBtnW = previewW;
                tmPreviewBtnH = BTN_H;
                ButtonGeneric previewBtn = new ButtonGeneric(tmPreviewBtnX, tmPreviewBtnY, tmPreviewBtnW, tmPreviewBtnH,
                        I18n.tr("litematlist.button.preview_schematic"));
                previewBtn.setRenderDefaultBackground(true);
                if (!available) {
                    previewBtn.setEnabled(false);
                }
                this.addButton(previewBtn, (IButtonActionListener) (b, mb) -> {
                    SchematicPreviewHelper.openFullscreenPreview(this, uploaded.filePath(), uploaded.fromLitematica());
                });
            }
        }

        // === 「已有的材料」方框 ===
        this.existingBoxWidth = this.tmBoxWidth;
        this.existingBoxLeft = this.tmBoxLeft;
        this.existingBoxRight = this.tmBoxLeft + this.existingBoxWidth;
        this.existingRowY = BOX_TOP_EXISTING + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (existingRegion != null) {
            int btnRight = existingBoxRight - BOX_PADDING;

            // 撤出
            ButtonGeneric exWithdrawBtn = new ButtonGeneric(btnRight - withdrawW, existingRowY, withdrawW, BTN_H,
                    I18n.tr("litematlist.button.withdraw"));
            exWithdrawBtn.setRenderDefaultBackground(true);
            this.addButton(exWithdrawBtn, (IButtonActionListener) (b, mb) -> {
                com.litematlist.stocking.StockingManager.withdrawExisting();
                existingRegion = null;
                initGui();
            });
            btnRight -= withdrawW + btnGap;

            // 查看材料列表
            ButtonGeneric exViewBtn = new ButtonGeneric(btnRight - viewW, existingRowY, viewW, BTN_H,
                    I18n.tr("litematlist.button.view_material_list"));
            exViewBtn.setRenderDefaultBackground(true);
            this.addButton(exViewBtn, (IButtonActionListener) (b, mb) ->
                    com.litematlist.stocking.StockingManager.openMaterialList(this, existingRegion));
            btnRight -= viewW + btnGap;

            // 重新上传
            ButtonGeneric exReuploadBtn = new ButtonGeneric(btnRight - reuploadW, existingRowY, reuploadW, BTN_H,
                    I18n.tr("litematlist.button.reupload"));
            exReuploadBtn.setRenderDefaultBackground(true);
            this.addButton(exReuploadBtn, (IButtonActionListener) (b, mb) -> {
                com.litematlist.stocking.StockingManager.refreshExistingUpload(existingRegion);
                showToast(I18n.tr("litematlist.message.existing_upload_success", existingRegion.name));
            });
        }

        // === PCP 方框 ===
        this.pcpBoxWidth = this.tmBoxWidth;
        this.pcpBoxLeft = this.tmBoxLeft;
        this.pcpBoxRight = this.tmBoxLeft + pcpBoxWidth;
        this.pcpRowY = BOX_TOP_PCP + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (pcpEntry != null) {
            int btnRight = pcpBoxRight - BOX_PADDING;

            // 撤出
            ButtonGeneric pcpWithdrawBtn = new ButtonGeneric(btnRight - withdrawW, pcpRowY, withdrawW, BTN_H,
                    I18n.tr("litematlist.button.withdraw"));
            pcpWithdrawBtn.setRenderDefaultBackground(true);
            this.addButton(pcpWithdrawBtn, (IButtonActionListener) (b, mb) -> {
                MaterialDataStore.playerControlPlusUploaded = null;
                MaterialDataStore.playerControlPlusMaterialList = null;
                MaterialDataStore.savePersistence();
                initGui();
            });
            btnRight -= withdrawW + btnGap;

            // 查看材料列表（原材料列表）
            ButtonGeneric pcpViewBtn = new ButtonGeneric(btnRight - viewW, pcpRowY, viewW, BTN_H,
                    I18n.tr("litematlist.button.view_raw_material_list"));
            pcpViewBtn.setRenderDefaultBackground(true);
            this.addButton(pcpViewBtn, (IButtonActionListener) (b, mb) -> {
                Minecraft.getInstance().setScreenAndShow(
                        new RawMaterialScreen(this, pcpEntry.name(), pcpEntry.filePath()));
            });
            btnRight -= viewW + btnGap;

            // 重新上传（重新分析原材料并重建配方树）
            ButtonGeneric pcpReuploadBtn = new ButtonGeneric(btnRight - reuploadW, pcpRowY, reuploadW, BTN_H,
                    I18n.tr("litematlist.button.reupload"));
            pcpReuploadBtn.setRenderDefaultBackground(true);
            this.addButton(pcpReuploadBtn, (IButtonActionListener) (b, mb) -> {
                boolean ok = MaterialConfigScreen.injectPlayerControlPlus(pcpEntry);
                if (ok) {
                    showToast(I18n.tr("litematlist.message.reupload_success", pcpEntry.name()));
                } else {
                    showToast(I18n.tr("litematlist.message.pcp_upload_failed"));
                }
            });
        }

        // === 界面右侧【全部撤出】按钮：同时清空 tweakermore 与 PlayerControl++ 上传 ===
        int withdrawAllW = this.font.width(I18n.tr("litematlist.button.withdraw_all")) + 16;
        int withdrawAllX = this.width - withdrawAllW - 12;
        int pcpBoxBottomAll = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        int lastBoxBottom = pcpBoxBottomAll;
        if (!isPcpLoaded() || pcpEntry == null) {
            lastBoxBottom = existingRegion != null
                    ? BOX_TOP_EXISTING + BOX_PADDING * 2 + ROW_HEIGHT
                    : BOX_TOP_TWEAKERMORE + BOX_PADDING * 2 + ROW_HEIGHT;
        }
        int withdrawAllY = (BOX_TOP_TWEAKERMORE + lastBoxBottom) / 2 - BTN_H / 2;
        ButtonGeneric withdrawAllBtn = new ButtonGeneric(withdrawAllX, withdrawAllY, withdrawAllW, BTN_H,
                I18n.tr("litematlist.button.withdraw_all"));
        withdrawAllBtn.setRenderDefaultBackground(true);
        if (uploaded == null && pcpEntry == null && existingRegion == null) withdrawAllBtn.setEnabled(false);
        this.addButton(withdrawAllBtn, (IButtonActionListener) (b, mb) -> {
            // 清空 tweakermore 上传（不改动 HUD 开关状态，开关随持久化保存）
            MaterialListScreen.clearUploadedEntry();
            // 清空 PlayerControl++ 上传
            MaterialDataStore.playerControlPlusUploaded = null;
            MaterialDataStore.playerControlPlusMaterialList = null;
            // 清空「已有的材料」上传
            com.litematlist.stocking.StockingManager.withdrawExisting();
            MaterialDataStore.savePersistence();
            initGui();
        });

        // === 底部返回按钮 ===
        int buttonY = this.height - 38;
        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 - 60, buttonY, 120, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) { // ESC：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);

        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();

        // === tweakermore 方框（红色，绘制在按钮层下方） ===
        int tmBoxBottom = BOX_TOP_TWEAKERMORE + BOX_PADDING * 2 + ROW_HEIGHT;
        if (uploaded != null) {
            ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0x50FF0000);
            ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxRight, BOX_TOP_TWEAKERMORE + 1, 0xFF888888);
            ctx.fill(tmBoxLeft, tmBoxBottom - 1, tmBoxRight, tmBoxBottom, 0xFF888888);
            ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxLeft + 1, tmBoxBottom, 0xFF888888);
            ctx.fill(tmBoxRight - 1, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0xFF888888);
        }

        // === 「已有的材料」方框（绿色边框） ===
        int exBoxBottom = BOX_TOP_EXISTING + BOX_PADDING * 2 + ROW_HEIGHT;
        if (existingRegion != null) {
            ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxRight, exBoxBottom, 0x40B6FCB6);
            ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxRight, BOX_TOP_EXISTING + 1, 0xFFB6FCB6);
            ctx.fill(existingBoxLeft, exBoxBottom - 1, existingBoxRight, exBoxBottom, 0xFFB6FCB6);
            ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxLeft + 1, exBoxBottom, 0xFFB6FCB6);
            ctx.fill(existingBoxRight - 1, BOX_TOP_EXISTING, existingBoxRight, exBoxBottom, 0xFFB6FCB6);
        }

        // === PCP 方框（浅蓝色；未安装或已撤出时隐藏） ===
        int pcpBoxBottom = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        if (isPcpLoaded() && pcpEntry != null) {
            ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0x400044FF);
            ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, BOX_TOP_PCP + 1, 0xFF888888);
            ctx.fill(pcpBoxLeft, pcpBoxBottom - 1, pcpBoxRight, pcpBoxBottom, 0xFF888888);
            ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxLeft + 1, pcpBoxBottom, 0xFF888888);
            ctx.fill(pcpBoxRight - 1, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0xFF888888);
        }

        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);

        // tweakermore 标签
        String tmLabel = I18n.tr("litematlist.label.upload_to_tweakermore");
        ctx.drawString(this.font, tmLabel, tmBoxLeft + 4, BOX_TOP_TWEAKERMORE + 2, 0xFFFFAAAA);

        if (uploaded == null) {
            ctx.drawCenteredString(this.font, I18n.tr("litematlist.upload_area.empty"),
                    this.width / 2, BOX_TOP_TWEAKERMORE + BOX_PADDING + ROW_HEIGHT / 2, 0xFFFFFFFF);
        } else {
            String displayName = uploaded.name();
            int nameMaxW = tmBoxWidth - BOX_PADDING * 2 - 200;
            if (this.font.width(displayName) > nameMaxW) {
                displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
            }
            ctx.drawString(this.font, displayName, tmBoxLeft + BOX_PADDING, tmRowY + 5, 0xFFFFFFFF);
        }

        // 「已有的材料」标题始终显示；方框和内容仅在已上传时显示
        String exLabel = I18n.tr("litematlist.label.upload_to_existing");
        ctx.drawString(this.font, exLabel, existingBoxLeft + 4, BOX_TOP_EXISTING + 2, 0xFFB6FCB6);

        if (existingRegion != null) {
            String displayName = existingRegion.name;
            int nameMaxW = existingBoxWidth - BOX_PADDING * 2 - 200;
            if (this.font.width(displayName) > nameMaxW) {
                displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
            }
            ctx.drawString(this.font, displayName, existingBoxLeft + BOX_PADDING, existingRowY + 5, 0xFFFFFFFF);
        } else {
            ctx.drawCenteredString(this.font, I18n.tr("litematlist.upload_area.empty"),
                    this.width / 2, BOX_TOP_EXISTING + 18, 0xFFFFFFFF);
        }

        // PCP 标签（未安装时隐藏；撤出后仍保留标题，仅隐藏方框和按钮）
        if (isPcpLoaded()) {
            String pcpLabel = I18n.tr("litematlist.label.upload_to_pcp");
            ctx.drawString(this.font, pcpLabel, pcpBoxLeft + 4, BOX_TOP_PCP + 2, 0xFFAAAACC);

            if (pcpEntry == null) {
                ctx.drawCenteredString(this.font, I18n.tr("litematlist.upload_area.empty"),
                        this.width / 2, BOX_TOP_PCP + BOX_PADDING + ROW_HEIGHT / 2, 0xFFFFFFFF);
            } else {
                String displayName = pcpEntry.name();
                int nameMaxW = pcpBoxWidth - BOX_PADDING * 2 - 200;
                if (this.font.width(displayName) > nameMaxW) {
                    displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
                }
                ctx.drawString(this.font, displayName, pcpBoxLeft + BOX_PADDING, pcpRowY + 5, 0xFFFFFFFF);
            }
        }

        // === 屏幕内提示：最后绘制，保证显示在 GUI 最上层 ===
        if (this.toastText != null && System.currentTimeMillis() - this.toastTime < 3000L) {
            int toastW = this.font.width(this.toastText) + 20;
            int toastX = (this.width - toastW) / 2;
            int toastY = this.height - 70;
            ctx.fill(toastX, toastY, toastX + toastW, toastY + 18, 0xE0202020);
            ctx.fill(toastX, toastY, toastX + toastW, toastY + 1, 0xFF3E7D3E);
            ctx.fill(toastX, toastY + 17, toastX + toastW, toastY + 18, 0xFF3E7D3E);
            ctx.drawCenteredString(this.font, this.toastText, this.width / 2, toastY + 5, 0xFFB8FFB8);
        }

        // 「上传的材料列表」标题悬停提示
        int tmTitleW = this.font.width(tmLabel);
        if (mouseX >= tmBoxLeft + 4 && mouseX <= tmBoxLeft + 4 + tmTitleW
                && mouseY >= BOX_TOP_TWEAKERMORE && mouseY <= BOX_TOP_TWEAKERMORE + 12) {
            ctx.renderTooltip(this.font,
                    net.minecraft.network.chat.Component.literal(I18n.tr("litematlist.tooltip.uploaded_list_tweakermore")),
                    mouseX, mouseY);
        }
    }
}
//#elseif MC == 260200
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import com.litematlist.MaterialListInjector;
import com.litematlist.RawMaterialAnalyzer;
import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.SchematicPreviewHelper;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * 上传区域界面 —— 显示已上传到上传区域和 PlayerControl++ 的材料列表。
 * 双列表：上方红色框为 tweakermore，下方浅蓝色框为 PlayerControl++。
 */
public class UploadAreaScreen extends GuiBase {

    private final GuiBase parent;
    private String toastText;
    private long toastTime;
    private static final int BOX_PADDING = 12;
    private static final int BOX_TOP_TWEAKERMORE = 45;
    private static final int BOX_TOP_EXISTING = 130;
    private static final int BOX_TOP_PCP = 215;
    private static final int ROW_HEIGHT = 40;
    private static final int BTN_H = 20;

    // tweakermore 方框
    private int tmBoxLeft, tmBoxRight, tmBoxWidth, tmRowY;
    private boolean tmPreviewBtnDisabled;
    private int tmPreviewBtnX, tmPreviewBtnY, tmPreviewBtnW, tmPreviewBtnH;

    // PCP 方框
    private int pcpBoxLeft, pcpBoxRight, pcpBoxWidth, pcpRowY;
    private MaterialListScreen.LoadedEntry pcpEntry;

    // 「已有的材料」方框
    private int existingBoxLeft, existingBoxRight, existingBoxWidth, existingRowY;
    private com.litematlist.stocking.StockingRegion existingRegion;

    public UploadAreaScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.upload_area");
    }

    /** 未安装 PlayerControl++ 时隐藏对应上传区域与按钮 */
    private static boolean isPcpLoaded() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("playercontrolpp");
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

        // 查找 PCP 上传条目
        pcpEntry = null;
        if (isPcpLoaded() && MaterialDataStore.playerControlPlusUploaded != null) {
            for (MaterialListScreen.LoadedEntry e : MaterialListScreen.getLoadedEntries()) {
                String p = e.filePath() != null ? e.filePath().toString() : e.name();
                if (p.equals(MaterialDataStore.playerControlPlusUploaded)) {
                    pcpEntry = e;
                    break;
                }
            }
        }

        // 跨会话恢复：配方树不持久化，若上传标记存在但配方树为空则自动重新生成
        if (pcpEntry != null && MaterialDataStore.playerControlPlusMaterialList == null) {
            if (!MaterialConfigScreen.injectPlayerControlPlus(pcpEntry)) {
                pcpEntry = null;
            }
        }

        // 「已有的材料」上传区域
        existingRegion = com.litematlist.stocking.StockingManager.getUploadedRegion();
        if (existingRegion == null && MaterialDataStore.existingUploadedRegionId != null) {
            MaterialDataStore.existingUploadedRegionId = null;
        }

        // === tweakermore 方框 ===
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
        if (previewW > 0) { totalBtnW += previewW; btnCount++; }
        totalBtnW += reuploadW; btnCount++;
        totalBtnW += viewW; btnCount++;
        totalBtnW += withdrawW; btnCount++;
        if (btnCount > 1) totalBtnW += (btnCount - 1) * btnGap;

        int nameAreaW = 200;
        int boxContentW = nameAreaW + 20 + totalBtnW;
        this.tmBoxWidth = Math.max(boxContentW + BOX_PADDING * 2, 420);
        this.tmBoxLeft = (this.width - tmBoxWidth) / 2;
        this.tmBoxRight = tmBoxLeft + tmBoxWidth;
        this.tmRowY = BOX_TOP_TWEAKERMORE + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (uploaded != null) {
            int btnRight = tmBoxRight - BOX_PADDING;

            // 撤出按钮
            ButtonGeneric withdrawBtn = new ButtonGeneric(btnRight - withdrawW, tmRowY, withdrawW, BTN_H,
                    I18n.tr("litematlist.button.withdraw"));
            withdrawBtn.setRenderDefaultBackground(true);
            this.addButton(withdrawBtn, (IButtonActionListener) (b, mb) -> {
                // 撤出只清空上传区域，不改动 HUD 开关状态（开关随持久化保存）
                MaterialDataStore.savePersistence();
                MaterialListScreen.clearUploadedEntry();
                initGui();
            });
            btnRight -= withdrawW + btnGap;

            // 查看材料列表按钮
            ButtonGeneric viewBtn = new ButtonGeneric(btnRight - viewW, tmRowY, viewW, BTN_H,
                    I18n.tr("litematlist.button.view_material_list"));
            viewBtn.setRenderDefaultBackground(true);
            this.addButton(viewBtn, (IButtonActionListener) (b, mb) -> {
                if (uploaded.isProject) {
                    List<MaterialListScreen.LoadedEntry> children = MaterialListScreen.getProjectEntries(uploaded.name());
                    Minecraft.getInstance().setScreenAndShow(
                            new ProjectSummaryScreen(this, uploaded.name(), children));
                } else {
                    Minecraft.getInstance().setScreenAndShow(
                            new MaterialDetailScreen(this, uploaded.name(), uploaded.filePath(), true));
                }
            });
            btnRight -= viewW + btnGap;

            // 重新上传按钮
            ButtonGeneric reuploadBtn = new ButtonGeneric(btnRight - reuploadW, tmRowY, reuploadW, BTN_H,
                    I18n.tr("litematlist.button.reupload"));
            reuploadBtn.setRenderDefaultBackground(true);
            this.addButton(reuploadBtn, (IButtonActionListener) (b, mb) -> {
                MaterialListInjector.injectIfNeeded();
                showToast(I18n.tr("litematlist.message.reupload_success", uploaded.name()));
            });
            btnRight -= reuploadW + btnGap;

            // 预览原理图按钮（仅非项目文件夹且有原理图文件时可用）
            if (previewW > 0) {
                boolean available = SchematicPreviewHelper.isAvailable();
                tmPreviewBtnDisabled = !available;
                tmPreviewBtnX = btnRight - previewW;
                tmPreviewBtnY = tmRowY;
                tmPreviewBtnW = previewW;
                tmPreviewBtnH = BTN_H;
                ButtonGeneric previewBtn = new ButtonGeneric(tmPreviewBtnX, tmPreviewBtnY, tmPreviewBtnW, tmPreviewBtnH,
                        I18n.tr("litematlist.button.preview_schematic"));
                previewBtn.setRenderDefaultBackground(true);
                if (!available) {
                    previewBtn.setEnabled(false);
                }
                this.addButton(previewBtn, (IButtonActionListener) (b, mb) -> {
                    SchematicPreviewHelper.openFullscreenPreview(this, uploaded.filePath(), uploaded.fromLitematica());
                });
            }
        }

        // === 「已有的材料」方框 ===
        this.existingBoxWidth = this.tmBoxWidth;
        this.existingBoxLeft = this.tmBoxLeft;
        this.existingBoxRight = this.tmBoxLeft + this.existingBoxWidth;
        this.existingRowY = BOX_TOP_EXISTING + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (existingRegion != null) {
            int btnRight = existingBoxRight - BOX_PADDING;

            // 撤出
            ButtonGeneric exWithdrawBtn = new ButtonGeneric(btnRight - withdrawW, existingRowY, withdrawW, BTN_H,
                    I18n.tr("litematlist.button.withdraw"));
            exWithdrawBtn.setRenderDefaultBackground(true);
            this.addButton(exWithdrawBtn, (IButtonActionListener) (b, mb) -> {
                com.litematlist.stocking.StockingManager.withdrawExisting();
                existingRegion = null;
                initGui();
            });
            btnRight -= withdrawW + btnGap;

            // 查看材料列表
            ButtonGeneric exViewBtn = new ButtonGeneric(btnRight - viewW, existingRowY, viewW, BTN_H,
                    I18n.tr("litematlist.button.view_material_list"));
            exViewBtn.setRenderDefaultBackground(true);
            this.addButton(exViewBtn, (IButtonActionListener) (b, mb) ->
                    com.litematlist.stocking.StockingManager.openMaterialList(this, existingRegion));
            btnRight -= viewW + btnGap;

            // 重新上传
            ButtonGeneric exReuploadBtn = new ButtonGeneric(btnRight - reuploadW, existingRowY, reuploadW, BTN_H,
                    I18n.tr("litematlist.button.reupload"));
            exReuploadBtn.setRenderDefaultBackground(true);
            this.addButton(exReuploadBtn, (IButtonActionListener) (b, mb) -> {
                com.litematlist.stocking.StockingManager.refreshExistingUpload(existingRegion);
                showToast(I18n.tr("litematlist.message.existing_upload_success", existingRegion.name));
            });
        }

        // === PCP 方框 ===
        this.pcpBoxWidth = this.tmBoxWidth;
        this.pcpBoxLeft = this.tmBoxLeft;
        this.pcpBoxRight = this.tmBoxLeft + pcpBoxWidth;
        this.pcpRowY = BOX_TOP_PCP + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (pcpEntry != null) {
            int btnRight = pcpBoxRight - BOX_PADDING;

            // 撤出
            ButtonGeneric pcpWithdrawBtn = new ButtonGeneric(btnRight - withdrawW, pcpRowY, withdrawW, BTN_H,
                    I18n.tr("litematlist.button.withdraw"));
            pcpWithdrawBtn.setRenderDefaultBackground(true);
            this.addButton(pcpWithdrawBtn, (IButtonActionListener) (b, mb) -> {
                MaterialDataStore.playerControlPlusUploaded = null;
                MaterialDataStore.playerControlPlusMaterialList = null;
                MaterialDataStore.savePersistence();
                initGui();
            });
            btnRight -= withdrawW + btnGap;

            // 查看材料列表（原材料列表）
            ButtonGeneric pcpViewBtn = new ButtonGeneric(btnRight - viewW, pcpRowY, viewW, BTN_H,
                    I18n.tr("litematlist.button.view_raw_material_list"));
            pcpViewBtn.setRenderDefaultBackground(true);
            this.addButton(pcpViewBtn, (IButtonActionListener) (b, mb) -> {
                Minecraft.getInstance().setScreenAndShow(
                        new RawMaterialScreen(this, pcpEntry.name(), pcpEntry.filePath()));
            });
            btnRight -= viewW + btnGap;

            // 重新上传（重新分析原材料并重建配方树）
            ButtonGeneric pcpReuploadBtn = new ButtonGeneric(btnRight - reuploadW, pcpRowY, reuploadW, BTN_H,
                    I18n.tr("litematlist.button.reupload"));
            pcpReuploadBtn.setRenderDefaultBackground(true);
            this.addButton(pcpReuploadBtn, (IButtonActionListener) (b, mb) -> {
                boolean ok = MaterialConfigScreen.injectPlayerControlPlus(pcpEntry);
                if (ok) {
                    showToast(I18n.tr("litematlist.message.reupload_success", pcpEntry.name()));
                } else {
                    showToast(I18n.tr("litematlist.message.pcp_upload_failed"));
                }
            });
        }

        // === 界面右侧【全部撤出】按钮：同时清空 tweakermore 与 PlayerControl++ 上传 ===
        int withdrawAllW = this.font.width(I18n.tr("litematlist.button.withdraw_all")) + 16;
        int withdrawAllX = this.width - withdrawAllW - 12;
        int pcpBoxBottomAll = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        int lastBoxBottom = pcpBoxBottomAll;
        if (!isPcpLoaded() || pcpEntry == null) {
            lastBoxBottom = existingRegion != null
                    ? BOX_TOP_EXISTING + BOX_PADDING * 2 + ROW_HEIGHT
                    : BOX_TOP_TWEAKERMORE + BOX_PADDING * 2 + ROW_HEIGHT;
        }
        int withdrawAllY = (BOX_TOP_TWEAKERMORE + lastBoxBottom) / 2 - BTN_H / 2;
        ButtonGeneric withdrawAllBtn = new ButtonGeneric(withdrawAllX, withdrawAllY, withdrawAllW, BTN_H,
                I18n.tr("litematlist.button.withdraw_all"));
        withdrawAllBtn.setRenderDefaultBackground(true);
        if (uploaded == null && pcpEntry == null && existingRegion == null) withdrawAllBtn.setEnabled(false);
        this.addButton(withdrawAllBtn, (IButtonActionListener) (b, mb) -> {
            // 清空 tweakermore 上传（不改动 HUD 开关状态，开关随持久化保存）
            MaterialListScreen.clearUploadedEntry();
            // 清空 PlayerControl++ 上传
            MaterialDataStore.playerControlPlusUploaded = null;
            MaterialDataStore.playerControlPlusMaterialList = null;
            // 清空「已有的材料」上传
            com.litematlist.stocking.StockingManager.withdrawExisting();
            MaterialDataStore.savePersistence();
            initGui();
        });

        // === 底部返回按钮 ===
        int buttonY = this.height - 38;
        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 - 60, buttonY, 120, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) { // ESC：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);

        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();

        // === tweakermore 方框（红色，绘制在按钮层下方） ===
        int tmBoxBottom = BOX_TOP_TWEAKERMORE + BOX_PADDING * 2 + ROW_HEIGHT;
        if (uploaded != null) {
            ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0x50FF0000);
            ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxRight, BOX_TOP_TWEAKERMORE + 1, 0xFF888888);
            ctx.fill(tmBoxLeft, tmBoxBottom - 1, tmBoxRight, tmBoxBottom, 0xFF888888);
            ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxLeft + 1, tmBoxBottom, 0xFF888888);
            ctx.fill(tmBoxRight - 1, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0xFF888888);
        }

        // === 「已有的材料」方框（绿色边框） ===
        int exBoxBottom = BOX_TOP_EXISTING + BOX_PADDING * 2 + ROW_HEIGHT;
        if (existingRegion != null) {
            ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxRight, exBoxBottom, 0x40B6FCB6);
            ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxRight, BOX_TOP_EXISTING + 1, 0xFFB6FCB6);
            ctx.fill(existingBoxLeft, exBoxBottom - 1, existingBoxRight, exBoxBottom, 0xFFB6FCB6);
            ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxLeft + 1, exBoxBottom, 0xFFB6FCB6);
            ctx.fill(existingBoxRight - 1, BOX_TOP_EXISTING, existingBoxRight, exBoxBottom, 0xFFB6FCB6);
        }

        // === PCP 方框（浅蓝色；未安装或已撤出时隐藏） ===
        int pcpBoxBottom = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        if (isPcpLoaded() && pcpEntry != null) {
            ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0x400044FF);
            ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, BOX_TOP_PCP + 1, 0xFF888888);
            ctx.fill(pcpBoxLeft, pcpBoxBottom - 1, pcpBoxRight, pcpBoxBottom, 0xFF888888);
            ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxLeft + 1, pcpBoxBottom, 0xFF888888);
            ctx.fill(pcpBoxRight - 1, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0xFF888888);
        }

        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);

        // tweakermore 标签
        String tmLabel = I18n.tr("litematlist.label.upload_to_tweakermore");
        ctx.drawString(this.font, tmLabel, tmBoxLeft + 4, BOX_TOP_TWEAKERMORE + 2, 0xFFFFAAAA);

        if (uploaded == null) {
            ctx.drawCenteredString(this.font, I18n.tr("litematlist.upload_area.empty"),
                    this.width / 2, BOX_TOP_TWEAKERMORE + BOX_PADDING + ROW_HEIGHT / 2, 0xFFFFFFFF);
        } else {
            String displayName = uploaded.name();
            int nameMaxW = tmBoxWidth - BOX_PADDING * 2 - 200;
            if (this.font.width(displayName) > nameMaxW) {
                displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
            }
            ctx.drawString(this.font, displayName, tmBoxLeft + BOX_PADDING, tmRowY + 5, 0xFFFFFFFF);
        }

        // 「已有的材料」标题始终显示；方框和内容仅在已上传时显示
        String exLabel = I18n.tr("litematlist.label.upload_to_existing");
        ctx.drawString(this.font, exLabel, existingBoxLeft + 4, BOX_TOP_EXISTING + 2, 0xFFB6FCB6);

        if (existingRegion != null) {
            String displayName = existingRegion.name;
            int nameMaxW = existingBoxWidth - BOX_PADDING * 2 - 200;
            if (this.font.width(displayName) > nameMaxW) {
                displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
            }
            ctx.drawString(this.font, displayName, existingBoxLeft + BOX_PADDING, existingRowY + 5, 0xFFFFFFFF);
        } else {
            ctx.drawCenteredString(this.font, I18n.tr("litematlist.upload_area.empty"),
                    this.width / 2, BOX_TOP_EXISTING + 18, 0xFFFFFFFF);
        }

        // PCP 标签（未安装时隐藏；撤出后仍保留标题，仅隐藏方框和按钮）
        if (isPcpLoaded()) {
            String pcpLabel = I18n.tr("litematlist.label.upload_to_pcp");
            ctx.drawString(this.font, pcpLabel, pcpBoxLeft + 4, BOX_TOP_PCP + 2, 0xFFAAAACC);

            if (pcpEntry == null) {
                ctx.drawCenteredString(this.font, I18n.tr("litematlist.upload_area.empty"),
                        this.width / 2, BOX_TOP_PCP + BOX_PADDING + ROW_HEIGHT / 2, 0xFFFFFFFF);
            } else {
                String displayName = pcpEntry.name();
                int nameMaxW = pcpBoxWidth - BOX_PADDING * 2 - 200;
                if (this.font.width(displayName) > nameMaxW) {
                    displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
                }
                ctx.drawString(this.font, displayName, pcpBoxLeft + BOX_PADDING, pcpRowY + 5, 0xFFFFFFFF);
            }
        }

        // === 屏幕内提示：最后绘制，保证显示在 GUI 最上层 ===
        if (this.toastText != null && System.currentTimeMillis() - this.toastTime < 3000L) {
            int toastW = this.font.width(this.toastText) + 20;
            int toastX = (this.width - toastW) / 2;
            int toastY = this.height - 70;
            ctx.fill(toastX, toastY, toastX + toastW, toastY + 18, 0xE0202020);
            ctx.fill(toastX, toastY, toastX + toastW, toastY + 1, 0xFF3E7D3E);
            ctx.fill(toastX, toastY + 17, toastX + toastW, toastY + 18, 0xFF3E7D3E);
            ctx.drawCenteredString(this.font, this.toastText, this.width / 2, toastY + 5, 0xFFB8FFB8);
        }

        // 「上传的材料列表」标题悬停提示
        int tmTitleW = this.font.width(tmLabel);
        if (mouseX >= tmBoxLeft + 4 && mouseX <= tmBoxLeft + 4 + tmTitleW
                && mouseY >= BOX_TOP_TWEAKERMORE && mouseY <= BOX_TOP_TWEAKERMORE + 12) {
            ctx.renderTooltip(this.font,
                    net.minecraft.network.chat.Component.literal(I18n.tr("litematlist.tooltip.uploaded_list_tweakermore")),
                    mouseX, mouseY);
        }
    }
}
//#else
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import com.litematlist.MaterialListInjector;
import com.litematlist.RawMaterialAnalyzer;
import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.SchematicPreviewHelper;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * 上传区域界面 —— 显示已上传到上传区域和 PlayerControl++ 的材料列表。
 * 双列表：上方红色框为 tweakermore，下方浅蓝色框为 PlayerControl++。
 */
public class UploadAreaScreen extends GuiBase {

    private final GuiBase parent;
    private String toastText;
    private long toastTime;
    private static final int BOX_PADDING = 12;
    private static final int BOX_TOP_TWEAKERMORE = 45;
    private static final int BOX_TOP_EXISTING = 130;
    private static final int BOX_TOP_PCP = 215;
    private static final int ROW_HEIGHT = 40;
    private static final int BTN_H = 20;

    // tweakermore 方框
    private int tmBoxLeft, tmBoxRight, tmBoxWidth, tmRowY;
    private boolean tmPreviewBtnDisabled;
    private int tmPreviewBtnX, tmPreviewBtnY, tmPreviewBtnW, tmPreviewBtnH;

    // PCP 方框
    private int pcpBoxLeft, pcpBoxRight, pcpBoxWidth, pcpRowY;
    private MaterialListScreen.LoadedEntry pcpEntry;

    // 「已有的材料」方框
    private int existingBoxLeft, existingBoxRight, existingBoxWidth, existingRowY;
    private com.litematlist.stocking.StockingRegion existingRegion;

    public UploadAreaScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.upload_area");
    }

    /** 未安装 PlayerControl++ 时隐藏对应上传区域与按钮 */
    private static boolean isPcpLoaded() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("playercontrolpp");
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

        // 查找 PCP 上传条目
        pcpEntry = null;
        if (isPcpLoaded() && MaterialDataStore.playerControlPlusUploaded != null) {
            for (MaterialListScreen.LoadedEntry e : MaterialListScreen.getLoadedEntries()) {
                String p = e.filePath() != null ? e.filePath().toString() : e.name();
                if (p.equals(MaterialDataStore.playerControlPlusUploaded)) {
                    pcpEntry = e;
                    break;
                }
            }
        }

        // 跨会话恢复：配方树不持久化，若上传标记存在但配方树为空则自动重新生成
        if (pcpEntry != null && MaterialDataStore.playerControlPlusMaterialList == null) {
            if (!MaterialConfigScreen.injectPlayerControlPlus(pcpEntry)) {
                pcpEntry = null;
            }
        }

        // 「已有的材料」上传区域
        existingRegion = com.litematlist.stocking.StockingManager.getUploadedRegion();
        if (existingRegion == null && MaterialDataStore.existingUploadedRegionId != null) {
            MaterialDataStore.existingUploadedRegionId = null;
        }

        // === tweakermore 方框 ===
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
        if (previewW > 0) { totalBtnW += previewW; btnCount++; }
        totalBtnW += reuploadW; btnCount++;
        totalBtnW += viewW; btnCount++;
        totalBtnW += withdrawW; btnCount++;
        if (btnCount > 1) totalBtnW += (btnCount - 1) * btnGap;

        int nameAreaW = 200;
        int boxContentW = nameAreaW + 20 + totalBtnW;
        this.tmBoxWidth = Math.max(boxContentW + BOX_PADDING * 2, 420);
        this.tmBoxLeft = (this.width - tmBoxWidth) / 2;
        this.tmBoxRight = tmBoxLeft + tmBoxWidth;
        this.tmRowY = BOX_TOP_TWEAKERMORE + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (uploaded != null) {
            int btnRight = tmBoxRight - BOX_PADDING;

            // 撤出按钮
            ButtonGeneric withdrawBtn = new ButtonGeneric(btnRight - withdrawW, tmRowY, withdrawW, BTN_H,
                    I18n.tr("litematlist.button.withdraw"));
            withdrawBtn.setRenderDefaultBackground(true);
            this.addButton(withdrawBtn, (IButtonActionListener) (b, mb) -> {
                // 撤出只清空上传区域，不改动 HUD 开关状态（开关随持久化保存）
                MaterialDataStore.savePersistence();
                MaterialListScreen.clearUploadedEntry();
                initGui();
            });
            btnRight -= withdrawW + btnGap;

            // 查看材料列表按钮
            ButtonGeneric viewBtn = new ButtonGeneric(btnRight - viewW, tmRowY, viewW, BTN_H,
                    I18n.tr("litematlist.button.view_material_list"));
            viewBtn.setRenderDefaultBackground(true);
            this.addButton(viewBtn, (IButtonActionListener) (b, mb) -> {
                if (uploaded.isProject) {
                    List<MaterialListScreen.LoadedEntry> children = MaterialListScreen.getProjectEntries(uploaded.name());
                    Minecraft.getInstance().setScreenAndShow(
                            new ProjectSummaryScreen(this, uploaded.name(), children));
                } else {
                    Minecraft.getInstance().setScreenAndShow(
                            new MaterialDetailScreen(this, uploaded.name(), uploaded.filePath(), true));
                }
            });
            btnRight -= viewW + btnGap;

            // 重新上传按钮
            ButtonGeneric reuploadBtn = new ButtonGeneric(btnRight - reuploadW, tmRowY, reuploadW, BTN_H,
                    I18n.tr("litematlist.button.reupload"));
            reuploadBtn.setRenderDefaultBackground(true);
            this.addButton(reuploadBtn, (IButtonActionListener) (b, mb) -> {
                MaterialListInjector.injectIfNeeded();
                showToast(I18n.tr("litematlist.message.reupload_success", uploaded.name()));
            });
            btnRight -= reuploadW + btnGap;

            // 预览原理图按钮（仅非项目文件夹且有原理图文件时可用）
            if (previewW > 0) {
                boolean available = SchematicPreviewHelper.isAvailable();
                tmPreviewBtnDisabled = !available;
                tmPreviewBtnX = btnRight - previewW;
                tmPreviewBtnY = tmRowY;
                tmPreviewBtnW = previewW;
                tmPreviewBtnH = BTN_H;
                ButtonGeneric previewBtn = new ButtonGeneric(tmPreviewBtnX, tmPreviewBtnY, tmPreviewBtnW, tmPreviewBtnH,
                        I18n.tr("litematlist.button.preview_schematic"));
                previewBtn.setRenderDefaultBackground(true);
                if (!available) {
                    previewBtn.setEnabled(false);
                }
                this.addButton(previewBtn, (IButtonActionListener) (b, mb) -> {
                    SchematicPreviewHelper.openFullscreenPreview(this, uploaded.filePath(), uploaded.fromLitematica());
                });
            }
        }

        // === 「已有的材料」方框 ===
        this.existingBoxWidth = this.tmBoxWidth;
        this.existingBoxLeft = this.tmBoxLeft;
        this.existingBoxRight = this.tmBoxLeft + this.existingBoxWidth;
        this.existingRowY = BOX_TOP_EXISTING + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (existingRegion != null) {
            int btnRight = existingBoxRight - BOX_PADDING;

            // 撤出
            ButtonGeneric exWithdrawBtn = new ButtonGeneric(btnRight - withdrawW, existingRowY, withdrawW, BTN_H,
                    I18n.tr("litematlist.button.withdraw"));
            exWithdrawBtn.setRenderDefaultBackground(true);
            this.addButton(exWithdrawBtn, (IButtonActionListener) (b, mb) -> {
                com.litematlist.stocking.StockingManager.withdrawExisting();
                existingRegion = null;
                initGui();
            });
            btnRight -= withdrawW + btnGap;

            // 查看材料列表
            ButtonGeneric exViewBtn = new ButtonGeneric(btnRight - viewW, existingRowY, viewW, BTN_H,
                    I18n.tr("litematlist.button.view_material_list"));
            exViewBtn.setRenderDefaultBackground(true);
            this.addButton(exViewBtn, (IButtonActionListener) (b, mb) ->
                    com.litematlist.stocking.StockingManager.openMaterialList(this, existingRegion));
            btnRight -= viewW + btnGap;

            // 重新上传
            ButtonGeneric exReuploadBtn = new ButtonGeneric(btnRight - reuploadW, existingRowY, reuploadW, BTN_H,
                    I18n.tr("litematlist.button.reupload"));
            exReuploadBtn.setRenderDefaultBackground(true);
            this.addButton(exReuploadBtn, (IButtonActionListener) (b, mb) -> {
                com.litematlist.stocking.StockingManager.refreshExistingUpload(existingRegion);
                showToast(I18n.tr("litematlist.message.existing_upload_success", existingRegion.name));
            });
        }

        // === PCP 方框 ===
        this.pcpBoxWidth = this.tmBoxWidth;
        this.pcpBoxLeft = this.tmBoxLeft;
        this.pcpBoxRight = this.tmBoxLeft + pcpBoxWidth;
        this.pcpRowY = BOX_TOP_PCP + BOX_PADDING + (ROW_HEIGHT - BTN_H) / 2;

        if (pcpEntry != null) {
            int btnRight = pcpBoxRight - BOX_PADDING;

            // 撤出
            ButtonGeneric pcpWithdrawBtn = new ButtonGeneric(btnRight - withdrawW, pcpRowY, withdrawW, BTN_H,
                    I18n.tr("litematlist.button.withdraw"));
            pcpWithdrawBtn.setRenderDefaultBackground(true);
            this.addButton(pcpWithdrawBtn, (IButtonActionListener) (b, mb) -> {
                MaterialDataStore.playerControlPlusUploaded = null;
                MaterialDataStore.playerControlPlusMaterialList = null;
                MaterialDataStore.savePersistence();
                initGui();
            });
            btnRight -= withdrawW + btnGap;

            // 查看材料列表（原材料列表）
            ButtonGeneric pcpViewBtn = new ButtonGeneric(btnRight - viewW, pcpRowY, viewW, BTN_H,
                    I18n.tr("litematlist.button.view_raw_material_list"));
            pcpViewBtn.setRenderDefaultBackground(true);
            this.addButton(pcpViewBtn, (IButtonActionListener) (b, mb) -> {
                Minecraft.getInstance().setScreenAndShow(
                        new RawMaterialScreen(this, pcpEntry.name(), pcpEntry.filePath()));
            });
            btnRight -= viewW + btnGap;

            // 重新上传（重新分析原材料并重建配方树）
            ButtonGeneric pcpReuploadBtn = new ButtonGeneric(btnRight - reuploadW, pcpRowY, reuploadW, BTN_H,
                    I18n.tr("litematlist.button.reupload"));
            pcpReuploadBtn.setRenderDefaultBackground(true);
            this.addButton(pcpReuploadBtn, (IButtonActionListener) (b, mb) -> {
                boolean ok = MaterialConfigScreen.injectPlayerControlPlus(pcpEntry);
                if (ok) {
                    showToast(I18n.tr("litematlist.message.reupload_success", pcpEntry.name()));
                } else {
                    showToast(I18n.tr("litematlist.message.pcp_upload_failed"));
                }
            });
        }

        // === 界面右侧【全部撤出】按钮：同时清空 tweakermore 与 PlayerControl++ 上传 ===
        int withdrawAllW = this.font.width(I18n.tr("litematlist.button.withdraw_all")) + 16;
        int withdrawAllX = this.width - withdrawAllW - 12;
        int pcpBoxBottomAll = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        int lastBoxBottom = pcpBoxBottomAll;
        if (!isPcpLoaded() || pcpEntry == null) {
            lastBoxBottom = existingRegion != null
                    ? BOX_TOP_EXISTING + BOX_PADDING * 2 + ROW_HEIGHT
                    : BOX_TOP_TWEAKERMORE + BOX_PADDING * 2 + ROW_HEIGHT;
        }
        int withdrawAllY = (BOX_TOP_TWEAKERMORE + lastBoxBottom) / 2 - BTN_H / 2;
        ButtonGeneric withdrawAllBtn = new ButtonGeneric(withdrawAllX, withdrawAllY, withdrawAllW, BTN_H,
                I18n.tr("litematlist.button.withdraw_all"));
        withdrawAllBtn.setRenderDefaultBackground(true);
        if (uploaded == null && pcpEntry == null && existingRegion == null) withdrawAllBtn.setEnabled(false);
        this.addButton(withdrawAllBtn, (IButtonActionListener) (b, mb) -> {
            // 清空 tweakermore 上传（不改动 HUD 开关状态，开关随持久化保存）
            MaterialListScreen.clearUploadedEntry();
            // 清空 PlayerControl++ 上传
            MaterialDataStore.playerControlPlusUploaded = null;
            MaterialDataStore.playerControlPlusMaterialList = null;
            // 清空「已有的材料」上传
            com.litematlist.stocking.StockingManager.withdrawExisting();
            MaterialDataStore.savePersistence();
            initGui();
        });

        // === 底部返回按钮 ===
        int buttonY = this.height - 38;
        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 - 60, buttonY, 120, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
//#if MC == 260400
    public void extractRenderState(GuiGraphicsExtractor gfx) {
        int mouseX = gfx.mouseX();
        int mouseY = gfx.mouseY();
        float partialTicks = gfx.partialTicks();
//#else
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
//#endif
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#if MC == 260400
        this.extractBackground(gfx);
//#else
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
//#endif

        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();

        // === tweakermore 方框（红色，绘制在按钮层下方） ===
        int tmBoxBottom = BOX_TOP_TWEAKERMORE + BOX_PADDING * 2 + ROW_HEIGHT;
        if (uploaded != null) {
            ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0x50FF0000);
            ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxRight, BOX_TOP_TWEAKERMORE + 1, 0xFF888888);
            ctx.fill(tmBoxLeft, tmBoxBottom - 1, tmBoxRight, tmBoxBottom, 0xFF888888);
            ctx.fill(tmBoxLeft, BOX_TOP_TWEAKERMORE, tmBoxLeft + 1, tmBoxBottom, 0xFF888888);
            ctx.fill(tmBoxRight - 1, BOX_TOP_TWEAKERMORE, tmBoxRight, tmBoxBottom, 0xFF888888);
        }

        // === 「已有的材料」方框（绿色边框） ===
        int exBoxBottom = BOX_TOP_EXISTING + BOX_PADDING * 2 + ROW_HEIGHT;
        if (existingRegion != null) {
            ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxRight, exBoxBottom, 0x40B6FCB6);
            ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxRight, BOX_TOP_EXISTING + 1, 0xFFB6FCB6);
            ctx.fill(existingBoxLeft, exBoxBottom - 1, existingBoxRight, exBoxBottom, 0xFFB6FCB6);
            ctx.fill(existingBoxLeft, BOX_TOP_EXISTING, existingBoxLeft + 1, exBoxBottom, 0xFFB6FCB6);
            ctx.fill(existingBoxRight - 1, BOX_TOP_EXISTING, existingBoxRight, exBoxBottom, 0xFFB6FCB6);
        }

        // === PCP 方框（浅蓝色；未安装或已撤出时隐藏） ===
        int pcpBoxBottom = BOX_TOP_PCP + BOX_PADDING * 2 + ROW_HEIGHT;
        if (isPcpLoaded() && pcpEntry != null) {
            ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0x400044FF);
            ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxRight, BOX_TOP_PCP + 1, 0xFF888888);
            ctx.fill(pcpBoxLeft, pcpBoxBottom - 1, pcpBoxRight, pcpBoxBottom, 0xFF888888);
            ctx.fill(pcpBoxLeft, BOX_TOP_PCP, pcpBoxLeft + 1, pcpBoxBottom, 0xFF888888);
            ctx.fill(pcpBoxRight - 1, BOX_TOP_PCP, pcpBoxRight, pcpBoxBottom, 0xFF888888);
        }

//#if MC == 260400
        super.extractRenderState(gfx);
//#else
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif

        // tweakermore 标签
        String tmLabel = I18n.tr("litematlist.label.upload_to_tweakermore");
        ctx.drawString(this.font, tmLabel, tmBoxLeft + 4, BOX_TOP_TWEAKERMORE + 2, 0xFFFFAAAA);

        if (uploaded == null) {
            ctx.drawCenteredString(this.font, I18n.tr("litematlist.upload_area.empty"),
                    this.width / 2, BOX_TOP_TWEAKERMORE + BOX_PADDING + ROW_HEIGHT / 2, 0xFFFFFFFF);
        } else {
            String displayName = uploaded.name();
            int nameMaxW = tmBoxWidth - BOX_PADDING * 2 - 200;
            if (this.font.width(displayName) > nameMaxW) {
                displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
            }
            ctx.drawString(this.font, displayName, tmBoxLeft + BOX_PADDING, tmRowY + 5, 0xFFFFFFFF);
        }

        // 「已有的材料」标题始终显示；方框和内容仅在已上传时显示
        String exLabel = I18n.tr("litematlist.label.upload_to_existing");
        ctx.drawString(this.font, exLabel, existingBoxLeft + 4, BOX_TOP_EXISTING + 2, 0xFFB6FCB6);

        if (existingRegion != null) {
            String displayName = existingRegion.name;
            int nameMaxW = existingBoxWidth - BOX_PADDING * 2 - 200;
            if (this.font.width(displayName) > nameMaxW) {
                displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
            }
            ctx.drawString(this.font, displayName, existingBoxLeft + BOX_PADDING, existingRowY + 5, 0xFFFFFFFF);
        } else {
            ctx.drawCenteredString(this.font, I18n.tr("litematlist.upload_area.empty"),
                    this.width / 2, BOX_TOP_EXISTING + 18, 0xFFFFFFFF);
        }

        // PCP 标签（未安装时隐藏；撤出后仍保留标题，仅隐藏方框和按钮）
        if (isPcpLoaded()) {
            String pcpLabel = I18n.tr("litematlist.label.upload_to_pcp");
            ctx.drawString(this.font, pcpLabel, pcpBoxLeft + 4, BOX_TOP_PCP + 2, 0xFFAAAACC);

            if (pcpEntry == null) {
                ctx.drawCenteredString(this.font, I18n.tr("litematlist.upload_area.empty"),
                        this.width / 2, BOX_TOP_PCP + BOX_PADDING + ROW_HEIGHT / 2, 0xFFFFFFFF);
            } else {
                String displayName = pcpEntry.name();
                int nameMaxW = pcpBoxWidth - BOX_PADDING * 2 - 200;
                if (this.font.width(displayName) > nameMaxW) {
                    displayName = this.font.plainSubstrByWidth(displayName, nameMaxW - 10) + "...";
                }
                ctx.drawString(this.font, displayName, pcpBoxLeft + BOX_PADDING, pcpRowY + 5, 0xFFFFFFFF);
            }
        }

        // === 屏幕内提示：最后绘制，保证显示在 GUI 最上层 ===
        if (this.toastText != null && System.currentTimeMillis() - this.toastTime < 3000L) {
            int toastW = this.font.width(this.toastText) + 20;
            int toastX = (this.width - toastW) / 2;
            int toastY = this.height - 70;
            ctx.fill(toastX, toastY, toastX + toastW, toastY + 18, 0xE0202020);
            ctx.fill(toastX, toastY, toastX + toastW, toastY + 1, 0xFF3E7D3E);
            ctx.fill(toastX, toastY + 17, toastX + toastW, toastY + 18, 0xFF3E7D3E);
            ctx.drawCenteredString(this.font, this.toastText, this.width / 2, toastY + 5, 0xFFB8FFB8);
        }

        // 「上传的材料列表」标题悬停提示
        int tmTitleW = this.font.width(tmLabel);
        if (mouseX >= tmBoxLeft + 4 && mouseX <= tmBoxLeft + 4 + tmTitleW
                && mouseY >= BOX_TOP_TWEAKERMORE && mouseY <= BOX_TOP_TWEAKERMORE + 12) {
            ctx.renderTooltip(this.font,
                    net.minecraft.network.chat.Component.literal(I18n.tr("litematlist.tooltip.uploaded_list_tweakermore")),
                    mouseX, mouseY);
        }
    }
}
//#endif
