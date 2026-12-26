package com.litematlist.preview;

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

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC >= 260102 && MC < 260400
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 12110 && MC < 260400
import net.minecraft.client.input.KeyEvent;
//#endif
//#if MC < 260400

//#endif
//#if MC < 260102
/**
 * 退出 3D 预览时的保存确认界面。
 * 保存 / 不保存 / 取消（取消返回 3D 预览继续编辑）。
 */
//#elseif MC >= 260102 && MC < 260400
//$$ /**
 //$$ * 退出 3D 预览时的保存确认界面（26.x）。
 //$$ * 保存 / 不保存 / 取消（取消返回 3D 预览继续编辑）。
 //$$ */
//#else
//$$
//$$ /**
 //$$ * 退出 3D 预览时的保存确认界面。
 //$$ * 使用 MaLib 的 ButtonGeneric（原版按钮贴图）以避免自绘按钮在不同版本下材质异常。
 //$$ */
//#endif
public class PreviewSaveScreen extends GuiBase {

    private final GuiSchematicPreviewFullscreen previewScreen;
    private final FillToolController fillTool;
    private boolean saveFailed;

    public PreviewSaveScreen(
            GuiSchematicPreviewFullscreen previewScreen, FillToolController fillTool) {
        super();
        this.previewScreen = previewScreen;
        this.fillTool = fillTool;
        this.setParent(previewScreen);
    }

    @Override
    public void initGui() {
        super.initGui();

        int buttonWidth = 90;
        int gap = 8;
        int totalWidth = buttonWidth * 3 + gap * 2;
        int x = (this.width - totalWidth) / 2;
        int y = this.height / 2 + 8;

        ButtonGeneric saveBtn =
                new ButtonGeneric(x, y, buttonWidth, 20, I18n.tr("litematlist.preview.fill.save"));
        saveBtn.setRenderDefaultBackground(true);
        this.addButton(
                saveBtn,
                (IButtonActionListener)
                        (b, mb) -> this.saveFailed = !this.fillTool.saveAndCloseFromConfirm());

        x += buttonWidth + gap;
        ButtonGeneric discardBtn =
                new ButtonGeneric(
                        x, y, buttonWidth, 20, I18n.tr("litematlist.preview.fill.discard"));
        discardBtn.setRenderDefaultBackground(true);
        this.addButton(
                discardBtn, (IButtonActionListener) (b, mb) -> this.fillTool.discardAndClose());

        x += buttonWidth + gap;
        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        x, y, buttonWidth, 20, I18n.tr("litematlist.preview.fill.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
                (IButtonActionListener)
//#if MC < 260102
                        (b, mb) -> Minecraft.getInstance().setScreen(this.previewScreen));
    }

    @Override
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#endif
//#if MC < 260102

//#elseif MC == 260400
                        //$$ (b, mb) -> Minecraft.getInstance().gui.setScreen(this.previewScreen));
    //$$ }
//$$
    //$$ @Override
    //$$ protected void drawContents(GuiContext ctx) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260400
        String message =
//#else
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(this.previewScreen));
    //$$ }
//$$
    //$$ @Override
    //$$ public void extractRenderState(
            //$$ GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        //$$ this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        //$$ ctx.drawCenteredString(
                //$$ this.font,
//#endif
                I18n.tr(
                        this.saveFailed
                                ? "litematlist.preview.fill.save_failed"
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260400
                                : "litematlist.preview.fill.save_prompt");
//#endif
//#if MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ message,
                //$$ this.width / 2 - this.font.width(message) / 2,
//#elseif MC >= 260102 && MC < 260400
                                //$$ : "litematlist.preview.fill.save_prompt"),
                //$$ this.width / 2,
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.drawCenteredString(
//#elseif MC == 11701 || MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300
                //$$ this.height / 2 - 34,
                //$$ 0xFFFFFFFF);
//#else
        //$$ ctx.drawCenteredString(
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260400
                this.font, message, this.width / 2, this.height / 2 - 34, 0xFFFFFFFF);
//#endif
//#if MC < 260102
    }

    @Override
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == 256) { // ESC = 取消，回到预览继续编辑
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) { // ESC = 取消，回到预览继续编辑
//#endif
//#if MC < 260102
            Minecraft.getInstance().setScreen(this.previewScreen);
//#elseif MC >= 260102 && MC < 260400
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == PreviewKeyCodes.ESCAPE) { // ESC = 取消，回到预览继续编辑
//#elseif MC == 260300
        //$$ if (event.key() == PreviewKeyCodes.ESCAPE) { // 26.3 SDL scancode：ESC = 取消，回到预览继续编辑
//#endif
//#if MC >= 260102 && MC < 260400
            //$$ Minecraft.getInstance().setScreenAndShow(this.previewScreen);
//#endif
//#if MC < 260400
            return true;
        }
//#endif
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(input);
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
//#elseif MC >= 260102 && MC < 260400
        //$$ return super.keyPressed(event);
//#endif
//#if MC >= 260102
    //$$ }
//$$
    //$$ @Override
    //$$ public void onClose() {
        //$$ // ESC = 取消，回到预览继续编辑
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ Minecraft.getInstance().setScreenAndShow(this.previewScreen);
//#elseif MC == 260400
        //$$ Minecraft.getInstance().gui.setScreen(this.previewScreen);
//#endif
    }
}
