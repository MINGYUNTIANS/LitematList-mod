package com.litematlist.preview;

import com.litematlist.I18n;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

/**
 * 退出 3D 预览时的保存确认界面（26.x）。
 * 保存 / 不保存 / 取消（取消返回 3D 预览继续编辑）。
 */
public class PreviewSaveScreen extends GuiBase {

    private final GuiSchematicPreviewFullscreen previewScreen;
    private final FillToolController fillTool;

    public PreviewSaveScreen(GuiSchematicPreviewFullscreen previewScreen, FillToolController fillTool) {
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

        ButtonGeneric saveBtn = new ButtonGeneric(x, y, buttonWidth, 20,
                I18n.tr("litematlist.preview.fill.save"));
        saveBtn.setRenderDefaultBackground(true);
        this.addButton(saveBtn, (IButtonActionListener) (b, mb) -> this.fillTool.saveAndCloseFromConfirm());

        x += buttonWidth + gap;
        ButtonGeneric discardBtn = new ButtonGeneric(x, y, buttonWidth, 20,
                I18n.tr("litematlist.preview.fill.discard"));
        discardBtn.setRenderDefaultBackground(true);
        this.addButton(discardBtn, (IButtonActionListener) (b, mb) -> this.fillTool.discardAndClose());

        x += buttonWidth + gap;
        ButtonGeneric cancelBtn = new ButtonGeneric(x, y, buttonWidth, 20,
                I18n.tr("litematlist.preview.fill.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(this.previewScreen));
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
        super.extractRenderState(gfx);
//#else
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif
        ctx.drawCenteredString(this.font, I18n.tr("litematlist.preview.fill.save_prompt"),
                this.width / 2, this.height / 2 - 34, 0xFFFFFFFF);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
//#if MC == 260300
        if (event.key() == 41) { // 26.3 SDL scancode：ESC = 取消，回到预览继续编辑
//#else
        if (event.key() == 256) { // ESC = 取消，回到预览继续编辑
//#endif
            Minecraft.getInstance().setScreenAndShow(this.previewScreen);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        // ESC = 取消，回到预览继续编辑
        Minecraft.getInstance().setScreenAndShow(this.previewScreen);
    }
}
