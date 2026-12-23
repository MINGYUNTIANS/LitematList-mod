package com.litematlist.preview;

import com.litematlist.I18n;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;

/**
 * 退出 3D 预览时的保存确认界面。
 * 使用 MaLib 的 ButtonGeneric（原版按钮贴图）以避免自绘按钮在不同版本下材质异常。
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
                Minecraft.getInstance().gui.setScreen(this.previewScreen));
    }

    @Override
    protected void drawContents(GuiContext ctx) {
        String message = I18n.tr("litematlist.preview.fill.save_prompt");
        ctx.drawCenteredString(this.font, message, this.width / 2, this.height / 2 - 34, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        // ESC = 取消，回到预览继续编辑
        Minecraft.getInstance().gui.setScreen(this.previewScreen);
    }
}
