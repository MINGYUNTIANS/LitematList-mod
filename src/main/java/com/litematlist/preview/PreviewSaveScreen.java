package com.litematlist.preview;

import com.litematlist.I18n;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import net.minecraft.client.MinecraftClient;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#elseif MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.input.KeyInput;
//#endif

/**
 * 退出 3D 预览时的保存确认界面。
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
                MinecraftClient.getInstance().setScreen(this.previewScreen));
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
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);
//#endif

        String message = I18n.tr("litematlist.preview.fill.save_prompt");
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.drawCenteredTextWithShadow(this.textRenderer, message,
                this.width / 2, this.height / 2 - 34, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$        this.textRenderer.drawWithShadow(matrices, message,
//$$                this.width / 2 - this.textRenderer.getWidth(message) / 2,
//$$                this.height / 2 - 34, 0xFFFFFFFF);
//#endif
    }

//#if MC == 12110 || MC == 12111
    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == 256) { // ESC = 取消，回到预览继续编辑
            MinecraftClient.getInstance().setScreen(this.previewScreen);
            return true;
        }
        return super.keyPressed(input);
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    @Override
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//$$        if (keyCode == 256) { // ESC = 取消，回到预览继续编辑
//$$            MinecraftClient.getInstance().setScreen(this.previewScreen);
//$$            return true;
//$$        }
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//$$    }
//#endif
}
